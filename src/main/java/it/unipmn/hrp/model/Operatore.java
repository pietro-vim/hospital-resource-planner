package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import it.unipmn.hrp.enums.TipoContratto;

/**
 * Rappresento un operatore sanitario del sistema HRP, estendendo {@link Persona} con i dati
 * professionali necessari per la gestione dei turni ospedalieri: matricola, reparto di
 * assegnazione, tipo di contratto e data di assunzione.
 * Sono l'entità centrale dell'applicazione: l'algoritmo di pianificazione mi usa per
 * verificare la disponibilità e le competenze, i DAO mi persistono nel database SQLite e i
 * controller mi visualizzano nell'interfaccia JavaFX. Mantengo anche la lista delle
 * {@link Certificazione} possedute, caricate dal DAO dedicato.
 *
 * @author Ossama Boulakhdar
 */
public class Operatore extends Persona implements Serializable {

    private static final long serialVersionUID = 1L;

    private String matricola;
    private int idReparto;
    private TipoContratto tipoContratto;
    private LocalDate dataAssunzione;
    private List<Certificazione> certificazioni;

    /** Costruttore senza argomenti che inizializza la lista certificazioni vuota. */
    public Operatore() {
        super();
        this.certificazioni = new ArrayList<>();
    }

    /**
     * Crea un operatore con tutti i campi anagrafici e professionali valorizzati.
     *
     * @param id l'identificativo univoco dell'operatore
     * @param nome il nome dell'operatore
     * @param cognome il cognome dell'operatore
     * @param codiceFiscale il codice fiscale
     * @param dataNascita la data di nascita
     * @param email l'indirizzo email
     * @param telefono il numero di telefono
     * @param matricola la matricola aziendale univoca
     * @param idReparto l'ID del reparto di assegnazione
     * @param tipoContratto la tipologia contrattuale
     * @param dataAssunzione la data di inizio rapporto lavorativo
     */
    public Operatore(int id, String nome, String cognome, String codiceFiscale,
                     LocalDate dataNascita, String email, String telefono,
                     String matricola, int idReparto, TipoContratto tipoContratto,
                     LocalDate dataAssunzione) {
        super(id, nome, cognome, codiceFiscale, dataNascita, email, telefono);
        this.matricola = matricola;
        this.idReparto = idReparto;
        this.tipoContratto = tipoContratto;
        this.dataAssunzione = dataAssunzione;
        this.certificazioni = new ArrayList<>();
    }

    /** @return la matricola aziendale univoca dell'operatore. */
    public String getMatricola() { return matricola; }
    /** @param m la matricola da assegnare all'operatore. */
    public void setMatricola(String m) { this.matricola = m; }
    /** @return l'ID del reparto a cui l'operatore è correntemente assegnato. */
    public int getIdReparto() { return idReparto; }
    /** @param id l'ID del reparto di assegnazione. */
    public void setIdReparto(int id) { this.idReparto = id; }
    /** @return la tipologia contrattuale dell'operatore. */
    public TipoContratto getTipoContratto() { return tipoContratto; }
    /** @param t la tipologia contrattuale da impostare. */
    public void setTipoContratto(TipoContratto t) { this.tipoContratto = t; }
    /** @return la data in cui l'operatore è entrato in servizio. */
    public LocalDate getDataAssunzione() { return dataAssunzione; }
    /** @param d la data di assunzione da impostare. */
    public void setDataAssunzione(LocalDate d) { this.dataAssunzione = d; }
    /** @return la lista delle certificazioni professionali possedute dall'operatore. */
    public List<Certificazione> getCertificazioni() { return certificazioni; }
    /** @param c la lista di certificazioni da associare all'operatore. */
    public void setCertificazioni(List<Certificazione> c) { this.certificazioni = c; }

    /**
     * Restituisce una rappresentazione testuale dell'operatore nel formato "Cognome Nome (matricola)",
     * usata principalmente nelle combo box e nelle tabelle dell'interfaccia grafica.
     *
     * @return la stringa identificativa dell'operatore
     */
    @Override
    public String toString() {
        return getCognome() + " " + getNome() + " (" + matricola + ")";
    }
}
