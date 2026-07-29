package it.unipmn.hrp.dto;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Rappresento un turno arricchito con le informazioni anagrafiche dell'operatore assegnato
 * e il nome del reparto, destinato alla visualizzazione nel calendario e nelle tabelle dell'UI.
 * Evito di dover eseguire join aggiuntivi nel livello di presentazione unendo già a livello
 * di servizio i dati del turno con quelli dell'operatore e del reparto.
 * Vengo prodotto dal servizio turni e consumato dai controller JavaFX per popolare
 * le viste del calendario mensile e le tabelle riepilogative.
 *
 * @author Ossama Boulakhdar
 */
public class TurnoCompletoDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int idTurno;
    private int idOperatore;
    private LocalDate data;
    private TipoTurno tipoTurno;
    private String nomeOperatore;
    private String cognomeOperatore;
    private String nomeReparto;

    /**
     * Costruisco un DTO con tutti i dati necessari alla visualizzazione del turno.
     *
     * @param idTurno l'identificativo univoco del turno nel database
     * @param idOperatore l'identificativo dell'operatore assegnato al turno
     * @param data la data in cui si svolge il turno
     * @param tipoTurno la fascia oraria del turno (MATTINO, POMERIGGIO, NOTTE)
     * @param nomeOperatore il nome dell'operatore assegnato
     * @param cognomeOperatore il cognome dell'operatore assegnato
     * @param nomeReparto il nome del reparto in cui si svolge il turno
     */
    public TurnoCompletoDTO(int idTurno, int idOperatore, LocalDate data, TipoTurno tipoTurno, String nomeOperatore, String cognomeOperatore, String nomeReparto){
        this.idTurno = idTurno;
        this.idOperatore = idOperatore;
        this.data = data;
        this.tipoTurno = tipoTurno;
        this.nomeOperatore = nomeOperatore;
        this.cognomeOperatore = cognomeOperatore;
        this.nomeReparto = nomeReparto;
    }

    /** @return l'identificativo univoco del turno */
    public int getIdTurno() { return idTurno; }
    /** @param idTurno l'ID del turno */
    public void setIdTurno(int idTurno) { this.idTurno = idTurno; }

    /** @return l'identificativo dell'operatore assegnato al turno */
    public int getIdOperatore() { return idOperatore; }
    /** @param idOperatore l'ID dell'operatore assegnato */
    public void setIdOperatore(int idOperatore) { this.idOperatore = idOperatore; }

    /** @return la data in cui si svolge il turno */
    public LocalDate getData() {
        return data;
    }

    /** @param data la data del turno */
    public void setData(LocalDate data) {
        this.data = data;
    }

    /** @return la fascia oraria del turno (MATTINO, POMERIGGIO, NOTTE, RIPOSO) */
    public TipoTurno getTipoTurno() {
        return tipoTurno;
    }

    /** @param tipoTurno la fascia oraria del turno */
    public void setTipoTurno(TipoTurno tipoTurno) {
        this.tipoTurno = tipoTurno;
    }

    /** @return il nome dell'operatore assegnato al turno */
    public String getNomeOperatore() {
        return nomeOperatore;
    }

    /** @param nomeOperatore il nome dell'operatore */
    public void setNomeOperatore(String nomeOperatore) {
        this.nomeOperatore = nomeOperatore;
    }

    /** @return il cognome dell'operatore assegnato al turno */
    public String getCognomeOperatore() {
        return cognomeOperatore;
    }

    /** @param cognomeOperatore il cognome dell'operatore */
    public void setCognomeOperatore(String cognomeOperatore) {
        this.cognomeOperatore = cognomeOperatore;
    }

    /** @return il nome del reparto in cui si svolge il turno */
    public String getNomeReparto() {
        return nomeReparto;
    }

    /** @param nomeReparto il nome del reparto */
    public void setNomeReparto(String nomeReparto) {
        this.nomeReparto = nomeReparto;
    }
}