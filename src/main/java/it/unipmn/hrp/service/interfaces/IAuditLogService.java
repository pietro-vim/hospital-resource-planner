package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;

/**
 * Interfaccia del servizio di audit log per la tracciabilità delle operazioni nel sistema HRP.
 * Definisce i metodi per registrare eventi significativi (creazione, modifica, eliminazione, login)
 * e per interrogare lo storico delle operazioni filtrandolo per entità, periodo o utente.
 * Esiste per garantire la conformità alle policy di sicurezza e per supportare il controllo degli accessi.
 * Viene esposta via RMI ed è utilizzata dai controller e dagli altri service per registrare le proprie azioni.
 *
 * @author Pietro Mezzatesta
 */
public interface IAuditLogService extends Remote {

    /**
     * Registra un evento di audit senza valori precedente e successivo.
     *
     * @param tipo       categoria dell'evento
     * @param entita     nome dell'entità coinvolta
     * @param idEntita   identificatore dell'entità (può essere null)
     * @param descrizione testo descrittivo dell'operazione
     */
    void registra(TipoAuditLog tipo, String entita, Integer idEntita,
                  String descrizione) throws DatabaseException, RemoteException;

    /**
     * Registra un evento di audit includendo il valore precedente e quello successivo,
     * utile per tracciare le modifiche ai dati.
     *
     * @param tipo           categoria dell'evento
     * @param entita         nome dell'entità coinvolta
     * @param idEntita       identificatore dell'entità (può essere null)
     * @param descrizione    testo descrittivo dell'operazione
     * @param vecchioValore  valore prima della modifica
     * @param nuovoValore    valore dopo la modifica
     */
    void registra(TipoAuditLog tipo, String entita, Integer idEntita,
                  String descrizione, String vecchioValore,
                  String nuovoValore) throws DatabaseException, RemoteException;

    /**
     * Restituisce le ultime n voci di audit log ordinate dalla più recente.
     *
     * @param n numero massimo di voci da restituire
     * @return lista degli ultimi n eventi registrati
     */
    List<AuditLog> getUltime(int n) throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le voci di audit relative a una specifica entità e al suo identificatore.
     *
     * @param entita   nome dell'entità
     * @param idEntita identificatore dell'entità
     * @return lista degli eventi registrati per quell'entità
     */
    List<AuditLog> getByEntita(String entita, int idEntita) throws DatabaseException, RemoteException;

    /**
     * Restituisce le voci di audit registrate nel periodo compreso tra due date.
     *
     * @param dal data di inizio (inclusa)
     * @param al  data di fine (inclusa)
     * @return lista degli eventi nel periodo indicato
     */
    List<AuditLog> getByPeriodo(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le voci di audit prodotte da un determinato utente.
     *
     * @param username username dell'utente
     * @return lista degli eventi registrati per quell'utente
     */
    List<AuditLog> getByUtente(String username) throws DatabaseException, RemoteException;
}
