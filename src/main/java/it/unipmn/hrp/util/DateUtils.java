package it.unipmn.hrp.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Fornisco un insieme di metodi statici di utilità per la gestione e manipolazione delle date
 * nel sistema HRP, adattati alle esigenze specifiche della pianificazione turni.
 * Esisto per centralizzare operazioni ripetute come il calcolo dell'inizio e fine settimana,
 * la verifica dei range temporali e la formattazione delle date nel formato dd/MM/yyyy.
 * Sono usato principalmente da {@link it.unipmn.hrp.validation.RegolaOreMassimeSettimanali},
 * {@link it.unipmn.hrp.validation.RegolaOreOrdinaieSettimanali} e dai controller JavaFX.
 *
 * @author Ossama Boulakhdar
 */
public class DateUtils {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Costruttore privato che impedisce l'istanziazione di questa classe di utilità.
     */
    private DateUtils() {}

    /**
     * Formatto la data nel formato italiano dd/MM/yyyy, restituendo stringa vuota se la data è null.
     *
     * @param date data da formattare
     * @return stringa nel formato dd/MM/yyyy oppure stringa vuota se la data è null
     */
    public static String format(LocalDate date) {
        return date != null ? date.format(FORMATTER) : "";
    }

    /**
     * Converto una stringa nel formato dd/MM/yyyy in un oggetto LocalDate, restituendo null se la stringa è assente.
     *
     * @param s stringa da convertire nel formato dd/MM/yyyy
     * @return oggetto LocalDate corrispondente oppure null se la stringa è null o vuota
     */
    public static LocalDate parse(String s) {
        return (s == null || s.isBlank()) ? null : LocalDate.parse(s, FORMATTER);
    }

    /**
     * Restituisco il lunedì della settimana ISO che contiene la data fornita.
     *
     * @param data data di riferimento per il calcolo
     * @return data del lunedì della settimana corrispondente
     */
    public static LocalDate inizioSettimana(LocalDate data) {
        return data.minusDays(data.getDayOfWeek().getValue() - 1);
    }

    /**
     * Restituisco la domenica della settimana ISO che contiene la data fornita.
     *
     * @param data data di riferimento per il calcolo
     * @return data della domenica della settimana corrispondente
     */
    public static LocalDate fineSettimana(LocalDate data) {
        return inizioSettimana(data).plusDays(6);
    }

    /**
     * Verifico se la data è compresa nell'intervallo chiuso tra inizio e fine (estremi inclusi).
     *
     * @param data   data da verificare
     * @param inizio estremo inferiore dell'intervallo (incluso)
     * @param fine   estremo superiore dell'intervallo (incluso)
     * @return true se la data appartiene all'intervallo, false altrimenti
     */
    public static boolean inRangeIncluso(LocalDate data, LocalDate inizio, LocalDate fine) {
        return !data.isBefore(inizio) && !data.isAfter(fine);
    }

    /**
     * Verifico se la data corrisponde a un giorno del fine settimana (sabato o domenica).
     *
     * @param date data da verificare
     * @return true se la data è sabato o domenica, false altrimenti
     */
    public static boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek().getValue() >= 6; // 6=Saturday, 7=Sunday
    }

    /**
     * Restituisco il numero della settimana ISO dell'anno per la data fornita.
     *
     * @param date data di cui calcolare il numero di settimana
     * @return numero della settimana ISO (1-53) corrispondente alla data
     */
    public static int getWeekNumber(LocalDate date) {
        return date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);
    }

    /**
     * Aggiungo il numero di giorni specificato alla data e restituisco la nuova data risultante.
     *
     * @param date data di partenza a cui aggiungere i giorni
     * @param days numero di giorni da aggiungere (può essere negativo per sottrarre)
     * @return nuova data ottenuta aggiungendo i giorni alla data di partenza
     */
    public static LocalDate addDays(LocalDate date, int days) {
        return date.plusDays(days);
    }

    /**
     * Verifico se la prima data precede la seconda nel calendario.
     *
     * @param date1 prima data da confrontare
     * @param date2 seconda data da confrontare
     * @return true se date1 è precedente a date2, false altrimenti
     */
    public static boolean isBefore(LocalDate date1, LocalDate date2) {
        return date1.isBefore(date2);
    }

    /**
     * Calcolo il numero di giorni tra la prima e la seconda data, con segno positivo se date2 è successiva.
     *
     * @param date1 data di inizio del calcolo
     * @param date2 data di fine del calcolo
     * @return numero di giorni tra le due date (positivo se date2 è dopo date1)
     */
    public static long daysBetween(LocalDate date1, LocalDate date2) {
        return java.time.temporal.ChronoUnit.DAYS.between(date1, date2);
    }
}
