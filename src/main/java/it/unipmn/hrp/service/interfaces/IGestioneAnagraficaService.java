package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;

/**
 * Interfaccia del servizio per la gestione dell'anagrafica degli operatori sanitari nel sistema HRP.
 * Espone le operazioni di registrazione, modifica e disattivazione degli operatori, garantendo
 * la validità del codice fiscale e la coerenza dei dati anagrafici prima del salvataggio.
 * Viene esposta via RMI ed è invocata dai controller HR e amministrativi; si appoggia a OperatoreDAO
 * per la persistenza e gestisce automaticamente la sincronizzazione con turni e richieste in caso di cambio reparto.
 *
 * @author Pietro Mezzatesta
 */
public interface IGestioneAnagraficaService extends Remote {

    /**
     * Registra un nuovo operatore sanitario dopo aver validato il codice fiscale e verificato
     * che non esista già un operatore con lo stesso codice fiscale.
     *
     * @param operatore dati dell'operatore da registrare
     */
    void registraOperatore(Operatore operatore) throws DatabaseException, RemoteException;

    /**
     * Modifica i dati anagrafici di un operatore esistente, gestendo automaticamente
     * l'eventuale cambio di reparto con la pulizia dei turni futuri e il rifiuto delle richieste pendenti.
     *
     * @param operatore operatore con i dati aggiornati
     */
    void modificaOperatore(Operatore operatore) throws DatabaseException, RemoteException;

    /**
     * Disattiva un operatore tramite soft-delete, bloccando l'operazione se l'operatore
     * ha turni futuri già assegnati.
     *
     * @param idOperatore identificatore dell'operatore da disattivare
     */
    void eliminaOperatore(int idOperatore) throws DatabaseException, RemoteException;

    /**
     * Restituisce i dati di un operatore dato il suo identificatore.
     *
     * @param idOperatore identificatore dell'operatore
     * @return Optional con l'operatore trovato, oppure vuoto se non esiste
     */
    Optional<Operatore> getOperatore(int idOperatore) throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista di tutti gli operatori presenti nel sistema.
     *
     * @return lista completa degli operatori
     */
    List<Operatore> getTuttiOperatori() throws DatabaseException, RemoteException;

    /**
     * Restituisce la lista degli operatori assegnati a un determinato reparto.
     *
     * @param idReparto identificatore del reparto
     * @return lista degli operatori del reparto
     */
    List<Operatore> getOperatoriReparto(int idReparto) throws DatabaseException, RemoteException;
}
