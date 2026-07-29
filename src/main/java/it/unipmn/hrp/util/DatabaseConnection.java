package it.unipmn.hrp.util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.exception.DatabaseException;

/**
 * Gestisco la connessione al database SQLite dell'applicazione seguendo il pattern Singleton
 * con una connessione per thread (ThreadLocal) per garantire la sicurezza in ambiente multithread.
 * Esisto per centralizzare tutta la logica di apertura, configurazione e chiusura della connessione,
 * evitando che ciascun DAO si occupi autonomamente di gestire il driver e i pragma SQLite.
 * Al primo accesso eseguo automaticamente {@code schema.sql} e {@code migration.sql} per creare
 * o aggiornare le tabelle, e provvedo al seed iniziale degli utenti di sistema se assenti.
 * Collaboro con {@link AppConfig} per leggere il percorso del database e con tutti i DAO
 * che ottengono la connessione tramite {@link #getConnection()}.
 *
 * @author Pietro Mezzatesta
 */
public class DatabaseConnection {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnection.class);

    private static final ThreadLocal<Connection> threadConnection = new ThreadLocal<>();
    private static final Map<Long, Connection> tutteLeConnessioni = new HashMap<>();
    private static boolean schemaInitialized = false;

    /**
     * Costruttore privato che impedisce l'istanziazione diretta di questa classe di utilità.
     */
    private DatabaseConnection() {}

    /** Ritorna il percorso JDBC leggendo db.path da AppConfig (System property → default). */
    private static String getUrl() {
        String path = AppConfig.getInstance().get("db.path", "src/main/resources/database/hrp.db");
        // When running under Surefire (tests), prefer a writable test-db location
        if (System.getProperty("surefire.test.class.path") != null) {
            path = "target/test-db/hrp.db";
            try {
                java.nio.file.Files.createDirectories(java.nio.file.Paths.get("target/test-db"));
            } catch (Exception ignored) {
            }
        }
        return "jdbc:sqlite:" + path;
    }

    /**
     * Restituisco la connessione al database per il thread corrente, creandola se necessario
     * e inizializzando lo schema SQL alla prima chiamata.
     *
     * @return connessione attiva al database SQLite
     * @throws DatabaseException se il driver non è disponibile o la connessione non può essere stabilita
     */
    public static synchronized Connection getConnection() throws DatabaseException {
        Connection connection = threadConnection.get();
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("org.sqlite.JDBC");
                connection = DriverManager.getConnection(getUrl());
                configureConnection(connection);
                threadConnection.set(connection);
                tutteLeConnessioni.put(Thread.currentThread().getId(), connection);
            }
            if (!schemaInitialized) {
                initSchema(connection);
                schemaInitialized = true;
            }
        } catch (ClassNotFoundException | SQLException e) {
            throw new DatabaseException("Impossibile stabilire una connessione al database", e);
        }
        return connection;
    }

    /**
     * Configuro la connessione SQLite impostando i pragma per le prestazioni e l'integrità referenziale.
     *
     * @param conn connessione appena creata da configurare con i pragma SQLite
     */
    private static void configureConnection(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode=WAL");
            stmt.execute("PRAGMA synchronous=NORMAL");
            stmt.execute("PRAGMA foreign_keys=ON");
            stmt.execute("PRAGMA busy_timeout=5000");
        } catch (SQLException e) {
            log.warn("Impossibile applicare PRAGMA SQLite: {}", e.getMessage());
        }
    }

    /** Esegue schema.sql se il file è presente nel classpath. */
    private static void initSchema(Connection conn) {
        // helper to execute SQL file from classpath
        java.util.function.Consumer<String> execSqlResource = (resource) -> {
            try (InputStream is = DatabaseConnection.class.getResourceAsStream(resource)) {
                if (is == null) return;
                String sql = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
                        .lines().collect(Collectors.joining("\n"));
                try (Statement stmt = conn.createStatement()) {
                    for (String s : sql.split(";")) {
                        String trimmed = s.trim();
                        if (!trimmed.isEmpty()) {
                            try {
                                stmt.execute(trimmed);
                            } catch (SQLException ex) {
                                String msg = ex.getMessage();
                                if (msg == null
                                        || msg.contains("duplicate column name")
                                        || msg.contains("already exists")
                                        || msg.contains("SQLITE_ERROR")) {
                                    // ignore idempotent migration errors
                                } else {
                                    log.warn("initSchema warning ({}): {}", resource, msg);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.error("initSchema error ({}): {}", resource, e.getMessage());
            }
        };

        // Always run base schema
        execSqlResource.accept("/database/schema.sql");
        // Also run migrations if present (adds columns and test data)
        execSqlResource.accept("/database/migration.sql");
        // After schema/migrations, ensure seeded user accounts exist (without
        // relying on external process). This inserts common test users with
        // password "1234" if they are missing.
        try {
            try (Statement s = conn.createStatement()) {
                var rs = s.executeQuery("SELECT COUNT(*) FROM utenti WHERE username='capo_ps'");
                boolean needSeed = true;
                if (rs.next()) {
                    needSeed = rs.getInt(1) == 0;
                }
                if (needSeed) {
                    // 1. Seed production reparti (with explicit codici for alignment)
                    try (var rps = conn.prepareStatement(
                            "INSERT OR IGNORE INTO reparti(nome,codice,descrizione,id_capo_reparto) VALUES(?,?,?,?)")) {
                        Object[][] repartiDati = {
                            {"Pronto Soccorso",    "PS",   "Pronto Soccorso",     21},
                            {"Cardiologia",        "CARD", "Cardiologia",          2},
                            {"Chirurgia Generale", "CHIR", "Chirurgia Generale",   3},
                            {"Pediatria",          "PED",  "Pediatria",            4},
                            {"Terapia Intensiva",  "TI",   "Terapia Intensiva",    5}
                        };
                        for (Object[] rd : repartiDati) {
                            rps.setString(1, (String) rd[0]);
                            rps.setString(2, (String) rd[1]);
                            rps.setString(3, (String) rd[2]);
                            rps.setInt(4, (int) rd[3]);
                            rps.executeUpdate();
                        }
                    }
                    // 2. Seed capo operatori with explicit IDs matching id_capo_reparto above
                    //    Uses the reparto codice to resolve the id_reparto correctly
                    try (var ops = conn.prepareStatement(
                            "INSERT OR IGNORE INTO operatori(id,nome,cognome,codice_fiscale,matricola,id_reparto,tipo_contratto,data_assunzione) "
                            + "VALUES(?,?,?,?,?,(SELECT id FROM reparti WHERE codice=? LIMIT 1),?,?)")) {
                        Object[][] capiOp = {
                            {21, "Giuseppe",  "Verdi",    "VRDGPP70A01F205Z", "CAPO-PS",   "PS",   "TEMPO_INDETERMINATO", "2015-01-01"},
                            { 2, "Capo",      "Cardiologia","CPCARD00A00A000A","CAPO-CARD", "CARD", "TEMPO_INDETERMINATO", "2015-01-01"},
                            { 3, "Anna",      "Ferrari",  "FRRNNA80A41F205Y", "CAPO-CHIR", "CHIR", "TEMPO_INDETERMINATO", "2015-01-01"},
                            { 4, "Luca",      "Esposito", "SPSLCU85T10F205W", "CAPO-PED",  "PED",  "TEMPO_INDETERMINATO", "2015-01-01"},
                            { 5, "Sara",      "Conti",    "CNTSRA90D41F205V", "CAPO-TI",   "TI",   "TEMPO_INDETERMINATO", "2015-01-01"}
                        };
                        for (Object[] co : capiOp) {
                            ops.setInt(1, (int) co[0]);
                            ops.setString(2, (String) co[1]);
                            ops.setString(3, (String) co[2]);
                            ops.setString(4, (String) co[3]);
                            ops.setString(5, (String) co[4]);
                            ops.setString(6, (String) co[5]);
                            ops.setString(7, (String) co[6]);
                            ops.setString(8, (String) co[7]);
                            ops.executeUpdate();
                        }
                    }
                    // 3. Seed infermieri operatori (id 6..20) linked to their reparti
                    //    PS=4 ops (6-9), CARD=3 (10-12), CHIR=3 (13-15), PED=3 (16-18), TI=2 (19-20)
                    try (var ops2 = conn.prepareStatement(
                            "INSERT OR IGNORE INTO operatori(id,nome,cognome,codice_fiscale,matricola,id_reparto,tipo_contratto,data_assunzione) "
                            + "VALUES(?,?,?,?,?,(SELECT id FROM reparti WHERE codice=? LIMIT 1),?,?)")) {
                        Object[][] infOp = {
                            { 6, "Paolo",      "Mancini",  "MNCPLA90A01F205A", "INF-001", "PS",   "TEMPO_INDETERMINATO", "2018-01-01"},
                            { 7, "Elena",      "Romano",   "RMNLNE85L41F205B", "INF-002", "PS",   "TEMPO_INDETERMINATO", "2018-01-01"},
                            { 8, "Davide",     "Greco",    "GRCDVD88T10F205C", "INF-003", "PS",   "TEMPO_INDETERMINATO", "2018-01-01"},
                            { 9, "Maria",      "Russo",    "RSSMRA92D41F205D", "INF-004", "PS",   "TEMPO_INDETERMINATO", "2019-01-01"},
                            {10, "Fabio",      "Ricci",    "RCCFBA87A01F205E", "INF-005", "CARD", "TEMPO_INDETERMINATO", "2018-01-01"},
                            {11, "Valentina",  "Marino",   "MRNVLN91S41F205F", "INF-006", "CARD", "TEMPO_INDETERMINATO", "2019-01-01"},
                            {12, "Chiara",     "Bruno",    "BRNCHR93D41F205G", "INF-007", "CARD", "TEMPO_INDETERMINATO", "2019-01-01"},
                            {13, "Monica",     "Costa",    "CSTMNC89A41F205H", "INF-008", "CHIR", "TEMPO_INDETERMINATO", "2018-01-01"},
                            {14, "Roberto",    "Fontana",  "FNTRRT86T10F205I", "INF-009", "CHIR", "TEMPO_INDETERMINATO", "2018-01-01"},
                            {15, "Giulia",     "Serra",    "SRRGLI94D41F205L", "INF-010", "CHIR", "TEMPO_INDETERMINATO", "2020-01-01"},
                            {16, "Marco",      "Rizzo",    "RZZMRC90A01F205M", "INF-011", "PED",  "TEMPO_INDETERMINATO", "2019-01-01"},
                            {17, "Alessia",    "Gallo",    "GLLLSA95D41F205N", "INF-012", "PED",  "TEMPO_INDETERMINATO", "2020-01-01"},
                            {18, "Stefano",    "Ferrara",  "FRRSFN88T10F205O", "INF-013", "PED",  "TEMPO_INDETERMINATO", "2019-01-01"},
                            {19, "Laura",      "Pellegrini","PLLLRA92A41F205P", "INF-014", "TI",   "TEMPO_INDETERMINATO", "2020-01-01"},
                            {20, "Antonio",    "Lombardi", "LMBNTNO85T10F205Q", "INF-015", "TI",  "TEMPO_INDETERMINATO", "2019-01-01"}
                        };
                        for (Object[] io : infOp) {
                            ops2.setInt(1, (int) io[0]);
                            ops2.setString(2, (String) io[1]);
                            ops2.setString(3, (String) io[2]);
                            ops2.setString(4, (String) io[3]);
                            ops2.setString(5, (String) io[4]);
                            ops2.setString(6, (String) io[5]);
                            ops2.setString(7, (String) io[6]);
                            ops2.setString(8, (String) io[7]);
                            ops2.executeUpdate();
                        }
                    }
                    // 4. Seed utenti (capi and infermieri) linked to their operatori
                    String insertUser = "INSERT OR IGNORE INTO utenti(username,password_hash,ruolo,id_operatore,attivo) VALUES(?,?,?,?,1)";
                    try (var ps = conn.prepareStatement(insertUser)) {
                        String[] capi = {"capo_ps","capo_card","capo_chir","capo_ped","capo_ti"};
                        int[] capiIds = {21, 2, 3, 4, 5};
                        for (int i = 0; i < capi.length; i++) {
                            String salt = it.unipmn.hrp.util.PasswordHasher.generaSalt();
                            String hash = it.unipmn.hrp.util.PasswordHasher.hash("1234", salt);
                            ps.setString(1, capi[i]);
                            ps.setString(2, hash);
                            ps.setString(3, "CAPO_REPARTO");
                            ps.setInt(4, capiIds[i]);
                            ps.executeUpdate();
                        }
                        for (int i = 1; i <= 15; i++) {
                            String salt = it.unipmn.hrp.util.PasswordHasher.generaSalt();
                            String hash = it.unipmn.hrp.util.PasswordHasher.hash("1234", salt);
                            ps.setString(1, String.format("inf%02d", i));
                            ps.setString(2, hash);
                            ps.setString(3, "PERSONALE_SANITARIO");
                            ps.setInt(4, i + 5);
                            ps.executeUpdate();
                        }
                        // HR accounts
                        for (String u : new String[]{"hr_new", "hr_test"}) {
                            String salt = it.unipmn.hrp.util.PasswordHasher.generaSalt();
                            String hash = it.unipmn.hrp.util.PasswordHasher.hash("1234", salt);
                            ps.setString(1, u);
                            ps.setString(2, hash);
                            ps.setString(3, "HR");
                            ps.setNull(4, java.sql.Types.INTEGER);
                            ps.executeUpdate();
                        }
                    }
                    log.info("Seeded production reparti, operatori e utenti (capo_*, infXX) con password '1234'");
                }
                    // Even if initial seeding was skipped (users already present), ensure
                    // id_operatore links are set for known seeded usernames when missing,
                    // and ensure HR test accounts exist.
                    try {
                        // Clean up test reparto pollution: non-production reparti should not claim a capo reparto
                        try (var cleanStmt = conn.createStatement()) {
                            cleanStmt.executeUpdate(
                                "UPDATE reparti SET id_capo_reparto=0 "
                                + "WHERE codice NOT IN ('PS','CARD','CHIR','PED','TI') AND id_capo_reparto > 0");
                        } catch (Exception ignored) {}
                        // Repair production reparto descriptions if corrupted by tests
                        // (test/dao/RepartoDAOImplTest appends " updated" on each run against prod DB)
                        try (var fixDesc = conn.prepareStatement(
                                "UPDATE reparti SET descrizione=? WHERE codice=? AND descrizione NOT LIKE ?")) {
                            String[][] rDesc = {
                                {"Reparto di emergenza e primo soccorso",       "PS",   "Reparto di emergenza e primo soccorso"},
                                {"Reparto di cardiologia e chirurgia cardiaca", "CARD", "Reparto di cardiologia e chirurgia cardiaca"},
                                {"Reparto di chirurgia generale",               "CHIR", "Reparto di chirurgia generale"},
                                {"Reparto di pediatria e neonatologia",         "PED",  "Reparto di pediatria e neonatologia"},
                                {"Reparto di terapia intensiva",                "TI",   "Reparto di terapia intensiva"}
                            };
                            for (String[] rd : rDesc) {
                                fixDesc.setString(1, rd[0]);
                                fixDesc.setString(2, rd[1]);
                                fixDesc.setString(3, rd[0]);
                                fixDesc.executeUpdate();
                            }
                        } catch (Exception ignored) {}
                        // Repair missing capo operatori (e.g. capo_card id=2 may be absent if
                        // migration.sql's Mario Rossi claimed the auto-increment slot first)
                        try (var repairOps = conn.prepareStatement(
                                "INSERT OR IGNORE INTO operatori(id,nome,cognome,codice_fiscale,matricola,id_reparto,tipo_contratto,data_assunzione) "
                                + "VALUES(?,?,?,?,?,(SELECT id FROM reparti WHERE codice=? LIMIT 1),?,?)")) {
                            Object[][] capiOp = {
                                {21, "Giuseppe",  "Verdi",       "VRDGPP70A01F205Z", "CAPO-PS",   "PS",   "TEMPO_INDETERMINATO", "2015-01-01"},
                                { 2, "Capo",      "Cardiologia", "CPCARD00A00A000A", "CAPO-CARD", "CARD", "TEMPO_INDETERMINATO", "2015-01-01"},
                                { 3, "Anna",      "Ferrari",     "FRRNNA80A41F205Y", "CAPO-CHIR", "CHIR", "TEMPO_INDETERMINATO", "2015-01-01"},
                                { 4, "Luca",      "Esposito",    "SPSLCU85T10F205W", "CAPO-PED",  "PED",  "TEMPO_INDETERMINATO", "2015-01-01"},
                                { 5, "Sara",      "Conti",       "CNTSRA90D41F205V", "CAPO-TI",   "TI",   "TEMPO_INDETERMINATO", "2015-01-01"}
                            };
                            for (Object[] co : capiOp) {
                                repairOps.setInt(1, (int) co[0]);
                                repairOps.setString(2, (String) co[1]);
                                repairOps.setString(3, (String) co[2]);
                                repairOps.setString(4, (String) co[3]);
                                repairOps.setString(5, (String) co[4]);
                                repairOps.setString(6, (String) co[5]);
                                repairOps.setString(7, (String) co[6]);
                                repairOps.setString(8, (String) co[7]);
                                repairOps.executeUpdate();
                            }
                        } catch (Exception ignored) {}
                        // Align capo reparto id_operatore dynamically from reparti table
                        // (unconditional — fixes wrong values, not just missing ones)
                        String[][] capoRepartoMap = {
                            {"capo_ps",   "PS"},
                            {"capo_card", "CARD"},
                            {"capo_chir", "CHIR"},
                            {"capo_ped",  "PED"},
                            {"capo_ti",   "TI"}
                        };
                        String alignSql = "UPDATE utenti SET id_operatore = ("
                            + "SELECT id_capo_reparto FROM reparti WHERE codice=? AND id_capo_reparto > 0 LIMIT 1"
                            + ") WHERE username=? AND EXISTS ("
                            + "SELECT 1 FROM reparti WHERE codice=? AND id_capo_reparto > 0)";
                        try (var alignStmt = conn.prepareStatement(alignSql)) {
                            for (String[] entry : capoRepartoMap) {
                                alignStmt.setString(1, entry[1]);
                                alignStmt.setString(2, entry[0]);
                                alignStmt.setString(3, entry[1]);
                                alignStmt.executeUpdate();
                            }
                        }
                        // Align inf users id_operatore when missing
                        String updateId = "UPDATE utenti SET id_operatore=? WHERE username=? AND (id_operatore IS NULL OR id_operatore=0)";
                        try (var ups = conn.prepareStatement(updateId);
                             var check = conn.prepareStatement("SELECT 1 FROM operatori WHERE id=? LIMIT 1")) {
                            for (int i = 1; i <= 15; i++) {
                                int opId = i + 5;
                                check.setInt(1, opId);
                                try (java.sql.ResultSet r = check.executeQuery()) {
                                    if (r.next()) {
                                        ups.setInt(1, opId);
                                        ups.setString(2, String.format("inf%02d", i));
                                        ups.executeUpdate();
                                    }
                                }
                            }
                        }
                        // Ensure HR accounts exist
                        String insertUser = "INSERT OR IGNORE INTO utenti(username,password_hash,ruolo,id_operatore,attivo) VALUES(?,?,?,?,1)";
                        try (var ps3 = conn.prepareStatement(insertUser)) {
                            String[] hrs = new String[] {"hr_new", "hr_test"};
                            for (String u : hrs) {
                                String salt = it.unipmn.hrp.util.PasswordHasher.generaSalt();
                                String hash = it.unipmn.hrp.util.PasswordHasher.hash("1234", salt);
                                ps3.setString(1, u);
                                ps3.setString(2, hash);
                                ps3.setString(3, "HR");
                                ps3.setNull(4, java.sql.Types.INTEGER);
                                ps3.executeUpdate();
                            }
                        }
                    } catch (Exception ex) {
                        log.debug("Post-seed update failed: {}", ex.getMessage());
                    }
            }
        } catch (Exception e) {
            log.debug("Seed check failed: {}", e.getMessage());
        }
    }

    /**
     * Chiudo la connessione al database se aperta e la rimuovo dal ThreadLocal,
     * da invocare prima di operazioni che richiedono accesso esclusivo al file come il ripristino di backup.
     *
     * @throws Exception se la chiusura della connessione genera un errore SQL
     */
    public static synchronized void chiudiConnessione() throws Exception {
        Connection connection = threadConnection.get();
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
        threadConnection.remove();
    }

    public static synchronized void chiudiTutteLeConnessioni() {
        for (Connection connection : new ArrayList<>(tutteLeConnessioni.values())) {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (Exception e) {
                log.warn("Impossibile chiudere una connessione DB: {}", e.getMessage());
            }
        }
        tutteLeConnessioni.clear();
        threadConnection.remove();
    }
}
