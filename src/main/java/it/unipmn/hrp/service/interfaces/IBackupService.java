package it.unipmn.hrp.service.interfaces;

import java.io.IOException;
import java.rmi.Remote;
import java.rmi.RemoteException;

import it.unipmn.hrp.exception.DatabaseException;

/**
 * Interfaccia del servizio di backup per la protezione del database SQLite dell'applicazione HRP.
 * Definisco le operazioni per creare, elencare, ripristinare e pulire i file di backup del database.
 * Il servizio esiste per garantire la continuità operativa in caso di guasto o corruzione dei dati.
 * Viene esposta via RMI ed è invocata dai controller amministrativi; interagisce con AppConfig
 * per leggere il percorso di destinazione e con AuditLogService per tracciare ogni backup eseguito.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface IBackupService extends Remote {

    /**
     * Esegue un backup del database nel percorso configurato in AppConfig e restituisce il percorso
     * assoluto del file creato.
     *
     * @return percorso assoluto del file di backup generato
     */
    String eseguiBackup() throws DatabaseException, IOException, RemoteException;

    /**
     * Esegue il backup del database in un percorso di destinazione specificato esplicitamente.
     *
     * @param percorsoDestinazione directory in cui salvare il file di backup
     * @return percorso assoluto del file di backup generato
     */
    String eseguiBackup(String percorsoDestinazione) throws DatabaseException, IOException, RemoteException;

    /**
     * Ripristina il database da un file di backup, sovrascrivendo il database corrente.
     *
     * @param percorsoBackup percorso assoluto del file di backup da ripristinare
     */
    void ripristina(String percorsoBackup) throws DatabaseException, IOException, RemoteException;

    /**
     * Restituisce la lista dei file di backup disponibili nella directory configurata,
     * ordinati dal più recente al meno recente.
     *
     * @return lista dei file di backup trovati
     */
    java.util.List<java.io.File> elencaBackup() throws IOException, RemoteException;

    /**
     * Elimina i backup più vecchi mantenendo solo gli ultimi N file nella directory.
     *
     * @param mantieni numero di backup recenti da conservare
     */
    void pulisciBackupVecchi(int mantieni) throws IOException, RemoteException;
}
