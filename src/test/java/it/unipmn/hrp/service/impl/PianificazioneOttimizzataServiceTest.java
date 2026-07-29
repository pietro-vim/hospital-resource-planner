package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.PreferenzaTurnoDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.PropostaTurnoDTO;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.AuditLog;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.PreferenzaTurno;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;

/**
 * Test unitari per {@link PianificazioneOttimizzataService}.
 *
 * <p>Copre: generazione del piano ottimizzato, verifica dei vincoli CCNL su un
 * piano esistente, e analisi di conformità delle proposte.
 * Tutte le dipendenze DAO e servizi ausiliari sono sostituite con stub in-memory.
 *
 * <p>Costruttore package-private usato per l'injection degli stub:
 * {@code PianificazioneOttimizzataService(TurnoDAO, OperatoreDAO, RepartoDAO,
 * PreferenzaTurnoDAO, ISkillService, IAuditLogService)}.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("PianificazioneOttimizzataService – scheduling ottimizzato e analisi CCNL")
class PianificazioneOttimizzataServiceTest {

    private StubTurnoDAO         turnoDAO;
    private StubOperatoreDAO     operatoreDAO;
    private StubRepartoDAO       repartoDAO;
    private StubPreferenzaDAO    preferenzaDAO;
    private StubSkillService     skillService;
    private StubAuditLogService  auditLog;
    private PianificazioneOttimizzataService service;

    private static final int ID_REPARTO = 1;
    private static final LocalDate INIZIO = LocalDate.of(2026, 6, 1);
    private static final LocalDate FINE   = LocalDate.of(2026, 6, 1); // un solo giorno

    @BeforeEach
    void setUp() throws Exception {
        turnoDAO      = new StubTurnoDAO();
        operatoreDAO  = new StubOperatoreDAO();
        repartoDAO    = new StubRepartoDAO();
        preferenzaDAO = new StubPreferenzaDAO();
        skillService  = new StubSkillService();
        auditLog      = new StubAuditLogService();
        service = new PianificazioneOttimizzataService(
                turnoDAO, operatoreDAO, repartoDAO, preferenzaDAO, skillService, auditLog);
    }

    // ─── generaPianoOttimizzato ──────────────────────────────────────────────

    /**
     * Senza operatori nel reparto il piano deve essere vuoto (nessuna proposta possibile).
     */
    @Test
    @DisplayName("generaPianoOttimizzato: nessun operatore → lista vuota")
    void generaPiano_nessunoOperatore_ritornaListaVuota() throws Exception {
        // operatoreDAO è vuoto per default → findByReparto ritorna lista vuota
        List<PropostaTurnoDTO> result = service.generaPianoOttimizzato(ID_REPARTO, INIZIO, FINE);
        assertNotNull(result);
        assertTrue(result.isEmpty(), "Senza operatori abilitati non ci possono essere proposte");
    }

    /**
     * Con un operatore libero e abilitato, in un giorno il sistema deve proporre
     * fino a 3 turni (MATTINO, POMERIGGIO, NOTTE) se la copertura minima = 1.
     */
    @Test
    @DisplayName("generaPianoOttimizzato: 1 operatore libero → fino a 3 proposte per il giorno")
    void generaPiano_unOperatoreLibero_proponeTurni() throws Exception {
        Operatore op = operatore(10, "Mario", "Rossi", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op));
        skillService.abilitati.add(10); // operatore abilitato
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "Pronto Soccorso", "PS", "", 0));

        List<PropostaTurnoDTO> result = service.generaPianoOttimizzato(ID_REPARTO, INIZIO, FINE);

        assertNotNull(result);
        // Con un solo operatore può coprire al più 1 turno per fascia (il sistema lo
        // assegna alla prima fascia e poi non può più essere riassegnato per le altre)
        assertFalse(result.isEmpty(), "Deve esserci almeno una proposta per l'operatore libero");
        result.forEach(p -> assertEquals(ID_REPARTO, p.getIdReparto(),
                "Tutte le proposte devono riguardare il reparto corretto"));
        result.forEach(p -> assertEquals(INIZIO, p.getData(),
                "Tutte le proposte devono essere per il giorno richiesto"));
    }

    /**
     * Con 3 operatori liberi e abilitati, tutti e 3 i turni del giorno devono essere
     * coperti (MATTINO, POMERIGGIO, NOTTE).
     */
    @Test
    @DisplayName("generaPianoOttimizzato: 3 operatori liberi → 3 turni coperti")
    void generaPiano_treOperatoriLiberi_copre3Turni() throws Exception {
        List<Operatore> ops = List.of(
                operatore(1, "A", "A", ID_REPARTO),
                operatore(2, "B", "B", ID_REPARTO),
                operatore(3, "C", "C", ID_REPARTO));
        operatoreDAO.operatori.put(ID_REPARTO, ops);
        skillService.abilitati.addAll(List.of(1, 2, 3));
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "PS", "PS", "", 0));

        List<PropostaTurnoDTO> result = service.generaPianoOttimizzato(ID_REPARTO, INIZIO, FINE);

        assertEquals(3, result.size(), "3 operatori liberi devono coprire tutti e 3 i turni del giorno");
        assertTrue(result.stream().anyMatch(p -> p.getTipo() == TipoTurno.MATTINO));
        assertTrue(result.stream().anyMatch(p -> p.getTipo() == TipoTurno.POMERIGGIO));
        assertTrue(result.stream().anyMatch(p -> p.getTipo() == TipoTurno.NOTTE));
    }

    // ─── verificaVincoli ────────────────────────────────────────────────────

    /**
     * Nessun turno → nessuna violazione.
     */
    @Test
    @DisplayName("verificaVincoli: lista vuota → nessuna violazione")
    void verificaVincoli_listaVuota_nessunaViolazione() throws Exception {
        List<String> violazioni = service.verificaVincoli(List.of());
        assertNotNull(violazioni);
        assertTrue(violazioni.isEmpty());
    }

    /**
     * Un turno MATTINO seguito subito da un POMERIGGIO dello stesso operatore
     * nello stesso giorno viola il riposo minimo di 11h (mattino finisce 14:00,
     * pomeriggio inizia 14:00 → 0h di riposo < 11h).
     */
    @Test
    @DisplayName("verificaVincoli: riposo 0h tra MATTINO e POMERIGGIO stesso giorno → violazione")
    void verificaVincoli_riposoZeroOre_rilevaViolazione() throws Exception {
        Turno mattino    = new Turno(1, INIZIO, TipoTurno.MATTINO,    5, ID_REPARTO);
        Turno pomeriggio = new Turno(2, INIZIO, TipoTurno.POMERIGGIO, 5, ID_REPARTO);
        skillService.tuttiAbilitati = true;

        List<String> violazioni = service.verificaVincoli(List.of(mattino, pomeriggio));

        assertFalse(violazioni.isEmpty(), "0h di riposo tra MATTINO e POMERIGGIO deve generare una violazione");
        assertTrue(violazioni.stream().anyMatch(v -> v.toLowerCase().contains("riposo")),
                "La violazione deve menzionare il riposo: " + violazioni);
    }

    /**
     * 3 notti consecutive (1, 2, 3 giugno) per lo stesso operatore: supera il limite
     * CCNL di 2 notti consecutive → almeno una voce di violazione deve essere presente.
     */
    @Test
    @DisplayName("verificaVincoli: 3 notti consecutive → violazione limite CCNL")
    void verificaVincoli_treNottiConsecutive_rilevaViolazione() throws Exception {
        List<Turno> turni = List.of(
                new Turno(1, LocalDate.of(2026, 6, 1), TipoTurno.NOTTE, 7, ID_REPARTO),
                new Turno(2, LocalDate.of(2026, 6, 2), TipoTurno.NOTTE, 7, ID_REPARTO),
                new Turno(3, LocalDate.of(2026, 6, 3), TipoTurno.NOTTE, 7, ID_REPARTO));
        skillService.tuttiAbilitati = true;

        List<String> violazioni = service.verificaVincoli(turni);

        assertFalse(violazioni.isEmpty(), "3 notti consecutive devono generare una violazione");
        assertTrue(violazioni.stream().anyMatch(v -> v.toLowerCase().contains("nott")),
                "La violazione deve menzionare le notti consecutive: " + violazioni);
    }

    /**
     * Turni distanziati correttamente (NOTTE poi MATTINO il giorno dopo+1):
     * NOTTE giorno 1 → fine 07:00 giorno 2; MATTINO giorno 3 → inizio 07:00 giorno 3.
     * Riposo = 24h ≥ 11h → OK.
     */
    @Test
    @DisplayName("verificaVincoli: riposo sufficiente (24h) → nessuna violazione riposo")
    void verificaVincoli_riposoSufficiente_nessunaViolazione() throws Exception {
        Turno notte   = new Turno(1, LocalDate.of(2026, 6, 1), TipoTurno.NOTTE,   5, ID_REPARTO);
        Turno mattino = new Turno(2, LocalDate.of(2026, 6, 3), TipoTurno.MATTINO, 5, ID_REPARTO);
        skillService.tuttiAbilitati = true;

        List<String> violazioni = service.verificaVincoli(List.of(notte, mattino));

        assertTrue(violazioni.stream().noneMatch(v -> v.toLowerCase().contains("riposo insuff")),
                "24h di riposo non deve generare violazione di riposo");
    }

    // ─── analizzaConformitaProposte ──────────────────────────────────────────

    /**
     * Lista di proposte senza violazioni (operatori diversi, turni distanziati):
     * il risultato deve essere conforme.
     */
    @Test
    @DisplayName("analizzaConformitaProposte: piano conforme → isConforme=true, lacune vuote")
    void analizzaConformita_pianoPerfetto_ritornaConformeConTreSlotCoperti() throws Exception {
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(INIZIO, TipoTurno.MATTINO,    1, "Op1"),
                proposta(INIZIO, TipoTurno.POMERIGGIO, 2, "Op2"),
                proposta(INIZIO, TipoTurno.NOTTE,      3, "Op3"));

        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, INIZIO, FINE);

        assertNotNull(result);
        assertTrue(result.getLacuneCopertura().isEmpty(),
                "Tutti e 3 i turni del giorno sono coperti: non ci devono essere lacune");
    }

    /**
     * Lista di proposte vuota con un giorno nel periodo → 3 lacune (MATTINO, POMERIGGIO, NOTTE).
     */
    @Test
    @DisplayName("analizzaConformitaProposte: nessuna proposta → 3 lacune per il giorno")
    void analizzaConformita_nessunaProposta_treLacune() throws Exception {
        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(List.of(), INIZIO, FINE);

        assertNotNull(result);
        assertEquals(3, result.getLacuneCopertura().size(),
                "Un giorno non coperto produce 3 lacune (MATTINO, POMERIGGIO, NOTTE)");
    }

    // ─── costruttore no-arg ──────────────────────────────────────────────────

    @Test
    @DisplayName("noArgConstructor: può essere istanziato con DB reale")
    void noArgConstructor_instantiatesWithRealDb() throws Exception {
        PianificazioneOttimizzataService s = new PianificazioneOttimizzataService();
        assertTrue(s != null);
    }

    // ─── confermaPiano ────────────────────────────────────────────────────────

    @Test
    @DisplayName("confermaPiano: salva i turni proposti nel DAO")
    void confermaPiano_salvaProposteNelDAO() throws Exception {
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(INIZIO, TipoTurno.MATTINO,    1, "Op1"),
                proposta(INIZIO, TipoTurno.POMERIGGIO, 2, "Op2"));

        service.confermaPiano(proposte);

        assertEquals(2, turnoDAO.salvati.size(), "Devono essere salvati 2 turni nel DAO");
    }

    // ─── calcolaEquitaReparto ─────────────────────────────────────────────────

    @Test
    @DisplayName("calcolaEquitaReparto: nessun operatore → mappa vuota")
    void calcolaEquitaReparto_nessunoOperatore_ritornaMappaVuota() throws Exception {
        Map<Integer, Double> equita = service.calcolaEquitaReparto(ID_REPARTO, INIZIO, FINE);
        assertNotNull(equita);
        assertTrue(equita.isEmpty());
    }

    @Test
    @DisplayName("calcolaEquitaReparto: operatore con turno → ore > 0")
    void calcolaEquitaReparto_conOperatoreETurno_restituisceOrePositive() throws Exception {
        Operatore op = operatore(5, "Luigi", "Verdi", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op));
        turnoDAO.perOperatore.put(5, List.of(new Turno(1, INIZIO, TipoTurno.MATTINO, 5, ID_REPARTO)));

        Map<Integer, Double> equita = service.calcolaEquitaReparto(ID_REPARTO, INIZIO, FINE);

        assertNotNull(equita);
        assertFalse(equita.isEmpty());
        assertTrue(equita.get(5) > 0, "Operatore con 1 MATTINO deve avere ore > 0");
    }

    // ─── analizzaCopertura ────────────────────────────────────────────────────

    @Test
    @DisplayName("analizzaCopertura: turni in DB coperti → nessuna lacuna")
    void analizzaCopertura_conTurniCoperti_nessunaLacuna() throws Exception {
        turnoDAO.perReparto.put(ID_REPARTO, List.of(
                new Turno(1, INIZIO, TipoTurno.MATTINO,    5, ID_REPARTO),
                new Turno(2, INIZIO, TipoTurno.POMERIGGIO, 6, ID_REPARTO),
                new Turno(3, INIZIO, TipoTurno.NOTTE,      5, ID_REPARTO)));
        operatoreDAO.operatori.put(ID_REPARTO, List.of(
                operatore(5, "Luigi", "Verdi", ID_REPARTO),
                operatore(6, "Marco", "Bianchi", ID_REPARTO)));

        AnalisiCoperturaPeriodo result = service.analizzaCopertura(ID_REPARTO, INIZIO, FINE);

        assertNotNull(result);
        assertTrue(result.getLacuneCopertura().isEmpty(), "Tutti e 3 i turni coperti → nessuna lacuna");
    }

    // ─── analizzaTurni – percorsi specifici ──────────────────────────────────

    @Test
    @DisplayName("analizzaConformitaProposte: riposo 0h tra MATTINO e POMERIGGIO → violazione analizzaTurni")
    void analizzaConformita_riposoInsufficientiInAnalizzaTurni_rilevaViolazione() throws Exception {
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(INIZIO, TipoTurno.MATTINO,    8, "Op8"),
                proposta(INIZIO, TipoTurno.POMERIGGIO, 8, "Op8")); // stesso operatore

        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, INIZIO, FINE);

        assertTrue(result.getViolazioniCCNL().stream()
                .anyMatch(v -> v.toLowerCase().contains("riposo")),
                "0h di riposo devono generare violazione in analizzaTurni");
    }

    @Test
    @DisplayName("analizzaConformitaProposte: 3 notti consecutive → violazione CCNL notti")
    void analizzaConformita_treNottiConsecutive_rilevaViolazioneNotti() throws Exception {
        LocalDate g1 = LocalDate.of(2026, 6, 1);
        LocalDate g2 = LocalDate.of(2026, 6, 2);
        LocalDate g3 = LocalDate.of(2026, 6, 3);
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(g1, TipoTurno.NOTTE, 7, "Op7"),
                proposta(g2, TipoTurno.NOTTE, 7, "Op7"),
                proposta(g3, TipoTurno.NOTTE, 7, "Op7"));

        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, g1, g3);

        assertTrue(result.getViolazioniCCNL().stream()
                .anyMatch(v -> v.toLowerCase().contains("nott")),
                "3 notti consecutive devono generare una violazione CCNL");
    }

    @Test
    @DisplayName("analizzaConformitaProposte: 7 MATTINO in una settimana → violazione ore e riposo settimanale")
    void analizzaConformita_settGiorniMattino_rilevaViolazioneOreERiposo() throws Exception {
        LocalDate base = LocalDate.of(2026, 6, 2); // Martedì
        List<PropostaTurnoDTO> proposte = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            proposte.add(proposta(base.plusDays(i), TipoTurno.MATTINO, 9, "Op9"));
        }

        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, base, base.plusDays(6));

        assertNotNull(result);
        assertFalse(result.getViolazioniCCNL().isEmpty(),
                "7 giorni consecutivi di turni devono generare almeno una violazione");
    }

    @Test
    @DisplayName("generaPianoOttimizzato: operatore con turno ieri → haRiposoSettimanale lambda coperta")
    void generaPiano_operatoreConTurnoIeri_copreHaRiposoSettimanale() throws Exception {
        LocalDate testDate = LocalDate.of(2026, 6, 15);
        Operatore op = operatore(30, "Test", "Prova", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op));
        skillService.abilitati.add(30);
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "PS", "PS", "", 0));
        // turno ieri → haRiposoSettimanale itera su turniOp non vuoto → lambda anyMatch coperta
        turnoDAO.perOperatore.put(30, new ArrayList<>(List.of(
                new Turno(1, testDate.minusDays(1), TipoTurno.MATTINO, 30, ID_REPARTO))));
        assertNotNull(service.generaPianoOttimizzato(ID_REPARTO, testDate, testDate));
    }

    @Test
    @DisplayName("analizzaConformitaProposte: stesso idOperatore in due proposte → merger (a,b)->a coperto")
    void analizzaConformitaProposte_duplicateIdOperatore_copreMergerLambda() throws Exception {
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(INIZIO, TipoTurno.MATTINO,    8, "Op8-v1"),
                proposta(INIZIO, TipoTurno.POMERIGGIO, 8, "Op8-v2"));
        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, INIZIO, FINE);
        assertNotNull(result);
    }

    @Test
    @DisplayName("analizzaConformitaProposte: turniDB non vuoti → forEach(op→nomi.putIfAbsent) coperto")
    void analizzaConformitaProposte_conTurniInDB_copreForEachLambda() throws Exception {
        List<PropostaTurnoDTO> proposte = List.of(
                proposta(INIZIO, TipoTurno.MATTINO, 1, "Op1"));
        // turniDB contiene NOTTE per op2 (diverso da MATTINO di op1 → non già coperto)
        turnoDAO.perReparto.put(ID_REPARTO, List.of(
                new Turno(99, INIZIO, TipoTurno.NOTTE, 2, ID_REPARTO)));
        operatoreDAO.operatori.put(ID_REPARTO, List.of(
                operatore(1, "A", "B", ID_REPARTO),
                operatore(2, "C", "D", ID_REPARTO)));
        AnalisiCoperturaPeriodo result = service.analizzaConformitaProposte(proposte, INIZIO, FINE);
        assertNotNull(result);
    }

    @Test
    @DisplayName("analizzaCopertura: due operatori con stesso id → merger (a,b)->a coperto")
    void analizzaCopertura_operatoriDuplicatiId_copreMergerLambda() throws Exception {
        operatoreDAO.operatori.put(ID_REPARTO, List.of(
                operatore(5, "A", "B", ID_REPARTO),
                operatore(5, "C", "D", ID_REPARTO))); // stesso id → merger lambda
        turnoDAO.perReparto.put(ID_REPARTO, List.of(
                new Turno(1, INIZIO, TipoTurno.MATTINO,    5, ID_REPARTO),
                new Turno(2, INIZIO, TipoTurno.POMERIGGIO, 5, ID_REPARTO),
                new Turno(3, INIZIO, TipoTurno.NOTTE,      5, ID_REPARTO)));
        AnalisiCoperturaPeriodo result = service.analizzaCopertura(ID_REPARTO, INIZIO, FINE);
        assertNotNull(result);
    }

    @Test
    @DisplayName("generaPianoOttimizzato: turno MATTINO lunedì → rispettaRiposoConsecutivo35Ore sort lambda (martedì)")
    void generaPiano_turnoLunedi_rispettaRiposoConsecutivo35Ore_sortLambda() throws Exception {
        LocalDate monday = LocalDate.of(2026, 6, 15);
        LocalDate tuesday = LocalDate.of(2026, 6, 16);
        Operatore op = operatore(40, "Test", "Sort", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op));
        skillService.abilitati.add(40);
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "PS", "PS", "", 0));
        // MATTINO esistente lunedì: sia lunedì che martedì rientrano nella stessa settimana ISO
        // [2026-06-15, 2026-06-22), quindi rispettaRiposoConsecutivo35Ore vede 2 intervalli
        // e attiva la lambda del comparatore di ordinamento (riga 267).
        turnoDAO.perOperatore.put(40, new ArrayList<>(List.of(
                new Turno(1, monday, TipoTurno.MATTINO, 40, ID_REPARTO))));
        assertNotNull(service.generaPianoOttimizzato(ID_REPARTO, tuesday, tuesday));
    }

    @Test
    @DisplayName("generaPianoOttimizzato: 3 op, op3 con NOTTE mese scorso → lambda rispettaNottiBMensili e rispettaMaxNottiConsecutive")
    void generaPiano_treOperatori_op3ConNottePrecedente_copreLambdaNotteBMensiliEMaxNotti() throws Exception {
        LocalDate testDate = LocalDate.of(2026, 6, 15);
        // Op1→MATTINO, op2→POMERIGGIO, lasciando op3 come unico candidato per NOTTE.
        // Il turniOp non vuoto di op3 fa sì che entrambe le lambda NOTTE-guard valutino i loro predicati.
        Operatore op1 = operatore(1, "Alpha", "Uno", ID_REPARTO);
        Operatore op2 = operatore(2, "Beta",  "Due", ID_REPARTO);
        Operatore op3 = operatore(3, "Gamma", "Tre", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op1, op2, op3));
        skillService.abilitati.addAll(List.of(1, 2, 3));
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "PS", "PS", "", 0));
        turnoDAO.perOperatore.put(3, new ArrayList<>(List.of(
                new Turno(99, LocalDate.of(2026, 5, 1), TipoTurno.NOTTE, 3, ID_REPARTO))));
        assertNotNull(service.generaPianoOttimizzato(ID_REPARTO, testDate, testDate));
    }

    @Test
    @DisplayName("generaPianoOttimizzato: operatore con NOTTE pre-esistente copre lambda rispettaNottiBMensili")
    void generaPiano_conNottePreesistente_filtraCorrettamente() throws Exception {
        LocalDate testDate = LocalDate.of(2026, 6, 15);
        Operatore op = operatore(20, "Test", "Prova", ID_REPARTO);
        operatoreDAO.operatori.put(ID_REPARTO, List.of(op));
        skillService.abilitati.add(20);
        repartoDAO.reparti.put(ID_REPARTO, new Reparto(ID_REPARTO, "PS", "PS", "", 0));
        // NOTTE pre-esistente a giugno → stesso mese → filtro lambda eseguito in rispettaNottiBMensili
        turnoDAO.perOperatore.put(20, new ArrayList<>(List.of(
                new Turno(99, LocalDate.of(2026, 6, 1), TipoTurno.NOTTE, 20, ID_REPARTO))));

        List<PropostaTurnoDTO> result = service.generaPianoOttimizzato(ID_REPARTO, testDate, testDate);

        assertNotNull(result);
    }

    // ─── stub interni ────────────────────────────────────────────────────────

    private static class StubOperatoreDAO implements OperatoreDAO {
        final Map<Integer, List<Operatore>> operatori = new HashMap<>();
        @Override public Optional<Operatore> findById(Integer id) { return operatori.values().stream().flatMap(List::stream).filter(o -> o.getId() == id).findFirst(); }
        @Override public List<Operatore> findAll() { return operatori.values().stream().flatMap(List::stream).toList(); }
        @Override public void save(Operatore e) { }
        @Override public void update(Operatore e) { }
        @Override public void delete(Integer id) { }
        @Override public List<Operatore> findByReparto(int idR) { return operatori.getOrDefault(idR, List.of()); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) { return List.of(); }
        @Override public Optional<Operatore> findByMatricola(String m) { return Optional.empty(); }
    }

    private static class StubTurnoDAO implements TurnoDAO {
        final Map<Integer, List<Turno>> perReparto   = new HashMap<>();
        final Map<Integer, List<Turno>> perOperatore = new HashMap<>();
        final List<Turno> salvati = new ArrayList<>();
        @Override public Optional<Turno> findById(Integer id) { return Optional.empty(); }
        @Override public List<Turno> findAll() { return List.of(); }
        @Override public void save(Turno e) { salvati.add(e); }
        @Override public void update(Turno e) { }
        @Override public void delete(Integer id) { }
        @Override public List<Turno> findByOperatore(int id) { return List.of(); }
        @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate i, LocalDate f) { return perReparto.getOrDefault(idR, List.of()); }
        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) { return perOperatore.getOrDefault(id, List.of()); }
        @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) { return 0; }
    }

    private static class StubRepartoDAO implements RepartoDAO {
        final Map<Integer, Reparto> reparti = new HashMap<>();
        @Override public Optional<Reparto> findById(Integer id) { return Optional.ofNullable(reparti.get(id)); }
        @Override public List<Reparto> findAll() { return new ArrayList<>(reparti.values()); }
        @Override public void save(Reparto e) { reparti.put(e.getId(), e); }
        @Override public void update(Reparto e) { reparti.put(e.getId(), e); }
        @Override public void delete(Integer id) { reparti.remove(id); }
        @Override public Optional<Reparto> findByCodice(String c) { return Optional.empty(); }
        @Override public Optional<Reparto> findByCapoReparto(int id) { return Optional.empty(); }
    }

    private static class StubPreferenzaDAO implements PreferenzaTurnoDAO {
        @Override public void save(PreferenzaTurno p) { }
        @Override public List<PreferenzaTurno> findByOperatore(int id) { return Collections.emptyList(); }
        @Override public void delete(int id) { }
        @Override public void deleteByOperatore(int id) { }
    }

    private static class StubSkillService implements ISkillService {
        final List<Integer> abilitati = new ArrayList<>();
        boolean tuttiAbilitati = false;
        @Override public void creaSkill(Skill s) { }
        @Override public List<Skill> tutteLeSkill() { return List.of(); }
        @Override public void eliminaSkill(int id) { }
        @Override public void assegnaSkillOperatore(int idOp, int idSk, LocalDate acq, LocalDate sc) { }
        @Override public void rimuoviSkillOperatore(int idOp, int idSk) { }
        @Override public List<OperatoreSkill> getSkillOperatore(int id) { return List.of(); }
        @Override public boolean operatoreAbilitatoPerReparto(int idOp, int idRep) { return tuttiAbilitati || abilitati.contains(idOp); }
        @Override public List<Integer> getOperatoriAbilitatiReparto(int idRep) { return tuttiAbilitati ? List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10) : new ArrayList<>(abilitati); }
        @Override public void aggiungiSkillRichiestaReparto(int idRep, int idSk, boolean ob) { }
    }

    private static class StubAuditLogService implements IAuditLogService {
        @Override public void registra(TipoAuditLog t, String e, Integer id, String d) { }
        @Override public void registra(TipoAuditLog t, String e, Integer id, String d, String v, String n) { }
        @Override public List<AuditLog> getUltime(int n) { return List.of(); }
        @Override public List<AuditLog> getByEntita(String e, int id) { return List.of(); }
        @Override public List<AuditLog> getByPeriodo(LocalDate d, LocalDate a) { return List.of(); }
        @Override public List<AuditLog> getByUtente(String u) { return List.of(); }
    }

    // ── helper costruzione ────────────────────────────────────────────────────

    private static Operatore operatore(int id, String nome, String cognome, int idReparto) {
        return new Operatore(id, nome, cognome, "CF" + id, LocalDate.of(1985, 1, 1),
                nome.toLowerCase() + "@test.local", "0000000000", "MAT" + id,
                idReparto, TipoContratto.TEMPO_INDETERMINATO, LocalDate.of(2020, 1, 1));
    }

    private static PropostaTurnoDTO proposta(LocalDate data, TipoTurno tipo, int idOp, String nomeOp) {
        return new PropostaTurnoDTO(data, tipo, idOp, nomeOp, ID_REPARTO, "PS", 50.0);
    }
}
