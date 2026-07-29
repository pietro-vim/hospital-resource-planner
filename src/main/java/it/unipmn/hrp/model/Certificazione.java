package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.TipoCertificazione;

/**
 * Rappresento una certificazione professionale conseguita da un operatore sanitario, come
 * l'ACLS o la patente BLS-D. Ogni certificazione è legata a un {@link Operatore} tramite
 * {@code idOperatore} e può avere una data di scadenza oltre la quale non risulta più valida.
 * Sono usata dall'algoritmo di pianificazione per verificare che gli operatori assegnati ai
 * turni possiedano le qualifiche necessarie, e dai controller per avvisare in anticipo le
 * certificazioni in scadenza imminente.
 *
 * @author Ossama Boulakhdar
 */
public class Certificazione implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int idOperatore;
    private TipoCertificazione tipo;
    private LocalDate dataRilascio;
    private LocalDate dataScadenza;
    private String ente;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public Certificazione() {}

    /**
     * Crea una certificazione con tutti i campi principali valorizzati.
     *
     * @param id l'identificativo univoco della certificazione
     * @param idOperatore l'operatore a cui appartiene la certificazione
     * @param tipo la categoria della certificazione (es. ACLS, BLS)
     * @param dataRilascio la data in cui è stata conseguita
     * @param dataScadenza la data oltre la quale non è più valida (può essere null se non scade)
     * @param ente l'ente o l'istituzione che ha rilasciato la certificazione
     */
    public Certificazione(int id, int idOperatore, TipoCertificazione tipo,
                          LocalDate dataRilascio, LocalDate dataScadenza, String ente) {
        this.id = id;
        this.idOperatore = idOperatore;
        this.tipo = tipo;
        this.dataRilascio = dataRilascio;
        this.dataScadenza = dataScadenza;
        this.ente = ente;
    }

    /** @return l'identificativo univoco della certificazione nel database. */
    public int getId() { return id; }
    /** @param id l'identificativo da assegnare. */
    public void setId(int id) { this.id = id; }
    /** @return l'ID dell'operatore a cui appartiene questa certificazione. */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore proprietario. */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return la categoria della certificazione secondo l'enumerazione {@code TipoCertificazione}. */
    public TipoCertificazione getTipo() { return tipo; }
    /** @param t la categoria della certificazione da impostare. */
    public void setTipo(TipoCertificazione t) { this.tipo = t; }
    /** @return la data in cui la certificazione è stata conseguita. */
    public LocalDate getDataRilascio() { return dataRilascio; }
    /** @param d la data di conseguimento da impostare. */
    public void setDataRilascio(LocalDate d) { this.dataRilascio = d; }
    /** @return la data di scadenza della certificazione, oppure null se non ha scadenza. */
    public LocalDate getDataScadenza() { return dataScadenza; }
    /** @param d la data di scadenza da impostare. */
    public void setDataScadenza(LocalDate d) { this.dataScadenza = d; }
    /** @return il nome dell'ente che ha rilasciato la certificazione. */
    public String getEnte() { return ente; }
    /** @param ente il nome dell'ente emittente. */
    public void setEnte(String ente) { this.ente = ente; }

    /**
     * Verifica che la certificazione sia ancora valida alla data odierna.
     * Restituisce {@code true} anche quando la data di scadenza non è impostata.
     *
     * @return true se la certificazione non è ancora scaduta
     */
    public boolean isValida() {
        return dataScadenza == null || !LocalDate.now().isAfter(dataScadenza);
    }

    /**
     * Controlla se la certificazione scadrà entro il numero di giorni indicato,
     * utile per generare notifiche di preavviso in anticipo.
     *
     * @param giorniPreavviso numero di giorni di anticipo rispetto alla scadenza
     * @return true se la scadenza cade entro la finestra temporale specificata
     */
    public boolean isInScadenza(int giorniPreavviso) {
        if (dataScadenza == null) return false;
        return LocalDate.now().plusDays(giorniPreavviso).isAfter(dataScadenza);
    }
}
