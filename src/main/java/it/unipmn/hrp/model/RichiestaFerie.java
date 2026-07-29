package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Rappresento una richiesta di ferie sottomessa da un operatore sanitario, estendendo
 * {@link Richiesta} con il periodo di assenza specificato tramite data di inizio e data di fine.
 * Corrispondo al caso d'uso "Richiedere Ferie" del sistema HRP e vengo gestita dal service
 * di gestione richieste, che verifica la disponibilità di copertura del reparto prima di
 * autorizzare l'assenza. Il metodo {@code getGiorni()} calcola automaticamente la durata
 * del periodo richiesto, utile per il controllo del monte ferie residuo dell'operatore.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestaFerie extends Richiesta implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDate dataInizio;
    private LocalDate dataFine;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public RichiestaFerie() { super(); }

    /**
     * Crea una richiesta di ferie con il periodo di assenza specificato.
     *
     * @param id l'identificativo univoco della richiesta
     * @param idOperatore l'operatore che richiede le ferie
     * @param dataRichiesta la data in cui la richiesta è stata inviata
     * @param stato lo stato iniziale della richiesta
     * @param note eventuali note aggiuntive dell'operatore
     * @param dataInizio il primo giorno del periodo di ferie richiesto
     * @param dataFine l'ultimo giorno del periodo di ferie richiesto
     */
    public RichiestaFerie(int id, int idOperatore, LocalDate dataRichiesta,
                          StatoRichiesta stato, String note,
                          LocalDate dataInizio, LocalDate dataFine) {
        super(id, idOperatore, dataRichiesta, stato, note);
        this.dataInizio = dataInizio;
        this.dataFine = dataFine;
    }

    /** @return il primo giorno del periodo di ferie richiesto. */
    public LocalDate getDataInizio() { return dataInizio; }
    /** @param d la data di inizio del periodo di ferie. */
    public void setDataInizio(LocalDate d) { this.dataInizio = d; }
    /** @return l'ultimo giorno del periodo di ferie richiesto. */
    public LocalDate getDataFine() { return dataFine; }
    /** @param d la data di fine del periodo di ferie. */
    public void setDataFine(LocalDate d) { this.dataFine = d; }

    /**
     * Calcola il numero di giorni di calendario compresi nel periodo richiesto, estremi inclusi.
     * Restituisce 0 se una delle due date non è impostata.
     *
     * @return il numero di giorni del periodo di ferie
     */
    public long getGiorni() {
        if (dataInizio == null || dataFine == null) return 0;
        return ChronoUnit.DAYS.between(dataInizio, dataFine) + 1;
    }
}
