package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Gruppo;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione dei gruppi utente del sistema HRP.
 * Definisco i metodi di accesso alle tabelle {@code gruppi} e {@code utente_gruppi},
 * che modellano i raggruppamenti di utenti con ruolo base condiviso. Questa interfaccia
 * esiste per gestire l'associazione molti-a-molti tra utenti e gruppi, permettendo
 * una gestione flessibile dei permessi. Viene usata dal service gruppi e
 * dai controller di amministrazione utenti.
 *
 * @author Pietro Mezzatesta
 */
public interface GruppoDAO {
    /**
     * Persiste un nuovo gruppo nel database.
     *
     * @param gruppo l'oggetto Gruppo da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(Gruppo gruppo) throws DatabaseException;

    /**
     * Cerca e restituisce il gruppo corrispondente all'identificativo fornito.
     *
     * @param id identificativo del gruppo da cercare
     * @return Optional con il gruppo trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Gruppo> findById(int id) throws DatabaseException;

    /**
     * Restituisce tutti i gruppi presenti nel database ordinati per nome.
     *
     * @return lista di tutti i gruppi
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Gruppo> findAll() throws DatabaseException;

    /**
     * Elimina il gruppo corrispondente all'identificativo fornito.
     *
     * @param id identificativo del gruppo da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void delete(int id) throws DatabaseException;

    /**
     * Associa un utente a un gruppo inserendo il record nella tabella di join.
     *
     * @param idGruppo identificativo del gruppo destinatario
     * @param idUtente identificativo dell'utente da aggiungere
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void aggiungiUtente(int idGruppo, int idUtente) throws DatabaseException;

    /**
     * Rimuove l'associazione tra un utente e un gruppo.
     *
     * @param idGruppo identificativo del gruppo
     * @param idUtente identificativo dell'utente da rimuovere
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void rimuoviUtente(int idGruppo, int idUtente) throws DatabaseException;

    /**
     * Restituisce gli identificativi di tutti gli utenti appartenenti a un gruppo.
     *
     * @param idGruppo identificativo del gruppo
     * @return lista degli id degli utenti nel gruppo
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Integer> findUtentiGruppo(int idGruppo) throws DatabaseException;

    /**
     * Restituisce tutti i gruppi a cui appartiene un determinato utente.
     *
     * @param idUtente identificativo dell'utente
     * @return lista dei gruppi dell'utente
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Gruppo> findGruppiUtente(int idUtente) throws DatabaseException;
}
