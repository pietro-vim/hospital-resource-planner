package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco i ruoli degli utenti del sistema HRP, come specificato nel diagramma dei casi d'uso.
 * Il ruolo determina quali operazioni sono accessibili all'utente nell'interfaccia:
 * {@code HR} gestisce il personale e la reportistica, {@code CAPO_REPARTO} supervisiona
 * i turni e le richieste del proprio reparto, {@code PERSONALE_SANITARIO} può consultare
 * il proprio calendario e inviare richieste di ferie, permessi e scambi turno.
 *
 * @author Pietro Mezzatesta
 */
public enum Ruolo implements Serializable {
    /** Ruolo dell'amministratore delle risorse umane, con accesso completo al sistema. */
    HR,
    /** Ruolo del responsabile di reparto, con accesso alla gestione del proprio reparto. */
    CAPO_REPARTO,
    /** Ruolo del personale sanitario, con accesso al proprio calendario e alle richieste. */
    PERSONALE_SANITARIO
}
