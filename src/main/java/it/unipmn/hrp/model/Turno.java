package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.util.AppConfig;

/**
 * Rappresento un turno lavorativo assegnato a un operatore in un reparto per una specifica data.
 * Ogni turno ha un tipo (MATTINO, POMERIGGIO, NOTTE, RIPOSO) che determina le ore lavorate
 * calcolate tramite {@link #getOreLavorate()} in base alla configurazione di {@link it.unipmn.hrp.util.AppConfig}.
 * Vengo creato da {@link it.unipmn.hrp.service.impl.GestioneTurniService} e validato dalle regole CCNL
 * implementate nel package {@code validation}.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class Turno implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private LocalDate data;
    private TipoTurno tipo;
    private int idOperatore;
    private int idReparto;
    private boolean confermato;

    /** Costruisce un turno vuoto, usato dal mapper DAO durante il caricamento dal database. */
    public Turno() {}

    /**
     * Costruisce un turno con tutti i campi essenziali.
     * @param id identificativo del turno
     * @param data data del turno
     * @param tipo tipo di fascia oraria (MATTINO, POMERIGGIO, NOTTE, RIPOSO)
     * @param idOperatore identificativo dell'operatore assegnato
     * @param idReparto identificativo del reparto di appartenenza
     */
    public Turno(int id, LocalDate data, TipoTurno tipo, int idOperatore, int idReparto) {
        this.id = id;
        this.data = data;
        this.tipo = tipo;
        this.idOperatore = idOperatore;
        this.idReparto = idReparto;
        this.confermato = false;
    }

    /**
     * Restituisce id.
     * @return id
     */
    public int getId() { return id; }
    /**
     * Imposta id.
     * @param id id
     */
    public void setId(int id) { this.id = id; }
    /**
     * Restituisce data.
     * @return data
     */
    public LocalDate getData() { return data; }
    /**
     * Imposta data.
     * @param data data
     */
    public void setData(LocalDate data) { this.data = data; }
    /**
     * Restituisce tipo.
     * @return tipo
     */
    public TipoTurno getTipo() { return tipo; }
    /**
     * Imposta tipo.
     * @param tipo tipo
     */
    public void setTipo(TipoTurno tipo) { this.tipo = tipo; }
    /**
     * Restituisce id operatore.
     * @return id operatore
     */
    public int getIdOperatore() { return idOperatore; }
    /**
     * Imposta id operatore.
     * @param id id
     */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /**
     * Restituisce id reparto.
     * @return id reparto
     */
    public int getIdReparto() { return idReparto; }
    /**
     * Imposta id reparto.
     * @param id id
     */
    public void setIdReparto(int id) { this.idReparto = id; }
    /**
     * Verifica se confermato.
     * @return confermato
     */
    public boolean isConfermato() { return confermato; }
    /**
     * Imposta confermato.
     * @param c c
     */
    public void setConfermato(boolean c) { this.confermato = c; }

    /** Calcola le ore lavorate per questo turno in base al tipo e alla configurazione dell'applicazione. */
    public int getOreLavorate() {
        int oreMattino = Integer.parseInt(AppConfig.getInstance().get("turno.ore.mattino", "7"));
        int orePomeriggio = Integer.parseInt(AppConfig.getInstance().get("turno.ore.pomeriggio", "7"));
        int oreNotte = Integer.parseInt(AppConfig.getInstance().get("turno.ore.notte", "10"));
        return switch (tipo) {
            case MATTINO -> oreMattino;
            case POMERIGGIO -> orePomeriggio;
            case NOTTE -> oreNotte;
            case RIPOSO -> 0;
        };
    }
}
