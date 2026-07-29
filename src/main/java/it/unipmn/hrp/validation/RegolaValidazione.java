package it.unipmn.hrp.validation;

import it.unipmn.hrp.model.Turno;
import java.util.List;

/**
 * Definisco il contratto comune a tutte le regole di validazione dei turni nel sistema HRP,
 * seguendo il pattern Strategy per rendere le regole intercambiabili e componibili.
 * Esisto per consentire a {@link ValidatoreTurni} di applicare un insieme di regole
 * in modo uniforme, senza dipendere dalle implementazioni concrete.
 * Ogni regola CCNL o gestionale implementa questa interfaccia e restituisce un
 * {@link ValidationResult} che descrive l'esito della verifica.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface RegolaValidazione {

    /**
     * Valido il turno proposto nel contesto dei turni già assegnati all'operatore
     * e restituisco un risultato che descrive se la regola è rispettata, violata o genera un avviso.
     *
     * @param turno          turno da validare
     * @param turniEsistenti tutti i turni correnti dell'operatore usati come contesto di validazione
     * @return risultato della validazione con esito e messaggi descrittivi
     */
    ValidationResult valida(Turno turno, List<Turno> turniEsistenti);
}
