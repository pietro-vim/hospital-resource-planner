package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import java.util.List;

/**
 * Interfaccia DAO per la gestione anagrafica degli operatori sanitari.
 * Estendo {@link GenericDAO} aggiungendo metodi di ricerca specifici sulla tabella
 * {@code operatori}, che contiene dati anagrafici, matricola, reparto di appartenenza
 * e tipo contrattuale di ogni operatore. Questa interfaccia esiste perché gli operatori
 * sono l'entità centrale del sistema e devono essere recuperabili in base a criteri
 * diversi (reparto, codice fiscale, matricola). Viene usata dal service operatori
 * e dal service di pianificazione turni.
 *
 * @author Pietro Mezzatesta
 */
public interface OperatoreDAO extends GenericDAO<Operatore, Integer> {
    /**
     * Restituisce tutti gli operatori assegnati a un determinato reparto.
     *
     * @param idReparto identificativo del reparto
     * @return lista di operatori del reparto
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Operatore> findByReparto(int idReparto) throws DatabaseException;

    /**
     * Restituisce gli operatori che corrispondono al codice fiscale fornito.
     *
     * @param cf codice fiscale da ricercare
     * @return lista di operatori con quel codice fiscale
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Operatore> findByCodiceFiscale(String cf) throws DatabaseException;

    /**
     * Cerca un operatore attivo tramite il suo numero di matricola univoco.
     *
     * @param matricola matricola dell'operatore da cercare
     * @return Optional con l'operatore trovato, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    java.util.Optional<Operatore> findByMatricola(String matricola) throws DatabaseException;
}
