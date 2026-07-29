package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Contratto;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione dei contratti di lavoro del personale sanitario.
 * Estendo {@link GenericDAO} aggiungendo metodi specifici per la tabella {@code contratti},
 * che memorizza i dati contrattuali (tipo, ore settimanali, date di validità) di ogni operatore.
 * Questa interfaccia esiste per separare la logica contrattuale dalla gestione anagrafica
 * e per supportare la ricerca del contratto attivo in un dato momento. Viene usata dal
 * service operatori e dal service di pianificazione turni per validare le ore lavorative.
 *
 * @author Ossama Boulakhdar
 */
public interface ContrattoDAO extends GenericDAO<Contratto, Integer> {
    /**
     * Restituisce tutti i contratti stipulati con un determinato operatore.
     *
     * @param idOperatore identificativo dell'operatore di cui recuperare i contratti
     * @return lista di contratti dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Contratto> findByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Restituisce il contratto attualmente attivo per un operatore, se presente.
     * Un contratto si considera attivo se la data fine è nulla o successiva alla data odierna.
     *
     * @param idOperatore identificativo dell'operatore
     * @return Optional con il contratto attivo, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Contratto> findContattoAttivo(int idOperatore) throws DatabaseException;
}
