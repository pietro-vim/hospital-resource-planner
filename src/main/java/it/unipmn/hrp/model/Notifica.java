package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.TipoNotifica;

/**
 * Rappresento una notifica destinata a un utente del sistema HRP, che può essere recapitata
 * attraverso diversi canali: in-app, email o SMS, in base al valore di {@code canale}.
 * Esisto per tenere gli operatori e i responsabili informati sugli eventi rilevanti, come
 * l'approvazione di una richiesta ferie o l'assegnazione di un nuovo turno, senza che debbano
 * controllare manualmente lo stato del sistema. Il flag {@code letta} permette di distinguere
 * le notifiche già visualizzate da quelle nuove, e il campo {@code linkEntita} può puntare
 * direttamente all'oggetto correlato nell'interfaccia JavaFX.
 *
 * @author Pietro Mezzatesta
 */
public class Notifica implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idUtente;
    private TipoNotifica tipo;
    private String titolo;
    private String messaggio;
    private boolean letta;
    private LocalDateTime timestamp;
    private String linkEntita;
    private CanalNotifica canale;

    /** Costruttore senza argomenti: imposta lo stato non letta, il canale in-app e il timestamp corrente. */
    public Notifica() {
        this.letta = false;
        this.timestamp = LocalDateTime.now();
        this.canale = CanalNotifica.IN_APP;
    }

    /**
     * Crea una notifica destinata a un utente specificando tipo, contenuto e canale di consegna.
     *
     * @param idUtente l'utente destinatario della notifica
     * @param tipo la categoria della notifica (es. TURNO_ASSEGNATO, RICHIESTA_APPROVATA)
     * @param titolo il titolo breve mostrato nell'intestazione della notifica
     * @param messaggio il testo completo del messaggio
     * @param canale il mezzo di consegna scelto (IN_APP, EMAIL o SMS)
     */
    public Notifica(int idUtente, TipoNotifica tipo, String titolo,
                    String messaggio, CanalNotifica canale) {
        this();
        this.idUtente = idUtente;
        this.tipo = tipo;
        this.titolo = titolo;
        this.messaggio = messaggio;
        this.canale = canale;
    }

    /** @return l'identificativo univoco della notifica nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare alla notifica. */
    public void setId(int id) { this.id = id; }
    /** @return l'ID dell'utente destinatario della notifica. */
    public int getIdUtente() { return idUtente; }
    /** @param id l'ID dell'utente a cui recapitare la notifica. */
    public void setIdUtente(int id) { this.idUtente = id; }
    /** @return la categoria della notifica secondo l'enumerazione {@code TipoNotifica}. */
    public TipoNotifica getTipo() { return tipo; }
    /** @param t la categoria della notifica da impostare. */
    public void setTipo(TipoNotifica t) { this.tipo = t; }
    /** @return il titolo breve della notifica, visualizzato nell'intestazione. */
    public String getTitolo() { return titolo; }
    /** @param t il titolo da mostrare nella notifica. */
    public void setTitolo(String t) { this.titolo = t; }
    /** @return il testo completo del messaggio della notifica. */
    public String getMessaggio() { return messaggio; }
    /** @param m il corpo del messaggio da impostare. */
    public void setMessaggio(String m) { this.messaggio = m; }
    /** @return true se l'utente ha già visualizzato la notifica. */
    public boolean isLetta() { return letta; }
    /** @param l true per marcare la notifica come letta. */
    public void setLetta(boolean l) { this.letta = l; }
    /** @return il momento in cui la notifica è stata generata. */
    public LocalDateTime getTimestamp() { return timestamp; }
    /** @param t il timestamp di creazione della notifica. */
    public void setTimestamp(LocalDateTime t) { this.timestamp = t; }
    /** @return il riferimento testuale all'entità correlata (es. ID turno), usato dall'UI per la navigazione. */
    public String getLinkEntita() { return linkEntita; }
    /** @param l il link all'entità associata alla notifica. */
    public void setLinkEntita(String l) { this.linkEntita = l; }
    /** @return il canale di recapito della notifica (IN_APP, EMAIL o SMS). */
    public CanalNotifica getCanale() { return canale; }
    /** @param c il canale di consegna da impostare. */
    public void setCanale(CanalNotifica c) { this.canale = c; }
}
