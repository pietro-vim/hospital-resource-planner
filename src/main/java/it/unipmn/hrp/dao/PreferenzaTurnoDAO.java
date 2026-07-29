package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.PreferenzaTurno;
import java.util.List;

/**
 * Interfaccia DAO per la gestione delle preferenze di turno degli operatori.
 * Definisco i metodi di accesso alla tabella {@code preferenze_turni}, che memorizza
 * per ogni operatore le preferenze sul tipo di turno per ciascun giorno della settimana
 * con un peso di priorità. Questa interfaccia esiste per alimentare l'algoritmo di
 * pianificazione automatica che cerca di soddisfare le preferenze del personale.
 * Viene usata dal service di pianificazione e dai controller della gestione preferenze.
 *
 * @author Ossama Boulakhdar
 */
public interface PreferenzaTurnoDAO {
    /**
     * Persiste una nuova preferenza turno nel database.
     *
     * @param pref l'oggetto PreferenzaTurno da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(PreferenzaTurno pref) throws DatabaseException;

    /**
     * Restituisce tutte le preferenze di turno registrate per un operatore.
     *
     * @param idOperatore identificativo dell'operatore
     * @return lista di preferenze turno dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<PreferenzaTurno> findByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Elimina la preferenza turno con l'identificativo specificato.
     *
     * @param id identificativo della preferenza da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void delete(int id) throws DatabaseException;

    /**
     * Elimina tutte le preferenze turno associate a un operatore.
     *
     * @param idOperatore identificativo dell'operatore di cui rimuovere le preferenze
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void deleteByOperatore(int idOperatore) throws DatabaseException;
}
