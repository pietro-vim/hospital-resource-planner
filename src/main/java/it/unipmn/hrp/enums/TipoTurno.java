package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le fasce orarie dei turni lavorativi usate nel sistema HRP per la pianificazione
 * del personale sanitario nei reparti ospedalieri.
 * Ogni turno copre una fascia oraria precisa e garantisce la continuità dell'assistenza
 * nell'arco delle 24 ore; {@code RIPOSO} indica un giorno di riposo assegnato all'operatore.
 * Il tipo di turno è usato dall'algoritmo di pianificazione, dal controllo CCNL e
 * dalle viste del calendario per colorare e distinguere visivamente le fasce orarie.
 *
 * @author Pietro Mezzatesta
 */
public enum TipoTurno implements Serializable {
    /** Turno mattutino dalle 07:00 alle 14:00. */
    MATTINO,
    /** Turno pomeridiano dalle 14:00 alle 21:00. */
    POMERIGGIO,
    /** Turno notturno dalle 21:00 alle 07:00 del giorno successivo. */
    NOTTE,
    /** Giorno di riposo: nessun turno lavorativo assegnato all'operatore. */
    RIPOSO
}
