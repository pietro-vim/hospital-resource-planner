package it.unipmn.hrp.dto;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Rappresento una versione semplificata e arricchita di una richiesta (ferie, permessi, scambi)
 * destinata alla visualizzazione nell'interfaccia di gestione HR e del capo reparto.
 * Combino i dati essenziali della richiesta con le informazioni dell'operatore richiedente
 * e dell'eventuale destinatario (nel caso di scambi turno), evitando di esporre l'intera entità
 * di dominio al livello di presentazione.
 * Vengo prodotto dal servizio richieste e utilizzato nelle tabelle di revisione
 * per consentire l'approvazione o il rifiuto rapido da parte del responsabile.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestaGestioneDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int idRichiesta;
    private String richiedente; // "Nome Cognome"
    private String destinatario; // "Nome Cognome" (solo per scambi)
    private String tipo;
    private LocalDate dataInizio;
    private LocalDate dataFine;
    private StatoRichiesta stato;
    private int idReparto;
    private String repartoNome;
    private String descrizioneRichiesta;
    private String motivazioneEsito;
    private boolean accettataDestinatario; // Flag per scambi: indica se il destinatario ha accettato
    
    /**
     * Costruisco un DTO con i dati minimi obbligatori della richiesta.
     * I campi facoltativi come reparto, motivazione e destinatario vengono
     * valorizzati successivamente tramite i setter.
     *
     * @param idRichiesta l'identificativo univoco della richiesta nel database
     * @param richiedente il nome completo dell'operatore che ha inoltrato la richiesta
     * @param tipo la tipologia della richiesta (es. FERIE, PERMESSO, SCAMBIO)
     * @param dataInizio la data di inizio del periodo richiesto
     * @param dataFine la data di fine del periodo richiesto
     * @param stato lo stato corrente della richiesta nel workflow di approvazione
     */
        public RichiestaGestioneDTO(int idRichiesta, String richiedente, String tipo,
                        LocalDate dataInizio, LocalDate dataFine, StatoRichiesta stato) {
        this.idRichiesta = idRichiesta;
                this.richiedente = richiedente;
                this.destinatario = "";
                this.tipo = tipo;
                this.dataInizio = dataInizio;
                this.dataFine = dataFine;
                this.stato = stato;
                this.descrizioneRichiesta = "";
                this.motivazioneEsito = "";
                this.accettataDestinatario = false;
    }

    /** @return l'ID del reparto a cui appartiene il richiedente */
        public int getIdReparto() {
            return idReparto;
        }

    /** @param idReparto l'ID del reparto del richiedente */
        public void setIdReparto(int idReparto) {
            this.idReparto = idReparto;
        }

    /** @return il nome del reparto a cui appartiene il richiedente */
        public String getRepartoNome() {
            return repartoNome;
        }

    /** @param repartoNome il nome del reparto */
        public void setRepartoNome(String repartoNome) {
            this.repartoNome = repartoNome;
        }

    /** @return l'identificativo univoco della richiesta */
    public int getIdRichiesta() {
        return idRichiesta;
    }

    /** @return il nome completo dell'operatore che ha inoltrato la richiesta */
    public String getRichiedente() {
        return richiedente;
    }

    /** @param richiedente il nome completo del richiedente */
    public void setRichiedente(String richiedente) {
        this.richiedente = richiedente;
    }

    /** @return il nome del destinatario dello scambio turno, vuoto per ferie e permessi */
    public String getDestinatario() {
        return destinatario;
    }

    /** @param destinatario il nome del destinatario dello scambio turno */
    public void setDestinatario(String destinatario) {
        this.destinatario = destinatario;
    }

    /** @return la tipologia della richiesta (FERIE, PERMESSO, SCAMBIO) */
    public String getTipo() {
        return tipo;
    }

    /** @param tipo la tipologia della richiesta */
    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    /** @return la data di inizio del periodo richiesto */
    public LocalDate getDataInizio() {
        return dataInizio;
    }

    /** @param dataInizio la data di inizio del periodo */
    public void setDataInizio(LocalDate dataInizio) {
        this.dataInizio = dataInizio;
    }

    /** @return la data di fine del periodo richiesto */
    public LocalDate getDataFine() {
        return dataFine;
    }

    /** @param dataFine la data di fine del periodo */
    public void setDataFine(LocalDate dataFine) {
        this.dataFine = dataFine;
    }

    /** @return lo stato corrente della richiesta nel workflow di approvazione */
    public StatoRichiesta getStato() {
        return stato;
    }

    /** @param stato il nuovo stato della richiesta */
    public void setStato(StatoRichiesta stato) {
        this.stato = stato;
    }

    /** @return la descrizione testuale inserita dall'operatore al momento della richiesta */
    public String getDescrizioneRichiesta() {
        return descrizioneRichiesta;
    }

    /** @param descrizioneRichiesta la descrizione della richiesta */
    public void setDescrizioneRichiesta(String descrizioneRichiesta) {
        this.descrizioneRichiesta = descrizioneRichiesta;
    }

    /** @return la motivazione fornita dal responsabile in fase di approvazione o rifiuto */
    public String getMotivazioneEsito() {
        return motivazioneEsito;
    }

    /** @param motivazioneEsito la motivazione dell'esito della richiesta */
    public void setMotivazioneEsito(String motivazioneEsito) {
        this.motivazioneEsito = motivazioneEsito;
    }

    /**
     * Verifico se il destinatario di uno scambio turno ha già accettato la proposta.
     *
     * @return {@code true} se il destinatario ha accettato lo scambio
     */
    public boolean isAccettataDestinatario() {
        return accettataDestinatario;
    }

    /** @param accettataDestinatario {@code true} se il destinatario ha accettato lo scambio */
    public void setAccettataDestinatario(boolean accettataDestinatario) {
        this.accettataDestinatario = accettataDestinatario;
    }
}