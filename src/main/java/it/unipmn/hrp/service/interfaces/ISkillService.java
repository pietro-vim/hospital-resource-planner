package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;

/**
 * Interfaccia del servizio per la gestione delle skill degli operatori e dei requisiti di skill dei reparti nel sistema HRP.
 * Gestisco la creazione e l'eliminazione delle skill, l'assegnazione delle skill agli operatori con date di acquisizione
 * e scadenza, e la verifica che un operatore possieda tutte le skill richieste da un reparto prima di assegnargli un turno.
 * Viene esposta via RMI ed è invocata da PianificazioneOttimizzataService e dai controller HR;
 * interagisce con SkillDAO e AuditLogService per la persistenza e la tracciabilità delle modifiche.
 *
 * @author Ossama Boulakhdar
 */
public interface ISkillService extends Remote {

    /**
     * Crea una nuova skill nel sistema generando automaticamente il codice se non fornito.
     *
     * @param skill dati della skill da creare
     */
    void creaSkill(Skill skill) throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista di tutte le skill presenti nel sistema.
     *
     * @return lista completa delle skill
     */
    List<Skill> tutteLeSkill() throws DatabaseException, RemoteException;

    /**
     * Elimina una skill dato il suo identificatore.
     *
     * @param idSkill identificatore della skill da eliminare
     */
    void eliminaSkill(int idSkill) throws DatabaseException, RemoteException;

    /**
     * Assegna una skill a un operatore specificando la data di acquisizione e l'eventuale scadenza.
     *
     * @param idOperatore      identificatore dell'operatore
     * @param idSkill          identificatore della skill
     * @param dataAcquisizione data in cui la skill è stata acquisita
     * @param scadenza         data di scadenza della skill, oppure null se non scade
     */
    void assegnaSkillOperatore(int idOperatore, int idSkill,
                                LocalDate dataAcquisizione,
                                LocalDate scadenza) throws DatabaseException, RemoteException;

    /**
     * Rimuove una skill precedentemente assegnata a un operatore.
     *
     * @param idOperatore identificatore dell'operatore
     * @param idSkill     identificatore della skill da rimuovere
     */
    void rimuoviSkillOperatore(int idOperatore, int idSkill) throws DatabaseException, RemoteException;

    /**
     * Restituisce le skill attualmente assegnate a un operatore, incluse quelle scadute.
     *
     * @param idOperatore identificatore dell'operatore
     * @return lista delle skill dell'operatore con le relative date
     */
    List<OperatoreSkill> getSkillOperatore(int idOperatore) throws DatabaseException, RemoteException;

    /**
     * Verifica se un operatore possiede tutte le skill non scadute richieste da un reparto.
     *
     * @param idOperatore identificatore dell'operatore
     * @param idReparto   identificatore del reparto
     * @return true se l'operatore è abilitato per quel reparto, false altrimenti
     */
    boolean operatoreAbilitatoPerReparto(int idOperatore, int idReparto) throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista degli identificatori degli operatori che possiedono tutte le skill richieste dal reparto.
     *
     * @param idReparto identificatore del reparto
     * @return lista degli id degli operatori abilitati
     */
    List<Integer> getOperatoriAbilitatiReparto(int idReparto) throws DatabaseException, RemoteException;

    /**
     * Aggiunge un requisito di skill a un reparto, indicando se è obbligatoria o preferita.
     *
     * @param idReparto   identificatore del reparto
     * @param idSkill     identificatore della skill richiesta
     * @param obbligatoria true se la skill è obbligatoria, false se solo preferita
     */
    void aggiungiSkillRichiestaReparto(int idReparto, int idSkill, boolean obbligatoria) throws DatabaseException, RemoteException;
}
