package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.PropostaTurnoDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Turno;

/**
 * Interfaccia del servizio di pianificazione ottimizzata dei turni nel sistema HRP.
 * Espongo un algoritmo greedy che genera proposte di turno bilanciando equità di carico,
 * preferenze personali e vincoli CCNL Sanità (riposo minimo 11h, max 48h settimanali, max 2 notti consecutive).
 * Viene esposta via RMI ed è invocata dai controller del piano turni automatico; si appoggia a TurnoDAO,
 * OperatoreDAO, SkillService e AuditLogService per generare e confermare i piani nel database.
 *
 * @author Ossama Boulakhdar
 */
public interface IPianificazioneOttimizzataService extends Remote {

    /**
     * Genera un piano turni ottimizzato per un reparto nel periodo indicato, applicando vincoli
     * di riposo minimo, copertura minima, skill matching ed equità di distribuzione del carico.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    primo giorno del periodo
     * @param fine      ultimo giorno del periodo
     * @return lista di proposte di turno da sottoporre alla conferma del responsabile
     */
    List<PropostaTurnoDTO> generaPianoOttimizzato(int idReparto,
                                                   LocalDate inizio,
                                                   LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Verifica la fattibilità di una lista di turni controllando conflitti, copertura e vincoli normativi.
     *
     * @param turni lista dei turni da verificare
     * @return lista dei messaggi di violazione trovati; vuota se il piano è conforme
     */
    List<String> verificaVincoli(List<Turno> turni) throws DatabaseException, RemoteException;

    /**
     * Conferma e persiste nel database le proposte accettate dal responsabile di reparto.
     *
     * @param proposte lista delle proposte di turno da salvare
     */
    void confermaPiano(List<PropostaTurnoDTO> proposte) throws DatabaseException, RemoteException;

    /**
     * Calcola il punteggio di equità (ore lavorate) per ciascun operatore di un reparto nel periodo,
     * utile per valutare la distribuzione bilanciata dei turni pesanti.
     *
     * @param idReparto identificatore del reparto
     * @param inizio    primo giorno del periodo
     * @param fine      ultimo giorno del periodo
     * @return mappa idOperatore verso ore totali assegnate nel periodo
     */
    java.util.Map<Integer, Double> calcolaEquitaReparto(int idReparto,
                                                         LocalDate inizio,
                                                         LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Analizza la conformità delle proposte ancora in memoria (non ancora salvate nel database),
     * unendole ai turni già presenti in DB per lo stesso periodo e reparto.
     *
     * @param proposte lista delle proposte generate dal motore di ottimizzazione
     * @param inizio   primo giorno del periodo
     * @param fine     ultimo giorno del periodo
     * @return analisi con lacune di copertura e violazioni CCNL rilevate
     */
    AnalisiCoperturaPeriodo analizzaConformitaProposte(List<PropostaTurnoDTO> proposte,
                                                        LocalDate inizio,
                                                        LocalDate fine) throws DatabaseException, RemoteException;

    /**
     * Analizza la conformità del piano turni già salvato in database al CCNL Sanità e al D.Lgs. 66/2003.
     * Verifica copertura completa (MATTINO, POMERIGGIO, NOTTE), riposo minimo 11h, max 2 notti consecutive,
     * almeno 1 giorno riposo ogni 7, riposo settimanale consecutivo di almeno 35h,
     * ore settimanali (avviso oltre 36h, errore oltre 48h) e notti mensili oltre la soglia configurabile.
     *
     * @param idReparto identificatore del reparto da analizzare
     * @param inizio    primo giorno del periodo
     * @param fine      ultimo giorno del periodo
     * @return analisi con lacune di copertura e violazioni CCNL rilevate
     */
    AnalisiCoperturaPeriodo analizzaCopertura(int idReparto,
                                               LocalDate inizio,
                                               LocalDate fine) throws DatabaseException, RemoteException;
}
