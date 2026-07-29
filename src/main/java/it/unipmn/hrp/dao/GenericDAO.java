package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia generica che definisce le operazioni CRUD di base per tutti i DAO del sistema.
 * Uso i parametri di tipo {@code T} per il modello ed {@code ID} per la chiave primaria,
 * in modo da poter essere estesa da ogni DAO specifico senza duplicare il contratto comune.
 * Questa interfaccia esiste per garantire coerenza tra tutti i livelli di accesso al database
 * e per semplificare l'iniezione delle dipendenze nei service. Viene implementata da
 * {@link it.unipmn.hrp.dao.impl.BaseDAOImpl} e da tutte le interfacce DAO specifiche del progetto.
 *
 * @param <T> tipo dell'entità gestita
 * @param <ID> tipo della chiave primaria dell'entità
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface GenericDAO<T, ID> {
    /**
     * Cerca e restituisce l'entità corrispondente all'identificativo fornito.
     *
     * @param id chiave primaria dell'entità da cercare
     * @return Optional con l'entità trovata, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<T> findById(ID id) throws DatabaseException;

    /**
     * Restituisce tutte le entità del tipo gestito presenti nel database.
     *
     * @return lista di tutte le entità
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<T> findAll() throws DatabaseException;

    /**
     * Persiste una nuova entità nel database.
     *
     * @param entity l'oggetto da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(T entity) throws DatabaseException;

    /**
     * Aggiorna i dati di un'entità già esistente nel database.
     *
     * @param entity l'oggetto con i dati aggiornati
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    void update(T entity) throws DatabaseException;

    /**
     * Elimina l'entità corrispondente all'identificativo fornito.
     *
     * @param id chiave primaria dell'entità da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void delete(ID id) throws DatabaseException;
}
