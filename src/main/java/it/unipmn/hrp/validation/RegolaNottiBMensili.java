package it.unipmn.hrp.validation;

import java.util.List;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.util.AppConfig;

/**
 * Implemento la regola CCNL Sanità che emette un avviso quando il numero di turni notturni
 * mensili di un operatore supera la soglia consigliata (default 8 per mese).
 * Esisto per segnalare al responsabile che si sta ricorrendo eccessivamente al turno notturno
 * per lo stesso operatore, senza però bloccare l'assegnazione poiché non si tratta di un
 * divieto assoluto ma di una soglia gestionale orientativa.
 * La soglia è configurabile tramite la chiave {@code pianif.max.notti.mensili} in
 * {@link it.unipmn.hrp.util.AppConfig}.
 *
 * @author Ossama Boulakhdar
 */
public class RegolaNottiBMensili implements RegolaValidazione {

    /**
     * Conto i turni notturni già assegnati all'operatore nel mese corrente e genero un avviso
     * se il nuovo turno porterebbe il totale oltre la soglia mensile configurata.
     *
     * @param turno           turno notturno proposto da assegnare
     * @param turniEsistenti  tutti i turni dell'operatore usati per il conteggio mensile
     * @return risultato con avviso CCNL se il limite mensile di notti viene superato, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        if (turno.getTipo() != TipoTurno.NOTTE) {
            return ValidationResult.ok();
        }
        int maxNottiMensili = Integer.parseInt(
            AppConfig.getInstance().get("pianif.max.notti.mensili", "8"));

        int mese = turno.getData().getMonthValue();
        int anno = turno.getData().getYear();
        long nottiEsistenti = turniEsistenti.stream()
            .filter(t -> t.getTipo() == TipoTurno.NOTTE
                && t.getData().getMonthValue() == mese
                && t.getData().getYear() == anno)
            .count();

        if (nottiEsistenti + 1 > maxNottiMensili) {
            return ValidationResult.avviso(
                "Turni notturni nel mese: " + (nottiEsistenti + 1)
                + " (CCNL Sanità: limite consigliato " + maxNottiMensili + "/mese).");
        }
        return ValidationResult.ok();
    }
}
