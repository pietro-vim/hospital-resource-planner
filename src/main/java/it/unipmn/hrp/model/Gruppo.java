package it.unipmn.hrp.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Rappresento un gruppo di utenti del sistema HRP che condividono lo stesso ruolo base,
 * permettendo di gestire i permessi in modo collettivo piuttosto che per singolo account.
 * Esisto per semplificare l'amministrazione degli accessi: anziché impostare il ruolo su
 * ogni {@link Utente} individualmente, è possibile aggregarli in un gruppo e assegnare
 * il ruolo una volta sola. La lista {@code idUtenti} mantiene i riferimenti agli account
 * appartenenti al gruppo, mentre il {@code ruoloBase} viene ereditato da tutti i membri.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class Gruppo implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nome;
    private String descrizione;
    private Ruolo ruoloBase;
    private List<Integer> idUtenti;

    /** Costruttore senza argomenti che inizializza la lista utenti vuota. */
    public Gruppo() {
        this.idUtenti = new ArrayList<>();
    }

    /**
     * Crea un gruppo con nome e ruolo base già specificati.
     *
     * @param nome il nome identificativo del gruppo
     * @param ruoloBase il ruolo condiviso da tutti i membri del gruppo
     */
    public Gruppo(String nome, Ruolo ruoloBase) {
        this();
        this.nome = nome;
        this.ruoloBase = ruoloBase;
    }

    /** @return l'identificativo univoco del gruppo nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare al gruppo. */
    public void setId(int id) { this.id = id; }
    /** @return il nome del gruppo. */
    public String getNome() { return nome; }
    /** @param n il nome da assegnare al gruppo. */
    public void setNome(String n) { this.nome = n; }
    /** @return la descrizione estesa dello scopo del gruppo. */
    public String getDescrizione() { return descrizione; }
    /** @param d la descrizione da impostare per il gruppo. */
    public void setDescrizione(String d) { this.descrizione = d; }
    /** @return il ruolo base condiviso da tutti i membri del gruppo. */
    public Ruolo getRuoloBase() { return ruoloBase; }
    /** @param r il ruolo base da assegnare al gruppo. */
    public void setRuoloBase(Ruolo r) { this.ruoloBase = r; }
    /** @return la lista degli ID degli utenti appartenenti al gruppo. */
    public List<Integer> getIdUtenti() { return idUtenti; }
    /** @param l la lista degli ID utenti da associare al gruppo. */
    public void setIdUtenti(List<Integer> l) { this.idUtenti = l; }
}
