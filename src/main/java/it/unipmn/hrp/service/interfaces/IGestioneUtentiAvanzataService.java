package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Gruppo;
import it.unipmn.hrp.model.Utente;

/**
 * Interfaccia del servizio avanzato per la gestione degli account utente nel sistema HRP.
 * Gestisco le operazioni di creazione e disabilitazione degli utenti, il cambio password con verifica
 * della vecchia, il meccanismo di lockout automatico dopo tentativi falliti e la gestione dei gruppi.
 * Viene esposta via RMI ed è invocata dai controller amministrativi; interagisce con UtenteDAO,
 * GruppoDAO e AuditLogService per garantire tracciabilità di ogni modifica agli account.
 *
 * @author Ossama Boulakhdar
 */
public interface IGestioneUtentiAvanzataService extends Remote {

    /**
     * Crea un nuovo utente nel sistema dopo aver validato username e operatore associato,
     * generando automaticamente il salt e l'hash della password.
     *
     * @param utente        dati dell'utente da creare
     * @param passwordChiaro password in chiaro da hashare
     */
    void creaUtente(Utente utente, String passwordChiaro) throws DatabaseException, RemoteException;

    /**
     * Cambia la password di un utente previa verifica della password corrente.
     *
     * @param idUtente       identificatore dell'utente
     * @param vecchiaPassword password corrente da verificare
     * @param nuovaPassword   nuova password in chiaro
     */
    void cambiaPassword(int idUtente, String vecchiaPassword,
                        String nuovaPassword) throws DatabaseException, RemoteException;

    /**
     * Reimposta la password di un utente senza richiedere la vecchia, operazione riservata all'amministratore.
     *
     * @param idUtente      identificatore dell'utente
     * @param nuovaPassword nuova password in chiaro
     */
    void resetPassword(int idUtente, String nuovaPassword) throws DatabaseException, RemoteException;

    /**
     * Disabilita l'account di un utente senza eliminarlo dal database (soft delete).
     *
     * @param idUtente identificatore dell'utente da disabilitare
     */
    void disabilitaUtente(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Riabilita un account precedentemente disabilitato azzerando anche il contatore di lockout.
     *
     * @param idUtente identificatore dell'utente da riabilitare
     */
    void riabilitaUtente(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Registra un tentativo di login fallito e applica il lockout temporaneo se viene superato
     * il numero massimo di tentativi configurato.
     *
     * @param username nome utente che ha effettuato il tentativo fallito
     */
    void registraTentativoFallito(String username) throws DatabaseException, RemoteException;

    /**
     * Sblocca manualmente un account in stato di lockout e azzera il contatore dei tentativi falliti.
     *
     * @param idUtente identificatore dell'utente da sbloccare
     */
    void sblocca(int idUtente) throws DatabaseException, RemoteException;

    /**
     * Verifica se l'account è attualmente in stato di lockout.
     *
     * @param username nome utente da verificare
     * @return true se l'account è bloccato temporaneamente
     */
    boolean isInLockout(String username) throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista di tutti gli utenti presenti nel sistema.
     *
     * @return lista completa degli utenti
     */
    List<Utente> getTuttiGliUtenti() throws DatabaseException, RemoteException;

    /**
     * Crea un nuovo gruppo utente nel sistema.
     *
     * @param gruppo dati del gruppo da creare
     */
    void creaGruppo(Gruppo gruppo) throws DatabaseException, RemoteException;

    /**
     * Elimina un gruppo utente dato il suo identificatore.
     *
     * @param idGruppo identificatore del gruppo da eliminare
     */
    void eliminaGruppo(int idGruppo) throws DatabaseException, RemoteException;

    /**
     * Aggiunge un utente a un gruppo esistente.
     *
     * @param idUtente identificatore dell'utente
     * @param idGruppo identificatore del gruppo
     */
    void aggiungiUtenteAGruppo(int idUtente, int idGruppo) throws DatabaseException, RemoteException;

    /**
     * Rimuove un utente da un gruppo esistente.
     *
     * @param idUtente identificatore dell'utente
     * @param idGruppo identificatore del gruppo
     */
    void rimuoviUtenteDaGruppo(int idUtente, int idGruppo) throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista di tutti i gruppi presenti nel sistema.
     *
     * @return lista completa dei gruppi
     */
    List<Gruppo> getTuttiGruppi() throws DatabaseException, RemoteException;

    /**
     * Restituisce i gruppi a cui appartiene un determinato utente.
     *
     * @param idUtente identificatore dell'utente
     * @return lista dei gruppi dell'utente
     */
    List<Gruppo> getGruppiUtente(int idUtente) throws DatabaseException, RemoteException;
}
