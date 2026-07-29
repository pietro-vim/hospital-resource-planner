package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le tipologie di permesso che il personale sanitario può richiedere
 * attraverso il sistema HRP, come previsto dal CCNL Sanità.
 * Ogni tipo di permesso è associato a una richiesta di tipo permesso
 * e determina la documentazione richiesta e il processo di approvazione applicabile.
 * Viene usato dal servizio richieste per classificare le assenze ai fini
 * del calcolo dei KPI e della reportistica HR.
 *
 * @author Pietro Mezzatesta
 */
public enum TipoPermesso implements Serializable {
    /** Permesso orario per esigenze personali di breve durata. */
    PERMESSO_ORE,
    /** Congedo parentale per la cura di figli minori. */
    CONGEDO_PARENTALE,
    /** Assenza per malattia certificata dal medico. */
    MALATTIA,
    /** Permesso per lutto di un familiare. */
    LUTTO,
    /** Permesso per donazione di sangue o plasma. */
    DONAZIONE_SANGUE,
    /** Permesso per esami universitari o aggiornamento professionale. */
    STUDIO
}
