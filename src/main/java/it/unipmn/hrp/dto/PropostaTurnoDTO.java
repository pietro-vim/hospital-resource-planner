package it.unipmn.hrp.dto;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Rappresento una proposta di assegnazione turno prodotta dal motore di pianificazione
 * ottimizzata del sistema HRP.
 * Ogni istanza suggerisce l'abbinamento di un operatore a un turno specifico in una data,
 * corredata da un punteggio che riflette quanto l'assegnazione sia ottimale
 * rispetto ai vincoli contrattuali e alle preferenze del personale.
 * Vengo usato dal controller per presentare all'utente HR le proposte prima della
 * conferma definitiva, e posso includere una motivazione testuale per spiegare il punteggio.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class PropostaTurnoDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDate data;
    private TipoTurno tipo;
    private int idOperatore;
    private String nomeOperatore;
    private int idReparto;
    private String nomeReparto;
    private double punteggio;
    private String motivazione;

    /** Costruisco una proposta vuota; i campi vengono popolati dall'algoritmo di pianificazione. */
    public PropostaTurnoDTO() {}

    /**
     * Costruisco una proposta completa con tutti i dati necessari alla presentazione.
     *
     * @param data la data del turno proposto
     * @param tipo il tipo di turno (MATTINO, POMERIGGIO, NOTTE)
     * @param idOperatore l'identificativo dell'operatore proposto
     * @param nomeOperatore il nome visualizzabile dell'operatore
     * @param idReparto l'identificativo del reparto di destinazione
     * @param nomeReparto il nome del reparto di destinazione
     * @param punteggio il punteggio di ottimalità dell'assegnazione
     */
    public PropostaTurnoDTO(LocalDate data, TipoTurno tipo, int idOperatore,
                             String nomeOperatore, int idReparto, String nomeReparto,
                             double punteggio) {
        this.data = data;
        this.tipo = tipo;
        this.idOperatore = idOperatore;
        this.nomeOperatore = nomeOperatore;
        this.idReparto = idReparto;
        this.nomeReparto = nomeReparto;
        this.punteggio = punteggio;
    }

    /** @return la data del turno proposto */
    public LocalDate getData() { return data; }
    /** @param d la data del turno */
    public void setData(LocalDate d) { this.data = d; }
    /** @return il tipo di turno proposto (MATTINO, POMERIGGIO, NOTTE) */
    public TipoTurno getTipo() { return tipo; }
    /** @param t il tipo di turno */
    public void setTipo(TipoTurno t) { this.tipo = t; }
    /** @return l'ID dell'operatore proposto per il turno */
    public int getIdOperatore() { return idOperatore; }
    /** @param id l'ID dell'operatore */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /** @return il nome visualizzabile dell'operatore proposto */
    public String getNomeOperatore() { return nomeOperatore; }
    /** @param n il nome dell'operatore */
    public void setNomeOperatore(String n) { this.nomeOperatore = n; }
    /** @return l'ID del reparto in cui si svolge il turno */
    public int getIdReparto() { return idReparto; }
    /** @param id l'ID del reparto */
    public void setIdReparto(int id) { this.idReparto = id; }
    /** @return il nome del reparto in cui si svolge il turno */
    public String getNomeReparto() { return nomeReparto; }
    /** @param n il nome del reparto */
    public void setNomeReparto(String n) { this.nomeReparto = n; }
    /** @return il punteggio di ottimalità dell'assegnazione calcolato dall'algoritmo */
    public double getPunteggio() { return punteggio; }
    /** @param p il punteggio di ottimalità */
    public void setPunteggio(double p) { this.punteggio = p; }
    /** @return la motivazione testuale che spiega il punteggio assegnato alla proposta */
    public String getMotivazione() { return motivazione; }
    /** @param m la motivazione della proposta */
    public void setMotivazione(String m) { this.motivazione = m; }
}
