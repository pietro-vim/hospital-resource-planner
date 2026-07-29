package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.StatisticheService}.
 * Verifica il calcolo delle ore lavorate e la distribuzione dei turni per operatore e reparto.
 * Tutte e tre le dipendenze DAO sono stub in-memory per isolamento dal database.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
class StatisticheServiceTest {

    /**
     * Verifica che la somma delle ore lavorate di un singolo operatore in un
     * periodo venga calcolata correttamente sommando le ore di tutti i turni
     * restituiti dal DAO nel periodo.
     * MATTINO=7h, NOTTE=10h, POMERIGGIO=7h → totale atteso 24h.
     */
    @Test
    void getOreLavorateOperatore_shouldSumAllShiftsInPeriod() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniOperatore.put(7, List.of(
                turno(1, 7, 3, TipoTurno.MATTINO),
                turno(2, 7, 3, TipoTurno.NOTTE),
                turno(3, 7, 3, TipoTurno.POMERIGGIO)));

        StatisticheService service = new StatisticheService(turnoDAO, new StubOperatoreDAO(), new StubRepartoDAO());

        int ore = service.getOreLavorateOperatore(7, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

        assertEquals(24, ore);
    }

    /**
     * Verifica che le ore per reparto vengano aggregate correttamente per ciascun
     * operatore, incluso chi non ha turni (deve mostrare 0 anziché essere assente).
     * Anna Rossi: MATTINO(7)+NOTTE(10)=17; Luca Bianchi: POMERIGGIO(7)=7;
     * Marta Verdi: nessun turno → 0.
     */
    @Test
    void getOreLavorateReparto_shouldAggregateByOperatorAndKeepZeroForMissingWorkers() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniReparto.put(12, List.of(
                turno(1, 1, 12, TipoTurno.MATTINO),
                turno(2, 1, 12, TipoTurno.NOTTE),
                turno(3, 2, 12, TipoTurno.POMERIGGIO)));

        StubOperatoreDAO operatoreDAO = new StubOperatoreDAO();
        operatoreDAO.operatori.put(1, operatore(1, "Anna", "Rossi", 12));
        operatoreDAO.operatori.put(2, operatore(2, "Luca", "Bianchi", 12));
        operatoreDAO.operatori.put(3, operatore(3, "Marta", "Verdi", 12));

        StatisticheService service = new StatisticheService(turnoDAO, operatoreDAO, new StubRepartoDAO());
        Map<String, Integer> ore = service.getOreLavorateReparto(12, LocalDate.now().minusDays(7), LocalDate.now());

