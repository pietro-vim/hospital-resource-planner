package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Turno;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaccia DAO per la pianificazione e la consultazione dei turni lavorativi.
 * Estendo {@link GenericDAO} aggiungendo metodi di ricerca e cancellazione specifici
 * per la tabella {@code turni}, che memorizza data, tipo turno, operatore e reparto
 * per ogni assegnazione. Questa interfaccia esiste perché i turni sono il risultato
 * principale della pianificazione e devono essere recuperabili per periodi e per operatore
 * sia ai fini della visualizzazione che della generazione dei report. Viene usata dal
 * service turni e dal service di pianificazione automatica.
 *
 * @author Pietro Mezzatesta
 */
public interface TurnoDAO extends GenericDAO<Turno, Integer> {
    /**
     * Restituisce tutti i turni assegnati a un operatore specifico.
     *
     * @param idOperatore identificativo dell'operatore
     * @return lista di turni dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Turno> findByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Restituisce i turni di un reparto compresi nell'intervallo di date specificato.
     *
     * @param idReparto identificativo del reparto
     * @param inizio data di inizio del periodo (inclusiva)
     * @param fine data di fine del periodo (inclusiva)
     * @return lista di turni del reparto nel periodo
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Turno> findByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException;

    /**
     * Restituisce i turni di un operatore compresi nell'intervallo di date specificato.
     *
     * @param idOperatore identificativo dell'operatore
     * @param inizio data di inizio del periodo (inclusiva)
     * @param fine data di fine del periodo (inclusiva)
     * @return lista di turni dell'operatore nel periodo
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Turno> findByOperatoreEPeriodo(int idOperatore, LocalDate inizio, LocalDate fine) throws DatabaseException;

    /**
     * Elimina tutti i turni del reparto nel periodo indicato e restituisce il numero di righe eliminate.
     * Rimuove anche le eventuali richieste di scambio che referenziano i turni cancellati.
     *
     * @param idReparto identificativo del reparto
     * @param inizio primo giorno del periodo da cancellare (incluso)
     * @param fine ultimo giorno del periodo da cancellare (incluso)
     * @return numero di turni eliminati
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException;
}
