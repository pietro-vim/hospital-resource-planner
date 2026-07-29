package it.unipmn.hrp.model;

import java.io.Serializable;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Rappresento la preferenza oraria di un operatore per un determinato giorno della settimana,
 * indicando quale tipo di turno (MATTINO, POMERIGGIO o NOTTE) preferisce in quel giorno.
 * Esisto per alimentare l'algoritmo di pianificazione automatica dei turni con i desideri
 * del personale, contribuendo a generare scheduli che tengano conto delle esigenze individuali
 * pur rispettando le regole di copertura del reparto. Il campo {@code peso} permette di
 * esprimere la forza della preferenza: un peso maggiore indica una richiesta più importante
 * che l'algoritmo cercherà di soddisfare con priorità.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class PreferenzaTurno implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idOperatore;
    private int giornoSettimana; // 1=Lunedì ... 7=Domenica
    private TipoTurno tipoTurno;
    private int peso;

    /** Costruttore senza argomenti che inizializza il peso al valore di default 1. */
    public PreferenzaTurno() {
        this.peso = 1;
    }

    /**
     * Crea una preferenza turno con peso di default pari a 1.
     *
     * @param idOperatore l'operatore che esprime la preferenza
     * @param giornoSettimana il giorno (1=Lunedì, 7=Domenica)
     * @param tipoTurno il tipo di turno preferito in quel giorno
     */
    public PreferenzaTurno(int idOperatore, int giornoSettimana, TipoTurno tipoTurno) {
        this();
        this.idOperatore = idOperatore;
        this.giornoSettimana = giornoSettimana;
        this.tipoTurno = tipoTurno;
    }

    /** @return l'identificativo univoco della preferenza nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare. */
    public void setId(int id) { this.id = id; }
    /** @return l'ID dell'operatore che ha espresso questa preferenza. */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore da associare. */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return il giorno della settimana a cui si riferisce la preferenza (1=Lunedì, 7=Domenica). */
    public int getGiornoSettimana() { return giornoSettimana; }
    /** @param g il numero del giorno della settimana (1-7). */
    public void setGiornoSettimana(int g) { this.giornoSettimana = g; }
    /** @return il tipo di turno preferito dall'operatore per il giorno indicato. */
    public TipoTurno getTipoTurno() { return tipoTurno; }
    /** @param t il tipo di turno preferito da impostare. */
    public void setTipoTurno(TipoTurno t) { this.tipoTurno = t; }
    /** @return il peso della preferenza, usato dall'algoritmo per stabilire le priorità. */
    public int getPeso() { return peso; }
    /** @param p il peso da assegnare alla preferenza. */
    public void setPeso(int p) { this.peso = p; }
}
