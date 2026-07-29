package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;

/**
 * Interfaccia del servizio di notifica per la comunicazione interna agli utenti del sistema HRP.
 * Gestisco l'invio di notifiche in-app ed email verso singoli utenti o verso tutti gli utenti di un ruolo,
 * e offro operazioni per consultare, marcare come lette ed eliminare le notifiche.
 * Viene esposta via RMI ed è invocata dagli altri service (richieste, turni, monitoraggio) per informare
 * gli utenti degli eventi rilevanti; si appoggia a NotificaDAO e UtenteDAO per la persistenza.
 *
 * @author Pietro Mezzatesta
 */
public interface INotificaService extends Remote {

    /**
     * Crea e salva una notifica in-app per un utente specifico.
     *
     * @param idUtente  identificatore del destinatario
     * @param tipo      categoria della notifica
     * @param titolo    titolo della notifica
     * @param messaggio testo del messaggio
     */
    void inviaNotifica(int idUtente, TipoNotifica tipo, String titolo,
                       String messaggio) throws DatabaseException, RemoteException;

    /**
     * Crea e salva una notifica con canale esplicito (IN_APP, EMAIL) per un utente specifico.
     *
     * @param idUtente  identificatore del destinatario
     * @param tipo      categoria della notifica
     * @param titolo    titolo della notifica
     * @param messaggio testo del messaggio
     * @param canale    canale di invio della notifica
     */
    void inviaNotifica(int idUtente, TipoNotifica tipo, String titolo,
                       String messaggio, CanalNotifica canale) throws DatabaseException, RemoteException;

    /**
     * Invia una notifica a tutti gli utenti attivi con il ruolo specificato.
     *
     * @param ruolo     ruolo degli utenti destinatari
     * @param tipo      categoria della notifica
     * @param titolo    titolo della notifica
     * @param messaggio testo del messaggio
     */
    void inviaNotificaARuolo(it.unipmn.hrp.enums.Ruolo ruolo, TipoNotifica tipo,
                              String titolo, String messaggio) throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le notifiche ricevute da un utente, ordinate dalla più recente.
     *
     * @param idUtente identificatore dell'utente
     * @return lista di tutte le notifiche dell'utente
     */
    List<Notifica> getNotificheUtente(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Restituisce le sole notifiche non ancora lette di un utente.
     *
     * @param idUtente identificatore dell'utente
     * @return lista delle notifiche non lette
     */
    List<Notifica> getNotificheNonLette(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Restituisce il numero di notifiche non lette di un utente.
     *
     * @param idUtente identificatore dell'utente
     * @return conteggio delle notifiche non lette
     */
    int countNonLette(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Marca come letta una singola notifica dato il suo identificatore.
     *
     * @param idNotifica identificatore della notifica
     */
    void segnaLetta(int idNotifica) throws DatabaseException, RemoteException;

    /**
     * Marca come lette tutte le notifiche non lette di un utente.
     *
     * @param idUtente identificatore dell'utente
     */
    void segnaLetteTutte(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Elimina definitivamente una notifica dato il suo identificatore.
     *
     * @param idNotifica identificatore della notifica da eliminare
     */
    void eliminaNotifica(int idNotifica) throws DatabaseException, RemoteException;

    /**
     * Genera notifiche di promemoria per i turni imminenti degli operatori.
     */
    void generaReminderTurni() throws DatabaseException, RemoteException;

    /**
     * Genera notifiche di alert per le certificazioni prossime alla scadenza.
     */
    void generaAlertCertificazioni() throws DatabaseException, RemoteException;

    /**
     * Genera notifiche di alert per le richieste rimaste in attesa oltre la soglia indicata.
     *
     * @param giorniSoglia numero di giorni oltre i quali una richiesta in attesa genera un alert
     */
    void generaAlertRichiesteInAttesa(int giorniSoglia) throws DatabaseException, RemoteException;
}
