package it.unipmn.hrp.validation;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rappresento il risultato di una validazione su un turno, contenendo l'esito booleano
 * e la lista dei messaggi di errore o avviso prodotti dalle regole applicate.
 * Esisto per uniformare il modo in cui tutte le implementazioni di {@link RegolaValidazione}
 * comunicano l'esito al {@link ValidatoreTurni} e ai layer superiori dell'applicazione.
 * Sono immutabile e serializzabile per poter essere trasferito via RMI dal server al client.
 * Offro factory method statici ({@link #ok()}, {@link #errore}, {@link #avviso}, {@link #combina})
 * per costruire istanze in modo leggibile.
 *
 * @author Pietro Mezzatesta
 */
public class ValidationResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final boolean valido;
    private final List<String> messaggi;

    /**
     * Costruisco un risultato di validazione con esito e lista di messaggi.
     *
     * @param valido    true se la validazione ha avuto esito positivo
     * @param messaggi  lista dei messaggi di errore o avviso da associare al risultato
     */
    private ValidationResult(boolean valido, List<String> messaggi) {
        this.valido = valido;
        this.messaggi = Collections.unmodifiableList(new ArrayList<>(messaggi));
    }

    /**
     * Restituisco un risultato positivo senza messaggi, da usare quando la regola è rispettata.
     *
     * @return istanza di ValidationResult con esito valido e nessun messaggio
     */
    public static ValidationResult ok() {
        return new ValidationResult(true, List.of());
    }

    /**
     * Restituisco un risultato negativo con il messaggio di errore che descrive la violazione.
     *
     * @param messaggio descrizione dell'errore di validazione riscontrato
     * @return istanza di ValidationResult con esito non valido e il messaggio fornito
     */
    public static ValidationResult errore(String messaggio) {
        return new ValidationResult(false, List.of(messaggio));
    }

    /**
     * Restituisco un risultato valido ma con un messaggio di avvertimento CCNL,
     * da usare quando l'assegnazione è consentita ma si supera una soglia consigliata.
     *
     * @param messaggio descrizione dell'avviso CCNL da segnalare al responsabile
     * @return istanza di ValidationResult con esito valido e il messaggio di avviso prefissato
     */
    public static ValidationResult avviso(String messaggio) {
        return new ValidationResult(true, List.of("[AVVISO] " + messaggio));
    }

    /**
     * Combino una lista di risultati di validazione in un unico risultato aggregato,
     * che è valido solo se tutti i risultati sono validi e raccoglie tutti i messaggi.
     *
     * @param risultati lista di risultati prodotti dalle singole regole di validazione
     * @return risultato aggregato con esito globale e tutti i messaggi raccolti
     */
    public static ValidationResult combina(List<ValidationResult> risultati) {
        List<String> tutti = new ArrayList<>();
        boolean tuttiValidi = true;
        for (ValidationResult r : risultati) {
            if (!r.valido) tuttiValidi = false;
            tutti.addAll(r.messaggi);
        }
        return new ValidationResult(tuttiValidi, tutti);
    }

    /**
     * Indica se la validazione ha avuto esito positivo, ovvero nessuna regola bloccante è stata violata.
     *
     * @return true se il risultato è valido
     */
    public boolean isValido() { return valido; }

    /**
     * Restituisco la lista immutabile dei messaggi di errore o avviso prodotti dalla validazione.
     *
     * @return lista dei messaggi associati a questo risultato
     */
    public List<String> getMessaggi() { return messaggi; }

    /**
     * Restituisco una rappresentazione testuale sintetica del risultato, utile per il logging.
     *
     * @return stringa "OK" se valido, oppure la concatenazione dei messaggi di errore
     */
    @Override
    public String toString() {
        return valido ? "OK" : "ERRORI: " + String.join("; ", messaggi);
    }
}
