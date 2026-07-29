package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import it.unipmn.hrp.dao.AuditLogDAO;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;

/**
 * Implementazione JDBC dell'interfaccia {@link AuditLogDAO} per la gestione del registro operazioni.
 * Estendo {@link BaseDAOImpl} e accedo alla tabella {@code audit_log} per persistere e consultare
 * ogni azione significativa eseguita nel sistema, impostando valori di default per i campi
 * obbligatori eventualmente mancanti (timestamp, username, tipo azione). Questa classe esiste
 * per garantire la tracciabilità completa delle operazioni sui dati sensibili dell'applicazione.
 * Non supporta l'operazione di update, in quanto i log di audit sono immutabili per definizione.
 *
 * @author Pietro Mezzatesta
 */
public class AuditLogDAOImpl extends BaseDAOImpl<AuditLog, Integer> implements AuditLogDAO {

    /**
     * Converte una riga del ResultSet in un oggetto {@link AuditLog} popolando tutti i campi.
     *
     * @param rs cursore posizionato sulla riga corrente del ResultSet
     * @return oggetto AuditLog costruito dai dati della riga
     * @throws SQLException se si verifica un errore durante la lettura delle colonne
     */
    @Override
    protected AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog a = new AuditLog();
        a.setId(rs.getInt("id"));
        a.setTimestamp(LocalDateTime.parse(rs.getString("timestamp")));
        a.setUsername(rs.getString("username"));
        a.setTipoAzione(TipoAuditLog.valueOf(rs.getString("tipo_azione")));
        a.setEntita(rs.getString("entita"));
        int idE = rs.getInt("id_entita");
        if (!rs.wasNull()) a.setIdEntita(idE);
        a.setDescrizione(rs.getString("descrizione"));
        a.setVecchioValore(rs.getString("valore_vecchio"));
        a.setNuovoValore(rs.getString("valore_nuovo"));
        return a;
    }

    /**
     * Persiste un nuovo record di audit impostando valori di default per i campi obbligatori mancanti.
     *
     * @param log l'oggetto AuditLog da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override
    public void save(AuditLog log) throws DatabaseException {
        if (log.getTimestamp() == null) {
            log.setTimestamp(LocalDateTime.now());
        }
        if (log.getUsername() == null || log.getUsername().isBlank()) {
            log.setUsername("SISTEMA");
        }
        if (log.getTipoAzione() == null) {
            log.setTipoAzione(TipoAuditLog.MODIFICA);
        }
        if (log.getEntita() == null || log.getEntita().isBlank()) {
            log.setEntita("UNKNOWN");
        }
        if (log.getDescrizione() == null || log.getDescrizione().isBlank()) {
            log.setDescrizione("N/A");
        }
        execute("""
                INSERT INTO audit_log
                  (timestamp, username, tipo_azione, entita, id_entita, descrizione,
                   valore_vecchio, valore_nuovo)
                VALUES (?,?,?,?,?,?,?,?)
                """,
                log.getTimestamp().toString(),
                log.getUsername(),
                log.getTipoAzione().name(),
                log.getEntita(),
                log.getIdEntita(),
                log.getDescrizione(),
                log.getVecchioValore(),
                log.getNuovoValore());
    }

    /**
     * Restituisce gli ultimi record di audit ordinati per timestamp decrescente fino al limite indicato.
     *
     * @param limit numero massimo di record da restituire
     * @return lista di AuditLog nel limite specificato
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override
    public List<AuditLog> findAll(int limit) throws DatabaseException {
        return query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT ?", limit);
    }

    /**
     * Restituisce tutti i log relativi a una specifica entità del sistema identificata da nome e id.
     *
     * @param entita nome dell'entità (es. "operatori", "turni")
     * @param idEntita identificativo numerico dell'entità
     * @return lista di AuditLog per l'entità richiesta
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override
    public List<AuditLog> findByEntita(String entita, int idEntita) throws DatabaseException {
        return query("SELECT * FROM audit_log WHERE entita=? AND id_entita=? ORDER BY timestamp DESC",
                entita, idEntita);
    }

    /**
     * Restituisce tutti i log generati da un determinato utente, ordinati dal più recente.
     *
     * @param username nome utente di cui recuperare le azioni
     * @return lista di AuditLog dell'utente
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override
    public List<AuditLog> findByUsername(String username) throws DatabaseException {
        return query("SELECT * FROM audit_log WHERE username=? ORDER BY timestamp DESC", username);
    }

    /**
     * Restituisce tutti i log compresi nell'intervallo di date specificato, ordinati dal più recente.
     *
     * @param dal data di inizio del periodo (inclusiva)
     * @param al data di fine del periodo (inclusiva)
     * @return lista di AuditLog nel periodo indicato
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override
    public List<AuditLog> findByPeriodo(LocalDate dal, LocalDate al) throws DatabaseException {
        return query("SELECT * FROM audit_log WHERE date(timestamp)>=? AND date(timestamp)<=? ORDER BY timestamp DESC",
                dal.toString(), al.toString());
    }

    // Metodi GenericDAO non usati direttamente per l'audit log

    /**
     * Cerca un record di audit tramite il suo identificativo numerico.
     *
     * @param id identificativo del record da cercare
     * @return Optional con l'AuditLog trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public java.util.Optional<AuditLog> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM audit_log WHERE id=?", id);
    }

    /**
     * Restituisce gli ultimi 500 record di audit come fallback del contratto GenericDAO.
     *
     * @return lista degli ultimi 500 AuditLog
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public List<AuditLog> findAll() throws DatabaseException { return findAll(500); }

    /**
     * Operazione non supportata: i record di audit sono immutabili.
     *
     * @param e oggetto non utilizzato
     * @throws UnsupportedOperationException sempre, poiché l'update non è permesso
     */
    @Override public void update(AuditLog e) throws DatabaseException { throw new UnsupportedOperationException("update non supportato per AuditLog"); }

    /**
     * Elimina un record di audit tramite il suo identificativo.
     *
     * @param id identificativo del record da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM audit_log WHERE id=?", id);
    }
}
