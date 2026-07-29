package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Test della classe {@link RichiestaScambio}.
 * Verifica costruttore, accessor dei turni coinvolti nello scambio e il flag
 * di accettazione da parte del destinatario.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("RichiestaScambio - constructor, flags and setters")
class RichiestaScambioTest {

    /**
     * Verifica che il costruttore completo imposti idTurnoProponente, idTurnoDesiderato
     * e idOperatoreDesiderato, e che il flag {@code accettataDestinatario} parta a {@code false}
     * e possa essere impostato a {@code true}.
     */
    @Test
    void testConstructorAndAccessors() {
        RichiestaScambio r = new RichiestaScambio(1, 2, LocalDate.of(2024,1,1), StatoRichiesta.IN_ATTESA, "note", 10, 20, 30);

        assertEquals(10, r.getIdTurnoProponente());
        assertEquals(20, r.getIdTurnoDesiderato());
        assertEquals(30, r.getIdOperatoreDesiderato());
        assertFalse(r.isAccettataDestinatario());

        r.setAccettataDestinatario(true);
        assertTrue(r.isAccettataDestinatario());
    }

    /**
     * Verifica che {@code setIdTurnoProponente()} aggiorni correttamente il campo
     * e che il getter restituisca il valore impostato.
     */
    @Test
    void testSetIdTurnoProponenteBehavior() {
        RichiestaScambio r = new RichiestaScambio();
        r.setIdTurnoProponente(77);
        assertEquals(77, r.getIdTurnoProponente(), "setIdTurnoProponente should set the proponente id");
    }

    /**
     * Verifica che i setter {@code setIdTurnoDesiderato()} e {@code setIdOperatoreDesiderato()}
     * aggiornino i rispettivi campi e che i getter restituiscano i valori corretti.
     */
    @Test
    void testRemainingSetters() {
        RichiestaScambio r = new RichiestaScambio();
        r.setIdTurnoDesiderato(55);
        r.setIdOperatoreDesiderato(66);

        assertEquals(55, r.getIdTurnoDesiderato());
        assertEquals(66, r.getIdOperatoreDesiderato());
    }
}
