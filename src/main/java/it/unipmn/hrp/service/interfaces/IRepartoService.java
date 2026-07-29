package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;

/**
 * Interfaccia del servizio per la gestione delle unità organizzative (reparti) nel sistema HRP.
 * Offro le operazioni CRUD sui reparti ospedalieri e la ricerca del reparto associato a un capo reparto,
 * con un fallback su operatore.idReparto per gestire eventuali inconsistenze del database.
 * Viene esposta via RMI ed è invocata dai controller amministrativi e dai controller di pianificazione;
 * interagisce con RepartoDAO e OperatoreDAO per la persistenza e la risoluzione dei dati.
 *
 * @author Pietro Mezzatesta
 */
public interface IRepartoService extends Remote {

    /**
     * Restituisce la lista di tutti i reparti presenti nel sistema.
     *
     * @return lista completa dei reparti
     */
    List<Reparto> getTuttiReparti() throws DatabaseException, RemoteException;

    /**
     * Restituisce i dati di un reparto dato il suo identificatore, oppure null se non trovato.
     *
     * @param id identificatore del reparto
     * @return reparto trovato oppure null
     */
    Reparto getReparto(int id) throws DatabaseException, RemoteException;

    /**
     * Restituisce il reparto di cui l'operatore indicato è capo, oppure null se non trovato.
     * Se la ricerca diretta per capo reparto fallisce, utilizza il campo idReparto dell'operatore come fallback.
     *
     * @param idCapo identificatore dell'operatore capo reparto
     * @return reparto gestito dal capo oppure null
     */
    Reparto getRepartoCapo(int idCapo) throws DatabaseException, RemoteException;

    /**
     * Salva un reparto: inserisce se l'id è 0, altrimenti aggiorna il reparto esistente.
     *
     * @param reparto reparto da salvare o aggiornare
     */
    void salvaReparto(Reparto reparto) throws DatabaseException, RemoteException;

    /**
     * Elimina un reparto dato il suo identificatore.
     *
     * @param idReparto identificatore del reparto da eliminare
     */
    void eliminaReparto(int idReparto) throws DatabaseException, RemoteException;
}
