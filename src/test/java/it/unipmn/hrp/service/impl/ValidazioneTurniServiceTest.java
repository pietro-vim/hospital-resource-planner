                                                                                                                                                                package it.unipmn.hrp.service.impl;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import java.rmi.RemoteException;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Turno;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.ValidazioneTurniService}.
 * Verifica che la validazione di un turno ritorni un risultato non nullo e che i casi
 * di turno non valido lancino l'eccezione {@link it.unipmn.hrp.exception.ValidazioneTurnoException}.
 *
 * @author Pietro Mezzatesta
 */
class ValidazioneTurniServiceTest {

    @Test
    void validaTurno_shouldReturnResult() throws RemoteException {
        ValidazioneTurniService service = new ValidazioneTurniService();
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 10, 1);

        assertDoesNotThrow(() -> service.validaTurno(turno));
    }

    @Test
    void validaTurnoOThrow_shouldThrowIfInvalid() throws RemoteException {
        ValidazioneTurniService service = new ValidazioneTurniService();
        Turno turno = new Turno(1, LocalDate.now(), TipoTurno.MATTINO, 10, 1);

        ValidazioneTurnoException ex =
                assertThrows(ValidazioneTurnoException.class, () -> service.validaTurnoOThrow(turno));
        assertNotNull(ex);
    }

    @Test
    void packagePrivateConstructor_withRealDeps_createsService() throws Exception {
        it.unipmn.hrp.dao.impl.TurnoDAOImpl turnoDAO = new it.unipmn.hrp.dao.impl.TurnoDAOImpl();
        it.unipmn.hrp.validation.ValidatoreTurni validatore = new it.unipmn.hrp.validation.ValidatoreTurni();
        ValidazioneTurniService service = new ValidazioneTurniService(turnoDAO, validatore);
        assertNotNull(service);
    }
}