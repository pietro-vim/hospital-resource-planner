package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.dto.KpiRepartoDTO;
import it.unipmn.hrp.exception.DatabaseException;

/**
 * Interfaccia del servizio per il calcolo degli indicatori chiave di prestazione (KPI) nel sistema HRP.
 * Calcolo metriche di copertura turni, ore ordinarie e straordinarie, tassi di assenza e turnover
 * aggregando i dati di TurnoDAO, OperatoreDAO e RichiestaDAO per un reparto e un periodo indicati.
 * Viene esposta via RMI ed è invocata dai controller della dashboard HR per alimentare i grafici
 * e i report direzionali sull'efficienza operativa dei reparti ospedalieri.
 *
 * @author Ossama Boulakhdar
 */
public interface IKpiService extends Remote {

    /**
     * Calcola e restituisce i KPI per tutti i reparti del sistema nel periodo indicato.
     *
     * @param dal data di inizio del periodo
     * @param al  data di fine del periodo
     * @return lista di DTO con i KPI di ciascun reparto
     */
    List<KpiRepartoDTO> getKpiTuttiReparti(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Calcola e restituisce i KPI per un singolo reparto nel periodo indicato.
     *
     * @param idReparto identificatore del reparto
     * @param dal       data di inizio del periodo
     * @param al        data di fine del periodo
     * @return DTO con i KPI del reparto
     */
    KpiRepartoDTO getKpiReparto(int idReparto, LocalDate dal, LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Restituisce la percentuale media di copertura turni calcolata su tutti i reparti nel periodo.
     *
     * @param dal data di inizio del periodo
     * @param al  data di fine del periodo
     * @return percentuale media di copertura globale
     */
    double getCoperturaMediaGlobale(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Restituisce le ore totali di straordinario per ciascun reparto nel periodo indicato.
     *
     * @param dal data di inizio del periodo
     * @param al  data di fine del periodo
     * @return mappa nomeReparto verso ore di straordinario
     */
    java.util.Map<String, Integer> getOreStrordinarioPerReparto(LocalDate dal,
                                                                 LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Restituisce il tasso di assenza di ciascun operatore nel periodo indicato,
     * espresso come percentuale di giorni con turno di riposo sul totale dei giorni.
     *
     * @param dal data di inizio del periodo
     * @param al  data di fine del periodo
     * @return mappa nomeOperatore verso tasso di assenza percentuale
     */
    java.util.Map<String, Double> getTassiAssenzaPerOperatore(LocalDate dal,
                                                              LocalDate al) throws DatabaseException, RemoteException;

    /**
     * Restituisce il turnover netto (assunzioni meno uscite) nel periodo indicato.
     *
     * @param dal data di inizio del periodo
     * @param al  data di fine del periodo
     * @return valore netto del turnover nel periodo
     */
    int getTurnoverNetto(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException;
}
