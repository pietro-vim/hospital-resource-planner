package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import java.util.List;

/**
 * Interfaccia DAO per la gestione delle notifiche inviate agli utenti del sistema.
 * Definisco i metodi di accesso alla tabella {@code notifiche}, che contiene i messaggi
 * generati automaticamente da eventi di sistema quali approvazione di richieste,
 * assegnazione turni e avvisi di scadenza certificazioni. Questa interfaccia esiste
 * per isolare la persistenza delle notifiche dalla logica applicativa che le genera.
 * Viene usata dal service notifiche e dai controller della barra di notifica nella UI JavaFX.
 *
 * @author Ossama Boulakhdar
 */
public interface NotificaDAO {
    /**
     * Persiste una nuova notifica nel database.
     *
     * @param notifica l'oggetto Notifica da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(Notifica notifica) throws DatabaseException;

    /**
     * Restituisce tutte le notifiche di un utente, ordinate dalla più recente.
     *
     * @param idUtente identificativo dell'utente destinatario
     * @return lista di notifiche dell'utente
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Notifica> findByUtente(int idUtente) throws DatabaseException;

    /**
     * Restituisce le sole notifiche non ancora lette di un utente.
     *
     * @param idUtente identificativo dell'utente destinatario
     * @return lista di notifiche non lette
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Notifica> findNonLetteByUtente(int idUtente) throws DatabaseException;

    /**
     * Marca come letta la notifica con l'identificativo specificato.
     *
     * @param idNotifica identificativo della notifica da segnare come letta
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    void segnaLetta(int idNotifica) throws DatabaseException;

    /**
     * Marca come lette tutte le notifiche di un determinato utente.
     *
     * @param idUtente identificativo dell'utente di cui azzerare le notifiche non lette
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    void segnaLetteTutte(int idUtente) throws DatabaseException;

    /**
     * Restituisce il numero di notifiche non lette per un utente.
     *
     * @param idUtente identificativo dell'utente
     * @return conteggio delle notifiche non lette
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    int countNonLette(int idUtente) throws DatabaseException;

    /**
     * Elimina definitivamente una notifica dal database.
     *
     * @param idNotifica identificativo della notifica da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void delete(int idNotifica) throws DatabaseException;
}