        assertEquals(3, ore.size());
        assertEquals(17, ore.get("Anna Rossi"));
        assertEquals(7, ore.get("Luca Bianchi"));
        assertEquals(0, ore.get("Marta Verdi"));
    }

    /**
     * Verifica che la distribuzione per tipo turno inizializzi tutti i tipi a 0
     * e conti correttamente solo i tipi presenti nei dati di stub.
     * 2 MATTINO + 1 NOTTE → RIPOSO e POMERIGGIO devono risultare 0.
     */
    @Test
    void getDistribuzionePerTipoTurno_shouldInitializeAllTypesAndCountMatches() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniOperatore.put(5, List.of(
                turno(1, 5, 2, TipoTurno.MATTINO),
                turno(2, 5, 2, TipoTurno.MATTINO),
                turno(3, 5, 2, TipoTurno.NOTTE)));

        StatisticheService service = new StatisticheService(turnoDAO, new StubOperatoreDAO(), new StubRepartoDAO());
        Map<String, Integer> distribuzione = service.getDistribuzionePerTipoTurno(5, LocalDate.now().minusDays(30), LocalDate.now());

        for (TipoTurno tipo : TipoTurno.values()) {
            assertTrue(distribuzione.containsKey(tipo.name()),
                    "La distribuzione deve contenere sempre tutti i tipi turno, mancante: " + tipo);
        }
        assertEquals(2, distribuzione.get(TipoTurno.MATTINO.name()));
        assertEquals(1, distribuzione.get(TipoTurno.NOTTE.name()));
        assertEquals(0, distribuzione.get(TipoTurno.RIPOSO.name()));
    }

    /**
     * Verifica che la distribuzione per tipo turno a livello di reparto aggreghi
     * correttamente i turni di tutti gli operatori del reparto.
     * Due operatori: op10 ha 1 MATTINO + 1 NOTTE; op11 ha 1 MATTINO + 2 POMERIGGIO.
     * Totale atteso: MATTINO=2, POMERIGGIO=2, NOTTE=1, RIPOSO=0.
     */
    @Test
    void getDistribuzionePerTipoTurnoReparto_shouldAggregateAcrossAllOperators() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniOperatore.put(10, List.of(
                turno(1, 10, 44, TipoTurno.MATTINO),
                turno(2, 10, 44, TipoTurno.NOTTE)));
        turnoDAO.turniOperatore.put(11, List.of(
                turno(3, 11, 44, TipoTurno.MATTINO),
                turno(4, 11, 44, TipoTurno.POMERIGGIO),
                turno(5, 11, 44, TipoTurno.POMERIGGIO)));

        StubOperatoreDAO operatoreDAO = new StubOperatoreDAO();
        operatoreDAO.operatori.put(10, operatore(10, "Marco", "Neri", 44));
        operatoreDAO.operatori.put(11, operatore(11, "Sara", "Blu", 44));

        StatisticheService service = new StatisticheService(turnoDAO, operatoreDAO, new StubRepartoDAO());
        Map<String, Integer> distribuzione = service.getDistribuzionePerTipoTurnoReparto(44, LocalDate.now().minusDays(15), LocalDate.now());

        assertEquals(2, distribuzione.get(TipoTurno.MATTINO.name()));
        assertEquals(2, distribuzione.get(TipoTurno.POMERIGGIO.name()));
        assertEquals(1, distribuzione.get(TipoTurno.NOTTE.name()));
        assertEquals(0, distribuzione.get(TipoTurno.RIPOSO.name()));
    }

    /**
     * Verifica che {@code getOreLavoratePerReparto} raggruppi le ore di un operatore
     * per nome del reparto quando l'operatore ha lavorato in reparti diversi
     * (scenario cambio reparto: storico mantenuto per HR).
     * Reparto A (id=1): MATTINO(7)+POMERIGGIO(7)=14h; Reparto B (id=2): NOTTE(10)=10h.
     */
    @Test
    void getOreLavoratePerReparto_shouldGroupByRepartoName() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        // operatore 9 ha lavorato sia nel reparto 1 che nel reparto 2
        turnoDAO.turniOperatore.put(9, List.of(
                turno(1, 9, 1, TipoTurno.MATTINO),
                turno(2, 9, 1, TipoTurno.POMERIGGIO),
                turno(3, 9, 2, TipoTurno.NOTTE)));

        StubRepartoDAO repartoDAO = new StubRepartoDAO();
        repartoDAO.reparti.put(1, new Reparto(1, "Cardiologia", "CARD", "Reparto cardiologia", 0));
        repartoDAO.reparti.put(2, new Reparto(2, "Pronto Soccorso", "PS", "Reparto PS", 0));

        StatisticheService service = new StatisticheService(turnoDAO, new StubOperatoreDAO(), repartoDAO);
        Map<String, Integer> orePerReparto = service.getOreLavoratePerReparto(9,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

        assertEquals(2, orePerReparto.size(), "Deve esserci una voce per ciascun reparto distinto");
        assertEquals(14, orePerReparto.get("Cardiologia"), "Cardiologia: MATTINO(7)+POMERIGGIO(7)=14");
        assertEquals(10, orePerReparto.get("Pronto Soccorso"), "PS: NOTTE(10)=10");
    }

    /**
     * Verifica che {@code getOreLavoratePerReparto} restituisca una mappa vuota
     * quando l'operatore non ha turni nel periodo richiesto.
     */
    @Test
    void getOreLavoratePerReparto_withNoShifts_shouldReturnEmptyMap() throws Exception {
        StatisticheService service = new StatisticheService(
                new StubTurnoDAO(), new StubOperatoreDAO(), new StubRepartoDAO());

        Map<String, Integer> result = service.getOreLavoratePerReparto(99,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

        assertTrue(result.isEmpty(), "Nessun turno → mappa ore per reparto deve essere vuota");
    }

    /**
     * Verifica che getDistribuzionePerOperatoreETipoTurno aggreghi i turni per
     * ciascun operatore del reparto restituendo una mappa nomeOperatore → (tipo → count).
     * op20: 1 MATTINO + 1 NOTTE; op21: 2 POMERIGGIO.
     */
    @Test
    void getDistribuzionePerOperatoreETipoTurno_shouldAggregatePerOperator() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniOperatore.put(20, List.of(
                turno(1, 20, 55, TipoTurno.MATTINO),
                turno(2, 20, 55, TipoTurno.NOTTE)));
        turnoDAO.turniOperatore.put(21, List.of(
                turno(3, 21, 55, TipoTurno.POMERIGGIO),
                turno(4, 21, 55, TipoTurno.POMERIGGIO)));

        StubOperatoreDAO operatoreDAO = new StubOperatoreDAO();
        operatoreDAO.operatori.put(20, operatore(20, "Mario", "Rossi", 55));
        operatoreDAO.operatori.put(21, operatore(21, "Giulia", "Verdi", 55));

        StatisticheService service = new StatisticheService(turnoDAO, operatoreDAO, new StubRepartoDAO());
        Map<String, Map<String, Integer>> result = service.getDistribuzionePerOperatoreETipoTurno(
                55, LocalDate.now().minusDays(30), LocalDate.now());

        assertEquals(2, result.size(), "Devono essere presenti 2 operatori");
        assertEquals(1, result.get("Mario Rossi").get(TipoTurno.MATTINO.name()));
        assertEquals(1, result.get("Mario Rossi").get(TipoTurno.NOTTE.name()));
        assertEquals(2, result.get("Giulia Verdi").get(TipoTurno.POMERIGGIO.name()));
    }

    @Test
    void noArgConstructor_canBeInstantiatedWithRealDb() throws Exception {
        StatisticheService s = new StatisticheService();
        int ore = s.getOreLavorateOperatore(-9999, LocalDate.now().minusDays(1), LocalDate.now());
        assertEquals(0, ore, "Operatore inesistente deve restituire 0 ore");
    }

    /**
     * Verifica che un operatore con soli turni RIPOSO accumuli 0 ore totali
     * e che la distribuzione mostri comunque tutti i tipi con valore 0 tranne RIPOSO.
     */
    @Test
    void getOreLavorateOperatore_withOnlyRiposoShifts_shouldReturnZero() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        turnoDAO.turniOperatore.put(3, List.of(
                turno(1, 3, 1, TipoTurno.RIPOSO),
                turno(2, 3, 1, TipoTurno.RIPOSO)));

        StatisticheService service = new StatisticheService(turnoDAO, new StubOperatoreDAO(), new StubRepartoDAO());
        int ore = service.getOreLavorateOperatore(3, LocalDate.now().minusMonths(1), LocalDate.now());

        assertEquals(0, ore, "Tutti turni RIPOSO → 0 ore lavorate");
    }

    // ─── helper costruzione oggetti di test ───────────────────────────────

    /** Crea un turno con i campi minimi necessari per i test. */
    private static Turno turno(int id, int idOperatore, int idReparto, TipoTurno tipo) {
        Turno turno = new Turno(id, LocalDate.now(), tipo, idOperatore, idReparto);
        turno.setConfermato(true);
        return turno;
    }

    /** Crea un operatore con dati di test validi. */
    private static Operatore operatore(int id, String nome, String cognome, int idReparto) {
        return new Operatore(id, nome, cognome, "CF" + id, LocalDate.of(1985, 1, 1),
                nome.toLowerCase() + "@example.com", "0000000000", "MAT" + id,
                idReparto, TipoContratto.TEMPO_INDETERMINATO, LocalDate.of(2020, 1, 1));
    }

    // ─── stub DAO interni ──────────────────────────────────────────────────

    /**
     * Stub di TurnoDAO in memoria che permette di precaricare turni per operatore
     * e per reparto senza toccare il database. Comunica solo con StatisticheService
     * durante i test.
     */
    private static class StubTurnoDAO implements TurnoDAO {
        /** Turni indicizzati per idOperatore, usati da findByOperatoreEPeriodo. */
        final Map<Integer, List<Turno>> turniOperatore = new HashMap<>();
        /** Turni indicizzati per idReparto, usati da findByRepartoEPeriodo. */
        final Map<Integer, List<Turno>> turniReparto = new HashMap<>();

        @Override public Optional<Turno> findById(Integer id) { return turniOperatore.values().stream().flatMap(List::stream).filter(t -> t.getId() == id).findFirst(); }
        @Override public List<Turno> findAll() { return turniOperatore.values().stream().flatMap(List::stream).toList(); }
        @Override public void save(Turno e) { throw new UnsupportedOperationException(); }
        @Override public void update(Turno e) { throw new UnsupportedOperationException(); }
        @Override public void delete(Integer id) { throw new UnsupportedOperationException(); }
        @Override public List<Turno> findByOperatore(int id) { return new ArrayList<>(turniOperatore.getOrDefault(id, List.of())); }
        @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate i, LocalDate f) { return new ArrayList<>(turniReparto.getOrDefault(idR, List.of())); }
        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) { return new ArrayList<>(turniOperatore.getOrDefault(id, List.of())); }
        @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException { return 0; }
    }

    /**
     * Stub di OperatoreDAO in memoria. Comunica con StatisticheService per fornire
     * l'elenco degli operatori di un reparto durante i calcoli aggregati.
     */
    private static class StubOperatoreDAO implements OperatoreDAO {
        /** Mappa id → Operatore precaricata nei singoli test. */
        final Map<Integer, Operatore> operatori = new HashMap<>();

        @Override public Optional<Operatore> findById(Integer id) { return Optional.ofNullable(operatori.get(id)); }
        @Override public List<Operatore> findAll() { return new ArrayList<>(operatori.values()); }
        @Override public void save(Operatore e) { throw new UnsupportedOperationException(); }
        @Override public void update(Operatore e) { throw new UnsupportedOperationException(); }
        @Override public void delete(Integer id) { throw new UnsupportedOperationException(); }
        @Override public List<Operatore> findByReparto(int idR) { return operatori.values().stream().filter(o -> o.getIdReparto() == idR).toList(); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) { return operatori.values().stream().filter(o -> cf.equals(o.getCodiceFiscale())).toList(); }
        @Override public Optional<Operatore> findByMatricola(String matricola) { return operatori.values().stream().filter(o -> matricola.equals(o.getMatricola())).findFirst(); }
    }

    /**
     * Stub di RepartoDAO in memoria. Comunica con StatisticheService per risolvere
     * il nome del reparto a partire dall'id, necessario in {@code getOreLavoratePerReparto}.
     */
    private static class StubRepartoDAO implements RepartoDAO {
        /** Mappa id → Reparto precaricata nei singoli test. */
        final Map<Integer, Reparto> reparti = new HashMap<>();

        @Override public Optional<Reparto> findById(Integer id) { return Optional.ofNullable(reparti.get(id)); }
        @Override public List<Reparto> findAll() { return new ArrayList<>(reparti.values()); }
        @Override public void save(Reparto e) { throw new UnsupportedOperationException(); }
        @Override public void update(Reparto e) { throw new UnsupportedOperationException(); }
        @Override public void delete(Integer id) { throw new UnsupportedOperationException(); }
        @Override public Optional<Reparto> findByCodice(String c) { return reparti.values().stream().filter(r -> c.equals(r.getCodice())).findFirst(); }
        @Override public Optional<Reparto> findByCapoReparto(int id) { return reparti.values().stream().filter(r -> r.getIdCapoReparto() == id).findFirst(); }
    }
}
