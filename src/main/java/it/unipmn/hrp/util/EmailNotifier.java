package it.unipmn.hrp.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implemento il servizio di notifica via email come Singleton, nella versione attuale
 * come stub che registra i tentativi di invio nel log senza effettuare connessioni SMTP reali.
 * Esisto per isolare la logica di invio email dal resto dell'applicazione, in modo che
 * in futuro sia possibile sostituire l'implementazione stub con una reale (JavaMail/SMTP)
 * senza modificare i chiamanti.
 * Sono richiamato dal {@link it.unipmn.hrp.service.impl.NotificaService} quando è necessario
 * inviare comunicazioni agli utenti del sistema.
 *
 * @author Pietro Mezzatesta
 */
public final class EmailNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);
    private static final EmailNotifier INSTANCE = new EmailNotifier();

    /**
     * Costruttore privato che garantisce l'unicità dell'istanza nel pattern Singleton.
     */
    private EmailNotifier() {}

    /**
     * Restituisco l'istanza singleton di EmailNotifier.
     *
     * @return l'unica istanza di EmailNotifier dell'applicazione
     */
    public static EmailNotifier getInstance() {
        return INSTANCE;
    }

    /**
     * Registro nel log il tentativo di invio email senza effettuare connessioni di rete;
     * questa implementazione stub va sostituita con un'implementazione SMTP reale in produzione.
     *
     * @param titolo        oggetto del messaggio email da inviare
     * @param messaggio     corpo del messaggio email
     * @param destinatario  indirizzo email del destinatario
     * @throws Exception se l'implementazione reale riscontra errori durante l'invio
     */
    public void invia(String titolo, String messaggio, String destinatario) throws Exception {
        log.info("Email (stub) → '{}' a {} — oggetto: {}", destinatario, destinatario, titolo);
    }
}
