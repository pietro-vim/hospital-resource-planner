package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaccia DAO per la gestione del registro delle operazioni di sistema (audit log).
 * Definisco i metodi di accesso alla tabella {@code audit_log}, che memorizza ogni
 * azione significativa eseguita dagli utenti o dal sistema stesso. Questa interfaccia
 * esiste per garantire la tracciabilità completa delle modifiche ai dati sensibili.
 * Viene usata dal service di auditing e dai controller che necessitano di consultare
 * lo storico delle operazioni.
 *
 * @author Pietro Mezzatesta
 */
public interface AuditLogDAO {
    /**
     * Persiste un nuovo record di audit nel database.
     *
     * @param log l'oggetto AuditLog da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(AuditLog log) throws DatabaseException;

    /**
     * Restituisce gli ultimi record di audit nel limite specificato, ordinati dal più recente.
     *
     * @param limit numero massimo di record da restituire
     * @return lista di AuditLog ordinata per timestamp decrescente
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<AuditLog> findAll(int limit) throws DatabaseException;

    /**
     * Restituisce tutti i log relativi a una specifica entità del sistema identificata da nome e id.
     *
     * @param entita nome dell'entità (es. "operatori", "turni")
     * @param idEntita identificativo numerico dell'entità
     * @return lista di AuditLog per l'entità richiesta
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<AuditLog> findByEntita(String entita, int idEntita) throws DatabaseException;

    /**
     * Restituisce tutti i log generati da un determinato utente.
     *
     * @param username username dell'utente di cui recuperare le azioni
     * @return lista di AuditLog dell'utente
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<AuditLog> findByUsername(String username) throws DatabaseException;

    /**
     * Restituisce tutti i log compresi nell'intervallo di date specificato.
     *
     * @param dal data di inizio del periodo (inclusiva)
     * @param al data di fine del periodo (inclusiva)
     * @return lista di AuditLog nel periodo indicato
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<AuditLog> findByPeriodo(LocalDate dal, LocalDate al) throws DatabaseException;
}
