package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione delle unità organizzative (reparti) dell'ospedale.
 * Estendo {@link GenericDAO} aggiungendo metodi di ricerca specifici sulla tabella
 * {@code reparti}, che contiene nome, codice identificativo e capo reparto di ogni unità.
 * Questa interfaccia esiste perché i reparti sono il contesto organizzativo entro cui
 * si pianificano i turni e si gestiscono gli operatori. Viene usata dal service reparti,
 * dal service operatori e dai controller di pianificazione dei turni.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface RepartoDAO extends GenericDAO<Reparto, Integer> {
    /**
     * Cerca un reparto tramite il suo codice identificativo univoco.
     *
     * @param codice codice del reparto da cercare
     * @return Optional con il reparto trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Reparto> findByCodice(String codice) throws DatabaseException;

    /**
     * Cerca il reparto di cui è responsabile l'operatore indicato.
     *
     * @param idCapoReparto identificativo del capo reparto
     * @return Optional con il reparto trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Reparto> findByCapoReparto(int idCapoReparto) throws DatabaseException;
}
