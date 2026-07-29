package it.unipmn.hrp.validation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per {@link it.unipmn.hrp.validation.ValidationResult}.
 * Verifica i metodi factory {@code ok()} e {@code fail()}, i getter e il metodo {@code toString()}.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("ValidationResult – metodi factory e toString")
class ValidationResultTest {

    @Test
    @DisplayName("ok() is valid and toString returns 'OK'")
    void ok_isValido_toStringOK() {
        ValidationResult result = ValidationResult.ok();
        assertTrue(result.isValido());
        assertEquals("OK", result.toString());
    }

    @Test
    @DisplayName("errore() is not valid and toString contains message")
    void errore_nonValido_toStringContainsMessage() {
        ValidationResult result = ValidationResult.errore("Turno non valido");
        assertFalse(result.isValido());
        assertTrue(result.toString().contains("Turno non valido"));
    }

    @Test
    @DisplayName("avviso() is valid and getMessaggi contains [AVVISO] prefix")
    void avviso_valido_messaggioConPrefisso() {
        ValidationResult result = ValidationResult.avviso("Riposo insufficiente");
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().get(0).contains("[AVVISO]"));
    }

    @Test
    @DisplayName("combina() aggregates validity and messages from multiple results")
    void combina_mescolaRisultati() {
        ValidationResult combined = ValidationResult.combina(List.of(
                ValidationResult.ok(),
                ValidationResult.errore("Errore 1")));
        assertFalse(combined.isValido());
        assertEquals(1, combined.getMessaggi().size());
    }
}
