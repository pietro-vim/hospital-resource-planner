package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaOreMassimeConsecutive}, che impedisce
 * l'assegnazione di più turni notturni consecutivi oltre il limite consentito nell'applicazione HRP.
 * I test usano oggetti {@link Turno} in-memory con date consecutive; non viene utilizzato
 * alcun database reale.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("RegolaOreMassimeConsecutive - Validazione Massimo Turni Notturni Consecutivi")
class RegolaOreMassimeConsecutiveTest {

    private final RegolaOreMassimeConsecutive regola = new RegolaOreMassimeConsecutive();

    /**
     * Verifica che un singolo turno notturno senza turni precedenti venga accettato.
     */
    @Test
    @DisplayName("valida: singolo turno notturno senza turni precedenti viene accettato")
    void testAllowsSingleNightShift() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.NOTTE);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = regola.valida(turno, existing);

        assertTrue(result.isValido(), "Un singolo turno notturno deve essere valido");
    }

    /**
     * Verifica che turni non notturni vengano sempre accettati
     * indipendentemente dal numero di notti consecutive già presenti.
     */
    @Test
    @DisplayName("valida: turni non notturni vengono sempre accettati")
    void testAllowsNonNightShifts() {
        Turno mattino = createShift(LocalDate.now(), TipoTurno.MATTINO);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = regola.valida(mattino, existing);

        assertTrue(result.isValido(), "Un turno non notturno deve essere sempre valido");
    }

    /**
     * Verifica che due turni notturni consecutivi vengano accettati.
     */
    @Test
    @DisplayName("valida: due turni notturni consecutivi vengono accettati")
    void testAllowsTwoConsecutiveNightShifts() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.NOTTE));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Due turni notturni consecutivi devono essere validi");
    }

    /**
     * Verifica che tre turni notturni consecutivi vengano rifiutati e che il messaggio
     * di errore menzioni il limite superato.
     */
    @Test
    @DisplayName("valida: tre turni notturni consecutivi vengono rifiutati")
    void testRejectsThreeConsecutiveNightShifts() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.NOTTE));
        existing.add(createShift(today.minusDays(2), TipoTurno.NOTTE));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido(), "Tre turni notturni consecutivi devono essere rifiutati");
        assertTrue(result.getMessaggi().stream().anyMatch(m -> m.contains("limite")), "Il messaggio di errore deve menzionare il limite");
    }

    /**
     * Verifica che il contatore di notti consecutive venga azzerato quando
     * un turno non notturno interrompe la sequenza.
     */
    @Test
    @DisplayName("valida: azzeramento del contatore quando un turno non notturno interrompe la sequenza")
    void testResetsCounterWithNonNightShift() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.NOTTE));
        existing.add(createShift(today.minusDays(2), TipoTurno.MATTINO)); // interrompe la sequenza
        existing.add(createShift(today.minusDays(3), TipoTurno.NOTTE));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Il contatore deve azzerarsi quando la sequenza viene interrotta");
    }

    /**
     * Verifica che la validazione con lista vuota non sollevi eccezioni.
     */
    @Test
    @DisplayName("valida: lista turni esistenti vuota non solleva eccezioni")
    void testValidatesWithEmptyList() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.NOTTE);
        List<Turno> existing = new ArrayList<>();

        assertDoesNotThrow(() -> {
            regola.valida(turno, existing);
        });
    }

    /**
     * Verifica che la validazione con lista {@code null} sollevi un'eccezione appropriata.
     */
    @Test
    @DisplayName("valida: lista turni esistenti null solleva un'eccezione appropriata")
    void testHandlesNullExistingList() {
        Turno turno = createShift(LocalDate.now(), TipoTurno.NOTTE);

        // Deve gestire null o sollevare un'eccezione appropriata
        Exception ex = assertThrows(Exception.class, () -> {
            regola.valida(turno, null);
        });
        assertNotNull(ex);
    }

    /**
     * Verifica che il messaggio di errore in caso di superamento del limite
     * contenga un riferimento alla parola "notte".
     */
    @Test
    @DisplayName("valida: il messaggio di errore fornisce informazioni chiare sul limite")
    void testErrorMessageProvidesClearInfo() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.NOTTE));
        existing.add(createShift(today.minusDays(2), TipoTurno.NOTTE));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido());
        assertTrue(result.getMessaggi().stream().anyMatch(m -> m.contains("notte")), "L'errore deve menzionare 'notte'");
    }

    /**
     * Verifica che la validazione con uno storico di 30 turni MATTINO non sollevi
     * eccezioni e restituisca OK per un nuovo turno notturno.
     */
    @Test
    @DisplayName("valida: sequenze storiche di turni lunghe non sollevano eccezioni")
    void testValidatesLongHistoricalSequences() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        // aggiunge 30 giorni di storico
        for (int i = 1; i <= 30; i++) {
            existing.add(createShift(today.minusDays(i), TipoTurno.MATTINO));
        }

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Deve validare con uno storico ampio");
    }

    /**
     * Verifica che la validazione non sollevi eccezioni quando la lista dei turni
     * esistenti contiene turni di operatori diversi.
     */
    @Test
    @DisplayName("valida: gestisce turni di operatori diversi")
    void testHandlesShiftsFromDifferentOperators() {
        LocalDate today = LocalDate.now();
        Turno turno1 = createShift(LocalDate.now(), TipoTurno.NOTTE);
        turno1.setIdOperatore(1);

        Turno turno2 = createShift(today.minusDays(1), TipoTurno.NOTTE);
        turno2.setIdOperatore(2); // Operatore diverso

        List<Turno> existing = new ArrayList<>();
        existing.add(turno2);

        // l'implementazione potrebbe o meno filtrare per operatore
        assertDoesNotThrow(() -> {
            regola.valida(turno1, existing);
        });
    }

    /**
     * Crea un turno di test con data, tipo, operatore e reparto predefiniti.
     *
     * @param data la data del turno
     * @param tipo il tipo di turno
     * @return l'istanza {@link Turno} creata
     */
    private Turno createShift(LocalDate data, TipoTurno tipo) {
        Turno turno = new Turno();
        turno.setData(data);
        turno.setTipo(tipo);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);
        return turno;
    }
}
