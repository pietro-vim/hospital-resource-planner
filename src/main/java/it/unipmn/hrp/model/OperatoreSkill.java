package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Rappresento l'associazione tra un operatore sanitario e una sua competenza professionale
 * ({@link Skill}), arricchita con la data in cui la skill è stata acquisita e l'eventuale
 * data di scadenza. Esisto come entità di relazione nella tabella ponte del database SQLite
 * tra le tabelle operatori e skill. Il metodo {@code isScaduta()} mi permette di segnalare
 * competenze non più valide, informazione che l'algoritmo di pianificazione sfrutta per
 * evitare di assegnare operatori a turni per cui non hanno più le qualifiche aggiornate.
 *
 * @author Pietro Mezzatesta
 */
public class OperatoreSkill implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idOperatore;
    private int idSkill;
    private String nomeSkill;
    private LocalDate dataAcquisizione;
    private LocalDate scadenza;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public OperatoreSkill() {}

    /**
     * Crea l'associazione tra un operatore e una skill specificando la data di conseguimento.
     *
     * @param idOperatore l'ID dell'operatore che ha acquisito la competenza
     * @param idSkill l'ID della skill conseguita
     * @param dataAcquisizione la data in cui la competenza è stata ottenuta
     */
    public OperatoreSkill(int idOperatore, int idSkill, LocalDate dataAcquisizione) {
        this.idOperatore = idOperatore;
        this.idSkill = idSkill;
        this.dataAcquisizione = dataAcquisizione;
    }

    /** @return l'ID dell'operatore a cui appartiene questa competenza. */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore da associare. */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return l'ID della skill associata all'operatore. */
    public int getIdSkill() { return idSkill; }
    /** @param id l'ID della skill da associare. */
    public void setIdSkill(int id) { this.idSkill = id; }
    /** @return il nome descrittivo della skill, denormalizzato per semplificare le query di visualizzazione. */
    public String getNomeSkill() { return nomeSkill; }
    /** @param n il nome della skill da impostare. */
    public void setNomeSkill(String n) { this.nomeSkill = n; }
    /** @return la data in cui l'operatore ha acquisito questa competenza. */
    public LocalDate getDataAcquisizione() { return dataAcquisizione; }
    /** @param d la data di acquisizione della competenza. */
    public void setDataAcquisizione(LocalDate d) { this.dataAcquisizione = d; }
    /** @return la data oltre la quale la competenza non è più valida, oppure null se non scade. */
    public LocalDate getScadenza() { return scadenza; }
    /** @param d la data di scadenza della competenza. */
    public void setScadenza(LocalDate d) { this.scadenza = d; }

    /**
     * Controlla se la competenza è già scaduta rispetto alla data odierna.
     *
     * @return true se la scadenza è impostata ed è già trascorsa
     */
    public boolean isScaduta() {
        return scadenza != null && scadenza.isBefore(LocalDate.now());
    }
}
