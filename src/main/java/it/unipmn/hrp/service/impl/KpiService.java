package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.RichiestaDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.dto.KpiRepartoDTO;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IKpiService;

/**
 * Calcolo i Key Performance Indicator (KPI) operativi per i reparti ospedalieri del sistema HRP.
 * Fornisco metriche quali percentuale di copertura turni, ore ordinarie e straordinarie,
 * totale assenze suddivise per tipo, e tasso di assenteismo per operatore su un periodo
 * definito da una data di inizio e una di fine.
 * Collaboro con {@code RepartoDAO}, {@code OperatoreDAO}, {@code TurnoDAO} e
 * {@code RichiestaDAO} per raccogliere i dati necessari al calcolo, ed espongo i risultati
 * tramite l'interfaccia RMI {@code IKpiService}.
 *
 * @author Ossama Boulakhdar
 */
public class KpiService extends UnicastRemoteObject implements IKpiService {

    private static final Logger log = LoggerFactory.getLogger(KpiService.class);

    private final RepartoDAO repartoDAO;
    private final OperatoreDAO operatoreDAO;
    private final TurnoDAO turnoDAO;
    private final RichiestaDAO richiestaDAO;

    /**
     * Inizializzo il service creando le istanze concrete dei DAO necessari al calcolo dei KPI.
     *
     * @throws RemoteException se la registrazione RMI fallisce
     */
    public KpiService() throws RemoteException {
        this.repartoDAO    = new RepartoDAOImpl();
        this.operatoreDAO  = new OperatoreDAOImpl();
        this.turnoDAO      = new TurnoDAOImpl();
        this.richiestaDAO  = new RichiestaDAOImpl();
    }

    /** Costruttore per i test: inietta le dipendenze senza connessione DB. */
    KpiService(RepartoDAO repartoDAO, OperatoreDAO operatoreDAO,
               TurnoDAO turnoDAO, RichiestaDAO richiestaDAO) throws RemoteException {
        this.repartoDAO   = repartoDAO;
        this.operatoreDAO = operatoreDAO;
        this.turnoDAO     = turnoDAO;
        this.richiestaDAO = richiestaDAO;
    }

