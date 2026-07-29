package it.unipmn.hrp.util;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link DateUtils}, che fornisce metodi di utilità
 * per la gestione delle date nel progetto HRP. I test coprono il parsing, la formattazione,
 * il controllo weekend, il numero di settimana, l'aggiunta di giorni e il confronto tra date.
 * Non viene utilizzato alcun database: tutti i test operano esclusivamente in memoria.
 *
 * @author Ossama Boulakhdar
 */
class DateUtilsTest {

    /**
     * Verifica che il parsing di una stringa data nel formato {@code dd/MM/yyyy} valido
     * restituisca il {@link LocalDate} corrispondente.
     */
    @Test
    void parse_withValidDate_shouldReturnLocalDate() {
        LocalDate result = DateUtils.parse("15/10/2023");
        assertEquals(LocalDate.of(2023, 10, 15), result);
    }

    /**
     * Verifica che il parsing di una stringa con formato non supportato
     * lanci una {@link java.time.format.DateTimeParseException}.
     */
    @Test
    void parse_withInvalidFormat_shouldThrowException() {
        java.time.format.DateTimeParseException ex =
                assertThrows(java.time.format.DateTimeParseException.class, () -> DateUtils.parse("15-10-2023"));
        assertNotNull(ex);
    }

    /**
     * Verifica che il parsing di un valore {@code null} restituisca {@code null}
     * senza sollevare eccezioni.
     */
    @Test
    void parse_withNull_shouldReturnNull() {
        LocalDate result = DateUtils.parse(null);
        assertEquals(null, result);
    }

    /**
     * Verifica che il parsing di una stringa vuota restituisca {@code null}.
     */
    @Test
    void parse_withEmptyString_shouldReturnNull() {
        LocalDate result = DateUtils.parse("");
        assertEquals(null, result);
    }

    /**
     * Verifica che la formattazione di una data valida produca la stringa
     * nel formato {@code dd/MM/yyyy}.
     */
    @Test
    void format_shouldReturnFormattedString() {
        LocalDate date = LocalDate.of(2023, 10, 15);
        String result = DateUtils.format(date);
        assertEquals("15/10/2023", result);
    }

    /**
     * Verifica che la formattazione di una data {@code null} restituisca
     * una stringa vuota.
     */
    @Test
    void format_withNull_shouldReturnEmptyString() {
        String result = DateUtils.format(null);
        assertEquals("", result);
    }

    /**
     * Verifica che un sabato venga correttamente riconosciuto come giorno del weekend.
     */
    @Test
    void isWeekend_withSaturday_shouldReturnTrue() {
        assertEquals(true, DateUtils.isWeekend(LocalDate.of(2023, 10, 14))); // Sabato
    }

    /**
     * Verifica che una domenica venga correttamente riconosciuta come giorno del weekend.
     */
    @Test
    void isWeekend_withSunday_shouldReturnTrue() {
        assertEquals(true, DateUtils.isWeekend(LocalDate.of(2023, 10, 15))); // Domenica
    }

    /**
     * Verifica che un lunedì non venga classificato come giorno del weekend.
     */
    @Test
    void isWeekend_withMonday_shouldReturnFalse() {
        assertEquals(false, DateUtils.isWeekend(LocalDate.of(2023, 10, 16))); // Lunedì
    }

    /**
     * Verifica che il numero di settimana ISO calcolato per il 15 ottobre 2023
     * corrisponda alla settimana 41.
     */
    @Test
    void getWeekNumber_shouldReturnCorrectWeek() {
        LocalDate date = LocalDate.of(2023, 10, 15);
        int result = DateUtils.getWeekNumber(date);
        assertEquals(41, result);
    }

    /**
     * Verifica che {@code addDays()} aggiunga correttamente un numero positivo di giorni
     * alla data fornita.
     */
    @Test
    void addDays_shouldAddCorrectly() {
        LocalDate date = LocalDate.of(2023, 10, 15);
        LocalDate result = DateUtils.addDays(date, 5);
        assertEquals(LocalDate.of(2023, 10, 20), result);
    }

    /**
     * Verifica che {@code addDays()} con un valore negativo sottragga correttamente
     * i giorni dalla data fornita.
     */
    @Test
    void addDays_withNegative_shouldSubtract() {
        LocalDate date = LocalDate.of(2023, 10, 15);
        LocalDate result = DateUtils.addDays(date, -5);
        assertEquals(LocalDate.of(2023, 10, 10), result);
    }

    /**
     * Verifica che {@code isBefore()} restituisca {@code true} quando la prima data
     * è antecedente alla seconda.
     */
    @Test
    void isBefore_shouldReturnTrueWhenFirstIsBefore() {
        LocalDate date1 = LocalDate.of(2023, 10, 15);
        LocalDate date2 = LocalDate.of(2023, 10, 20);
        assertEquals(true, DateUtils.isBefore(date1, date2));
    }

    /**
     * Verifica che {@code isBefore()} restituisca {@code false} quando la prima data
     * è successiva alla seconda.
     */
    @Test
    void isBefore_shouldReturnFalseWhenFirstIsAfter() {
        LocalDate date1 = LocalDate.of(2023, 10, 20);
        LocalDate date2 = LocalDate.of(2023, 10, 15);
        assertEquals(false, DateUtils.isBefore(date1, date2));
    }

    /**
     * Verifica che {@code daysBetween()} restituisca un valore positivo quando la seconda
     * data è successiva alla prima.
     */
    @Test
    void daysBetween_shouldReturnPositiveDifference() {
        LocalDate date1 = LocalDate.of(2023, 10, 15);
        LocalDate date2 = LocalDate.of(2023, 10, 20);
        long result = DateUtils.daysBetween(date1, date2);
        assertEquals(5, result);
    }

    /**
     * Verifica che {@code daysBetween()} restituisca un valore negativo quando la seconda
     * data è antecedente alla prima.
     */
    @Test
    void daysBetween_shouldReturnNegativeDifference() {
        LocalDate date1 = LocalDate.of(2023, 10, 20);
        LocalDate date2 = LocalDate.of(2023, 10, 15);
        long result = DateUtils.daysBetween(date1, date2);
        assertEquals(-5, result);
    }
}
