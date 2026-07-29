package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.PreferenzaTurnoDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.PreferenzaTurnoDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.PropostaTurnoDTO;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.PreferenzaTurno;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.IPianificazioneOttimizzataService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.DateUtils;

/**
 * Implemento il motore di pianificazione turni ottimizzata per il sistema HRP, generando
 * proposte di assegnazione settimanale tramite un algoritmo greedy che bilancia equità
 * del carico di lavoro, preferenze personali degli operatori e vincoli del CCNL Sanità
 * (riposo minimo tra turni, ore settimanali massime, notti consecutive, riposo settimanale
 * consecutivo di almeno 35 ore).
 * Collaboro con {@code TurnoDAO}, {@code OperatoreDAO}, {@code RepartoDAO},
 * {@code PreferenzaTurnoDAO} e {@code ISkillService} per la raccolta dei dati, e con
 * {@code IAuditLogService} per tracciare le conferme del piano nel registro di audit.
 *
 * @author Ossama Boulakhdar
 */
public class PianificazioneOttimizzataService extends UnicastRemoteObject implements IPianificazioneOttimizzataService {

    private static final Logger log = LoggerFactory.getLogger(PianificazioneOttimizzataService.class);

    private final TurnoDAO turnoDAO;
    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO repartoDAO;
    private final PreferenzaTurnoDAO preferenzaDAO;
    private final ISkillService skillService;
    private final IAuditLogService auditLog;

    /**
     * Pianificazione ottimizzata service.
     */
    public PianificazioneOttimizzataService() throws RemoteException {
        this.turnoDAO      = new TurnoDAOImpl();
        this.operatoreDAO  = new OperatoreDAOImpl();
        this.repartoDAO    = new RepartoDAOImpl();
        this.preferenzaDAO = new PreferenzaTurnoDAOImpl();
        this.skillService  = new SkillService();
        this.auditLog      = new AuditLogService();
    }

