package it.unipmn.hrp.dto;

import java.io.Serializable;

/**
 * Raccolgo gli indicatori chiave di prestazione (KPI) aggregati per un reparto
 * ospedaliero in un dato periodo di analisi.
 * Vengo prodotto dal servizio di reportistica e utilizzato dalla dashboard HR
 * per visualizzare statistiche come il tasso di copertura turni, le ore lavorate,
 * le assenze e il tasso di turnover del personale.
 * Sono un DTO di sola lettura destinato alla presentazione, non alla persistenza.
 *
 * @author Ossama Boulakhdar
 */
public class KpiRepartoDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nomeReparto;
    private int totaleTurniPianificati;
    private int turniScoperti;
    private double percentualeCopertura;
    private int oreOrdinarie;
    private int oreStrordinario;
    private int totaleAssenze;
    private int assenzeFerie;
    private int assenzePermessi;
    private double tassoTurnover;

    /**
     * Costruisco un DTO per il reparto indicato con tutti i contatori inizializzati a zero.
     *
     * @param nomeReparto il nome del reparto per cui calcolo i KPI
     */
    public KpiRepartoDTO(String nomeReparto) {
        this.nomeReparto = nomeReparto;
    }

    /** @return il nome del reparto a cui si riferiscono questi KPI */
    public String getNomeReparto() { return nomeReparto; }
    /** @param n il nome del reparto */
    public void setNomeReparto(String n) { this.nomeReparto = n; }
    /** @return il numero totale di turni pianificati nel periodo */
    public int getTotaleTurniPianificati() { return totaleTurniPianificati; }
    /** @param t il numero totale di turni pianificati */
    public void setTotaleTurniPianificati(int t) { this.totaleTurniPianificati = t; }
    /** @return il numero di turni rimasti scoperti (senza operatore assegnato) */
    public int getTurniScoperti() { return turniScoperti; }
    /** @param t il numero di turni scoperti */
    public void setTurniScoperti(int t) { this.turniScoperti = t; }
    /** @return la percentuale di copertura turni sul totale pianificato */
    public double getPercentualeCopertura() { return percentualeCopertura; }
    /** @param p la percentuale di copertura (0.0 - 100.0) */
    public void setPercentualeCopertura(double p) { this.percentualeCopertura = p; }
    /** @return il totale delle ore ordinarie lavorate nel periodo */
    public int getOreOrdinarie() { return oreOrdinarie; }
    /** @param o il totale delle ore ordinarie */
    public void setOreOrdinarie(int o) { this.oreOrdinarie = o; }
    /** @return il totale delle ore di straordinario lavorate nel periodo */
    public int getOreStrordinario() { return oreStrordinario; }
    /** @param o il totale delle ore di straordinario */
    public void setOreStrordinario(int o) { this.oreStrordinario = o; }
    /** @return il numero totale di assenze (ferie più permessi) nel periodo */
    public int getTotaleAssenze() { return totaleAssenze; }
    /** @param t il numero totale di assenze */
    public void setTotaleAssenze(int t) { this.totaleAssenze = t; }
    /** @return il numero di assenze per ferie nel periodo */
    public int getAssenzeFerie() { return assenzeFerie; }
    /** @param a il numero di assenze per ferie */
    public void setAssenzeFerie(int a) { this.assenzeFerie = a; }
    /** @return il numero di assenze per permesso nel periodo */
    public int getAssenzePermessi() { return assenzePermessi; }
    /** @param a il numero di assenze per permesso */
    public void setAssenzePermessi(int a) { this.assenzePermessi = a; }
    /** @return il tasso di turnover del personale nel periodo */
    public double getTassoTurnover() { return tassoTurnover; }
    /** @param t il tasso di turnover calcolato */
    public void setTassoTurnover(double t) { this.tassoTurnover = t; }
}
