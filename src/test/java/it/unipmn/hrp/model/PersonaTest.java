package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test della classe {@link Persona}.
 * Verifica che il metodo {@code getNomeCompleto()} restituisca la concatenazione corretta
 * di nome e cognome e che {@code toString()} includa i dati principali dell'entità.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("Persona - fullname and toString")
class PersonaTest {

    /**
     * Verifica che {@code getNomeCompleto()} restituisca "Mario Rossi" e che
     * {@code toString()} contenga sia il nome completo sia il codice fiscale.
     */
    @Test
    void testGetNomeCompletoAndToString() {
        Persona p = new Persona(5, "Mario", "Rossi", "CF", LocalDate.of(1990,1,1), "email", "phone");

        assertEquals("Mario Rossi", p.getNomeCompleto());
        assertTrue(p.toString().contains("Mario Rossi"));
        assertTrue(p.toString().contains("CF"));
    }
}
