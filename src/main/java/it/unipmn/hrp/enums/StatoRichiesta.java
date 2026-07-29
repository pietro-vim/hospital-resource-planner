package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco gli stati del ciclo di vita di una richiesta nel sistema HRP,
 * applicabile a richieste di ferie, permessi e scambi turno.
 * Una richiesta nasce sempre in stato {@code IN_ATTESA} e transita verso
 * {@code APPROVATA} o {@code RIFIUTATA} a seguito della revisione da parte
 * del responsabile competente nel workflow di approvazione.
 *
 * @author Ossama Boulakhdar
 */
public enum StatoRichiesta implements Serializable {
    /** La richiesta è stata inoltrata e attende la revisione da parte del responsabile. */
    IN_ATTESA,
    /** La richiesta è stata approvata dal responsabile competente. */
    APPROVATA,
    /** La richiesta è stata rifiutata dal responsabile, con eventuale motivazione. */
    RIFIUTATA
}
