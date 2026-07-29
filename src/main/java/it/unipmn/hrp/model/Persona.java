package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Rappresento l'anagrafica di base di qualsiasi persona presente nel sistema HRP, raccogliendo
 * i dati comuni come nome, cognome, codice fiscale, data di nascita, email e telefono.
 * Esisto come superclasse per evitare la duplicazione di questi campi in tutte le entità
 * personali: {@link Operatore} mi estende aggiungendo i dati professionali. Fornisco anche
 * il metodo di utilità {@code getNomeCompleto()} usato diffusamente nell'interfaccia grafica
 * per visualizzare i nominativi in modo uniforme.
 *
 * @author Ossama Boulakhdar
 */
public class Persona implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nome;
    private String cognome;
    private String codiceFiscale;
    private LocalDate dataNascita;
    private String email;
    private String telefono;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public Persona() {}

    /**
     * Crea una persona con tutti i campi anagrafici principali valorizzati.
     *
     * @param id l'identificativo univoco della persona
     * @param nome il nome di battesimo
     * @param cognome il cognome
     * @param codiceFiscale il codice fiscale italiano
     * @param dataNascita la data di nascita
     * @param email l'indirizzo email di contatto
     * @param telefono il numero di telefono
     */
    public Persona(int id, String nome, String cognome, String codiceFiscale,
                   LocalDate dataNascita, String email, String telefono) {
        this.id = id;
        this.nome = nome;
        this.cognome = cognome;
        this.codiceFiscale = codiceFiscale;
        this.dataNascita = dataNascita;
        this.email = email;
        this.telefono = telefono;
    }

    /** @return l'identificativo univoco della persona nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare. */
    public void setId(int id) { this.id = id; }
    /** @return il nome di battesimo della persona. */
    public String getNome() { return nome; }
    /** @param nome il nome da impostare. */
    public void setNome(String nome) { this.nome = nome; }
    /** @return il cognome della persona. */
    public String getCognome() { return cognome; }
    /** @param cognome il cognome da impostare. */
    public void setCognome(String cognome) { this.cognome = cognome; }
    /** @return il codice fiscale della persona. */
    public String getCodiceFiscale() { return codiceFiscale; }
    /** @param cf il codice fiscale da impostare. */
    public void setCodiceFiscale(String cf) { this.codiceFiscale = cf; }
    /** @return la data di nascita della persona. */
    public LocalDate getDataNascita() { return dataNascita; }
    /** @param d la data di nascita da impostare. */
    public void setDataNascita(LocalDate d) { this.dataNascita = d; }
    /** @return l'indirizzo email della persona. */
    public String getEmail() { return email; }
    /** @param email l'email da impostare. */
    public void setEmail(String email) { this.email = email; }
    /** @return il numero di telefono della persona. */
    public String getTelefono() { return telefono; }
    /** @param telefono il numero di telefono da impostare. */
    public void setTelefono(String telefono) { this.telefono = telefono; }

    /**
     * Restituisce il nome completo concatenando nome e cognome, usato diffusamente nell'UI.
     *
     * @return la stringa "Nome Cognome"
     */
    public String getNomeCompleto() { return nome + " " + cognome; }

    /**
     * Restituisce una rappresentazione testuale nel formato "Nome Cognome (codiceFiscale)".
     *
     * @return la stringa identificativa della persona
     */
    @Override
    public String toString() { return getNomeCompleto() + " (" + codiceFiscale + ")"; }
}
