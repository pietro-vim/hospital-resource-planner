package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.TipoContratto;

/**
 * Rappresento il contratto di lavoro associato a un operatore sanitario del sistema HRP.
 * Ogni contratto specifica la tipologia (a tempo determinato, indeterminato, ecc.), il periodo
 * di validità e il monte ore settimanale, informazioni che l'algoritmo di pianificazione dei
 * turni usa per rispettare i vincoli contrattuali di ogni singolo operatore.
 * Sono collegato all'entità {@link Operatore} tramite {@code idOperatore} e il mio stato
 * attivo o scaduto viene calcolato dinamicamente rispetto alla data corrente.
 *
 * @author Ossama Boulakhdar
 */
public class Contratto implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idOperatore;
    private TipoContratto tipo;
    private LocalDate dataInizio;
    private LocalDate dataFine;
    private int oreSettimanali;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public Contratto() {}

    /**
     * Crea un contratto con tutti i campi principali valorizzati.
     *
     * @param id l'identificativo univoco del contratto
     * @param idOperatore l'operatore a cui il contratto appartiene
     * @param tipo la tipologia contrattuale (es. TEMPO_DETERMINATO, TEMPO_INDETERMINATO)
     * @param dataInizio la data di decorrenza del contratto
     * @param dataFine la data di scadenza del contratto, null se a tempo indeterminato
     * @param oreSettimanali il monte ore settimanale previsto dal contratto
     */
    public Contratto(int id, int idOperatore, TipoContratto tipo,
                     LocalDate dataInizio, LocalDate dataFine, int oreSettimanali) {
        this.id = id;
        this.idOperatore = idOperatore;
        this.tipo = tipo;
        this.dataInizio = dataInizio;
        this.dataFine = dataFine;
        this.oreSettimanali = oreSettimanali;
    }

    /** @return l'identificativo univoco del contratto nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare. */
    public void setId(int id) { this.id = id; }
    /** @return l'ID dell'operatore titolare di questo contratto. */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore da associare al contratto. */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return la tipologia contrattuale dell'operatore. */
    public TipoContratto getTipo() { return tipo; }
    /** @param t la tipologia contrattuale da impostare. */
    public void setTipo(TipoContratto t) { this.tipo = t; }
    /** @return la data di inizio della validità del contratto. */
    public LocalDate getDataInizio() { return dataInizio; }
    /** @param d la data di decorrenza del contratto. */
    public void setDataInizio(LocalDate d) { this.dataInizio = d; }
    /** @return la data di fine del contratto, null se a tempo indeterminato. */
    public LocalDate getDataFine() { return dataFine; }
    /** @param d la data di scadenza contrattuale. */
    public void setDataFine(LocalDate d) { this.dataFine = d; }
    /** @return il numero di ore settimanali previste dal contratto. */
    public int getOreSettimanali() { return oreSettimanali; }
    /** @param ore il monte ore settimanale da impostare. */
    public void setOreSettimanali(int ore) { this.oreSettimanali = ore; }

    /**
     * Controlla se il contratto è attivo alla data odierna, verificando che oggi ricada
     * all'interno dell'intervallo tra data inizio e data fine.
     *
     * @return true se il contratto è attualmente in vigore
     */
    public boolean isAttivo() {
        LocalDate oggi = LocalDate.now();
        if (dataInizio == null) return dataFine == null || !oggi.isAfter(dataFine);
        return !oggi.isBefore(dataInizio) && (dataFine == null || !oggi.isAfter(dataFine));
    }
}
