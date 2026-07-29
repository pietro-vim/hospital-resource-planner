package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le tipologie di azione che il sistema HRP registra nel log di audit
 * per garantire la tracciabilità completa delle operazioni sensibili.
 * Ogni azione eseguita da un utente autenticato genera una voce nell'audit log
 * associata al suo account, al timestamp e all'entità coinvolta.
 * Queste informazioni sono accessibili dalla dashboard HR per monitorare
 * l'utilizzo del sistema e rilevare accessi non autorizzati.
 *
 * @author Pietro Mezzatesta
 */
public enum TipoAuditLog implements Serializable {
    /** Registrazione di un nuovo record nel sistema (operatore, turno, reparto, ecc.). */
    CREAZIONE,
    /** Modifica di un record esistente nel sistema. */
    MODIFICA,
    /** Eliminazione di un record dal sistema. */
    ELIMINAZIONE,
    /** Accesso al sistema da parte di un utente. */
    LOGIN,
    /** Disconnessione dal sistema da parte di un utente. */
    LOGOUT,
    /** Approvazione di una richiesta da parte di un responsabile. */
    APPROVAZIONE,
    /** Rifiuto di una richiesta da parte di un responsabile. */
    RIFIUTO,
    /** Esportazione di dati dal sistema in formato CSV o altro. */
    EXPORT,
    /** Importazione massiva di dati nel sistema tramite file CSV. */
    IMPORT,
    /** Esecuzione di un backup del database del sistema. */
    BACKUP
}
