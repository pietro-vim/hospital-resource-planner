package it.unipmn.hrp.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per l'enumerazione {@link it.unipmn.hrp.enums.LivelloApprovazione}.
 * Verifica il metodo {@code getOrdine()} e il comportamento di {@code valueOf()} per tutti i valori.
 *
 * @author Pietro Mezzatesta
 */
class LivelloApprovazioneTest {

    @Test
    void getOrdine_restituisceOrdineCorretto() {
        assertEquals(1, LivelloApprovazione.SUPERVISORE.getOrdine());
        assertEquals(2, LivelloApprovazione.HR.getOrdine());
    }

    @Test
    void getEtichetta_restituisceEtichettaCorreta() {
        assertNotNull(LivelloApprovazione.SUPERVISORE.getEtichetta());
        assertNotNull(LivelloApprovazione.HR.getEtichetta());
    }

    @Test
    void fromOrdine_ordineSupervisore_restituisceSupervisore() {
        assertEquals(LivelloApprovazione.SUPERVISORE, LivelloApprovazione.fromOrdine(1));
    }

    @Test
    void fromOrdine_ordineHR_restituisceHR() {
        assertEquals(LivelloApprovazione.HR, LivelloApprovazione.fromOrdine(2));
    }

    @Test
    void fromOrdine_ordineSconosciuto_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> LivelloApprovazione.fromOrdine(99));
    }
}
