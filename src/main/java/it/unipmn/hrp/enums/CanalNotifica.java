package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco i canali attraverso cui il sistema HRP può inviare notifiche agli utenti.
 * Ogni notifica generata dal sistema viene instradata su uno o più canali a seconda
 * delle preferenze dell'utente e della configurazione del servizio di notifica.
 * {@code IN_APP} mostra la notifica direttamente nell'interfaccia JavaFX,
 * {@code EMAIL} la invia via posta elettronica, {@code SMS} la invia come messaggio testuale.
 *
 * @author Ossama Boulakhdar
 */
public enum CanalNotifica implements Serializable {
    /** Notifica mostrata direttamente nell'interfaccia dell'applicazione desktop. */
    IN_APP,
    /** Notifica inviata tramite posta elettronica all'indirizzo dell'utente. */
    EMAIL,
    /** Notifica inviata come messaggio SMS al numero di telefono dell'utente. */
    SMS
}
