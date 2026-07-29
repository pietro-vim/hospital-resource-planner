package it.unipmn.hrp.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;

/**
 * Gestisco la configurazione dell'applicazione HRP seguendo il pattern Singleton,
 * con una gerarchia di priorità: proprietà di sistema, poi valori persistiti nel database,
 * poi valori in memoria, infine i default predefiniti nel costruttore.
 * Esisto per centralizzare tutti i parametri configurabili (porta RMI, soglie CCNL,
 * percorso backup, ecc.) in un unico punto accessibile da qualsiasi componente.
 * Collaboro con {@link DatabaseConnection} per caricare i valori dalla tabella
 * {@code config_app} dopo l'inizializzazione del database tramite {@link #caricaDaDatabase()}.
 *
 * @author Ossama Boulakhdar
 */
public final class AppConfig {

    private static final AppConfig INSTANCE = new AppConfig();
    private final Properties props = new Properties();

    /**
     * Inizializzo la configurazione caricando i valori di default di sicurezza,
     * validi prima che il database sia disponibile.
     */
    private AppConfig() {
        // Default di sicurezza applicati prima che il DB sia disponibile
        props.setProperty("pianif.riposo.min.ore", "11");
        props.setProperty("pianif.copertura.min",  "1");
        props.setProperty("login.max.tentativi",   "5");
        props.setProperty("login.lockout.minuti",  "15");
        props.setProperty("backup.path",           "backup/");
        props.setProperty("backup.keep.count",     "10");
        props.setProperty("db.path",               "src/main/resources/database/hrp.db");
        props.setProperty("env",                   "dev");
        props.setProperty("rest.api.port",         "8080");
        props.setProperty("rest.api.enabled",      "false");
        props.setProperty("pianif.max.notti.consecutive", "2");
        props.setProperty("turno.ore.mattino", "7");
        props.setProperty("turno.ore.pomeriggio", "7");
        props.setProperty("turno.ore.notte", "10");
    }

    /**
     * Restituisco l'istanza singleton di AppConfig.
     *
     * @return l'unica istanza di AppConfig dell'applicazione
     */
    public static AppConfig getInstance() {
        return INSTANCE;
    }

    /**
     * Restituisco il valore della proprietà indicata rispettando la gerarchia di priorità,
     * oppure il valore di default se la chiave non è definita in nessun livello.
     *
     * @param key          chiave della proprietà da cercare
     * @param defaultValue valore da restituire se la chiave non è trovata
     * @return valore della proprietà o il default fornito
     */
    public String get(String key, String defaultValue) {
        String v = System.getProperty(key);
        if (v != null && !v.isEmpty()) return v;
        return props.getProperty(key, defaultValue);
    }

    /**
     * Restituisco il valore della chiave o null se non è definita in nessun livello.
     *
     * @param key chiave della proprietà da cercare
     * @return valore della proprietà o null se assente
     */
    public String get(String key) {
        String v = System.getProperty(key);
        if (v != null && !v.isEmpty()) return v;
        return props.getProperty(key);
    }

    /**
     * Aggiorno la cache in-memory con il valore indicato senza persistere nel database.
     *
     * @param key   chiave della proprietà da aggiornare
     * @param value nuovo valore da associare alla chiave
     */
    public void set(String key, String value) {
        props.setProperty(key, value);
    }

    /**
     * Carico i valori dalla tabella {@code config_app} del database sovrascrivendo
     * i default in-memory; da invocare dopo l'inizializzazione di {@link DatabaseConnection}.
     */
    public void caricaDaDatabase() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT chiave, valore FROM config_app")) {
            while (rs.next()) {
                props.setProperty(rs.getString("chiave"), rs.getString("valore"));
            }
        } catch (Exception e) {
            // DB non ancora inizializzato o tabella assente: usa default
        }
    }

    /**
     * Indica se l'applicazione è avviata in ambiente di produzione verificando il valore della chiave {@code env}.
     *
     * @return true se il valore di env è "prod", false in tutti gli altri casi
     */
    public boolean isProduzione() {
        return "prod".equalsIgnoreCase(get("env", "dev"));
    }
}
