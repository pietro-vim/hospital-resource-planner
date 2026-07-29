package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import it.unipmn.hrp.enums.TipoAuditLog;

/**
 * Rappresento una singola voce del registro di audit del sistema HRP: ogni volta che un utente
 * esegue un'operazione rilevante (creazione, modifica, cancellazione di dati sensibili), creo
 * una riga in questa entità per tenere traccia di chi ha fatto cosa e quando.
 * Conservo il valore precedente e quello nuovo dell'entità modificata, rendendomi utile per
 * controlli di sicurezza e per risalire a modifiche indesiderate. Il layer DAO scrive queste
 * voci nel database SQLite attraverso {@code AuditLogDAO}, mentre il service di autenticazione
 * e i controller si appoggiano a questa classe per registrare gli eventi critici.
 *
 * @author Pietro Mezzatesta
 */
public class AuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private LocalDateTime timestamp;
    private String username;
    private TipoAuditLog tipoAzione;
    private String entita;
    private Integer idEntita;
    private String descrizione;
    private String vecchioValore;
    private String nuovoValore;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public AuditLog() {}

    /**
     * Crea una nuova voce di audit con timestamp impostato all'istante corrente.
     *
     * @param username il nome utente che ha eseguito l'operazione
     * @param tipoAzione la categoria dell'azione (es. INSERIMENTO, MODIFICA, CANCELLAZIONE)
     * @param entita il nome della tabella o dell'entità coinvolta
     * @param idEntita l'identificativo del record modificato
     * @param descrizione testo libero che descrive l'operazione
     */
    public AuditLog(String username, TipoAuditLog tipoAzione, String entita,
                    Integer idEntita, String descrizione) {
        this.timestamp = LocalDateTime.now();
        this.username = username;
        this.tipoAzione = tipoAzione;
        this.entita = entita;
        this.idEntita = idEntita;
        this.descrizione = descrizione;
    }

    /** @return l'identificativo univoco della voce nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare alla voce. */
    public void setId(int id) { this.id = id; }
    /** @return il momento esatto in cui è avvenuta l'operazione tracciata. */
    public LocalDateTime getTimestamp() { return timestamp; }
    /** @param t il timestamp dell'operazione. */
    public void setTimestamp(LocalDateTime t) { this.timestamp = t; }
    /** @return il nome utente responsabile dell'operazione registrata. */
    public String getUsername() { return username; }
    /** @param u il nome utente da associare alla voce. */
    public void setUsername(String u) { this.username = u; }
    /** @return la categoria dell'azione eseguita (INSERIMENTO, MODIFICA, ecc.). */
    public TipoAuditLog getTipoAzione() { return tipoAzione; }
    /** @param t il tipo di azione da impostare. */
    public void setTipoAzione(TipoAuditLog t) { this.tipoAzione = t; }
    /** @return il nome dell'entità di dominio coinvolta nell'operazione. */
    public String getEntita() { return entita; }
    /** @param e il nome dell'entità su cui è avvenuta l'azione. */
    public void setEntita(String e) { this.entita = e; }
    /** @return l'identificativo del record specifico che è stato modificato. */
    public Integer getIdEntita() { return idEntita; }
    /** @param id l'identificativo del record coinvolto. */
    public void setIdEntita(Integer id) { this.idEntita = id; }
    /** @return la descrizione testuale dell'operazione eseguita. */
    public String getDescrizione() { return descrizione; }
    /** @param d la descrizione dell'operazione. */
    public void setDescrizione(String d) { this.descrizione = d; }
    /** @return il valore del campo prima della modifica, serializzato come stringa. */
    public String getVecchioValore() { return vecchioValore; }
    /** @param v il valore precedente da conservare per l'audit trail. */
    public void setVecchioValore(String v) { this.vecchioValore = v; }
    /** @return il valore del campo dopo la modifica, serializzato come stringa. */
    public String getNuovoValore() { return nuovoValore; }
    /** @param v il nuovo valore registrato dopo l'operazione. */
    public void setNuovoValore(String v) { this.nuovoValore = v; }
}
