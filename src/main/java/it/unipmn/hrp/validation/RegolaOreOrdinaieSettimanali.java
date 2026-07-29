package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.util.DateUtils;

/**
 * Implemento la regola CCNL Sanità che emette un avviso quando le ore settimanali
 * dell'operatore superano le 36 ore ordinarie previste dall'art. 26 del contratto collettivo.
 * Esisto per segnalare al responsabile che si sta ricorrendo allo straordinario senza però
 * bloccare l'assegnazione, poiché lo straordinario è consentito fino al limite assoluto di
 * 48 ore settimanali imposto da {@link RegolaOreMassimeSettimanali}.
 * Utilizzo {@link it.unipmn.hrp.util.DateUtils} per determinare l'intervallo settimanale
 * e sommare le ore di lavoro già pianificate.
 *
 * @author Pietro Mezzatesta
 */
public class RegolaOreOrdinaieSettimanali implements RegolaValidazione {

    private static final int ORE_ORDINARIE_SETTIMANALI = 36;

    /**
     * Sommo le ore del turno proposto con quelle già presenti nella settimana e genero un
     * avviso CCNL se il totale supera le 36 ore ordinarie.
     *
     * @param turno           turno proposto di cui valutare l'impatto sull'orario settimanale
     * @param turniEsistenti  turni già assegnati all'operatore nella settimana di riferimento
     * @return risultato con avviso CCNL se le ore ordinarie vengono superate, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        LocalDate inizio = DateUtils.inizioSettimana(turno.getData());
        LocalDate fine   = DateUtils.fineSettimana(turno.getData());
        int oreTotali    = turno.getOreLavorate();
        for (Turno t : turniEsistenti) {
            if (DateUtils.inRangeIncluso(t.getData(), inizio, fine)) {
                oreTotali += t.getOreLavorate();
            }
        }
        if (oreTotali > ORE_ORDINARIE_SETTIMANALI) {
            return ValidationResult.avviso(
                "Ore settimanali " + oreTotali + "h superano le " + ORE_ORDINARIE_SETTIMANALI
                + "h ordinarie (CCNL Sanità art. 26; straordinario consentito fino a 48h).");
        }
        return ValidationResult.ok();
    }
}
