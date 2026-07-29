package it.unipmn.hrp.validation;

import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.util.DateUtils;
import java.time.LocalDate;
import java.util.List;

/**
 * Implemento la regola che blocca l'assegnazione quando le ore lavorate nella settimana
 * supererebbero il tetto assoluto di 48 ore previsto dalla Direttiva europea 2003/88/CE.
 * Esisto per garantire la conformità normativa e tutelare la salute del personale sanitario,
 * impedendo piani turni che violino il limite massimo di orario settimanale.
 * Mi appoggio a {@link it.unipmn.hrp.util.DateUtils} per calcolare l'intervallo della settimana
 * e ai metodi del modello {@link it.unipmn.hrp.model.Turno} per sommare le ore lavorate.
 *
 * @author Ossama Boulakhdar
 */
public class RegolaOreMassimeSettimanali implements RegolaValidazione {

    private static final int MAX_ORE_SETTIMANALI = 48;

    /**
     * Sommo le ore del turno proposto con quelle dei turni già presenti nella stessa settimana
     * e restituisco un errore se il totale supera le 48 ore.
     *
     * @param turno           turno proposto di cui sommare le ore alla settimana corrente
     * @param turniEsistenti  turni già assegnati all'operatore da cui calcolare le ore settimanali
     * @return risultato con errore se il limite di 48 ore settimanali verrebbe superato, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        LocalDate inizio = DateUtils.inizioSettimana(turno.getData());
        LocalDate fine   = DateUtils.fineSettimana(turno.getData());
        int oreTotali = turno.getOreLavorate();
        for (Turno t : turniEsistenti) {
            if (DateUtils.inRangeIncluso(t.getData(), inizio, fine)) {
                oreTotali += t.getOreLavorate();
            }
        }
        if (oreTotali > MAX_ORE_SETTIMANALI) {
            return ValidationResult.errore(
                "Superato il limite di " + MAX_ORE_SETTIMANALI + " ore settimanali (totale: " + oreTotali + " h).");
        }
        return ValidationResult.ok();
    }
}
