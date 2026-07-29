package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.enums.StatoRichiesta;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaccia DAO per la gestione delle richieste di ferie, permessi e scambi turno.
 * Estendo {@link GenericDAO} aggiungendo metodi specifici per la tabella {@code richieste},
 * che usa il campo {@code tipo} per distinguere i tre sottotipi (FERIE, PERMESSO, SCAMBIO)
 * mappati rispettivamente sui modelli {@link it.unipmn.hrp.model.RichiestaFerie},
 * {@link it.unipmn.hrp.model.RichiestaPermesso} e {@link it.unipmn.hrp.model.RichiestaScambio}.
 * Questa interfaccia esiste perché le richieste sono soggette ad un flusso di approvazione
 * e richiedono query specializzate per le verifiche di sovrapposizione. Viene usata dal
 * service richieste e dai controller di approvazione del capo reparto.
 *
 * @author Pietro Mezzatesta
 */
public interface RichiestaDAO extends GenericDAO<Richiesta, Integer> {
    /**
     * Restituisce tutte le richieste presentate da un operatore specifico.
     *
     * @param idOperatore identificativo dell'operatore richiedente
     * @return lista di richieste dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Richiesta> findByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Restituisce tutte le richieste che si trovano nello stato specificato.
     *
     * @param stato stato da filtrare (es. IN_ATTESA, APPROVATA, RIFIUTATA)
     * @return lista di richieste con quello stato
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Richiesta> findByStato(StatoRichiesta stato) throws DatabaseException;

    /**
     * Restituisce le richieste in attesa di approvazione per gli operatori di un reparto.
     *
     * @param idReparto identificativo del reparto
     * @return lista di richieste in attesa nel reparto
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Richiesta> findByRepartoInAttesa(int idReparto) throws DatabaseException;

    /**
     * Restituisce le richieste di scambio turno ricevute e ancora in attesa di risposta da un operatore.
     *
     * @param idOperatoreDestinatario identificativo dell'operatore destinatario dello scambio
     * @return lista di richieste di scambio ricevute in attesa
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Richiesta> findScambiRicevutiInAttesa(int idOperatoreDestinatario) throws DatabaseException;

    /**
     * Somma i giorni di ferie approvate per un operatore nell'anno solare specificato.
     *
     * @param idOperatore identificativo dell'operatore
     * @param anno anno solare di riferimento
     * @return numero totale di giorni di ferie approvate nell'anno
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    int countGiorniFerieApprovati(int idOperatore, int anno) throws DatabaseException;

    /**
     * Verifica se un collega dello stesso reparto ha ferie approvate o in attesa che si sovrappongono al periodo indicato.
     *
     * @param idReparto identificativo del reparto in cui cercare le sovrapposizioni
     * @param idOperatoreEscluso identificativo dell'operatore richiedente da escludere dalla ricerca
     * @param inizio data di inizio del periodo da verificare
     * @param fine data di fine del periodo da verificare
     * @return true se esiste almeno una sovrapposizione con le ferie di un collega
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    boolean existsFerieCollegaSovrapposte(int idReparto, int idOperatoreEscluso,
                                          LocalDate inizio, LocalDate fine) throws DatabaseException;
}
