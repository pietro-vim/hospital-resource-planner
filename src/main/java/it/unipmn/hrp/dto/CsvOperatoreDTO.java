package it.unipmn.hrp.dto;

import java.io.Serializable;

/**
 * Rappresento un oggetto di trasferimento dati usato per l'import CSV massivo di operatori
 * sanitari nel sistema HRP.
 * Ogni riga del file CSV viene mappata su un'istanza di questa classe prima che i dati
 * vengano validati e salvati nel database tramite il servizio operatori.
 * Raccolgo sia i dati anagrafici dell'operatore sia le credenziali di accesso al sistema,
 * permettendo di creare in un'unica operazione l'operatore e il relativo account utente.
 *
 * @author Pietro Mezzatesta
 */
public class CsvOperatoreDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nome;
    private String cognome;
    private String codiceFiscale;
    private String dataNascita;      // yyyy-MM-dd
    private String email;
    private String telefono;
    private String matricola;
    private String codiceReparto;
    private String tipoContratto;
    private String dataAssunzione;   // yyyy-MM-dd
    private String usernameUtente;   // credenziali accesso
    private String ruoloUtente;      // Ruolo enum

    /** Costruisco un DTO vuoto; i campi vengono popolati dal parser CSV durante l'import. */
    public CsvOperatoreDTO() {}

    /** @return il nome dell'operatore */
    public String getNome() { return nome; }
    /** @param n il nome dell'operatore */
    public void setNome(String n) { this.nome = n; }
    /** @return il cognome dell'operatore */
    public String getCognome() { return cognome; }
    /** @param c il cognome dell'operatore */
    public void setCognome(String c) { this.cognome = c; }
    /** @return il codice fiscale dell'operatore */
    public String getCodiceFiscale() { return codiceFiscale; }
    /** @param cf il codice fiscale dell'operatore */
    public void setCodiceFiscale(String cf) { this.codiceFiscale = cf; }
    /** @return la data di nascita nel formato yyyy-MM-dd */
    public String getDataNascita() { return dataNascita; }
    /** @param d la data di nascita nel formato yyyy-MM-dd */
    public void setDataNascita(String d) { this.dataNascita = d; }
    /** @return l'indirizzo email dell'operatore */
    public String getEmail() { return email; }
    /** @param e l'indirizzo email dell'operatore */
    public void setEmail(String e) { this.email = e; }
    /** @return il numero di telefono dell'operatore */
    public String getTelefono() { return telefono; }
    /** @param t il numero di telefono dell'operatore */
    public void setTelefono(String t) { this.telefono = t; }
    /** @return la matricola identificativa dell'operatore */
    public String getMatricola() { return matricola; }
    /** @param m la matricola dell'operatore */
    public void setMatricola(String m) { this.matricola = m; }
    /** @return il codice del reparto di assegnazione dell'operatore */
    public String getCodiceReparto() { return codiceReparto; }
    /** @param c il codice del reparto */
    public void setCodiceReparto(String c) { this.codiceReparto = c; }
    /** @return il tipo di contratto come stringa (corrisponde a {@code TipoContratto}) */
    public String getTipoContratto() { return tipoContratto; }
    /** @param t il tipo di contratto dell'operatore */
    public void setTipoContratto(String t) { this.tipoContratto = t; }
    /** @return la data di assunzione nel formato yyyy-MM-dd */
    public String getDataAssunzione() { return dataAssunzione; }
    /** @param d la data di assunzione nel formato yyyy-MM-dd */
    public void setDataAssunzione(String d) { this.dataAssunzione = d; }
    /** @return lo username per l'accesso al sistema dell'operatore */
    public String getUsernameUtente() { return usernameUtente; }
    /** @param u lo username dell'account utente da creare */
    public void setUsernameUtente(String u) { this.usernameUtente = u; }
    /** @return il ruolo assegnato all'utente come stringa (corrisponde a {@code Ruolo}) */
    public String getRuoloUtente() { return ruoloUtente; }
    /** @param r il ruolo dell'account utente da creare */
    public void setRuoloUtente(String r) { this.ruoloUtente = r; }
}
