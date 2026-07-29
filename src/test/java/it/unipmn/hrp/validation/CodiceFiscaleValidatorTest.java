package it.unipmn.hrp.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.util.CodiceFiscaleValidator;

/**
 * Verifica il comportamento della classe {@link CodiceFiscaleValidator}, che convalida
 * i codici fiscali italiani nell'applicazione HRP. I test coprono formati validi, stringhe
 * nulle, vuote, con caratteri non ammessi, lunghezze errate e caratteri minuscoli.
 * Non viene utilizzato alcun database: la validazione avviene interamente in memoria.
 *
 * @author Pietro Mezzatesta
 */
class CodiceFiscaleValidatorTest {

    /**
     * Verifica che un codice fiscale nel formato corretto venga riconosciuto come valido.
     */
    @Test
    void validate_withValidCodiceFiscale_shouldReturnTrue() {
        assertTrue(CodiceFiscaleValidator.isValido("RSSMRA80A01F205X"));
    }

    /**
     * Verifica che un valore {@code null} venga riconosciuto come non valido.
     */
    @Test
    void validate_withNull_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido(null));
    }

    /**
     * Verifica che una stringa vuota venga riconosciuta come non valida.
     */
    @Test
    void validate_withEmptyString_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido(""));
    }

    /**
     * Verifica che una stringa composta solo da spazi venga riconosciuta come non valida.
     */
    @Test
    void validate_withBlankString_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("   "));
    }

    /**
     * Verifica che un codice fiscale troppo corto (meno di 16 caratteri) venga
     * riconosciuto come non valido.
     */
    @Test
    void validate_withTooShort_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("RSSMRA80"));
    }

    /**
     * Verifica che un codice fiscale troppo lungo (più di 16 caratteri) venga
     * riconosciuto come non valido.
     */
    @Test
    void validate_withTooLong_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("RSSMRA80A01F205X123"));
    }

    /**
     * Verifica che un codice fiscale contenente caratteri non ammessi (es. {@code !})
     * venga riconosciuto come non valido.
     */
    @Test
    void validate_withInvalidCharacters_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("RSSMRA80A01F205!"));
    }

    /**
     * Verifica che un codice fiscale in lettere minuscole venga riconosciuto come non valido.
     */
    @Test
    void validate_withLowercase_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("rssmra80a01f205x"));
    }

    /**
     * Verifica che una stringa composta solo da cifre (formato non valido per il codice fiscale)
     * venga riconosciuta come non valida.
     */
    @Test
    void validate_withInvalidFormat_shouldReturnFalse() {
        assertFalse(CodiceFiscaleValidator.isValido("1234567890123456"));
    }

    /**
     * Verifica che un secondo codice fiscale nel formato corretto venga riconosciuto come valido.
     */
    @Test
    void validate_withValidCodiceFiscale2_shouldReturnTrue() {
        assertTrue(CodiceFiscaleValidator.isValido("VRDGPP70M15H501Z"));
    }
}
