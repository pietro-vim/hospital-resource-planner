package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le tipologie contrattuali applicabili al personale ospedaliero nel sistema HRP.
 * Il tipo di contratto è associato all'entità Operatore e influisce sul calcolo delle ore
 * lavorabili, dei KPI e delle verifiche di conformità CCNL durante la pianificazione turni.
 * Viene usato anche come criterio di filtro nelle funzioni di reportistica HR.
 *
 * @author Pietro Mezzatesta
 */
public enum TipoContratto implements Serializable {
    /** Contratto a tempo indeterminato, il più comune per il personale strutturato. */
    TEMPO_INDETERMINATO,
    /** Contratto a tempo determinato con scadenza prefissata. */
    TEMPO_DETERMINATO,
    /** Contratto part-time con orario ridotto rispetto al full-time. */
    PART_TIME,
    /** Rapporto di lavoro autonomo in regime di libera professione. */
    LIBERA_PROFESSIONE,
    /** Contratto di somministrazione tramite agenzia interinale. */
    INTERINALE
}
