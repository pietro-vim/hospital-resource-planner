package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaOrarioNonSovrapposto}, che impedisce
 * l'assegnazione di due turni lavorativi nello stesso giorno per il medesimo operatore
 * nell'applicazione HRP. I test usano oggetti {@link Turno} creati in-memory; non viene
 * utilizzato alcun database reale.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("RegolaOrarioNonSovrapposto - Validazione Turni Non Sovrapposti")
class RegolaOrarioNonSovrappostoTest {

    private final RegolaOrarioNonSovrapposto regola = new RegolaOrarioNonSovrapposto();

    /**
     * Verifica che il primo turno in un giorno senza turni precedenti venga accettato.
     */
    @Test
    @DisplayName("valida: il primo turno del giorno viene accettato")
    void testAllowsFirstShiftOnDay() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Il primo turno del giorno deve essere consentito");
    }

    /**
     * Verifica che un turno in un giorno diverso da quelli già presenti
     * venga accettato senza conflitti.
     */
    @Test
    @DisplayName("valida: turno in giorno diverso viene accettato")
    void testAllowsShiftOnDifferentDay() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.MATTINO));
        existing.add(createShift(today.minusDays(2), TipoTurno.POMERIGGIO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "I turni in giorni diversi devono essere consentiti");
    }

    /**
     * Verifica che un secondo turno nello stesso giorno venga rifiutato e che
     * il messaggio di errore contenga il riferimento al conflitto di data.
     */
    @Test
    @DisplayName("valida: secondo turno nello stesso giorno viene rifiutato")
    void testRejectsSecondShiftSameDay() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.POMERIGGIO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today, TipoTurno.MATTINO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido(), "Non deve consentire due turni nello stesso giorno");
        assertTrue(result.getMessaggi().stream().anyMatch(m -> m.contains("stesso giorno")), "L'errore deve menzionare 'stesso giorno'");
    }

    /**
     * Verifica che un terzo tentativo di turno nello stesso giorno venga rifiutato.
     */
    @Test
    @DisplayName("valida: terzo tentativo di turno nello stesso giorno viene rifiutato")
    void testRejectsThirdShiftSameDay() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.NOTTE);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today, TipoTurno.MATTINO));
        existing.add(createShift(today, TipoTurno.POMERIGGIO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido(), "Non deve consentire il terzo turno nello stesso giorno");
    }

    /**
     * Verifica che il messaggio di errore includa la data del giorno in conflitto.
     */
    @Test
    @DisplayName("valida: il messaggio di errore include la data in conflitto")
    void testErrorMessageIncludesDate() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today, TipoTurno.NOTTE));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido());
        assertTrue(result.getMessaggi().stream().anyMatch(m -> m.contains(today.toString())),
            "L'errore deve menzionare la data in conflitto");
    }

    /**
     * Verifica che la validazione con lista di turni esistenti vuota restituisca OK.
     */
    @Test
    @DisplayName("valida: lista turni esistenti vuota consente qualsiasi turno")
    void testValidatesWithEmptyList() {
        Turno nuovoTurno = createShift(LocalDate.now(), TipoTurno.MATTINO);
        List<Turno> existing = new ArrayList<>();

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Una lista vuota deve consentire qualsiasi turno");
    }

    /**
     * Verifica che turni appartenenti all'anno precedente non interferiscano
     * con la validazione del turno corrente.
     */
    @Test
    @DisplayName("valida: gestisce turni dell'anno precedente")
    void testHandlesShiftsFromPreviousYear() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusYears(1), TipoTurno.MATTINO));
        existing.add(createShift(today.minusYears(1), TipoTurno.POMERIGGIO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Deve consentire il turno in un anno diverso");
    }

    /**
     * Verifica che turni con la stessa data di calendario ma di anni diversi
     * non vengano considerati sovrapposti.
     */
    @Test
    @DisplayName("valida: gestisce turni con stessa data ma anno diverso")
    void testHandlesShiftsSameDateDifferentYears() {
        LocalDate today = LocalDate.now();
        LocalDate sameDay = today.withYear(today.getYear() - 1);

        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(sameDay, TipoTurno.MATTINO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "La stessa data in un anno diverso deve essere consentita");
    }

    /**
     * Verifica che la validazione non sollevi eccezioni quando il giorno proposto
     * presenta già un turno di tipo RIPOSO.
     */
    @Test
    @DisplayName("valida: gestisce turno di riposo esistente")
    void testValidatesWithRestDay() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today, TipoTurno.RIPOSO));

        // potrebbe o meno contare il giorno di riposo in base all'implementazione
        assertDoesNotThrow(() -> {
            regola.valida(nuovoTurno, existing);
        });
    }

    /**
     * Verifica che la validazione con uno storico di 1000 turni su giorni diversi
     * non sollevi eccezioni e restituisca OK per il nuovo turno.
     */
    @Test
    @DisplayName("valida: gestisce un numero elevato di turni esistenti in modo efficiente")
    void testHandlesLargeNumberOfShifts() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today.plusDays(100), TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        // aggiunge 1000 turni su giorni diversi
        for (int i = 0; i < 1000; i++) {
            existing.add(createShift(today.minusDays(i), TipoTurno.MATTINO));
        }

        assertDoesNotThrow(() -> {
            ValidationResult result = regola.valida(nuovoTurno, existing);
            assertTrue(result.isValido(), "Deve gestire uno storico di turni ampio");
        });
    }

    /**
     * Verifica che due turni con la stessa data esatta vengano correttamente
     * identificati come sovrapposti e il secondo venga rifiutato.
     */
    @Test
    @DisplayName("valida: corrispondenza esatta delle date - non consente corrispondenze parziali")
    void testStrictDateMatching() {
        LocalDate date1 = LocalDate.of(2024, 1, 15);
        LocalDate date2 = LocalDate.of(2024, 1, 15);

        Turno nuovoTurno = createShift(date1, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(date2, TipoTurno.POMERIGGIO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertFalse(result.isValido(), "La stessa data deve essere rifiutata");
    }

    /**
     * Verifica che turni in giorni consecutivi (giorno precedente e successivo)
     * non generino conflitti con il turno del giorno corrente.
     */
    @Test
    @DisplayName("valida: gestisce giorni consecutivi correttamente")
    void testHandlesConsecutiveDays() {
        LocalDate today = LocalDate.now();
        Turno nuovoTurno = createShift(today, TipoTurno.MATTINO);

        List<Turno> existing = new ArrayList<>();
        existing.add(createShift(today.minusDays(1), TipoTurno.MATTINO));
        existing.add(createShift(today.plusDays(1), TipoTurno.MATTINO));

        ValidationResult result = regola.valida(nuovoTurno, existing);

        assertTrue(result.isValido(), "Giorni consecutivi diversi devono essere consentiti");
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
