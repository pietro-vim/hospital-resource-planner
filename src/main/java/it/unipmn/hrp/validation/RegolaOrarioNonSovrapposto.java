package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.model.Turno;

/**
 * Implemento la regola che impedisce di assegnare a uno stesso operatore due turni
 * nella stessa giornata, prevenendo così sovrapposizioni nel piano turni.
 * Esisto perché un operatore non può fisicamente essere presente in due turni
 * distinti nello stesso giorno, indipendentemente dal tipo di turno o dal reparto.
 * Collaboro con {@link RegolaValidazione} come regola base del sistema di validazione
 * e interagisco con {@link ValidationResult} per comunicare l'esito al chiamante.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class RegolaOrarioNonSovrapposto implements RegolaValidazione {

    /**
     * Verifico che la data del turno proposto non coincida con quella di un turno già assegnato
     * allo stesso operatore, restituendo un errore in caso di sovrapposizione.
     *
     * @param turno           turno che si intende assegnare all'operatore
     * @param turniEsistenti  turni già assegnati all'operatore da confrontare con la data proposta
     * @return risultato con errore se esiste già un turno nello stesso giorno, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        LocalDate giornoProposto = turno.getData();
        
        // Verifica se esiste già un turno per lo stesso operatore nello stesso giorno
        for (Turno esistente : turniEsistenti) {
            if (esistente.getData().equals(giornoProposto)) {
                return ValidationResult.errore(
                    "L'operatore è già assegnato a un turno nel giorno " + giornoProposto + 
                    ". Un operatore non può avere due turni nello stesso giorno.");
            }
        }
        
        return ValidationResult.ok();
    }
}
