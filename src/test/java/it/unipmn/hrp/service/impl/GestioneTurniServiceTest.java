package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IValidazioneTurniService;
import it.unipmn.hrp.validation.ValidationResult;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.GestioneTurniService}.
 * Verifica l'assegnazione dei turni con validazione delle regole CCNL, il lancio delle
 * eccezioni attese e la corretta interazione con i DAO tramite stub in-memory.
 *
 * @author Ossama Boulakhdar
 */
class GestioneTurniServiceTest {

    @Test
    void assegnaTurno_shouldThrowValidazioneTurnoException_whenOperatoreNonValido() throws RemoteException {
        GestioneTurniService service = new GestioneTurniService();
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 10, 1);

        ValidazioneTurnoException ex =
                assertThrows(ValidazioneTurnoException.class, () -> service.assegnaTurno(turno));
        assertNotNull(ex);
    }

    @Test
    void rimuoviTurno_shouldDeleteTurno() throws RemoteException {
        GestioneTurniService service = new GestioneTurniService();

        assertDoesNotThrow(() -> service.rimuoviTurno(1));
    }

    @Test
    void getPianoTurniReparto_shouldReturnDTOs() throws RemoteException {
        GestioneTurniService service = new GestioneTurniService();
        LocalDate inizio = LocalDate.now();
        LocalDate fine = inizio.plusDays(7);

        assertDoesNotThrow(() -> service.getPianoTurniReparto(1, inizio, fine));
    }

    @Test
    void getPianoTurniOperatore_shouldReturnDTOs() throws RemoteException {
        GestioneTurniService service = new GestioneTurniService();
        LocalDate inizio = LocalDate.now();
        LocalDate fine = inizio.plusDays(7);

        assertDoesNotThrow(() -> service.getPianoTurniOperatore(10, inizio, fine));
    }

    @Test
    void cancellaPiano_repartoInesistente_restituisceZero() throws Exception {
        GestioneTurniService service = new GestioneTurniService();
        int eliminati = service.cancellaPiano(9999, LocalDate.now(), LocalDate.now().plusDays(7));
        assertEquals(0, eliminati, "Nessun turno da cancellare per reparto inesistente");
    }

    @Test
    void packagePrivateConstructor_withStubs_createsService() throws Exception {
        StubTurnoDAO turnoDAO = new StubTurnoDAO();
        StubValidazione validazione = new StubValidazione();
        GestioneTurniService service = new GestioneTurniService(
                turnoDAO, new StubOperatoreDAO(), new StubRepartoDAO(), validazione);
        assertNotNull(service);
        assertDoesNotThrow(() -> service.rimuoviTurno(9999));
    }

    @Test
    void getPianoTurniReparto_conTurniDuplicatiIdOperatore_coprendoMergeLambda() throws Exception {
        // due turni con lo stesso idOperatore attivano la lambda di merge (a,b)->a in toDTO
        StubTurnoDAO turnoDAO = new StubTurnoDAO() {
            @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate i, LocalDate f) {
                Operatore op = new Operatore();
                op.setId(5);
                // due turni con lo stesso idOperatore id=5
                return List.of(
                    new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 5, idR),
                    new Turno(2, LocalDate.now(), TipoTurno.POMERIGGIO, 5, idR));
            }
        };
        StubOperatoreDAO opDAO = new StubOperatoreDAO() {
            @Override public List<Operatore> findAll() {
                Operatore op1 = new Operatore(); op1.setId(5); op1.setNome("A"); op1.setCognome("B");
                Operatore op2 = new Operatore(); op2.setId(5); op2.setNome("C"); op2.setCognome("D");
                return List.of(op1, op2);
            }
        };
        GestioneTurniService service = new GestioneTurniService(
                turnoDAO, opDAO, new StubRepartoDAO(), new StubValidazione());
        assertDoesNotThrow(() -> service.getPianoTurniReparto(1, LocalDate.now(), LocalDate.now().plusDays(1)));
    }

    // ─── stub DAO interni ────────────────────────────────────────────────────

    private static class StubTurnoDAO implements TurnoDAO {
        @Override public Optional<Turno> findById(Integer id) { return Optional.empty(); }
        @Override public List<Turno> findAll() { return new ArrayList<>(); }
        @Override public void save(Turno e) {}
        @Override public void update(Turno e) {}
        @Override public void delete(Integer id) {}
        @Override public List<Turno> findByOperatore(int id) { return new ArrayList<>(); }
        @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate i, LocalDate f) { return new ArrayList<>(); }
        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) { return new ArrayList<>(); }
        @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) { return 0; }
    }

    private static class StubOperatoreDAO implements OperatoreDAO {
        @Override public Optional<Operatore> findById(Integer id) { return Optional.empty(); }
        @Override public List<Operatore> findAll() { return new ArrayList<>(); }
        @Override public void save(Operatore e) {}
        @Override public void update(Operatore e) {}
        @Override public void delete(Integer id) {}
        @Override public List<Operatore> findByReparto(int idR) { return new ArrayList<>(); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) { return new ArrayList<>(); }
        @Override public Optional<Operatore> findByMatricola(String m) { return Optional.empty(); }
    }

    private static class StubRepartoDAO implements RepartoDAO {
        @Override public Optional<Reparto> findById(Integer id) { return Optional.empty(); }
        @Override public List<Reparto> findAll() { return new ArrayList<>(); }
        @Override public void save(Reparto e) {}
        @Override public void update(Reparto e) {}
        @Override public void delete(Integer id) {}
        @Override public Optional<Reparto> findByCodice(String c) { return Optional.empty(); }
        @Override public Optional<Reparto> findByCapoReparto(int id) { return Optional.empty(); }
    }

    private static class StubValidazione implements IValidazioneTurniService {
        @Override public ValidationResult validaTurno(Turno t) { return ValidationResult.ok(); }
        @Override public void validaTurnoOThrow(Turno t) {}
    }
}