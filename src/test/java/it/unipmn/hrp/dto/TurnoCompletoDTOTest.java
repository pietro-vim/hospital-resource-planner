package it.unipmn.hrp.dto;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.TurnoCompletoDTO}.
 * Verifica il costruttore con tutti i parametri e i getter per data, tipo turno, reparto e ore.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("TurnoCompletoDTO – costruttore e accessori")
class TurnoCompletoDTOTest {

    @Test
    void testConstructorAndAccessors() {
        LocalDate d = LocalDate.of(2024,6,1);
        TurnoCompletoDTO t = new TurnoCompletoDTO(5, 11, d, TipoTurno.MATTINO, "Nome", "Cognome", "Rep");

        assertEquals(5, t.getIdTurno());
        assertEquals(11, t.getIdOperatore());
        assertEquals(d, t.getData());
        assertEquals(TipoTurno.MATTINO, t.getTipoTurno());
        assertEquals("Nome", t.getNomeOperatore());
        assertEquals("Cognome", t.getCognomeOperatore());
        assertEquals("Rep", t.getNomeReparto());

        t.setNomeOperatore("New");
        assertEquals("New", t.getNomeOperatore());
    }

    @Test
    void testRemainingSetters() {
        LocalDate d2 = LocalDate.of(2025, 1, 1);
        TurnoCompletoDTO t = new TurnoCompletoDTO(1, 2, LocalDate.now(), TipoTurno.NOTTE, "A", "B", "C");

        t.setIdTurno(99);
        assertEquals(99, t.getIdTurno());

        t.setIdOperatore(88);
        assertEquals(88, t.getIdOperatore());

        t.setData(d2);
        assertEquals(d2, t.getData());

        t.setTipoTurno(TipoTurno.POMERIGGIO);
        assertEquals(TipoTurno.POMERIGGIO, t.getTipoTurno());

        t.setCognomeOperatore("Rossi");
        assertEquals("Rossi", t.getCognomeOperatore());

        t.setNomeReparto("Cardiologia");
        assertEquals("Cardiologia", t.getNomeReparto());
    }
}
