package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione degli account utente del sistema HRP.
 * Estendo {@link GenericDAO} aggiungendo metodi specifici per la tabella {@code utenti},
 * che memorizza credenziali (username e password in hash), ruolo applicativo e
 * il collegamento all'operatore sanitario corrispondente. Questa interfaccia esiste
 * per supportare il flusso di autenticazione e la gestione dei ruoli nella UI JavaFX.
 * Viene usata dal service autenticazione e dai controller di amministrazione utenti.
 *
 * @author Ossama Boulakhdar
 */
public interface UtenteDAO extends GenericDAO<Utente, Integer> {
    /**
     * Cerca un utente tramite il suo nome utente univoco.
     *
     * @param username nome utente da cercare
     * @return Optional con l'utente trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Utente> findByUsername(String username) throws DatabaseException;

    /**
     * Verifica se esiste già un account con il nome utente specificato.
     *
     * @param username nome utente da verificare
     * @return true se lo username è già presente nel database
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    boolean existsByUsername(String username) throws DatabaseException;

    /**
     * Cerca l'account utente associato a un determinato operatore sanitario.
     *
     * @param idOperatore identificativo dell'operatore
     * @return Optional con l'utente trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Utente> findByIdOperatore(int idOperatore) throws DatabaseException;
}