    /**
     * Calcolo i KPI per tutti i reparti presenti nel sistema nel periodo indicato e restituisco
     * la lista dei risultati aggregati per reparto.
     *
     * @param dal data di inizio del periodo di analisi (inclusa)
     * @param al  data di fine del periodo di analisi (inclusa)
     * @return lista di {@code KpiRepartoDTO} con i KPI di ciascun reparto
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<KpiRepartoDTO> getKpiTuttiReparti(LocalDate dal,
                                                    LocalDate al) throws DatabaseException, RemoteException {
        List<Reparto> reparti = repartoDAO.findAll();
        List<KpiRepartoDTO> risultati = new ArrayList<>();
        for (Reparto r : reparti) {
            risultati.add(getKpiReparto(r.getId(), dal, al));
        }
        return risultati;
    }

    /**
     * Calcolo i KPI per un singolo reparto nel periodo indicato, includendo copertura turni,
     * ore ordinarie e straordinarie, totale assenze suddivise per ferie e permessi.
     *
     * @param idReparto identificativo del reparto da analizzare
     * @param dal       data di inizio del periodo di analisi (inclusa)
     * @param al        data di fine del periodo di analisi (inclusa)
     * @return oggetto {@code KpiRepartoDTO} con tutti i KPI calcolati
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public KpiRepartoDTO getKpiReparto(int idReparto, LocalDate dal,
                                        LocalDate al) throws DatabaseException, RemoteException {
        Optional<Reparto> rep = repartoDAO.findById(idReparto);
        String nome = rep.map(Reparto::getNome).orElse("Reparto " + idReparto);
        KpiRepartoDTO kpi = new KpiRepartoDTO(nome);

        List<Operatore> operatori = operatoreDAO.findByReparto(idReparto);
        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(idReparto, dal, al);

        // Turni totali (esclusi riposi)
        long turniAttivi = turni.stream()
                .filter(t -> t.getTipo() != TipoTurno.RIPOSO).count();
        kpi.setTotaleTurniPianificati((int) turniAttivi);

        // Ore ordinarie (contratto standard 36h/sett → ~7.2h/giorno)
        int oreContratto = operatori.size() * (int) ChronoUnit.DAYS.between(dal, al.plusDays(1));
        int oreEffettive = turni.stream().mapToInt(Turno::getOreLavorate).sum();
        kpi.setOreOrdinarie(Math.min(oreEffettive, oreContratto));
        kpi.setOreStrordinario(Math.max(0, oreEffettive - oreContratto));

        // Copertura
        long giorniTotali = ChronoUnit.DAYS.between(dal, al.plusDays(1));
        long turniPerGiorno = 3L; // MATTINO, POMERIGGIO, NOTTE
        long coperturaNecessaria = giorniTotali * turniPerGiorno;
        kpi.setTurniScoperti((int) Math.max(0, coperturaNecessaria - turniAttivi));
        kpi.setPercentualeCopertura(coperturaNecessaria > 0
                ? Math.min(100.0, (turniAttivi * 100.0) / coperturaNecessaria)
                : 100.0);

        // Assenze (richieste approvate nel periodo)
        List<Richiesta> richieste = richiestaDAO.findAll().stream()
                .filter(r -> {
                    LocalDate dr = r.getDataRichiesta();
                    return !dr.isBefore(dal) && !dr.isAfter(al)
                            && r.getStato() == StatoRichiesta.APPROVATA;
                }).toList();
        kpi.setTotaleAssenze(richieste.size());
        long ferie = richieste.stream()
                .filter(r -> r.getClass().getSimpleName().equals("RichiestaFerie")).count();
        long permessi = richieste.stream()
                .filter(r -> r.getClass().getSimpleName().equals("RichiestaPermesso")).count();
        kpi.setAssenzeFerie((int) ferie);
        kpi.setAssenzePermessi((int) permessi);

        // Turnover (semplificato: 0 per ora, richiederebbe storico contratti)
        kpi.setTassoTurnover(0.0);

        return kpi;
    }

    /**
     * Calcolo la percentuale media di copertura turni su tutti i reparti nel periodo indicato.
     *
     * @param dal data di inizio del periodo (inclusa)
     * @param al  data di fine del periodo (inclusa)
     * @return percentuale media di copertura, da 0.0 a 100.0
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public double getCoperturaMediaGlobale(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException {
        List<KpiRepartoDTO> kpis = getKpiTuttiReparti(dal, al);
        return kpis.stream().mapToDouble(KpiRepartoDTO::getPercentualeCopertura)
                .average().orElse(0.0);
    }

    /**
     * Restituisco una mappa con il totale delle ore di straordinario per ciascun reparto
     * nel periodo indicato.
     *
     * @param dal data di inizio del periodo (inclusa)
     * @param al  data di fine del periodo (inclusa)
     * @return mappa nome reparto verso ore di straordinario accumulate
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public Map<String, Integer> getOreStrordinarioPerReparto(LocalDate dal,
                                                               LocalDate al) throws DatabaseException, RemoteException {
        Map<String, Integer> mappa = new LinkedHashMap<>();
        for (KpiRepartoDTO kpi : getKpiTuttiReparti(dal, al)) {
            mappa.put(kpi.getNomeReparto(), kpi.getOreStrordinario());
        }
        return mappa;
    }

    /**
     * Calcolo il tasso di assenteismo percentuale per ciascun operatore nel periodo indicato,
     * rapportando i turni di riposo ai giorni totali del periodo.
     *
     * @param dal data di inizio del periodo (inclusa)
     * @param al  data di fine del periodo (inclusa)
     * @return mappa nome operatore verso tasso di assenza percentuale
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public Map<String, Double> getTassiAssenzaPerOperatore(LocalDate dal,
                                                            LocalDate al) throws DatabaseException, RemoteException {
        Map<String, Double> mappa = new LinkedHashMap<>();
        List<Operatore> tuttiOp = operatoreDAO.findAll();
        long giorniTotali = ChronoUnit.DAYS.between(dal, al.plusDays(1));
        for (Operatore op : tuttiOp) {
            List<Turno> turniOp = turnoDAO.findByOperatoreEPeriodo(op.getId(), dal, al);
            long assenze = turniOp.stream().filter(t -> t.getTipo() == TipoTurno.RIPOSO).count();
            double tasso = giorniTotali > 0 ? (assenze * 100.0) / giorniTotali : 0.0;
            mappa.put(op.getCognome() + " " + op.getNome(), tasso);
        }
        return mappa;
    }

    /**
     * Restituisco il turnover netto del personale nel periodo indicato. L'implementazione
     * è attualmente uno stub che restituisce 0 in attesa dello storico assunzioni e uscite.
     *
     * @param dal data di inizio del periodo (inclusa)
     * @param al  data di fine del periodo (inclusa)
     * @return turnover netto (differenza tra assunzioni e uscite), attualmente sempre 0
     * @throws DatabaseException se si verifica un errore durante la lettura dei dati
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public int getTurnoverNetto(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException {
        // Richiede storico assunzioni/uscite, restituisce 0 come stub
        return 0;
    }
}
