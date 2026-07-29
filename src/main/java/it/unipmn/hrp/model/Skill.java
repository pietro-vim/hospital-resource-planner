package it.unipmn.hrp.model;

import java.io.Serializable;

import it.unipmn.hrp.enums.TipoSkill;

/**
 * Rappresento una competenza professionale (skill) che può essere posseduta da un operatore
 * o richiesta da un reparto per coprire determinati turni. Ogni skill ha un codice univoco,
 * un nome descrittivo e un tipo (medica, tecnica, generica) definito da {@link it.unipmn.hrp.enums.TipoSkill}.
 * Il legame tra skill e operatori è gestito da {@link it.unipmn.hrp.model.OperatoreSkill},
 * mentre {@link it.unipmn.hrp.dao.impl.SkillDAOImpl} si occupa della persistenza.
 *
 * @author Ossama Boulakhdar
 */
public class Skill implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String codice;
    private String nome;
    private String descrizione;
    private TipoSkill tipo;

    /**
     * Crea una skill vuota, pronta per essere valorizzata tramite setter.
     */
    public Skill() {}

    /**
     * Crea una skill con i campi principali già impostati.
     * @param codice codice identificativo univoco della skill
     * @param nome nome descrittivo della competenza
     * @param tipo categoria della skill (medica, tecnica o generica)
     */
    public Skill(String codice, String nome, TipoSkill tipo) {
        this.codice = codice;
        this.nome = nome;
        this.tipo = tipo;
    }

    /** Restituisce l'identificativo numerico della skill nel database. */
    public int getId() { return id; }
    /** Imposta l'identificativo assegnato dal database. @param id id della skill */
    public void setId(int id) { this.id = id; }
    /** Restituisce il codice testuale univoco della skill. */
    public String getCodice() { return codice; }
    /** Imposta il codice univoco della skill. @param c codice da assegnare */
    public void setCodice(String c) { this.codice = c; }
    /** Restituisce il nome descrittivo della competenza. */
    public String getNome() { return nome; }
    /** Imposta il nome della competenza. @param n nome da assegnare */
    public void setNome(String n) { this.nome = n; }
    /** Restituisce la descrizione estesa della skill. */
    public String getDescrizione() { return descrizione; }
    /** Imposta la descrizione della skill. @param d testo descrittivo */
    public void setDescrizione(String d) { this.descrizione = d; }
    /** Restituisce la categoria della skill. */
    public TipoSkill getTipo() { return tipo; }
    /** Imposta la categoria della skill. @param t tipo da assegnare */
    public void setTipo(TipoSkill t) { this.tipo = t; }
}
