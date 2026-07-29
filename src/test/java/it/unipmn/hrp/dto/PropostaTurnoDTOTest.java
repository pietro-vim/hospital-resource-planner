package it.unipmn.hrp.dto;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.PropostaTurnoDTO}.
 * Verifica il costruttore con tutti i parametri e i metodi getter e setter.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("PropostaTurnoDTO – costruttore, getter e setter")
class PropostaTurnoDTOTest {

    @Test
    void testConstructorAndAccessors() {
        LocalDate d = LocalDate.of(2024, 1, 1);
        PropostaTurnoDTO p = new PropostaTurnoDTO(d, TipoTurno.MATTINO, 12, "Mario", 3, "Reparto", 98.5);

        assertEquals(d, p.getData());
        assertEquals(TipoTurno.MATTINO, p.getTipo());
        assertEquals(12, p.getIdOperatore());
        assertEquals("Mario", p.getNomeOperatore());
        assertEquals(3, p.getIdReparto());
        assertEquals("Reparto", p.getNomeReparto());
        assertEquals(98.5, p.getPunteggio());

        p.setMotivazione("Preferenza");
        assertEquals("Preferenza", p.getMotivazione());
    }

    @Test
    void testNullDataAndNegativeIds() {
        PropostaTurnoDTO p = new PropostaTurnoDTO();
        p.setData(null);
        p.setIdOperatore(-1);
        p.setIdReparto(-5);

        assertNull(p.getData());
        assertEquals(-1, p.getIdOperatore());
        assertEquals(-5, p.getIdReparto());
    }

    @Test
    void testRemainingSetters() {
        PropostaTurnoDTO p = new PropostaTurnoDTO();
        p.setTipo(TipoTurno.NOTTE);
        p.setNomeOperatore("Bianchi");
        p.setNomeReparto("Pronto Soccorso");
        p.setPunteggio(75.0);

        assertEquals(TipoTurno.NOTTE, p.getTipo());
        assertEquals("Bianchi", p.getNomeOperatore());
        assertEquals("Pronto Soccorso", p.getNomeReparto());
        assertEquals(75.0, p.getPunteggio());
    }
}
