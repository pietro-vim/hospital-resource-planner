package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;

/**
 * Rappresento una richiesta di permesso orario sottomessa da un operatore, estendendo
 * {@link Richiesta} con la data specifica del permesso, la tipologia (es. visita medica,
 * motivi personali) e il numero di ore richieste.
 * Corrispondo al caso d'uso "Richiedere Permesso" e mi differenzio da {@link RichiestaFerie}
 * perché riguardo assenze parziali nella giornata anziché periodi multi-giorno. Il service
 * di gestione richieste usa {@code orePermesso} per aggiornare il saldo ore dell'operatore
 * dopo l'approvazione.
 *
 * @author Ossama Boulakhdar
 */
public class RichiestaPermesso extends Richiesta implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDate data;
    private TipoPermesso tipoPermesso;
    private int orePermesso;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public RichiestaPermesso() { super(); }

    /**
     * Crea una richiesta di permesso con tutti i dettagli dell'assenza.
     *
     * @param id l'identificativo univoco della richiesta
     * @param idOperatore l'operatore che richiede il permesso
     * @param dataRichiesta la data di invio della richiesta
     * @param stato lo stato iniziale della richiesta
     * @param note eventuali note aggiuntive
     * @param data il giorno specifico in cui si svolgerà il permesso
     * @param tipoPermesso la categoria del permesso richiesto
     * @param orePermesso il numero di ore di assenza richieste
     */
    public RichiestaPermesso(int id, int idOperatore, LocalDate dataRichiesta,
                             StatoRichiesta stato, String note,
                             LocalDate data, TipoPermesso tipoPermesso, int orePermesso) {
        super(id, idOperatore, dataRichiesta, stato, note);
        this.data = data;
        this.tipoPermesso = tipoPermesso;
        this.orePermesso = orePermesso;
    }

    /** @return il giorno specifico in cui si svolgerà il permesso. */
    public LocalDate getData() { return data; }
    /** @param data la data del permesso da impostare. */
    public void setData(LocalDate data) { this.data = data; }
    /** @return la categoria del permesso richiesto (es. VISITA_MEDICA, MOTIVI_PERSONALI). */
    public TipoPermesso getTipoPermesso() { return tipoPermesso; }
    /** @param t la tipologia di permesso da impostare. */
    public void setTipoPermesso(TipoPermesso t) { this.tipoPermesso = t; }
    /** @return il numero di ore di assenza richieste per il permesso. */
    public int getOrePermesso() { return orePermesso; }
    /** @param ore il monte ore del permesso da impostare. */
    public void setOrePermesso(int ore) { this.orePermesso = ore; }
}
