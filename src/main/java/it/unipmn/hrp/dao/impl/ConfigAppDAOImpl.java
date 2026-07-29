package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.ConfigAppDAO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.ConfigApp;

/**
 * Implementazione JDBC dell'interfaccia {@link ConfigAppDAO} per la gestione dei parametri applicativi.
 * Gestisco la tabella chiave-valore {@code config_app} implementando una logica di upsert tramite
 * la clausola SQL {@code ON CONFLICT}, in modo che la scrittura dei parametri sia atomica e non
 * produca errori di chiavi duplicate. Il metodo {@code mapRow} gestisce più formati di timestamp
 * per tollerare eventuali migrazioni del database. Questa classe esiste per centralizzare la
 * persistenza delle configurazioni di sistema e renderle modificabili a runtime senza riavvii.
 *
 * @author Pietro Mezzatesta
 */
public class ConfigAppDAOImpl extends BaseDAOImpl<ConfigApp, String> implements ConfigAppDAO {

    /**
     * Converte una riga del ResultSet in un oggetto {@link ConfigApp} gestendo più formati di timestamp.
     *
     * @param rs cursore posizionato sulla riga corrente del ResultSet
     * @return oggetto ConfigApp costruito dai dati della riga
     * @throws SQLException se si verifica un errore durante la lettura delle colonne
     */
    @Override
    protected ConfigApp mapRow(ResultSet rs) throws SQLException {
        ConfigApp c = new ConfigApp();
        c.setChiave(rs.getString("chiave"));
        c.setValore(rs.getString("valore"));
        c.setDescrizione(rs.getString("descrizione"));
        String ts = rs.getString("ultima_modifica");
        if (ts != null) {
            // tolerate multiple timestamp formats: ISO with 'T' or space, with/without seconds
            try {
                c.setUltimaModifica(LocalDateTime.parse(ts));
            } catch (DateTimeParseException ex) {
                // try replacing space with 'T' (common migration format)
                try {
                    c.setUltimaModifica(LocalDateTime.parse(ts.replace(' ', 'T')));
                } catch (DateTimeParseException ex2) {
                    // try explicit patterns
                    DateTimeFormatter f1 = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    DateTimeFormatter f2 = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                    try {
                        c.setUltimaModifica(LocalDateTime.parse(ts, f1));
                    } catch (DateTimeParseException ex3) {
                        try {
                            c.setUltimaModifica(LocalDateTime.parse(ts, f2));
                        } catch (DateTimeParseException ex4) {
                            // give up and leave null — calling code should handle missing ultimaModifica
                        }
                    }
                }
            }
        }
        return c;
    }

    /**
     * Restituisce il valore stringa associato alla chiave di configurazione indicata.
     *
     * @param chiave nome del parametro di configurazione da leggere
     * @return Optional con il valore se presente, altrimenti vuoto
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override
    public Optional<String> getValore(String chiave) throws DatabaseException {
        return queryOne("SELECT * FROM config_app WHERE chiave=?", chiave)
                .map(ConfigApp::getValore);
    }

    /**
     * Scrive o aggiorna un parametro di sistema.
     * Utilizza la sintassi moderna di SQLite per gestire la sovrascrittura automatica 
     * e l'aggiornamento della data di modifica.
     */
    @Override
    public void setValore(String chiave, String valore) throws DatabaseException {
        execute("""
                INSERT INTO config_app (chiave, valore, ultima_modifica)
                VALUES (?,?,?)
                ON CONFLICT(chiave) DO UPDATE SET valore=excluded.valore,
                                                   ultima_modifica=excluded.ultima_modifica
                """,
                chiave, valore, LocalDateTime.now().toString());
    }

    /** Elenca tutti i parametri configurati ordinandoli per nome chiave. */
    @Override
    public List<ConfigApp> findAll() throws DatabaseException {
        return query("SELECT * FROM config_app ORDER BY chiave");
    }

    /** Localizza un record di configurazione completo. */
    @Override public Optional<ConfigApp> findById(String key) throws DatabaseException {
        return queryOne("SELECT * FROM config_app WHERE chiave=?", key);
    }

    /** Delega alla logica di upsert definita in setValore. */
    @Override public void save(ConfigApp e) throws DatabaseException {
        setValore(e.getChiave(), e.getValore());
    }

    /** Delega alla logica di upsert. */
    @Override public void update(ConfigApp e) throws DatabaseException {
        setValore(e.getChiave(), e.getValore());
    }

    /** Rimuove definitivamente un parametro dal database. */
    @Override public void delete(String key) throws DatabaseException {
        execute("DELETE FROM config_app WHERE chiave=?", key);
    }
}
