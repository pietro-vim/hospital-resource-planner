package it.unipmn.hrp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rappresento il risultato dell'analisi di copertura e conformità CCNL Sanità
 * per un piano turni relativo a un dato periodo di tempo.
 * Raccolgo due liste distinte: le lacune di copertura (turni MATTINO/POMERIGGIO/NOTTE non assegnati)
 * e le violazioni delle norme CCNL e del D.Lgs. 66/2003 rilevate nel periodo.
 * Vengo prodotto dal servizio di analisi e restituito al controller per la visualizzazione
 * nella dashboard HR; le voci con prefisso {@code [AVVISO]} segnalano soglie di attenzione,
 * le altre indicano violazioni vere e proprie.
 *
 * @author Pietro Mezzatesta
 */
public class AnalisiCoperturaPeriodo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<String> lacuneCopertura;
    private final List<String> violazioniCCNL;

    /**
     * Costruisco un'istanza immutabile con le liste di lacune e violazioni rilevate.
     * Le liste vengono copiate in modo da garantire l'immutabilità dell'oggetto.
     *
     * @param lacuneCopertura lista dei turni non coperti nel periodo analizzato
     * @param violazioniCCNL lista delle violazioni CCNL e normative rilevate
     */
    public AnalisiCoperturaPeriodo(List<String> lacuneCopertura, List<String> violazioniCCNL) {
        this.lacuneCopertura = Collections.unmodifiableList(new ArrayList<>(lacuneCopertura));
        this.violazioniCCNL  = Collections.unmodifiableList(new ArrayList<>(violazioniCCNL));
    }

    /**
     * Restituisco la lista immutabile dei turni non coperti nel periodo analizzato.
     *
     * @return lista delle lacune di copertura
     */
    public List<String> getLacuneCopertura() { return lacuneCopertura; }

    /**
     * Restituisco la lista immutabile delle violazioni CCNL e normative rilevate.
     *
     * @return lista delle violazioni CCNL
     */
    public List<String> getViolazioniCCNL() { return violazioniCCNL; }

    /**
     * Verifico se il piano turni analizzato è conforme, ovvero senza lacune di copertura
     * né violazioni CCNL.
     *
     * @return {@code true} se non ci sono lacune né violazioni, {@code false} altrimenti
     */
    public boolean isConforme() { return lacuneCopertura.isEmpty() && violazioniCCNL.isEmpty(); }
}
