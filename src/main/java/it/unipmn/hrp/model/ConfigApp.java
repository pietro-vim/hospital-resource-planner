package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Rappresento una singola voce di configurazione dell'applicazione HRP, modellata come una
 * coppia chiave/valore persistita nel database SQLite. Esisto per centralizzare i parametri
 * di sistema (come le ore per tipo di turno o le soglie di notifica) in modo che possano
 * essere modificati a runtime senza ricompilare il codice. Il componente {@code AppConfig}
 * legge e scrive istanze di questa classe tramite il DAO dedicato, mentre i service consultano
 * questi valori per personalizzare il comportamento dell'applicazione.
 *
 * @author Pietro Mezzatesta
 */
public class ConfigApp implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chiave;
    private String valore;
    private String descrizione;
    private LocalDateTime ultimaModifica;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public ConfigApp() {}

    /**
     * Crea una nuova voce di configurazione impostando subito il timestamp di ultima modifica.
     *
     * @param chiave la chiave univoca che identifica il parametro (es. "turno.ore.mattino")
     * @param valore il valore stringa associato alla chiave
     */
    public ConfigApp(String chiave, String valore) {
        this.chiave = chiave;
        this.valore = valore;
        this.ultimaModifica = LocalDateTime.now();
    }

    /** @return la chiave univoca che identifica il parametro di configurazione. */
    public String getChiave() { return chiave; }
    /** @param c la chiave da assegnare al parametro. */
    public void setChiave(String c) { this.chiave = c; }
    /** @return il valore stringa associato alla chiave di configurazione. */
    public String getValore() { return valore; }
    /** @param v il valore da impostare per questa voce di configurazione. */
    public void setValore(String v) { this.valore = v; }
    /** @return la descrizione leggibile del parametro, utile per l'interfaccia di amministrazione. */
    public String getDescrizione() { return descrizione; }
    /** @param d la descrizione esplicativa del parametro. */
    public void setDescrizione(String d) { this.descrizione = d; }
    /** @return il timestamp dell'ultima modifica apportata a questa voce di configurazione. */
    public LocalDateTime getUltimaModifica() { return ultimaModifica; }
    /** @param t il timestamp da registrare come ultima modifica. */
    public void setUltimaModifica(LocalDateTime t) { this.ultimaModifica = t; }
}
