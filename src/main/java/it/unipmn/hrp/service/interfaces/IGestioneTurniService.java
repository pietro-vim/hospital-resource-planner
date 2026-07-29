package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Turno;

/**
 * Interfaccia del servizio per la gestione dei turni di lavoro nel sistema HRP.
 * Espone le operazioni di assegnazione, rimozione e consultazione dei turni, applicando
 * la validazione dei vincoli CCNL (riposo minimo di 11 ore, massimo 48 ore settimanali) prima di ogni salvataggio.
 * Viene esposta via RMI ed è invocata dai controller del piano turni; si appoggia a TurnoDAO
 * per la persistenza e a IValidazioneTurniService per garantire la conformità normativa.
 *
 * @author Pietro Mezzatesta
 */
public interface IGestioneTurniService extends Remote {

    /**
     * Assegna un nuovo turno all'operatore dopo aver verificato i vincoli CCNL tramite il validatore.
     *
     * @param turno turno da assegnare
     * @throws ValidazioneTurnoException se il turno viola un vincolo normativo
     */
    void assegnaTurno(Turno turno) throws DatabaseException, ValidazioneTurnoException, RemoteException;

    /**
     * Rimuove un turno esistente dato il suo identificatore.
     *
     * @param idTurno identificatore del turno da rimuovere
     */
    void rimuoviTurno(int idTurno) throws DatabaseException, RemoteException;

    /**
     * Restituisce il piano turni completo di un reparto nel periodo specificato,
     * arricchito con i nomi degli operatori e del reparto.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    primo giorno del periodo (incluso)
     * @param fine      ultimo giorno del periodo (incluso)
     * @return lista di DTO con i turni del reparto nel periodo
     */
    List<TurnoCompletoDTO> getPianoTurniReparto(int idReparto, LocalDate inizio, LocalDate fine)
        throws DatabaseException, RemoteException;

    /**
     * Restituisce il piano turni personale di un operatore nel periodo specificato.
     *
     * @param idOperatore identificatore dell'operatore
     * @param inizio      primo giorno del periodo (incluso)
     * @param fine        ultimo giorno del periodo (incluso)
     * @return lista di DTO con i turni dell'operatore nel periodo
     */
    List<TurnoCompletoDTO> getPianoTurniOperatore(int idOperatore, LocalDate inizio, LocalDate fine)
        throws DatabaseException, RemoteException;

    /**
     * Cancella tutti i turni del reparto nel periodo indicato e restituisce il numero di turni eliminati.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    primo giorno del periodo (incluso)
     * @param fine      ultimo giorno del periodo (incluso)
     * @return numero di turni effettivamente eliminati
     */
    int cancellaPiano(int idReparto, LocalDate inizio, LocalDate fine)
        throws DatabaseException, RemoteException;
}
