package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaCoperturaMinima}, che controlla
 * che ogni fascia oraria del reparto sia coperta da almeno un operatore nell'applicazione HRP.
 * I test utilizzano uno stub in-memory di {@link TurnoDAO} per simulare la presenza o assenza
 * di turni nel reparto; non viene utilizzato alcun database reale.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
class RegolaCoperturaMinimaTest {

    /**
     * Verifica che la validazione restituisca OK per un turno MATTINO standard
     * in assenza di altri turni esistenti.
     */
    @Test
    void valida_shouldReturnOk() {
        RegolaCoperturaMinima regola = new RegolaCoperturaMinima();
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 10, 1);

        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
    }

    /**
     * Verifica che la validazione restituisca OK per qualsiasi turno quando
     * sono già presenti altri turni di tipo diverso nella stessa giornata.
     */
    @Test
    void valida_withAnyTurno_shouldReturnOk() {
        RegolaCoperturaMinima regola = new RegolaCoperturaMinima();
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 10, 1);
        List<Turno> turniEsistenti = List.of(
            new Turno(2, LocalDate.now(), TipoTurno.POMERIGGIO, 11, 1)
        );

        ValidationResult result = regola.valida(turno, turniEsistenti);
        assertTrue(result.isValido());
    }

    /**
     * Verifica che la validazione restituisca un errore quando si assegna un turno
     * RIPOSO che causerebbe la mancanza di copertura minima nel reparto, simulando
     * tramite uno stub {@link TurnoDAO} la presenza di un solo turno nel periodo.
     */
    @Test
    void valida_riposoCheRompeCopertura_shouldReturnError() {
        TurnoDAO turnoDAOStub = new TurnoDAO() {
            @Override public java.util.Optional<Turno> findById(Integer id) { return java.util.Optional.empty(); }
            @Override public List<Turno> findAll() { return List.of(); }
            @Override public void save(Turno entity) {}
            @Override public void update(Turno entity) {}
            @Override public void delete(Integer id) {}
            @Override public List<Turno> findByOperatore(int idOperatore) { return List.of(); }
            @Override public List<Turno> findByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) {
                return List.of(new Turno(2, inizio, TipoTurno.MATTINO, 99, idReparto));
            }
            @Override public List<Turno> findByOperatoreEPeriodo(int idOperatore, LocalDate inizio, LocalDate fine) {
                return List.of();
            }
            @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws it.unipmn.hrp.exception.DatabaseException { return 0; }
        };

        RegolaCoperturaMinima regola = new RegolaCoperturaMinima(turnoDAOStub);
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.RIPOSO, 10, 1);
        ValidationResult result = regola.valida(turno, List.of());

        assertFalse(result.isValido());
    }
}
