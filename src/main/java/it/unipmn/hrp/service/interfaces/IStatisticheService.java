package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.Map;

import it.unipmn.hrp.exception.DatabaseException;

/**
 * Interfaccia del servizio per il calcolo delle statistiche sulle ore lavorate nel sistema HRP.
 * Fornisco aggregazioni per singolo operatore e per reparto nel periodo indicato, inclusa la distribuzione
 * dei turni per tipo (MATTINO, POMERIGGIO, NOTTE) e il dettaglio per operatore all'interno del reparto.
 * Viene esposta via RMI ed è invocata dai controller della dashboard per alimentare grafici e report;
 * si appoggia a TurnoDAO, OperatoreDAO e RepartoDAO evitando query N+1 tramite pre-caricamento.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface IStatisticheService extends Remote {

    /**
     * Restituisce il totale delle ore lavorate da un operatore nel periodo indicato.
     *
     * @param idOperatore identificatore dell'operatore
     * @param inizio      data di inizio del periodo
     * @param fine        data di fine del periodo
     * @return totale ore lavorate dall'operatore nel periodo
     */
    int getOreLavorateOperatore(int idOperatore, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Restituisce le ore lavorate da ciascun operatore del reparto nel periodo indicato.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    data di inizio del periodo
     * @param fine      data di fine del periodo
     * @return mappa nomeOperatore verso ore lavorate nel periodo
     */
    Map<String, Integer> getOreLavorateReparto(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Restituisce la distribuzione dei turni per tipo (MATTINO, POMERIGGIO, NOTTE, RIPOSO)
     * di un operatore nel periodo indicato.
     *
     * @param idOperatore identificatore dell'operatore
     * @param inizio      data di inizio del periodo
     * @param fine        data di fine del periodo
     * @return mappa tipoTurno verso conteggio dei turni nel periodo
     */
    Map<String, Integer> getDistribuzionePerTipoTurno(int idOperatore, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Restituisce la distribuzione aggregata dei turni per tipo per tutti gli operatori del reparto nel periodo.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    data di inizio del periodo
     * @param fine      data di fine del periodo
     * @return mappa tipoTurno verso conteggio totale dei turni nel reparto
     */
    Map<String, Integer> getDistribuzionePerTipoTurnoReparto(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Restituisce le ore lavorate da un operatore suddivise per reparto nel periodo indicato,
     * utile per operatori che hanno cambiato reparto durante il periodo analizzato.
     *
     * @param idOperatore identificatore dell'operatore
     * @param inizio      data di inizio del periodo
     * @param fine        data di fine del periodo
     * @return mappa nomeReparto verso ore lavorate in quel reparto
     */
    Map<String, Integer> getOreLavoratePerReparto(int idOperatore, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Restituisce la distribuzione dei turni per tipo per ciascun operatore del reparto nel periodo,
     * utile per visualizzare tabelle comparative di carico di lavoro.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    data di inizio del periodo
     * @param fine      data di fine del periodo
     * @return mappa nomeOperatore verso mappa tipoTurno verso conteggio
     */
    Map<String, Map<String, Integer>> getDistribuzionePerOperatoreETipoTurno(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException;
}
