package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.exception.DatabaseException;

/**
 * Interfaccia del servizio di autenticazione che gestisce l'accesso al sistema HRP.
 * Espone le operazioni di login e logout, verificando le credenziali dell'utente tramite
 * hash SHA-256 con salt e applicando la protezione da forza bruta tramite lockout automatico.
 * Viene esposta via RMI ed è invocata dal controller di login prima di qualsiasi altra operazione.
 * Interagisce con il DAO degli utenti e con il gestore di sessione per mantenere lo stato autenticato.
 *
 * @author Ossama Boulakhdar
 */
public interface IAutenticazioneService extends Remote {

    /**
     * Esegue il login verificando le credenziali e apre la sessione utente.
     *
     * @param username nome utente
     * @param password password in chiaro
     * @return DTO con i dati della sessione appena aperta
     * @throws AutenticazioneException se le credenziali non sono valide o l'account è bloccato
     * @throws DatabaseException       se si verifica un errore di accesso al database
     */
    UtenteSessioneDTO login(String username, String password)
        throws AutenticazioneException, DatabaseException, RemoteException;

    /**
     * Chiude la sessione dell'utente attualmente autenticato e registra l'evento nell'audit log.
     */
    void logout() throws RemoteException;
}
