package it.unipmn.hrp.validation;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.util.AppConfig;
import java.time.LocalDate;
import java.util.List;

/**
 * Implemento la regola che vieta di assegnare più turni notturni consecutivi di quanti
 * ne consenta la configurazione (default 2 notti di fila).
 * Esisto per tutelare la salute degli operatori evitando sequenze eccessive di turni
 * notturni, in linea con le indicazioni del CCNL Sanità e del D.Lgs 66/2003.
 * La soglia massima di notti consecutive è configurabile tramite la chiave
 * {@code pianif.max.notti.consecutive} in {@link it.unipmn.hrp.util.AppConfig}.
 *
 * @author Pietro Mezzatesta
 */
public class RegolaOreMassimeConsecutive implements RegolaValidazione {

    /**
     * Conto i turni notturni consecutivi precedenti al turno proposto e restituisco un errore
     * se il totale supera il limite configurato.
     *
     * @param turno           turno notturno che si vuole assegnare all'operatore
     * @param turniEsistenti  turni già assegnati all'operatore, usati per contare le notti consecutive
     * @return risultato con errore se il limite di notti consecutive viene superato, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        if (turno.getTipo() != TipoTurno.NOTTE) return ValidationResult.ok();
        int maxNottiConsecutive = Integer.parseInt(
                AppConfig.getInstance().get("pianif.max.notti.consecutive", "2"));
        int nottiConsecutive = 1;
        for (int i = 0; i < maxNottiConsecutive; i++) {
            LocalDate d = turno.getData().minusDays(i + 1);
            boolean trovato = turniEsistenti.stream()
                .anyMatch(t -> t.getData().equals(d) && t.getTipo() == TipoTurno.NOTTE);
            if (trovato) nottiConsecutive++; else break;
        }
        if (nottiConsecutive > maxNottiConsecutive) {
            return ValidationResult.errore(
                "Superato il limite di " + maxNottiConsecutive + " turni di notte consecutivi.");
        }
        return ValidationResult.ok();
    }
}
