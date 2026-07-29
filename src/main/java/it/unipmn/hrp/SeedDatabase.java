package it.unipmn.hrp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;

import it.unipmn.hrp.util.DatabaseConnection;
import it.unipmn.hrp.util.PasswordHasher;

/**
 * Utility di sviluppo per popolare il database con un set di dati di esempio coerente.
 * Creo reparti, operatori, utenti, turni e richieste di ferie per poter dimostrare
 * e testare manualmente l'applicazione senza dover inserire i dati a mano.
 * Va eseguita una sola volta con: {@code mvn exec:java -Dexec.mainClass=it.unipmn.hrp.SeedDatabase}
 *
 * @author Ossama Boulakhdar
 */
public class SeedDatabase {

    /**
     * Esegue il seed completo del database: cancella i dati precedenti e inserisce
     * reparti, operatori, utenti, turni, certificazioni e richieste di esempio.
     * @param args argomenti della riga di comando (non utilizzati)
     */
    public static void main(String[] args) throws Exception {
        System.out.println("=== Seed Database HRP ===");
        Connection conn = DatabaseConnection.getConnection();
        conn.setAutoCommit(false);

        try (Statement st = conn.createStatement()) {

            // ----------------------------------------------------------------
            // Pulizia (ordine inverso alle FK)
            // ----------------------------------------------------------------
            st.executeUpdate("DELETE FROM notifiche");
            st.executeUpdate("DELETE FROM richieste");
            st.executeUpdate("DELETE FROM turni");
            st.executeUpdate("DELETE FROM certificazioni");
            st.executeUpdate("DELETE FROM contratti");
            st.executeUpdate("DELETE FROM utenti WHERE username != 'hr_test3'");
            st.executeUpdate("DELETE FROM operatori");
            st.executeUpdate("DELETE FROM reparti");
            st.executeUpdate("DELETE FROM sqlite_sequence WHERE name IN ('reparti','operatori','utenti','turni','richieste','certificazioni','contratti','notifiche')");

            // ----------------------------------------------------------------
            // REPARTI
            // ----------------------------------------------------------------
            st.executeUpdate("""
                INSERT INTO reparti (id, nome, codice, descrizione) VALUES
                  (1, 'Pronto Soccorso',   'PS',   'Reparto di emergenza e primo soccorso'),
                  (2, 'Cardiologia',        'CARD', 'Reparto di cardiologia e chirurgia cardiaca'),
                  (3, 'Chirurgia Generale', 'CHIR', 'Reparto di chirurgia generale'),
                  (4, 'Pediatria',          'PED',  'Reparto di pediatria e neonatologia'),
                  (5, 'Terapia Intensiva',  'TI',   'Reparto di terapia intensiva')
            """);

            // ----------------------------------------------------------------
            // OPERATORI
            // ----------------------------------------------------------------
            String oggi = LocalDate.now().atStartOfDay().toString();
            String assunzione2020 = "2020-03-01";
            String assunzione2018 = "2018-06-15";
            String assunzione2022 = "2022-01-10";

            // Capi Reparto (5)
            insertOperatore(conn, 1,  "Giulia",     "Rossi",     "RSSGLL80A41F839X", "1980-01-01", "giulia.rossi@hrp.it",     "0110001", "MAT001", 1, "TEMPO_INDETERMINATO", assunzione2018);
            insertOperatore(conn, 2,  "Marco",      "Bianchi",   "BNCMRC75B15L219K", "1975-02-15", "marco.bianchi@hrp.it",    "0110002", "MAT002", 2, "TEMPO_INDETERMINATO", assunzione2018);
            insertOperatore(conn, 3,  "Anna",       "Ferrari",   "FRRNNA82C41F205Z", "1982-03-10", "anna.ferrari@hrp.it",     "0110003", "MAT003", 3, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 4,  "Luca",       "Esposito",  "SPSLCU78D15F839Y", "1978-04-05", "luca.esposito@hrp.it",   "0110004", "MAT004", 4, "TEMPO_INDETERMINATO", assunzione2018);
            insertOperatore(conn, 5,  "Sara",       "Conti",     "CNTSRA85E41L219W", "1985-05-20", "sara.conti@hrp.it",       "0110005", "MAT005", 5, "TEMPO_INDETERMINATO", assunzione2020);

            // Personale Sanitario (15)
            insertOperatore(conn, 6,  "Paolo",      "Mancini",   "MNCPLA90F15F839V", "1990-06-01", "paolo.mancini@hrp.it",   "0220001", "MAT006", 1, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 7,  "Elena",      "Romano",    "RMNLNE92G41L219U", "1992-07-12", "elena.romano@hrp.it",     "0220002", "MAT007", 1, "TEMPO_DETERMINATO",   assunzione2022);
            insertOperatore(conn, 8,  "Davide",     "Greco",     "GRCDVD88H15F205T", "1988-08-03", "davide.greco@hrp.it",     "0220003", "MAT008", 1, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 9,  "Chiara",     "Bruno",     "BNRCHR95I41F839S", "1995-09-25", "chiara.bruno@hrp.it",     "0220004", "MAT009", 2, "TEMPO_INDETERMINATO", assunzione2022);
            insertOperatore(conn, 10, "Fabio",      "Ricci",     "RCCFBA91L15L219R", "1991-10-18", "fabio.ricci@hrp.it",      "0220005", "MAT010", 2, "PART_TIME",           assunzione2020);
            insertOperatore(conn, 11, "Valentina",  "Marino",    "MRNVNT89M41F205Q", "1989-11-07", "valentina.marino@hrp.it", "0220006", "MAT011", 2, "TEMPO_INDETERMINATO", assunzione2018);
            insertOperatore(conn, 12, "Stefano",    "Gallo",     "GLLSFN93N15F839P", "1993-12-14", "stefano.gallo@hrp.it",   "0220007", "MAT012", 3, "TEMPO_DETERMINATO",   assunzione2022);
            insertOperatore(conn, 13, "Monica",     "Costa",     "CSTMNC87O41L219O", "1987-01-29", "monica.costa@hrp.it",     "0220008", "MAT013", 3, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 14, "Roberto",    "Fontana",   "FNTRRT86P15F205N", "1986-02-11", "roberto.fontana@hrp.it", "0220009", "MAT014", 4, "TEMPO_INDETERMINATO", assunzione2018);
            insertOperatore(conn, 15, "Francesca",  "Barbieri",  "BRBFNC94Q41F839M", "1994-03-22", "francesca.barbieri@hrp.it","0220010","MAT015", 4, "PART_TIME",          assunzione2022);
            insertOperatore(conn, 16, "Alessandro", "Lombardi",  "LMBLSS90R15L219L", "1990-04-16", "alessandro.lombardi@hrp.it","0220011","MAT016",5, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 17, "Silvia",     "De Luca",   "DLCSLV88S41F205K", "1988-05-30", "silvia.deluca@hrp.it",   "0220012", "MAT017", 5, "TEMPO_INDETERMINATO", assunzione2020);
            insertOperatore(conn, 18, "Matteo",     "Moretti",   "MRTMTT96T15F839J", "1996-06-08", "matteo.moretti@hrp.it",  "0220013", "MAT018", 5, "TEMPO_DETERMINATO",   assunzione2022);
            insertOperatore(conn, 19, "Alessia",    "Pellegrini","PLLLS92U41L219I", "1992-07-19",  "alessia.pellegrini@hrp.it","0220014","MAT019",3, "TEMPO_INDETERMINATO", assunzione2022);
            insertOperatore(conn, 20, "Giorgio",    "Caruso",    "CRSGFG85V15F205H", "1985-08-27", "giorgio.caruso@hrp.it",  "0220015", "MAT020", 4, "TEMPO_INDETERMINATO", assunzione2018);

            // Aggiorna id_capo_reparto
            st.executeUpdate("UPDATE reparti SET id_capo_reparto = 1 WHERE id = 1");
            st.executeUpdate("UPDATE reparti SET id_capo_reparto = 2 WHERE id = 2");
            st.executeUpdate("UPDATE reparti SET id_capo_reparto = 3 WHERE id = 3");
            st.executeUpdate("UPDATE reparti SET id_capo_reparto = 4 WHERE id = 4");
            st.executeUpdate("UPDATE reparti SET id_capo_reparto = 5 WHERE id = 5");

            // ----------------------------------------------------------------
            // UTENTI  (password "1234" per tutti)
            // ----------------------------------------------------------------
            String salt1 = PasswordHasher.generaSalt(); String h1 = PasswordHasher.hash("1234", salt1);
            // aggiorna hr_test3 per sicurezza
            conn.prepareStatement("UPDATE utenti SET id_operatore = NULL WHERE username = 'hr_test3'").executeUpdate();

            // Capi Reparto
            insertUtente(conn, "capo_ps",   hash("1234"), "CAPO_REPARTO", 1);
            insertUtente(conn, "capo_card", hash("1234"), "CAPO_REPARTO", 2);
            insertUtente(conn, "capo_chir", hash("1234"), "CAPO_REPARTO", 3);
            insertUtente(conn, "capo_ped",  hash("1234"), "CAPO_REPARTO", 4);
            insertUtente(conn, "capo_ti",   hash("1234"), "CAPO_REPARTO", 5);

            // Personale sanitario
            for (int i = 6; i <= 20; i++) {
                String username = "inf" + String.format("%02d", i - 5);
                insertUtente(conn, username, hash("1234"), "PERSONALE_SANITARIO", i);
            }

            // ----------------------------------------------------------------
            // CONTRATTI
            // ----------------------------------------------------------------
            insertContratto(conn, 1,  "TEMPO_INDETERMINATO", assunzione2018, null, 36);
            insertContratto(conn, 2,  "TEMPO_INDETERMINATO", assunzione2018, null, 36);
            insertContratto(conn, 3,  "TEMPO_INDETERMINATO", assunzione2020, null, 36);
            insertContratto(conn, 4,  "TEMPO_INDETERMINATO", assunzione2018, null, 36);
            insertContratto(conn, 5,  "TEMPO_INDETERMINATO", assunzione2020, null, 36);
            for (int i = 6; i <= 20; i++) {
                String tipo = (i == 10 || i == 15) ? "PART_TIME" : (i == 7 || i == 12 || i == 18) ? "TEMPO_DETERMINATO" : "TEMPO_INDETERMINATO";
                int ore = tipo.equals("PART_TIME") ? 20 : 36;
                String fine = tipo.equals("TEMPO_DETERMINATO") ? "2026-12-31" : null;
                insertContratto(conn, i, tipo, assunzione2022, fine, ore);
            }

            // ----------------------------------------------------------------
            // CERTIFICAZIONI
            // ----------------------------------------------------------------
            String[] certs = {"BLS", "ACLS", "PALS", "ATLS", "ECG", "TRIAGE"};
            String scadenzaFutura = "2027-06-30";
            String scadenzaPassata = "2025-01-15";
            int[] opIds = {6,7,8,9,10,11,12,13,14,15,16,17,18,19,20};
            for (int i = 0; i < opIds.length; i++) {
                String cert1 = certs[i % certs.length];
                String cert2 = certs[(i + 2) % certs.length];
                String scad = (i % 4 == 0) ? scadenzaPassata : scadenzaFutura;
                insertCert(conn, opIds[i], cert1, "2022-01-01", scad, "Ospedale Regionale");
                insertCert(conn, opIds[i], cert2, "2021-06-01", scadenzaFutura, "Centro Formazione");
            }

            // ----------------------------------------------------------------
            // TURNI (maggio 2026: 1-31)
            // ----------------------------------------------------------------
            String[] tipiTurno = {"MATTINO", "POMERIGGIO", "NOTTE"};
            // Genera 3 turni per operatore per la settimana corrente
            int[] repartiMap = {1,1,1,2,2,2,3,3,3,4,4,4,5,5,5}; // per operatori 6-20 (indice 0-14)
            for (int giorno = 1; giorno <= 31; giorno++) {
                String data = String.format("2026-05-%02d", giorno);
                for (int i = 0; i < opIds.length; i++) {
                    // ogni operatore ha turno ogni 3 giorni circa
                    if ((i + giorno) % 3 == 0) {
                        String tipo = tipiTurno[(i + giorno) % 3];
                        int repId = repartiMap[i];
                        insertTurno(conn, data, tipo, opIds[i], repId);
                    }
                }
            }

            // ----------------------------------------------------------------
            // RICHIESTE (ferie e permessi)
            // ----------------------------------------------------------------
            insertRichiesta(conn, "FERIE",    6,  "2026-04-01", "IN_ATTESA",  "2026-06-01", "2026-06-14", null, null, null);
            insertRichiesta(conn, "FERIE",    8,  "2026-04-05", "APPROVATA",  "2026-07-01", "2026-07-07", null, null, null);
            insertRichiesta(conn, "FERIE",    11, "2026-04-10", "RIFIUTATA",  "2026-05-10", "2026-05-17", null, null, null);
            insertRichiesta(conn, "PERMESSO", 9,  "2026-04-20", "IN_ATTESA",  null, null, "2026-05-15", "PERMESSO_ORE", 4);
            insertRichiesta(conn, "PERMESSO", 13, "2026-04-22", "APPROVATA",  null, null, "2026-05-20", "MALATTIA",  2);
            insertRichiesta(conn, "FERIE",    16, "2026-04-25", "IN_ATTESA",  "2026-08-01", "2026-08-14", null, null, null);
            insertRichiesta(conn, "FERIE",    17, "2026-04-28", "IN_ATTESA",  "2026-09-01", "2026-09-07", null, null, null);
            insertRichiesta(conn, "PERMESSO", 20, "2026-05-01", "IN_ATTESA",  null, null, "2026-05-22", "PERMESSO_ORE", 3);

            // ----------------------------------------------------------------
            // NOTIFICHE
            // ----------------------------------------------------------------
            // Recupera id utenti
            try (var rs = conn.createStatement().executeQuery("SELECT id, username FROM utenti")) {
                while (rs.next()) {
                    int uid = rs.getInt(1);
                    String uname = rs.getString(2);
                    insertNotifica(conn, uid, "SISTEMA", "Benvenuto nel sistema HRP",
                            "Il tuo account è stato configurato con successo. Password: 1234", oggi);
                }
            }
            insertNotifica(conn, 1, "RICHIESTA_IN_ATTESA", "Nuova richiesta ferie",
                    "L'operatore Paolo Mancini ha richiesto ferie dal 01/06 al 14/06", oggi);
            insertNotifica(conn, 1, "SCADENZA_CERTIFICAZIONE",  "Certificazione in scadenza",
                    "La certificazione BLS di inf01 (Paolo Mancini) è scaduta il 15/01/2025", oggi);

            conn.commit();
            System.out.println("[OK] Reparti inseriti:    5");
            System.out.println("[OK] Operatori inseriti:  20");
            System.out.println("[OK] Utenti inseriti:     " + (5 + 15 + 1) + " (incluso hr_test3)");
            System.out.println("[OK] Contratti inseriti:  20");
            System.out.println("[OK] Certificazioni:      " + (opIds.length * 2));
            System.out.println("[OK] Turni inseriti:      vedi DB");
            System.out.println("[OK] Richieste inserite:  8");
            System.out.println();
            System.out.println("Credenziali di accesso:");
            System.out.println("  HR:              hr_test3   / 1234");
            System.out.println("  Capi Reparto:    capo_ps, capo_card, capo_chir, capo_ped, capo_ti  / 1234");
            System.out.println("  Personale:       inf01 ... inf15  / 1234");

        } catch (Exception e) {
            conn.rollback();
            throw e;
        }
    }

