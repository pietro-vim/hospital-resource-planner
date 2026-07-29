package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Test della classe {@link PreferenzaTurno}.
 * Verifica il costruttore con argomenti, i valori predefiniti e i setter dell'entità
 * che rappresenta la preferenza di turno di un operatore.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("PreferenzaTurno - defaults and accessors")
class PreferenzaTurnoTest {

    /**
     * Verifica che il costruttore imposti correttamente id operatore, giorno della settimana
     * e tipo turno, e che il peso predefinito sia 1.
     */
    @Test
    void testDefaultPesoAndConstructor() {
        PreferenzaTurno p = new PreferenzaTurno(5, 3, TipoTurno.NOTTE);

        assertEquals(1, p.getPeso(), "Default peso should be 1");
        assertEquals(5, p.getIdOperatore());
        assertEquals(3, p.getGiornoSettimana());
        assertEquals(TipoTurno.NOTTE, p.getTipoTurno());
    }

    /**
     * Verifica che il setter {@code setPeso()} aggiorni correttamente il campo peso.
     */
    @Test
    void testSetters() {
        PreferenzaTurno p = new PreferenzaTurno();
        p.setPeso(10);
        assertEquals(10, p.getPeso());
    }
}
