package it.unipmn.hrp.validation;

import java.util.ArrayList;
import java.util.List;

import it.unipmn.hrp.model.Turno;

/**
 * Orchestro la validazione di un turno applicando in sequenza tutte le regole CCNL e gestionali
 * configurate, aggregando i risultati in un unico {@link ValidationResult}.
 * Esisto per centralizzare la logica di composizione delle regole e permettere al service layer
 * di invocare l'intera catena di validazione con una singola chiamata.
 * Nel costruttore registro di default tutte le regole attive del sistema, nell'ordine
 * opportuno, e offro {@link #aggiungiRegola} per estendere la catena in fase di test o configurazione.
 *
 * @author Ossama Boulakhdar
 */
public class ValidatoreTurni {

    private final List<RegolaValidazione> regole;

    /**
     * Costruisco il validatore registrando tutte le regole di default nell'ordine di esecuzione previsto.
     */
    public ValidatoreTurni() {
        this.regole = new ArrayList<>();
        regole.add(new RegolaRiposoMinimo());
        regole.add(new RegolaOrarioNonSovrapposto());
        regole.add(new RegolaOreMassimeConsecutive());
        regole.add(new RegolaOreMassimeSettimanali());
        regole.add(new RegolaCoperturaMinima());
        // La regola certificazioni ora è abilitata di default:
        // la regola carica le certificazioni dell'operatore dal DAO.
        regole.add(new RegolaCertificazioniValide());
        // Regole CCNL Sanità: avvisi su ore ordinarie e notti mensili
        regole.add(new RegolaOreOrdinaieSettimanali());
        regole.add(new RegolaNottiBMensili());
    }

    /**
     * Applico tutte le regole registrate al turno proposto e restituisco il risultato aggregato
     * che combina gli esiti di ciascuna regola.
     *
     * @param turno           turno da validare
     * @param turniEsistenti  turni già assegnati all'operatore usati come contesto dalle regole
     * @return risultato aggregato di tutte le regole, valido solo se nessuna ha prodotto un errore
     */
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        List<ValidationResult> risultati = new ArrayList<>();
        for (RegolaValidazione regola : regole) {
            risultati.add(regola.valida(turno, turniEsistenti));
        }
        return ValidationResult.combina(risultati);
    }

    /**
     * Aggiungo una regola di validazione personalizzata alla catena esistente.
     *
     * @param regola regola da aggiungere alla lista di quelle applicate durante la validazione
     */
    public void aggiungiRegola(RegolaValidazione regola) {
        regole.add(regola);
    }
}