    @SuppressWarnings("unused")
    PianificazioneOttimizzataService(TurnoDAO turnoDAO,
                                     OperatoreDAO operatoreDAO,
                                     RepartoDAO repartoDAO,
                                     PreferenzaTurnoDAO preferenzaDAO,
                                     ISkillService skillService,
                                     IAuditLogService auditLog) throws RemoteException {
        this.turnoDAO = Objects.requireNonNull(turnoDAO, "turnoDAO");
        this.operatoreDAO = Objects.requireNonNull(operatoreDAO, "operatoreDAO");
        this.repartoDAO = Objects.requireNonNull(repartoDAO, "repartoDAO");
        this.preferenzaDAO = Objects.requireNonNull(preferenzaDAO, "preferenzaDAO");
        this.skillService = Objects.requireNonNull(skillService, "skillService");
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    @Override
    public List<PropostaTurnoDTO> generaPianoOttimizzato(int idReparto,
                                                          LocalDate inizio,
                                                          LocalDate fine) throws DatabaseException, RemoteException {
        int ripOsoMin        = Integer.parseInt(AppConfig.getInstance().get("pianif.riposo.min.ore", "11"));
        int coperMin         = Integer.parseInt(AppConfig.getInstance().get("pianif.copertura.min", "1"));
        int maxNotti         = Integer.parseInt(AppConfig.getInstance().get("pianif.max.notti.consecutive", "2"));
        int maxOreSettimana  = Integer.parseInt(AppConfig.getInstance().get("pianif.max.ore.settimanali", "48"));
        int maxNottiMensili  = Integer.parseInt(AppConfig.getInstance().get("pianif.max.notti.mensili", "8"));

        List<Operatore> operatori = operatoreDAO.findByReparto(idReparto);
        List<Integer> abilitati   = skillService.getOperatoriAbilitatiReparto(idReparto);

        // Filtra solo operatori abilitati
        operatori = operatori.stream()
                .filter(o -> abilitati.contains(o.getId()))
                .toList();

        if (operatori.isEmpty()) {
            log.warn("Nessun operatore abilitato per reparto {}", idReparto);
            return Collections.emptyList();
        }

        // Carica turni già esistenti nel periodo
        Map<Integer, List<Turno>> turniEsistenti = new HashMap<>();
        for (Operatore op : operatori) {
            turniEsistenti.put(op.getId(),
                    new ArrayList<>(turnoDAO.findByOperatoreEPeriodo(op.getId(), inizio, fine)));
        }

        // Carica preferenze
        Map<Integer, List<PreferenzaTurno>> preferenze = new HashMap<>();
        for (Operatore op : operatori) {
            preferenze.put(op.getId(), preferenzaDAO.findByOperatore(op.getId()));
        }

        // Calcola equità (ore già assegnate)
        Map<Integer, Integer> oreAssegnate = new HashMap<>();
        for (Operatore op : operatori) {
            int ore = turniEsistenti.getOrDefault(op.getId(), Collections.emptyList())
                    .stream().mapToInt(Turno::getOreLavorate).sum();
            oreAssegnate.put(op.getId(), ore);
        }

        List<PropostaTurnoDTO> proposte = new ArrayList<>();
        TipoTurno[] tipiTurno = {TipoTurno.MATTINO, TipoTurno.POMERIGGIO, TipoTurno.NOTTE};
        Optional<Reparto> reparto = repartoDAO.findById(idReparto);
        String nomeReparto = reparto.map(Reparto::getNome).orElse("Reparto " + idReparto);

        LocalDate giorno = inizio;
        while (!giorno.isAfter(fine)) {
            final LocalDate giornoCorrente = giorno;
            for (TipoTurno tipo : tipiTurno) {
                // Verifica copertura: quanti operatori già assegnati
                long giàCoperti = operatori.stream().anyMatch(op ->
                        turniEsistenti.getOrDefault(op.getId(), Collections.emptyList())
                                .stream().anyMatch(t -> t.getData().equals(giornoCorrente)
                                        && t.getTipo() == tipo)) ? 1 : 0;

                if (giàCoperti >= coperMin) continue;

                // Scegli il migliore operatore (equità + preferenze + riposo)
                Operatore migliore = scegli(operatori, turniEsistenti, preferenze,
                        oreAssegnate, giornoCorrente, tipo, ripOsoMin, maxNotti,
                        maxOreSettimana, maxNottiMensili);
                if (migliore == null) continue;

                PropostaTurnoDTO prop = new PropostaTurnoDTO(
                        giornoCorrente, tipo, migliore.getId(),
                        migliore.getNome() + " " + migliore.getCognome(),
                        idReparto, nomeReparto,
                        calcolaPunteggio(migliore, preferenze, giornoCorrente, tipo, oreAssegnate));
                prop.setMotivazione("Selezione ottimizzata (equità + preferenze)");
                proposte.add(prop);

                // Aggiorna simulazione
                Turno simulato = new Turno(0, giornoCorrente, tipo, migliore.getId(), idReparto);
                turniEsistenti.get(migliore.getId()).add(simulato);
                oreAssegnate.merge(migliore.getId(), simulato.getOreLavorate(), Integer::sum);
            }
            giorno = giorno.plusDays(1);
        }
        log.info("Piano ottimizzato: {} proposte per reparto {} ({} → {})",
                proposte.size(), idReparto, inizio, fine);
        return proposte;
    }

    private Operatore scegli(List<Operatore> operatori,
                              Map<Integer, List<Turno>> esistenti,
                              Map<Integer, List<PreferenzaTurno>> preferenze,
                              Map<Integer, Integer> oreAssegnate,
                              LocalDate giorno, TipoTurno tipo, int ripOsoMin, int maxNotti,
                              int maxOreSettimana, int maxNottiMensili) {
        Operatore migliore = null;
        double puntOttimo = Double.MIN_VALUE;
        for (Operatore op : operatori) {
            List<Turno> turniOp = esistenti.getOrDefault(op.getId(), Collections.emptyList());
            // CCNL: riposo minimo 11h tra turni
            if (!rispettaRiposo(turniOp, giorno, tipo, ripOsoMin)) continue;
            // CCNL: max notti consecutive
            if (!rispettaMaxNottiConsecutive(turniOp, giorno, tipo, maxNotti)) continue;
            // CCNL: almeno 1 giorno riposo ogni 7
            if (!haRiposoSettimanale(turniOp, giorno)) continue;
            // Nessun turno già assegnato questo giorno
            boolean haGiàTurno = turniOp.stream()
                    .anyMatch(t -> t.getData().equals(giorno) && t.getTipo() != TipoTurno.RIPOSO);
            if (haGiàTurno) continue;
            // CCNL: limite assoluto 48h settimanali (D.Lgs. 66/2003)
            if (!rispettaOreSettimanali(turniOp, giorno, tipo, maxOreSettimana)) continue;
            // CCNL: limite notti mensili
            if (!rispettaNottiBMensili(turniOp, giorno, tipo, maxNottiMensili)) continue;
            // CCNL: 35h riposo consecutivo settimanale
            if (!rispettaRiposoConsecutivo35Ore(turniOp, giorno, tipo)) continue;

            double pt = calcolaPunteggio(op, preferenze, giorno, tipo, oreAssegnate);
            if (pt > puntOttimo) {
                puntOttimo = pt;
                migliore = op;
            }
        }
        return migliore;
    }

    /** CCNL: ore settimanali (incluso turno proposto) non devono superare maxOre. */
    private boolean rispettaOreSettimanali(List<Turno> turniOp, LocalDate giorno,
                                            TipoTurno tipo, int maxOre) {
        LocalDate inizio = DateUtils.inizioSettimana(giorno);
        LocalDate fine   = DateUtils.fineSettimana(giorno);
        int oreNuove = switch (tipo) {
            case MATTINO    -> Integer.parseInt(AppConfig.getInstance().get("turno.ore.mattino",    "7"));
            case POMERIGGIO -> Integer.parseInt(AppConfig.getInstance().get("turno.ore.pomeriggio", "7"));
            case NOTTE      -> Integer.parseInt(AppConfig.getInstance().get("turno.ore.notte",      "10"));
            default -> 0;
        };
        int oreTotali = oreNuove;
        for (Turno t : turniOp) {
            if (DateUtils.inRangeIncluso(t.getData(), inizio, fine)) {
                oreTotali += t.getOreLavorate();
            }
        }
        return oreTotali <= maxOre;
    }

    /** CCNL: numero turni notturni nel mese del giorno proposto non supera il limite. */
    private boolean rispettaNottiBMensili(List<Turno> turniOp, LocalDate giorno,
                                           TipoTurno tipo, int maxNotti) {
        if (tipo != TipoTurno.NOTTE) return true;
        long count = turniOp.stream()
                .filter(t -> t.getTipo() == TipoTurno.NOTTE
                        && t.getData().getYear()        == giorno.getYear()
                        && t.getData().getMonthValue()  == giorno.getMonthValue())
                .count();
        return count + 1 <= maxNotti;
    }

    /**
     * CCNL Sanità: nella settimana ISO contenente il giorno proposto deve esistere
     * almeno un intervallo libero da lavoro di ≥ 35 ore consecutive.
     * Considera sia i turni già presenti sia il turno proposto.
     */
    private boolean rispettaRiposoConsecutivo35Ore(List<Turno> turniOp,
                                                    LocalDate giorno, TipoTurno tipo) {
        LocalDate wStart      = DateUtils.inizioSettimana(giorno);
        LocalDateTime wBegin  = wStart.atStartOfDay();
        LocalDateTime wEnd    = wStart.plusDays(7).atStartOfDay();
        long windowH          = 7 * 24L;

        List<long[]> intervals = new ArrayList<>();

        // Aggiunge il turno proposto
        addInterval(intervals, inizioTurno(giorno, tipo), fineTurno(giorno, tipo), wBegin, wEnd);

        // Aggiunge i turni esistenti
        for (Turno t : turniOp) {
            if (t.getTipo() == TipoTurno.RIPOSO) continue;
            addInterval(intervals, inizioTurno(t.getData(), t.getTipo()),
                        fineTurno(t.getData(), t.getTipo()), wBegin, wEnd);
        }

        if (intervals.isEmpty()) return true;

        intervals.sort((a, b) -> Long.compare(a[0], b[0]));

        // Unisci intervalli sovrapposti
        List<long[]> merged = new ArrayList<>();
        long[] cur = intervals.get(0).clone();
        for (int i = 1; i < intervals.size(); i++) {
            long[] nx = intervals.get(i);
            if (nx[0] <= cur[1]) { cur[1] = Math.max(cur[1], nx[1]); }
            else { merged.add(cur); cur = nx.clone(); }
        }
        merged.add(cur);

        // Calcola il gap massimo all'interno della finestra [0, 168h]
        long maxGap  = 0;
        long prevEnd = Long.MIN_VALUE;
        for (long[] p : merged) {
            long pS = Math.max(p[0], 0);
            long pE = Math.min(p[1], windowH);
            if (pE <= 0 || pS >= windowH) continue;
            long from = (prevEnd == Long.MIN_VALUE) ? 0 : prevEnd;
            if (pS > from) maxGap = Math.max(maxGap, pS - from);
            prevEnd = pE;
        }
        maxGap = Math.max(maxGap, windowH - (prevEnd == Long.MIN_VALUE ? 0 : prevEnd));

        return maxGap >= 35;
    }

    /** Aggiunge un intervallo di lavoro (in ore dall'inizio della finestra) se si sovrappone. */
    private void addInterval(List<long[]> list,
                              LocalDateTime s, LocalDateTime e,
                              LocalDateTime wBegin, LocalDateTime wEnd) {
        if (e.isAfter(wBegin) && s.isBefore(wEnd)) {
            list.add(new long[]{
                java.time.temporal.ChronoUnit.HOURS.between(wBegin, s),
                java.time.temporal.ChronoUnit.HOURS.between(wBegin, e)
            });
        }
    }

    /** CCNL: max notti consecutive. Conta le NOTTE consecutive immediatamente precedenti a giorno. */
    private boolean rispettaMaxNottiConsecutive(List<Turno> turniOp, LocalDate giorno,
                                                 TipoTurno tipo, int max) {
        if (tipo != TipoTurno.NOTTE) return true;
        int consecutive = 0;
        for (int i = 1; i <= max; i++) {
            final LocalDate g = giorno.minusDays(i);
            boolean haNotteQuelGiorno = turniOp.stream()
                    .anyMatch(t -> t.getData().equals(g) && t.getTipo() == TipoTurno.NOTTE);
            if (haNotteQuelGiorno) consecutive++;
            else break;
        }
        return consecutive < max;
    }

    /** CCNL: almeno 1 giorno di riposo ogni 7. Verifica che nei 6 giorni precedenti ci sia almeno 1 giorno libero. */
    private boolean haRiposoSettimanale(List<Turno> turniOp, LocalDate giorno) {
        for (int i = 1; i <= 6; i++) {
            final LocalDate g = giorno.minusDays(i);
            boolean haTurnoLavorativo = turniOp.stream()
                    .anyMatch(t -> t.getData().equals(g) && t.getTipo() != TipoTurno.RIPOSO);
            if (!haTurnoLavorativo) return true;
        }
        return false; // tutti i 6 giorni precedenti sono occupati → 7 consecutivi → violazione
    }

    private boolean rispettaRiposo(List<Turno> turniOp, LocalDate giorno,
                                    TipoTurno tipo, int oreMin) {
        LocalDateTime inizioTurnoProposto = inizioTurno(giorno, tipo);
        for (Turno t : turniOp) {
            if (t.getTipo() == TipoTurno.RIPOSO) continue;
            LocalDateTime fineTurnoEsistente = fineTurno(t.getData(), t.getTipo());
            long diffOre = java.time.temporal.ChronoUnit.HOURS.between(fineTurnoEsistente, inizioTurnoProposto);
            if (diffOre < oreMin) return false;
        }
        return true;
    }

    /**
     * inizio Turno.
     * @param giorno giorno
     * @param tipo tipo
     * @return zio turno
     */
    private LocalDateTime inizioTurno(LocalDate giorno, TipoTurno tipo) {
        return switch (tipo) {
            case MATTINO    -> giorno.atTime(7, 0);
            case POMERIGGIO -> giorno.atTime(14, 0);
            case NOTTE      -> giorno.atTime(21, 0);
            default         -> giorno.atStartOfDay();
        };
    }

    /**
     * fine Turno.
     * @param giorno giorno
     * @param tipo tipo
     * @return e turno
     */
    private LocalDateTime fineTurno(LocalDate giorno, TipoTurno tipo) {
        return switch (tipo) {
            case MATTINO    -> giorno.atTime(14, 0);
            case POMERIGGIO -> giorno.atTime(21, 0);
            case NOTTE      -> giorno.plusDays(1).atTime(7, 0);
            default         -> giorno.atStartOfDay();
        };
    }

    private double calcolaPunteggio(Operatore op,
                                     Map<Integer, List<PreferenzaTurno>> preferenze,
                                     LocalDate giorno, TipoTurno tipo,
                                     Map<Integer, Integer> oreAssegnate) {
        double punteggio = 0.0;
        // Equità: meno ore ha, più alto il punteggio
        int ore = oreAssegnate.getOrDefault(op.getId(), 0);
        punteggio += 100.0 / (1 + ore);
        // Preferenza personale
        int gg = giorno.getDayOfWeek().getValue();
        List<PreferenzaTurno> prefs = preferenze.getOrDefault(op.getId(), Collections.emptyList());
        for (PreferenzaTurno p : prefs) {
            if (p.getGiornoSettimana() == gg && p.getTipoTurno() == tipo) {
                punteggio += 20.0 * p.getPeso();
            }
        }
        return punteggio;
    }

    /**
     * Verifica vincoli.
     * @param turni turni
     * @return verifica vincoli
     */
    @Override
    public List<String> verificaVincoli(List<Turno> turni) throws DatabaseException, RemoteException {
        int ripOsoMin = Integer.parseInt(AppConfig.getInstance().get("pianif.riposo.min.ore", "11"));
        int maxNotti  = Integer.parseInt(AppConfig.getInstance().get("pianif.max.notti.consecutive", "2"));
        List<String> violazioni = new ArrayList<>();

        // Raggruppa per operatore
        Map<Integer, List<Turno>> perOperatore = new HashMap<>();
        for (Turno t : turni) {
            perOperatore.computeIfAbsent(t.getIdOperatore(), k -> new ArrayList<>()).add(t);
        }
        for (var entry : perOperatore.entrySet()) {
            List<Turno> lista = entry.getValue();
            lista.sort(Comparator.comparing(Turno::getData));

            // Verifica riposo minimo tra turni consecutivi
            for (int i = 1; i < lista.size(); i++) {
                Turno prev = lista.get(i - 1);
                Turno curr = lista.get(i);
                if (prev.getTipo() == TipoTurno.RIPOSO || curr.getTipo() == TipoTurno.RIPOSO) continue;
                long diffOre = java.time.temporal.ChronoUnit.HOURS.between(
                        fineTurno(prev.getData(), prev.getTipo()),
                        inizioTurno(curr.getData(), curr.getTipo()));
                if (diffOre < ripOsoMin) {
                    violazioni.add(String.format(
                            "Operatore %d: riposo insufficiente (%d ore) tra %s %s e %s %s",
                            entry.getKey(), diffOre,
                            prev.getData(), prev.getTipo(),
                            curr.getData(), curr.getTipo()));
                }
            }

            // Verifica max notti consecutive (CCNL) — controlla adiacenza per data
            LocalDate prevNottaConsec = null;
            int nottiConsecutive = 0;
            for (Turno t : lista) {
                if (t.getTipo() == TipoTurno.NOTTE) {
                    if (prevNottaConsec != null && t.getData().equals(prevNottaConsec.plusDays(1))) {
                        nottiConsecutive++;
                    } else {
                        nottiConsecutive = 1;
                    }
                    prevNottaConsec = t.getData();
                    if (nottiConsecutive > maxNotti) {
                        violazioni.add(String.format(
                                "Operatore %d: superato limite CCNL di %d notti consecutive (violazione il %s)",
                                entry.getKey(), maxNotti, t.getData()));
                    }
                }
            }

            // Verifica riposo settimanale: almeno 1 giorno libero ogni 7 (CCNL)
            for (int i = 6; i < lista.size(); i++) {
                // Finestra di 7 turni: lista[i-6]..lista[i]
                boolean tuttiLavorativi = true;
                for (int j = i - 6; j <= i; j++) {
                    if (lista.get(j).getTipo() == TipoTurno.RIPOSO) { tuttiLavorativi = false; break; }
                }
                if (tuttiLavorativi) {
                    violazioni.add(String.format(
                            "Operatore %d: nessun riposo nella settimana che termina il %s (violazione CCNL)",
                            entry.getKey(), lista.get(i).getData()));
                }
            }
        }
        // Verifica skill
        for (Turno t : turni) {
            if (!skillService.operatoreAbilitatoPerReparto(t.getIdOperatore(), t.getIdReparto())) {
                violazioni.add(String.format(
                        "Operatore %d non ha le skill richieste per reparto %d il %s",
                        t.getIdOperatore(), t.getIdReparto(), t.getData()));
            }
        }
        return violazioni;
    }

    /**
     * Conferma piano.
     * @param proposte proposte
     */
    @Override
    public void confermaPiano(List<PropostaTurnoDTO> proposte) throws DatabaseException, RemoteException {
        for (PropostaTurnoDTO p : proposte) {
            Turno t = new Turno(0, p.getData(), p.getTipo(), p.getIdOperatore(), p.getIdReparto());
            t.setConfermato(true);
            turnoDAO.save(t);
        }
        auditLog.registra(TipoAuditLog.CREAZIONE, "PIANO_TURNI", null,
                "Piano ottimizzato confermato: " + proposte.size() + " turni");
        log.info("Piano confermato: {} turni", proposte.size());
    }

    @Override
    public Map<Integer, Double> calcolaEquitaReparto(int idReparto,
                                                       LocalDate inizio,
                                                       LocalDate fine) throws DatabaseException, RemoteException {
        List<Operatore> operatori = operatoreDAO.findByReparto(idReparto);
        Map<Integer, Double> equita = new LinkedHashMap<>();
        for (Operatore op : operatori) {
            List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(op.getId(), inizio, fine);
            double ore = turni.stream().mapToInt(Turno::getOreLavorate).sum();
            equita.put(op.getId(), ore);
        }
        return equita;
    }

    /**
     * Analizza la conformità del piano già salvato in DB al CCNL Sanità.
     * @param idReparto id reparto
     * @param inizio inizio
     * @param fine fine
     * @return analizza copertura
     */
    @Override
    public AnalisiCoperturaPeriodo analizzaCopertura(int idReparto,
                                                      LocalDate inizio,
                                                      LocalDate fine) throws DatabaseException, RemoteException {
        List<Turno> tuttiTurni = turnoDAO.findByRepartoEPeriodo(idReparto, inizio, fine);
        List<Operatore> ops = operatoreDAO.findByReparto(idReparto);
        Map<Integer, String> nomi = ops.stream()
                .collect(java.util.stream.Collectors.toMap(
                        Operatore::getId,
                        o -> o.getNome() + " " + o.getCognome() + " (" + o.getMatricola() + ")",
                        (a, b) -> a));
        AnalisiCoperturaPeriodo result = analizzaTurni(tuttiTurni, inizio, fine, nomi);
        log.info("Analisi CCNL (DB) reparto {}: {} lacune, {} violazioni", idReparto,
                result.getLacuneCopertura().size(), result.getViolazioniCCNL().size());
        return result;
    }

    /**
     * Analizza la conformità delle proposte ancora in memoria (non salvate).
     * Unisce le proposte con i turni già presenti in DB per lo stesso reparto e periodo
     * (gli slot già coperti prima della generazione che l'ottimizzatore ha correttamente saltato).
     * @param proposte proposte
     * @param inizio inizio
     * @param fine fine
     * @return analisi copertura periodo
     */
    @Override
    public AnalisiCoperturaPeriodo analizzaConformitaProposte(
            List<PropostaTurnoDTO> proposte,
            LocalDate inizio,
            LocalDate fine) throws DatabaseException, RemoteException {

        // Converti proposte in Turno transitori
        List<Turno> turniProposte = proposte.stream()
                .map(p -> new Turno(0, p.getData(), p.getTipo(), p.getIdOperatore(), p.getIdReparto()))
                .collect(java.util.stream.Collectors.toList());

        // Mappa nomi dagli operatori nelle proposte
        Map<Integer, String> nomi = new HashMap<>(proposte.stream()
                .collect(java.util.stream.Collectors.toMap(
                        PropostaTurnoDTO::getIdOperatore,
                        PropostaTurnoDTO::getNomeOperatore,
                        (a, b) -> a)));

        // Carica turni già salvati in DB: potrebbero coprire slot che l'ottimizzatore ha saltato
        List<Turno> tuttiTurni = new ArrayList<>(turniProposte);
        if (!proposte.isEmpty()) {
            int idReparto = proposte.get(0).getIdReparto();
            List<Turno> turniDB = turnoDAO.findByRepartoEPeriodo(idReparto, inizio, fine);
            for (Turno t : turniDB) {
                boolean giaCoperto = turniProposte.stream()
                        .anyMatch(p -> p.getData().equals(t.getData()) && p.getTipo() == t.getTipo());
                if (!giaCoperto) tuttiTurni.add(t);
            }
            // Integra nomi operatori per i turni DB non già presenti nelle proposte
            if (!turniDB.isEmpty()) {
                operatoreDAO.findByReparto(idReparto)
                        .forEach(op -> nomi.putIfAbsent(op.getId(),
                                op.getNome() + " " + op.getCognome() + " (" + op.getMatricola() + ")"));
            }
        }

        AnalisiCoperturaPeriodo result = analizzaTurni(tuttiTurni, inizio, fine, nomi);
        log.info("Analisi CCNL (proposte+DB): {} lacune, {} violazioni",
                result.getLacuneCopertura().size(), result.getViolazioniCCNL().size());
        return result;
    }

    private static String nomeOp(int idOp, Map<Integer, String> nomi) {
        return nomi.getOrDefault(idOp, "Op." + idOp);
    }

    /** Logica comune: verifica copertura e vincoli CCNL su una lista di turni già disponibile. */
    private AnalisiCoperturaPeriodo analizzaTurni(List<Turno> tuttiTurni,
                                                   LocalDate inizio, LocalDate fine,
                                                   Map<Integer, String> nomiOperatori) {
        int ripOsoMin       = Integer.parseInt(AppConfig.getInstance().get("pianif.riposo.min.ore", "11"));
        int maxNotti        = Integer.parseInt(AppConfig.getInstance().get("pianif.max.notti.consecutive", "2"));
        int maxNottiMensili = Integer.parseInt(AppConfig.getInstance().get("pianif.max.notti.mensili", "8"));

        List<String> lacune     = new ArrayList<>();
        List<String> violazioni = new ArrayList<>();

        // ── 1. Copertura: ogni giorno deve avere MATTINO, POMERIGGIO, NOTTE ──
        TipoTurno[] tipi = {TipoTurno.MATTINO, TipoTurno.POMERIGGIO, TipoTurno.NOTTE};
        for (LocalDate g = inizio; !g.isAfter(fine); g = g.plusDays(1)) {
            final LocalDate giorno = g;
            for (TipoTurno tipo : tipi) {
                boolean coperto = tuttiTurni.stream()
                        .anyMatch(t -> t.getData().equals(giorno) && t.getTipo() == tipo);
                if (!coperto) {
                    lacune.add(giorno + ": turno " + tipo + " non coperto");
                }
            }
        }

        // ── 2. Raggruppa turni lavorativi per operatore ──
        Map<Integer, List<Turno>> perOperatore = new HashMap<>();
        for (Turno t : tuttiTurni) {
            if (t.getTipo() != TipoTurno.RIPOSO) {
                perOperatore.computeIfAbsent(t.getIdOperatore(), k -> new ArrayList<>()).add(t);
            }
        }

        for (var entry : perOperatore.entrySet()) {
            int idOp = entry.getKey();
            List<Turno> lista = new ArrayList<>(entry.getValue());
            lista.sort(Comparator.comparing(Turno::getData));

            // 2a. Riposo minimo 11h tra turni consecutivi (D.Lgs. 66/2003)
            for (int i = 1; i < lista.size(); i++) {
                Turno prev = lista.get(i - 1);
                Turno curr = lista.get(i);
                long diffOre = java.time.temporal.ChronoUnit.HOURS.between(
                        fineTurno(prev.getData(), prev.getTipo()),
                        inizioTurno(curr.getData(), curr.getTipo()));
                if (diffOre < ripOsoMin) {
                    violazioni.add(String.format(
                            "%s: riposo %dh insufficiente (min %dh) tra %s %s -> %s %s (D.Lgs. 66/2003)",
                            nomeOp(idOp, nomiOperatori), diffOre, ripOsoMin,
                            prev.getData(), prev.getTipo(),
                            curr.getData(), curr.getTipo()));
                }
            }

            // 2b. Max notti consecutive (CCNL Sanità) — controlla adiacenza per data
            LocalDate prevNottaData = null;
            int nottiConsec = 0;
            for (Turno t : lista) {
                if (t.getTipo() == TipoTurno.NOTTE) {
                    if (prevNottaData != null && t.getData().equals(prevNottaData.plusDays(1))) {
                        nottiConsec++;
                    } else {
                        nottiConsec = 1;
                    }
                    prevNottaData = t.getData();
                    if (nottiConsec > maxNotti) {
                        violazioni.add(String.format(
                                "%s: %d notti consecutive il %s superano il limite di %d (CCNL Sanità)",
                                nomeOp(idOp, nomiOperatori), nottiConsec, t.getData(), maxNotti));
                    }
                }
            }

            // 2c. Almeno 1 giorno libero ogni 7 consecutivi (CCNL)
            java.util.TreeSet<LocalDate> dateConTurno = lista.stream()
                    .map(Turno::getData)
                    .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
            List<LocalDate> dateList = new ArrayList<>(dateConTurno);
            for (int i = 6; i < dateList.size(); i++) {
                LocalDate first = dateList.get(i - 6);
                LocalDate last  = dateList.get(i);
                if (java.time.temporal.ChronoUnit.DAYS.between(first, last) == 6) {
                    violazioni.add(String.format(
                            "%s: 7 giorni consecutivi di lavoro (%s – %s) senza riposo (CCNL Sanità)",
                            nomeOp(idOp, nomiOperatori), first, last));
                }
            }

            // 2d. Ore settimanali: avviso >36h, errore >48h
            Map<String, Integer> orePerSettimana = new HashMap<>();
            for (Turno t : lista) {
                String chiave = t.getData().getYear() + "-S"
                        + String.format("%02d", DateUtils.getWeekNumber(t.getData()));
                orePerSettimana.merge(chiave, t.getOreLavorate(), Integer::sum);
            }
            for (var ws : orePerSettimana.entrySet()) {
                int ore = ws.getValue();
                if (ore > 48) {
                    violazioni.add(String.format(
                            "%s: settimana %s – %dh superano il limite assoluto 48h (D.Lgs. 66/2003)",
                            nomeOp(idOp, nomiOperatori), ws.getKey(), ore));
                } else if (ore > 36) {
                    violazioni.add(String.format(
                            "[AVVISO] %s: settimana %s – %dh/sett. superano le 36h ordinarie CCNL"
                            + " (straordinario; max assoluto 48h)",
                            nomeOp(idOp, nomiOperatori), ws.getKey(), ore));
                }
            }

            // 2e. Notti mensili
            Map<String, Long> nottiPerMese = new HashMap<>();
            lista.stream()
                    .filter(t -> t.getTipo() == TipoTurno.NOTTE)
                    .forEach(t -> {
                        String chiave = t.getData().getYear() + "-"
                                + String.format("%02d", t.getData().getMonthValue());
                        nottiPerMese.merge(chiave, 1L, Long::sum);
                    });
            for (var nm : nottiPerMese.entrySet()) {
                if (nm.getValue() > maxNottiMensili) {
                    violazioni.add(String.format(
                            "[AVVISO] %s: mese %s – %d turni notturni superano il limite consigliato"
                            + " di %d/mese (CCNL Sanità)",
                            nomeOp(idOp, nomiOperatori), nm.getKey(), nm.getValue(), maxNottiMensili));
                }
            }

            // 2f. Riposo settimanale consecutivo ≥ 35h (CCNL Sanità)
            verificaRiposoSettimanale35Ore(idOp, nomiOperatori, lista, inizio, fine, violazioni);
        }

        return new AnalisiCoperturaPeriodo(lacune, violazioni);
    }

    /**
     * Per ogni settimana ISO nel periodo analizzato, calcola il riposo consecutivo massimo
     * dell'operatore (intervallo libero da turni di lavoro) e segnala se &lt; 35h.
     */
    private void verificaRiposoSettimanale35Ore(int idOp, Map<Integer, String> nomiOperatori,
                                                 List<Turno> lista,
                                                 LocalDate inizio, LocalDate fine,
                                                 List<String> violazioni) {
        if (lista.isEmpty()) return;

        LocalDate settimana = it.unipmn.hrp.util.DateUtils.inizioSettimana(inizio);
        LocalDate ultimaFine = it.unipmn.hrp.util.DateUtils.fineSettimana(fine);

        while (!settimana.isAfter(ultimaFine)) {
            LocalDate sEnd       = settimana.plusDays(6);
            LocalDateTime wStart = settimana.atStartOfDay();
            LocalDateTime wEnd   = sEnd.plusDays(1).atStartOfDay();

            // Raccogli intervalli di lavoro che si sovrappongono a questa finestra
            List<long[]> workIntervals = new ArrayList<>();
            for (Turno t : lista) {
                LocalDateTime s = inizioTurno(t.getData(), t.getTipo());
                LocalDateTime e = fineTurno(t.getData(), t.getTipo());
                if (e.isAfter(wStart) && s.isBefore(wEnd)) {
                    long startH = java.time.temporal.ChronoUnit.HOURS.between(wStart, s);
                    long endH   = java.time.temporal.ChronoUnit.HOURS.between(wStart, e);
                    workIntervals.add(new long[]{startH, endH});
                }
            }

            if (!workIntervals.isEmpty()) {
                workIntervals.sort((a, b) -> Long.compare(a[0], b[0]));

                // Unisci intervalli sovrapposti
                List<long[]> merged = new ArrayList<>();
                long[] cur = workIntervals.get(0).clone();
                for (int i = 1; i < workIntervals.size(); i++) {
                    long[] nxt = workIntervals.get(i);
                    if (nxt[0] <= cur[1]) {
                        cur[1] = Math.max(cur[1], nxt[1]);
                    } else {
                        merged.add(cur);
                        cur = nxt.clone();
                    }
                }
                merged.add(cur);

                // Trova il gap massimo nella finestra [0, 168h]
                long windowH  = 7 * 24L;
                long maxGap   = 0;
                long prevEnd  = Long.MIN_VALUE;

                for (long[] period : merged) {
                    long pStart = Math.max(period[0], 0);
                    long pEnd   = Math.min(period[1], windowH);
                    if (pEnd <= 0 || pStart >= windowH) continue;

                    long gapFrom = (prevEnd == Long.MIN_VALUE) ? 0 : prevEnd;
                    long gap     = pStart - gapFrom;
                    if (gap > 0) maxGap = Math.max(maxGap, gap);
                    prevEnd = pEnd;
                }
                long finalGap = windowH - (prevEnd == Long.MIN_VALUE ? 0 : prevEnd);
                maxGap = Math.max(maxGap, finalGap);

                if (maxGap < 35) {
                    violazioni.add(String.format(
                            "[AVVISO] %s: settimana %s – %s: riposo continuativo massimo %dh"
                            + " < 35h richieste (CCNL Sanità)",
                            nomeOp(idOp, nomiOperatori), settimana, sEnd, maxGap));
                }
            }

            settimana = settimana.plusWeeks(1);
        }
    }
}
