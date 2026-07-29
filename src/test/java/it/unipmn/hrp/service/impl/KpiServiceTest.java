package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dto.KpiRepartoDTO;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.model.Turno;

/**
 * Suite di test per {@link KpiService}.
 *
 * <p>Verifica il calcolo degli indicatori chiave di prestazione (KPI) a livello
 * di singolo reparto e di tutti i reparti, coprendo percentuale di copertura,
 * ore ordinarie e straordinarie, assenze e turni scoperti. I test che richiedono
 * dati controllati utilizzano stub DAO interni in-memory per garantire risultati
 * deterministici indipendenti dal database.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("KpiService - Calcolo e Analisi KPI")
class KpiServiceTest {

    private final KpiService kpiService;

    KpiServiceTest() throws RemoteException {
        this.kpiService = new KpiService();
    }

    /** Verifica che il DTO restituito non sia null e contenga il nome del reparto. */
    @Test
    @DisplayName("getKpiReparto restituisce un DTO KPI con dati validi")
    void testGetKpiRepartoReturnsValidData() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertNotNull(kpi, "Il DTO KPI non deve essere null");
        assertNotNull(kpi.getNomeReparto(), "Il nome del reparto non deve essere null");
    }

    /** Verifica che con un periodo di un solo giorno la copertura rientri nel range [0, 100]. */
    @Test
    @DisplayName("getKpiReparto con periodo di un giorno calcola i KPI")
    void testGetKpiRepartoWithSingleDay() throws DatabaseException, RemoteException {
        LocalDate today = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, today, today);

        assertNotNull(kpi, "Il DTO KPI non deve essere null");
        assertGreaterOrEqual(kpi.getPercentualeCopertura(), 0.0);
        assertLessOrEqual(kpi.getPercentualeCopertura(), 100.0);
    }

    /** Verifica che la percentuale di copertura sia sempre compresa tra 0 e 100. */
    @Test
    @DisplayName("getKpiReparto: percentuale copertura nel range [0, 100]")
    void testGetKpiRepartoPercentageRange() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertGreaterOrEqual(kpi.getPercentualeCopertura(), 0.0, "La copertura deve essere >= 0%");
        assertLessOrEqual(kpi.getPercentualeCopertura(), 100.0, "La copertura deve essere <= 100%");
    }

    /** Verifica che i contatori di turni pianificati e scoperti siano non negativi. */
    @Test
    @DisplayName("getKpiReparto: i turni sono non negativi")
    void testGetKpiRepartoShiftsNonNegative() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertGreaterOrEqual(kpi.getTotaleTurniPianificati(), 0, "Il totale turni pianificati deve essere >= 0");
        assertGreaterOrEqual(kpi.getTurniScoperti(), 0, "I turni scoperti devono essere >= 0");
    }

    /** Verifica che le ore ordinarie e straordinarie restituite siano non negative. */
    @Test
    @DisplayName("getKpiReparto: le ore sono non negative")
    void testGetKpiRepartoHoursNonNegative() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertGreaterOrEqual(kpi.getOreOrdinarie(), 0, "Le ore ordinarie devono essere >= 0");
        assertGreaterOrEqual(kpi.getOreStrordinario(), 0, "Le ore straordinarie devono essere >= 0");
    }

    /** Verifica che il totale delle assenze calcolate sia un valore non negativo. */
    @Test
    @DisplayName("getKpiReparto: il contatore assenze è non negativo")
    void testGetKpiRepartoAbsencesNonNegative() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertGreaterOrEqual(kpi.getTotaleAssenze(), 0, "Il totale assenze deve essere >= 0");
    }

    /** Verifica che il servizio restituisca un DTO valido anche per un id reparto inesistente. */
    @Test
    @DisplayName("getKpiReparto con ID reparto inesistente restituisce dati")
    void testGetKpiRepartoWithInvalidRepartoId() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(9999, dal, al);

        assertNotNull(kpi, "Deve restituire KPI anche per ID reparto inesistente");
    }

    /** Verifica che il servizio non lanci eccezioni con un id reparto negativo. */
    @Test
    @DisplayName("getKpiReparto con ID reparto negativo non lancia eccezioni")
    void testGetKpiRepartoWithNegativeId() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        assertDoesNotThrow(() -> {
            kpiService.getKpiReparto(-1, dal, al);
        });
    }

    /** Verifica che l'intervallo di date invertito (dal dopo al) non causi eccezioni. */
    @Test
    @DisplayName("getKpiReparto con date invertite (dal > al) non lancia eccezioni")
    void testGetKpiRepartoWithReversedDates() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now();
        LocalDate al = LocalDate.now().minusDays(7);

        assertDoesNotThrow(() -> {
            KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);
            assertNotNull(kpi, "Deve restituire un KPI valido");
        });
    }

    /** Verifica che il servizio restituisca un DTO non null anche per date future. */
    @Test
    @DisplayName("getKpiReparto con date future restituisce dati validi")
    void testGetKpiRepartoWithFutureDates() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().plusDays(30);
        LocalDate al = LocalDate.now().plusDays(60);

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertNotNull(kpi, "Deve restituire KPI per date future");
    }

    /** Verifica che il servizio restituisca dati validi anche per date storiche. */
    @Test
    @DisplayName("getKpiReparto con date storiche restituisce dati validi")
    void testGetKpiRepartoWithHistoricalDates() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusYears(1);
        LocalDate al = LocalDate.now().minusDays(30);

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertNotNull(kpi, "Deve restituire KPI per date storiche");
    }

    /** Verifica che il nome del reparto nel DTO non sia null né stringa vuota. */
    @Test
    @DisplayName("getKpiReparto: il nome del reparto non è vuoto")
    void testGetKpiRepartoRepartoNameNotEmpty() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi = kpiService.getKpiReparto(1, dal, al);

        assertNotNull(kpi.getNomeReparto(), "Il nome del reparto non deve essere null");
        assertFalse(kpi.getNomeReparto().isEmpty(), "Il nome del reparto non deve essere vuoto");
    }

    /** Verifica che la lista dei KPI per tutti i reparti sia non null e di dimensione non negativa. */
    @Test
    @DisplayName("getKpiTuttiReparti restituisce una lista di DTO KPI")
    void testGetKpiTuttiRepartiReturnsListOfKpis() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(dal, al);

        assertNotNull(kpis, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(kpis.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /** Verifica che ogni DTO nella lista abbia nome reparto e copertura nel range valido. */
    @Test
    @DisplayName("getKpiTuttiReparti: tutti gli elementi hanno dati validi")
    void testGetKpiTuttiRepartiValidData() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(dal, al);

        for (KpiRepartoDTO kpi : kpis) {
            assertNotNull(kpi.getNomeReparto(), "Ogni KPI deve avere il nome del reparto");
            assertGreaterOrEqual(kpi.getPercentualeCopertura(), 0.0);
            assertLessOrEqual(kpi.getPercentualeCopertura(), 100.0);
        }
    }

    /** Verifica che la lista sia non null anche con un periodo di un solo giorno. */
    @Test
    @DisplayName("getKpiTuttiReparti con periodo di un giorno restituisce una lista")
    void testGetKpiTuttiRepartiWithSingleDay() throws DatabaseException, RemoteException {
        LocalDate today = LocalDate.now();

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(today, today);

        assertNotNull(kpis, "Deve restituire una lista non nulla");
    }

    /** Verifica che la lista sia non null per un periodo lungo (un anno). */
    @Test
    @DisplayName("getKpiTuttiReparti con periodo lungo (un anno) restituisce una lista")
    void testGetKpiTuttiRepartiWithLongPeriod() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusYears(1);
        LocalDate al = LocalDate.now();

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(dal, al);

        assertNotNull(kpis, "Deve restituire una lista non nulla");
    }

    /** Verifica che la lista sia non null anche con date future. */
    @Test
    @DisplayName("getKpiTuttiReparti con date future restituisce una lista")
    void testGetKpiTuttiRepartiWithFutureDates() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().plusDays(30);
        LocalDate al = LocalDate.now().plusDays(60);

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(dal, al);

        assertNotNull(kpis, "Deve restituire una lista non nulla");
    }

    /** Verifica che la lista dei KPI per tutti i reparti sia non null per il periodo specificato. */
    @Test
    @DisplayName("getKpiTuttiReparti restituisce KPI per il periodo specificato")
    void testGetKpiTuttiRepartiByRole() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        List<KpiRepartoDTO> kpis = kpiService.getKpiTuttiReparti(dal, al);

        assertNotNull(kpis, "Deve restituire una lista non nulla");
    }

    /** Verifica che due chiamate consecutive con gli stessi parametri restituiscano la stessa copertura. */
    @Test
    @DisplayName("i calcoli KPI sono consistenti su chiamate multiple")
    void testKpiCalculationsConsistent() throws DatabaseException, InterruptedException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al = LocalDate.now();

        KpiRepartoDTO kpi1 = kpiService.getKpiReparto(1, dal, al);
        Thread.sleep(100);
        KpiRepartoDTO kpi2 = kpiService.getKpiReparto(1, dal, al);

        assertEquals(kpi1.getPercentualeCopertura(), kpi2.getPercentualeCopertura(), 0.01);
    }

    // ─── getCoperturaMediaGlobale ─────────────────────────────────────────────

    @Test
    @DisplayName("getCoperturaMediaGlobale restituisce valore tra 0 e 100")
    void testGetCoperturaMediaGlobale_restituisceValoreValido() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al  = LocalDate.now();

        double copertura = kpiService.getCoperturaMediaGlobale(dal, al);

        assertGreaterOrEqual(copertura, 0.0, "Copertura >= 0");
        assertLessOrEqual(copertura, 100.0, "Copertura <= 100");
    }

    @Test
    @DisplayName("getCoperturaMediaGlobale con date future non lancia eccezioni")
    void testGetCoperturaMediaGlobale_dateFuture_restituisceZeroOrValid() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().plusDays(30);
        LocalDate al  = LocalDate.now().plusDays(60);

        assertDoesNotThrow(() -> kpiService.getCoperturaMediaGlobale(dal, al));
    }

    // ─── getOreStrordinarioPerReparto ─────────────────────────────────────────

    @Test
    @DisplayName("getOreStrordinarioPerReparto restituisce mappa non nulla")
    void testGetOreStrordinarioPerReparto_restituisceMapNonNull() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al  = LocalDate.now();

        var mappa = kpiService.getOreStrordinarioPerReparto(dal, al);

        assertNotNull(mappa, "La mappa non deve essere null");
    }

    @Test
    @DisplayName("getOreStrordinarioPerReparto: i valori sono non negativi")
    void testGetOreStrordinarioPerReparto_valoriNonNegativi() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al  = LocalDate.now();

        var mappa = kpiService.getOreStrordinarioPerReparto(dal, al);

        mappa.values().forEach(v -> assertGreaterOrEqual(v, 0, "Ore straordinario >= 0"));
    }

    // ─── getTassiAssenzaPerOperatore ──────────────────────────────────────────

    @Test
    @DisplayName("getTassiAssenzaPerOperatore restituisce mappa non nulla")
    void testGetTassiAssenzaPerOperatore_restituisceMapNonNull() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al  = LocalDate.now();

        var mappa = kpiService.getTassiAssenzaPerOperatore(dal, al);

        assertNotNull(mappa, "La mappa non deve essere null");
    }

    @Test
    @DisplayName("getTassiAssenzaPerOperatore: i valori sono nel range [0, 100]")
    void testGetTassiAssenzaPerOperatore_valoriNelRange() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al  = LocalDate.now();

        var mappa = kpiService.getTassiAssenzaPerOperatore(dal, al);

        mappa.values().forEach(v ->
            assertTrue(v >= 0.0 && v <= 100.0, "Tasso assenza nel range [0,100]: " + v));
    }

    // ─── getTurnoverNetto ─────────────────────────────────────────────────────

    @Test
    @DisplayName("getTurnoverNetto restituisce 0 (implementazione stub)")
    void testGetTurnoverNetto_restituisceZero() throws DatabaseException, RemoteException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al  = LocalDate.now();

        int turnover = kpiService.getTurnoverNetto(dal, al);

        assertEquals(0, turnover, "Il turnover netto stub deve essere 0");
    }

    // ─── stub-based test per lambdas ferie/permessi ──────────────────────────

    /** Verifica che con richieste ferie e permesso approvate i contatori assenze vengano incrementati correttamente. */
    @Test
    @DisplayName("getKpiReparto con richieste approvate copre i filtri ferie e permessi")
    void testGetKpiReparto_withApprovedFerieAndPermesso_coversFilterLambdas() throws Exception {
        LocalDate dal = LocalDate.now().minusDays(7);
        LocalDate al  = LocalDate.now();
        LocalDate inRange = dal.plusDays(1);

        KpiService stubService = new KpiService(
                new StubRepartoDAO(), new StubOperatoreDAO(),
                new StubTurnoDAO(), new StubRichiestaDAO(inRange));

        KpiRepartoDTO kpi = stubService.getKpiReparto(1, dal, al);

        assertEquals(1, kpi.getAssenzeFerie(), "Deve contare 1 ferie approvata");
        assertEquals(1, kpi.getAssenzePermessi(), "Deve contare 1 permesso approvato");
    }

    // ─── stub DAO interni ────────────────────────────────────────────────────

    private static class StubRepartoDAO implements RepartoDAO {
        @Override public Optional<Reparto> findById(Integer id) { return Optional.empty(); }
        @Override public List<Reparto> findAll() { return List.of(); }
        @Override public void save(Reparto e) {}
        @Override public void update(Reparto e) {}
        @Override public void delete(Integer id) {}
        @Override public Optional<Reparto> findByCodice(String c) { return Optional.empty(); }
        @Override public Optional<Reparto> findByCapoReparto(int id) { return Optional.empty(); }
    }

    private static class StubOperatoreDAO implements OperatoreDAO {
        @Override public Optional<Operatore> findById(Integer id) { return Optional.empty(); }
        @Override public List<Operatore> findAll() { return List.of(); }
        @Override public void save(Operatore e) {}
        @Override public void update(Operatore e) {}
        @Override public void delete(Integer id) {}
        @Override public List<Operatore> findByReparto(int id) { return List.of(); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) { return List.of(); }
        @Override public Optional<Operatore> findByMatricola(String m) { return Optional.empty(); }
    }

    private static class StubTurnoDAO implements TurnoDAO {
        @Override public Optional<Turno> findById(Integer id) { return Optional.empty(); }
        @Override public List<Turno> findAll() { return List.of(); }
        @Override public void save(Turno e) {}
        @Override public void update(Turno e) {}
        @Override public void delete(Integer id) {}
        @Override public List<Turno> findByOperatore(int id) { return List.of(); }
        @Override public List<Turno> findByRepartoEPeriodo(int id, LocalDate i, LocalDate f) { return List.of(); }
        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) { return List.of(); }
        @Override public int deleteByRepartoEPeriodo(int id, LocalDate i, LocalDate f) { return 0; }
    }

    private static class StubRichiestaDAO implements RichiestaDAO {
        private final LocalDate inRange;

        StubRichiestaDAO(LocalDate inRange) { this.inRange = inRange; }

        @Override
        public List<Richiesta> findAll() {
            RichiestaFerie ferie = new RichiestaFerie(1, 1, inRange,
                    StatoRichiesta.APPROVATA, "ferie",
                    inRange, inRange.plusDays(3));
            RichiestaPermesso permesso = new RichiestaPermesso(2, 1, inRange,
                    StatoRichiesta.APPROVATA, "permesso",
                    inRange, TipoPermesso.PERMESSO_ORE, 4);
            return List.of(ferie, permesso);
        }

        @Override public Optional<Richiesta> findById(Integer id) { return Optional.empty(); }
        @Override public void save(Richiesta e) {}
        @Override public void update(Richiesta e) {}
        @Override public void delete(Integer id) {}
        @Override public List<Richiesta> findByOperatore(int id) { return List.of(); }
        @Override public List<Richiesta> findByStato(StatoRichiesta s) { return List.of(); }
        @Override public List<Richiesta> findByRepartoInAttesa(int id) { return List.of(); }
        @Override public List<Richiesta> findScambiRicevutiInAttesa(int id) { return List.of(); }
        @Override public int countGiorniFerieApprovati(int id, int anno) { return 0; }
        @Override public boolean existsFerieCollegaSovrapposte(int r, int o, LocalDate i, LocalDate f) { return false; }
    }

    /**
     * Asserisce che il valore attuale sia maggiore o uguale al valore atteso.
     *
     * @param actual valore effettivo da confrontare
     * @param expected soglia minima ammessa
     */
    private void assertGreaterOrEqual(double actual, double expected) {
        assertTrue(actual >= expected, "Atteso >= " + expected + ", ma era " + actual);
    }

    /**
     * Asserisce che il valore attuale sia maggiore o uguale al valore atteso, con messaggio personalizzato.
     *
     * @param actual valore effettivo da confrontare
     * @param expected soglia minima ammessa
     * @param message messaggio di errore in caso di fallimento
     */
    private void assertGreaterOrEqual(double actual, double expected, String message) {
        assertTrue(actual >= expected, message);
    }

    /**
     * Asserisce che il valore attuale sia minore o uguale al valore atteso.
     *
     * @param actual valore effettivo da confrontare
     * @param expected soglia massima ammessa
     */
    private void assertLessOrEqual(double actual, double expected) {
        assertTrue(actual <= expected, "Atteso <= " + expected + ", ma era " + actual);
    }

    /**
     * Asserisce che il valore attuale sia minore o uguale al valore atteso, con messaggio personalizzato.
     *
     * @param actual valore effettivo da confrontare
     * @param expected soglia massima ammessa
     * @param message messaggio di errore in caso di fallimento
     */
    private void assertLessOrEqual(double actual, double expected, String message) {
        assertTrue(actual <= expected, message);
    }

    /**
     * Asserisce che il valore intero attuale sia maggiore o uguale al valore atteso, con messaggio personalizzato.
     *
     * @param actual valore intero effettivo da confrontare
     * @param expected soglia minima intera ammessa
     * @param message messaggio di errore in caso di fallimento
     */
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }
}
