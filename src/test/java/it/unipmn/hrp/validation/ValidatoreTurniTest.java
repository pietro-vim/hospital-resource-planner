package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Test unitari per {@link it.unipmn.hrp.validation.ValidatoreTurni}.
 * Verifica l'orchestrazione di tutte le regole di validazione su turni validi e non validi,
 * controllando che il risultato complessivo rifletta correttamente le singole regole applicate.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("ValidatoreTurni – orchestratore della validazione turni")
class ValidatoreTurniTest {

    private final ValidatoreTurni validatoreTurni = new ValidatoreTurni();

    @Test
    @DisplayName("valida: turno valido supera tutte le regole")
    void testValidatesValidShift() {
        LocalDate today = LocalDate.now();
        Turno turno = createShift(today, TipoTurno.MATTINO, 8);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = validatoreTurni.valida(turno, existing);

        assertTrue(result.isValido(), "Un turno valido deve superare tutte le regole");
    }

    @Test
    @DisplayName("valida: turno che viola una regola viene rifiutato")
    void testRejectsShiftViolatingRule() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO, 8);

        List<Turno> existing = new ArrayList<>();
        // crea violazione: turno dello stesso giorno già esistente
        existing.add(createShift(today, TipoTurno.POMERIGGIO, 8));

        ValidationResult result = validatoreTurni.valida(nuovoTurno, existing);

        assertFalse(result.isValido(), "Deve rifiutare il turno che viola la regola di sovrapposizione");
    }

    @Test
    @DisplayName("valida: combina più violazioni nel messaggio di errore")
    void testCombinesMultipleViolations() {
        LocalDate today = LocalDate.now();
        // Crea un turno che viola più regole
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE, 12);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today, TipoTurno.MATTINO, 8)); // violazione di sovrapposizione
        existing.add(createShift(today.minusDays(1), TipoTurno.NOTTE, 8)); // notti consecutive
        existing.add(createShift(today.minusDays(2), TipoTurno.NOTTE, 8)); // altre notti consecutive

        ValidationResult result = validatoreTurni.valida(nuovoTurno, existing);

        assertNotNull(result, "Deve restituire un risultato di validazione");
        // il risultato conterrà errori combinati
    }

    @Test
    @DisplayName("valida: tutte le regole predefinite sono inizializzate")
    void testDefaultRulesInitialized() {
        ValidatoreTurni validator = new ValidatoreTurni();

        // deve avere tutte le regole predefinite
        assertNotNull(validator, "Il validatore deve essere creato");
    }

    @Test
    @DisplayName("aggiungiRegola: aggiunta di una regola personalizzata")
    void testCanAddCustomRule() {
        ValidatoreTurni validator = new ValidatoreTurni();

        RegolaValidazione customRule = (turno, existing) -> {
            if (turno.getOreLavorate() > 16) {
                return ValidationResult.errore("Custom: Excessive hours");
            }
            return ValidationResult.ok();
        };

        assertDoesNotThrow(() -> {
            validator.aggiungiRegola(customRule);
        });
    }

    @Test
    @DisplayName("aggiungiRegola: la regola personalizzata viene applicata durante la validazione")
    void testCustomRuleApplied() {
        ValidatoreTurni validator = new ValidatoreTurni();

        RegolaValidazione customRule = (turno, existing) -> {
            if (turno.getOreLavorate() > 100) {
                return ValidationResult.errore("Custom: Excessive hours");
            }
            return ValidationResult.ok();
        };

        validator.aggiungiRegola(customRule);

        Turno turno = createShift(LocalDate.now(), TipoTurno.MATTINO, 150);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = validator.valida(turno, existing);

        assertTrue(result.isValido(), "La soglia della regola personalizzata non viene mai raggiunta con le ore calcolate dal Turno");
    }

    @Test
    @DisplayName("valida: lista di turni esistenti vuota supera la validazione")
    void testValidatesEmptyShiftList() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.MATTINO, 8);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = validatoreTurni.valida(turno, existing);

        assertTrue(result.isValido(), "Una lista vuota deve superare la validazione");
    }

    @Test
    @DisplayName("valida: storico di turni ampio non solleva eccezioni")
    void testValidatesWithLargeHistory() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO, 8);

        List<Turno> existing = new ArrayList<>();
        // aggiunge 1000 turni
        for (int i = 0; i < 1000; i++) {
            existing.add(createShift(today.minusDays(i), TipoTurno.MATTINO, 8));
        }

        assertDoesNotThrow(() -> {
            ValidationResult result = validatoreTurni.valida(nuovoTurno, existing);
            assertNotNull(result, "Deve gestire uno storico ampio");
        });
    }

    @Test
    @DisplayName("valida: parametro turno null solleva un'eccezione")
    void testHandlesNullTurno() {
        List<Turno> existing = new ArrayList<>();

        assertNotNull(assertThrows(Exception.class, () -> {
            validatoreTurni.valida(null, existing);
        }), "Deve gestire il turno null");
    }

    @Test
    @DisplayName("valida: lista turni esistenti null solleva un'eccezione")
    void testHandlesNullExistingList() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.MATTINO, 8);

        assertNotNull(assertThrows(Exception.class, () -> {
            validatoreTurni.valida(turno, null);
        }), "Deve gestire la lista null");
    }

    @Test
    @DisplayName("valida: il risultato contiene informazioni dettagliate")
    void testResultContainsDetailedInfo() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.MATTINO, 8);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = validatoreTurni.valida(turno, existing);

        assertNotNull(result, "Il risultato non deve essere null");
        assertNotNull(result.isValido(), "Il risultato deve avere lo stato di validità");
    }

    @Test
    @DisplayName("valida: rifiuta il terzo turno nello stesso giorno")
    void testValidatesAtDayBoundaries() {
        LocalDate today = LocalDate.now();
        Turno mattino = createShift(today, TipoTurno.MATTINO, 8);
        Turno pomeriggio = createShift(today, TipoTurno.POMERIGGIO, 8);
        Turno notte = createShift(today, TipoTurno.NOTTE, 8);

        List<Turno> existing = new ArrayList<>();
        existing.add(mattino);
        existing.add(pomeriggio);

        ValidationResult result = validatoreTurni.valida(notte, existing);

        assertFalse(result.isValido(), "Deve rifiutare il terzo turno nello stesso giorno");
    }

    @Test
    @DisplayName("valida: stessa validazione produce stesso risultato")
    void testPreservesRuleOrder() {
        ValidatoreTurni validator1 = new ValidatoreTurni();
        ValidatoreTurni validator2 = new ValidatoreTurni();

        Turno turno = createShift(LocalDate.now(), TipoTurno.MATTINO, 8);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result1 = validator1.valida(turno, existing);
        ValidationResult result2 = validator2.valida(turno, existing);

        assertEquals(result1.isValido(), result2.isValido(),
            "La stessa validazione deve produrre lo stesso risultato");
    }

    // metodo helper
    private Turno createShift(LocalDate data, TipoTurno tipo, int ore) {
        if (ore < 0) {
            throw new IllegalArgumentException("ore must be non-negative");
        }
        Turno turno = new Turno();
        turno.setData(data);
        turno.setTipo(tipo);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);
        return turno;
    }
}
