package it.unipmn.hrp.model;

import java.io.Serializable;
/**
 * Rappresento un reparto ospedaliero, ovvero l'unità organizzativa a cui vengono assegnati
 * gli operatori sanitari e per cui vengono pianificati i turni nel sistema HRP.
 * Ogni reparto ha un codice univoco, un nome e un capo reparto identificato da {@code idCapoReparto},
 * che corrisponde all'operatore con ruolo di responsabile. I turni e le richieste di scambio
 * sono sempre contestualizzati in un reparto, e il DAO corrispondente si occupa di caricare
 * questa entità dal database SQLite per popolare le viste dell'interfaccia JavaFX.
 *
 * @author Pietro Mezzatesta
 */
public class Reparto implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nome;
    private String codice;
    private String descrizione;
    private int idCapoReparto;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public Reparto() {}

    /**
     * Crea un reparto con tutti i campi valorizzati.
     *
     * @param id l'identificativo univoco del reparto
     * @param nome il nome per esteso del reparto (es. "Cardiologia")
     * @param codice il codice breve del reparto (es. "CARD")
     * @param descrizione una descrizione testuale del reparto
     * @param idCapoReparto l'ID dell'operatore responsabile del reparto
     */
    public Reparto(int id, String nome, String codice, String descrizione, int idCapoReparto) {
        this.id = id;
        this.nome = nome;
        this.codice = codice;
        this.descrizione = descrizione;
        this.idCapoReparto = idCapoReparto;
    }

    /** @return l'identificativo univoco del reparto nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare al reparto. */
    public void setId(int id) { this.id = id; }
    /** @return il nome per esteso del reparto. */
    public String getNome() { return nome; }
    /** @param nome il nome del reparto da impostare. */
    public void setNome(String nome) { this.nome = nome; }
    /** @return il codice breve del reparto, univoco nel sistema. */
    public String getCodice() { return codice; }
    /** @param codice il codice identificativo del reparto. */
    public void setCodice(String codice) { this.codice = codice; }
    /** @return la descrizione estesa dello scopo e delle attività del reparto. */
    public String getDescrizione() { return descrizione; }
    /** @param d la descrizione del reparto da impostare. */
    public void setDescrizione(String d) { this.descrizione = d; }
    /** @return l'ID dell'operatore con ruolo di responsabile del reparto. */
    public int getIdCapoReparto() { return idCapoReparto; }
    /** @param id l'ID del capo reparto da impostare. */
    public void setIdCapoReparto(int id) { this.idCapoReparto = id; }

    /**
     * Restituisce una rappresentazione testuale del reparto nel formato "Nome (codice)",
     * usata nelle combo box e nelle tabelle dell'interfaccia grafica.
     *
     * @return la stringa identificativa del reparto
     */
    @Override
    public String toString() { return nome + " (" + codice + ")"; }
}
