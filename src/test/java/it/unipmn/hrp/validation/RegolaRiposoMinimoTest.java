package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaRiposoMinimo}, che garantisce
 * un riposo minimo tra turni consecutivi secondo le normative sul lavoro nell'applicazione HRP.
 * I test coprono le combinazioni di turni che violano il riposo minimo (NOTTE seguita da MATTINO
 * il giorno dopo, POMERIGGIO seguito da MATTINO, MATTINO e NOTTE nello stesso giorno)
 * e la combinazione consentita (MATTINO seguito da MATTINO il giorno successivo).
 * I test operano esclusivamente in memoria senza alcun database reale.
 *
 * @author Pietro Mezzatesta
 */
class RegolaRiposoMinimoTest {

    private final RegolaRiposoMinimo regola = new RegolaRiposoMinimo();

    /**
     * Verifica che un turno NOTTE il giorno 1 seguito da un turno MATTINO il giorno 2
     * violi il riposo minimo e produca un risultato non valido.
     */
    @Test
    void valida_notteThenMattinoDayAfter_shouldFail() {
        Turno esistente = new Turno(1, LocalDate.of(2026, 5, 1), TipoTurno.NOTTE, 10, 1);
        Turno nuovo = new Turno(2, LocalDate.of(2026, 5, 2), TipoTurno.MATTINO, 10, 1);

        ValidationResult result = regola.valida(nuovo, List.of(esistente));

        assertFalse(result.isValido());
    }

    /**
     * Verifica che un turno POMERIGGIO il giorno 1 seguito da un turno MATTINO il giorno 2
     * violi il riposo minimo e produca un risultato non valido.
     */
    @Test
    void valida_pomeriggioThenMattinoDayAfter_shouldFail() {
        Turno esistente = new Turno(1, LocalDate.of(2026, 5, 1), TipoTurno.POMERIGGIO, 10, 1);
        Turno nuovo = new Turno(2, LocalDate.of(2026, 5, 2), TipoTurno.MATTINO, 10, 1);

        ValidationResult result = regola.valida(nuovo, List.of(esistente));

        assertFalse(result.isValido());
    }

    /**
     * Verifica che un turno MATTINO e un turno NOTTE nello stesso giorno
     * violino il riposo minimo e producano un risultato non valido.
     */
    @Test
    void valida_mattinoThenNotteSameDay_shouldFail() {
        Turno esistente = new Turno(1, LocalDate.of(2026, 5, 1), TipoTurno.MATTINO, 10, 1);
        Turno nuovo = new Turno(2, LocalDate.of(2026, 5, 1), TipoTurno.NOTTE, 10, 1);

        ValidationResult result = regola.valida(nuovo, List.of(esistente));

        assertFalse(result.isValido());
    }

    /**
     * Verifica che un turno MATTINO il giorno 1 seguito da un turno MATTINO il giorno 2
     * rispetti il riposo minimo e produca un risultato valido.
     */
    @Test
    void valida_mattinoThenMattinoNextDay_shouldPass() {
        Turno esistente = new Turno(1, LocalDate.of(2026, 5, 1), TipoTurno.MATTINO, 10, 1);
        Turno nuovo = new Turno(2, LocalDate.of(2026, 5, 2), TipoTurno.MATTINO, 10, 1);

        ValidationResult result = regola.valida(nuovo, List.of(esistente));

        assertTrue(result.isValido());
    }
}
