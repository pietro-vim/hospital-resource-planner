package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le tipologie di notifica che il sistema HRP può generare e inviare agli utenti
 * attraverso i canali configurati in {@code CanalNotifica}.
 * Ogni notifica creata dal servizio notifiche è associata a uno di questi tipi,
 * che determina il testo del messaggio e il destinatario appropriato.
 * Le notifiche vengono visualizzate nell'interfaccia JavaFX e possono essere
 * inviate anche via email o SMS a seconda delle preferenze dell'utente.
 *
 * @author Ossama Boulakhdar
 */
public enum TipoNotifica implements Serializable {
    /** Notifica inviata al richiedente quando la sua richiesta viene approvata. */
    APPROVAZIONE_RICHIESTA,
    /** Notifica inviata al richiedente quando la sua richiesta viene rifiutata. */
    RIFIUTO_RICHIESTA,
    /** Notifica inviata all'operatore quando una sua certificazione è prossima alla scadenza. */
    SCADENZA_CERTIFICAZIONE,
    /** Promemoria automatico inviato all'operatore prima dell'inizio del suo turno. */
    REMINDER_TURNO,
    /** Notifica inviata al responsabile quando una nuova richiesta attende revisione. */
    RICHIESTA_IN_ATTESA,
    /** Notifica inviata all'operatore destinatario di una proposta di scambio turno. */
    SCAMBIO_TURNO_RICEVUTO,
    /** Notifica di sistema generica per comunicazioni amministrative o di manutenzione. */
    SISTEMA
}
