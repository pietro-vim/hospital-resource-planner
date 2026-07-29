package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.validation.ValidationResult;

/**
 * Definisco il contratto RMI per la validazione dei turni prima dell'assegnazione.
 * Espongo due varianti: una che restituisce un oggetto risultato e una che lancia eccezione in caso di
 * violazione, consentendo ai controller di scegliere il comportamento più adatto al contesto d'uso.
 * Sono utilizzata da {@code GestioneTurniService} ogni volta che si tenta di assegnare un nuovo turno.
 *
 * @author Pietro Mezzatesta
 */
public interface IValidazioneTurniService extends Remote {
    /**
     * Valido il turno rispetto a tutti i vincoli configurati e restituisco il risultato senza lanciare eccezioni.
     *
     * @param turno il turno da validare
     * @return oggetto {@code ValidationResult} che indica se il turno è valido e gli eventuali messaggi di errore
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    ValidationResult validaTurno(Turno turno) throws DatabaseException, RemoteException;

    /**
     * Valido il turno e lancio {@code ValidazioneTurnoException} se almeno una regola risulta violata.
     *
     * @param turno il turno da validare
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws ValidazioneTurnoException se il turno non supera la validazione
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    void validaTurnoOThrow(Turno turno) throws DatabaseException, ValidazioneTurnoException, RemoteException;
}
