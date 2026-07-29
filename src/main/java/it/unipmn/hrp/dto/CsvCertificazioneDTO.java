package it.unipmn.hrp.dto;

import java.io.Serializable;

/**
 * Rappresento un oggetto di trasferimento dati usato per l'import e l'export CSV
 * delle certificazioni professionali del personale sanitario.
 * Ogni riga del file CSV viene mappata su un'istanza di questa classe prima di essere
 * validata e persista tramite il servizio certificazioni.
 * Il campo {@code errore} viene popolato quando la riga non è importabile,
 * permettendo di segnalare all'utente le righe problematiche senza interrompere l'import.
 *
 * @author Ossama Boulakhdar
 */
public class CsvCertificazioneDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Matricola dell'operatore a cui appartiene la certificazione. */
    private String matricola;

    private String tipo;
    private String dataRilascio;
    private String dataScadenza;
    private String ente;
    /** Messaggio di errore popolato se la riga non è importabile. */
    private String errore;

    /** Costruisco un DTO vuoto; i campi vengono popolati dal parser CSV. */
    public CsvCertificazioneDTO() {}

    /** @return la matricola dell'operatore a cui appartiene la certificazione */
    public String getMatricola() { return matricola; }
    /** @param matricola la matricola dell'operatore */
    public void setMatricola(String matricola) { this.matricola = matricola; }

    /** @return il tipo di certificazione come stringa (corrisponde a {@code TipoCertificazione}) */
    public String getTipo() { return tipo; }
    /** @param tipo il tipo di certificazione */
    public void setTipo(String tipo) { this.tipo = tipo; }

    /** @return la data di rilascio della certificazione nel formato yyyy-MM-dd */
    public String getDataRilascio() { return dataRilascio; }
    /** @param dataRilascio la data di rilascio nel formato yyyy-MM-dd */
    public void setDataRilascio(String dataRilascio) { this.dataRilascio = dataRilascio; }

    /** @return la data di scadenza della certificazione nel formato yyyy-MM-dd */
    public String getDataScadenza() { return dataScadenza; }
    /** @param dataScadenza la data di scadenza nel formato yyyy-MM-dd */
    public void setDataScadenza(String dataScadenza) { this.dataScadenza = dataScadenza; }

    /** @return l'ente che ha rilasciato la certificazione */
    public String getEnte() { return ente; }
    /** @param ente l'ente certificatore */
    public void setEnte(String ente) { this.ente = ente; }

    /** @return il messaggio di errore se la riga CSV non è importabile, altrimenti {@code null} */
    public String getErrore() { return errore; }
    /** @param errore il messaggio di errore da associare alla riga problematica */
    public void setErrore(String errore) { this.errore = errore; }
}
