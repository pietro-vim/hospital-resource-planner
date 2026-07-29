package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le tipologie di certificazione professionale sanitaria riconosciute dal sistema HRP,
 * come elencato nel glossario del progetto.
 * Ogni operatore può avere associate una o più certificazioni, ciascuna con data di rilascio,
 * data di scadenza ed ente certificatore, gestite tramite l'entità Certificazione.
 * Il sistema monitora le scadenze e invia notifiche preventive al personale interessato.
 *
 * @author Ossama Boulakhdar
 */
public enum TipoCertificazione implements Serializable {
    /** Basic Life Support: rianimazione cardiopolmonare di base. */
    BLS,
    /** Trauma and Surgical Support: supporto chirurgico in situazioni traumatiche. */
    TSS,
    /** Advanced Cardiovascular Life Support: supporto avanzato per emergenze cardiache. */
    ACLS,
    /** Pediatric Advanced Life Support: supporto avanzato per emergenze pediatriche. */
    PALS,
    /** Advanced Trauma Life Support: gestione avanzata del paziente traumatizzato. */
    ATLS,
    /** Interpretazione e utilizzo dell'elettrocardiogramma. */
    ECG,
    /** Abilitazione all'utilizzo di apparecchiature radiologiche. */
    RADIOLOGIA,
    /** Gestione del triage in pronto soccorso e area di emergenza. */
    TRIAGE,
    /** Somministrazione di anestesia locale e assistenza anestesiologica. */
    ANESTESIA
}
