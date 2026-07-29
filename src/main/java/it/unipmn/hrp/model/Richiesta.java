package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Rappresento la classe astratta di base per tutte le richieste che un operatore può
 * sottomettere nel sistema HRP: ferie ({@link RichiestaFerie}), permessi
 * ({@link RichiestaPermesso}) e scambi turno ({@link RichiestaScambio}).
 * Raccolgo i campi comuni a tutti i tipi di richiesta, come l'operatore richiedente, la
 * data di sottomissione e lo stato di avanzamento (IN_ATTESA, APPROVATA, RIFIUTATA). I
 * metodi {@code approva()} e {@code rifiuta()} forniscono le transizioni di stato usate
 * dai service di gestione richieste, evitando di reimplementare la logica in ogni sottoclasse.
 *
 * @author Ossama Boulakhdar
 */
public abstract class Richiesta implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idOperatore;
    private LocalDate dataRichiesta;
    private StatoRichiesta stato;
    private String note;

    /** Costruttore senza argomenti che imposta lo stato iniziale IN_ATTESA e la data odierna. */
    public Richiesta() {
        this.dataRichiesta = LocalDate.now();
        this.stato = StatoRichiesta.IN_ATTESA;
    }

    /**
     * Crea una richiesta con tutti i campi comuni valorizzati.
     *
     * @param id l'identificativo univoco della richiesta
     * @param idOperatore l'operatore che ha sottomesso la richiesta
     * @param dataRichiesta la data di invio della richiesta
     * @param stato lo stato corrente della richiesta
     * @param note eventuali annotazioni aggiuntive fornite dall'operatore
     */
    public Richiesta(int id, int idOperatore, LocalDate dataRichiesta,
                     StatoRichiesta stato, String note) {
        this.id = id;
        this.idOperatore = idOperatore;
        this.dataRichiesta = dataRichiesta;
        this.stato = stato;
        this.note = note;
    }

    /** @return l'identificativo univoco della richiesta nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare alla richiesta. */
    public void setId(int id) { this.id = id; }
    /** @return l'ID dell'operatore che ha sottomesso la richiesta. */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore richiedente. */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return la data in cui la richiesta è stata inviata al sistema. */
    public LocalDate getDataRichiesta() { return dataRichiesta; }
    /** @param d la data di invio della richiesta. */
    public void setDataRichiesta(LocalDate d) { this.dataRichiesta = d; }
    /** @return lo stato corrente della richiesta nel flusso di approvazione. */
    public StatoRichiesta getStato() { return stato; }
    /** @param stato il nuovo stato da impostare per la richiesta. */
    public void setStato(StatoRichiesta stato) { this.stato = stato; }
    /** @return le note aggiuntive fornite dall'operatore al momento della sottomissione. */
    public String getNote() { return note; }
    /** @param note le annotazioni da associare alla richiesta. */
    public void setNote(String note) { this.note = note; }

    /** Porta la richiesta allo stato APPROVATA, invocato dal service dopo la validazione del capo reparto. */
    public void approva() { this.stato = StatoRichiesta.APPROVATA; }
    /** Porta la richiesta allo stato RIFIUTATA, invocato dal service in caso di diniego. */
    public void rifiuta() { this.stato = StatoRichiesta.RIFIUTATA; }
    /**
     * Controlla se la richiesta è ancora in attesa di una decisione.
     *
     * @return true se lo stato è IN_ATTESA
     */
    public boolean isInAttesa() { return stato == StatoRichiesta.IN_ATTESA; }
}