    // -----------------------------------------------------------------------
    /**
     * hash.
     * @param password password
     * @return hash
     */
    private static String hash(String password) {
        String salt = PasswordHasher.generaSalt();
        return PasswordHasher.hash(password, salt);
    }

    private static void insertOperatore(Connection c, int id, String nome, String cognome,
            String cf, String dataNascita, String email, String telefono, String matricola,
            int idReparto, String tipoContratto, String dataAssunzione) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO operatori(id,nome,cognome,codice_fiscale,data_nascita,email,telefono,matricola,id_reparto,tipo_contratto,data_assunzione) VALUES(?,?,?,?,?,?,?,?,?,?,?)");
        ps.setInt(1, id);   ps.setString(2, nome);       ps.setString(3, cognome);
        ps.setString(4, cf); ps.setString(5, dataNascita); ps.setString(6, email);
        ps.setString(7, telefono); ps.setString(8, matricola); ps.setInt(9, idReparto);
        ps.setString(10, tipoContratto); ps.setString(11, dataAssunzione);
        ps.executeUpdate();
    }

    /**
     * insert Utente.
     * @param c c
     * @param username username
     * @param hash hash
     * @param ruolo ruolo
     * @param idOperatore id operatore
     */
    private static void insertUtente(Connection c, String username, String hash, String ruolo, int idOperatore) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO utenti(username,password_hash,ruolo,id_operatore,attivo) VALUES(?,?,?,?,1)");
        ps.setString(1, username); ps.setString(2, hash);
        ps.setString(3, ruolo);    ps.setInt(4, idOperatore);
        ps.executeUpdate();
    }

    /**
     * insert Contratto.
     * @param c c
     * @param idOp id op
     * @param tipo tipo
     * @param inizio inizio
     * @param fine fine
     * @param ore ore
     */
    private static void insertContratto(Connection c, int idOp, String tipo, String inizio, String fine, int ore) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO contratti(id_operatore,tipo_contratto,data_inizio,data_fine,ore_settimanali) VALUES(?,?,?,?,?)");
        ps.setInt(1, idOp); ps.setString(2, tipo); ps.setString(3, inizio);
        ps.setString(4, fine); ps.setInt(5, ore);
        ps.executeUpdate();
    }

    /**
     * insert Cert.
     * @param c c
     * @param idOp id op
     * @param tipo tipo
     * @param rilascio rilascio
     * @param scadenza scadenza
     * @param ente ente
     */
    private static void insertCert(Connection c, int idOp, String tipo, String rilascio, String scadenza, String ente) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO certificazioni(id_operatore,tipo,data_rilascio,data_scadenza,ente) VALUES(?,?,?,?,?)");
        ps.setInt(1, idOp); ps.setString(2, tipo); ps.setString(3, rilascio);
        ps.setString(4, scadenza); ps.setString(5, ente);
        ps.executeUpdate();
    }

    /**
     * insert Turno.
     * @param c c
     * @param data data
     * @param tipo tipo
     * @param idOp id op
     * @param idRep id rep
     */
    private static void insertTurno(Connection c, String data, String tipo, int idOp, int idRep) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO turni(data,tipo_turno,id_operatore,id_reparto,confermato) VALUES(?,?,?,?,1)");
        ps.setString(1, data); ps.setString(2, tipo); ps.setInt(3, idOp); ps.setInt(4, idRep);
        ps.executeUpdate();
    }

    private static void insertRichiesta(Connection c, String tipo, int idOp, String dataRichiesta,
            String stato, String inizio, String fine, String dataPermesso, String tipoPermesso, Integer ore) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO richieste(tipo,id_operatore,data_richiesta,stato,data_inizio,data_fine,data_permesso,tipo_permesso,ore_permesso) VALUES(?,?,?,?,?,?,?,?,?)");
        ps.setString(1, tipo); ps.setInt(2, idOp); ps.setString(3, dataRichiesta);
        ps.setString(4, stato); ps.setString(5, inizio); ps.setString(6, fine);
        ps.setString(7, dataPermesso); ps.setString(8, tipoPermesso);
        if (ore != null) ps.setInt(9, ore); else ps.setNull(9, java.sql.Types.INTEGER);
        ps.executeUpdate();
    }

    /**
     * insert Notifica.
     * @param c c
     * @param idUtente id utente
     * @param tipo tipo
     * @param titolo titolo
     * @param messaggio messaggio
     * @param ts ts
     */
    private static void insertNotifica(Connection c, int idUtente, String tipo, String titolo, String messaggio, String ts) throws Exception {
        PreparedStatement ps = c.prepareStatement(
            "INSERT INTO notifiche(id_utente,tipo,titolo,messaggio,letta,timestamp,canale) VALUES(?,?,?,?,0,?,'IN_APP')");
        ps.setInt(1, idUtente); ps.setString(2, tipo); ps.setString(3, titolo);
        ps.setString(4, messaggio); ps.setString(5, ts);
        ps.executeUpdate();
    }
}
