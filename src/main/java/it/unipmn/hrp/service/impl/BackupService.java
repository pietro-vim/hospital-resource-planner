package it.unipmn.hrp.service.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.IBackupService;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Gestisco la creazione, il ripristino e la manutenzione dei backup del database SQLite di HRP.
 * Copio il file DB in una cartella configurabile tramite {@code AppConfig}, eseguendo prima un checkpoint
 * WAL per garantire la coerenza dei dati, e registro ogni operazione sia nella tabella {@code backup_log}
 * sia nell'audit trail tramite {@code IAuditLogService}. Provvedo automaticamente alla pulizia dei backup
 * più vecchi mantenendo il numero configurato di copie recenti.
 * Sono esposta via RMI come implementazione di {@code IBackupService}.
 *
 * @author Ossama Boulakhdar
 */
public class BackupService extends UnicastRemoteObject implements IBackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final IAuditLogService auditLog;

    /**
     * Inizializzo il service creando un'istanza di {@code AuditLogService} per la tracciabilità delle operazioni.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public BackupService() throws RemoteException {
        this.auditLog = new AuditLogService();
    }

    /**
     * Eseguo il backup del database usando il percorso di destinazione configurato in {@code AppConfig}.
     *
     * @return percorso assoluto del file di backup creato
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws IOException in caso di errore durante la copia del file
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public String eseguiBackup() throws DatabaseException, IOException, RemoteException {
        String backupPath = AppConfig.getInstance().get("backup.path", "backup/");
        return eseguiBackup(backupPath);
    }

    /**
     * Eseguo il backup del database copiando il file SQLite nella cartella indicata, con checkpoint WAL preventivo.
     * Registro l'operazione nell'audit trail e rimuovo i backup più vecchi oltre il limite configurato.
     *
     * @param percorsoDestinazione cartella in cui salvare il file di backup
     * @return percorso assoluto del file di backup creato
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws IOException in caso di errore durante la copia del file
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public String eseguiBackup(String percorsoDestinazione) throws DatabaseException, IOException, RemoteException {
        String dbPath = AppConfig.getInstance().get("db.path",
                "src/main/resources/database/hrp.db");
        File sorgente = new File(dbPath);
        if (!sorgente.exists()) {
            throw new IOException("File DB non trovato: " + dbPath);
        }
        File dirBackup = new File(percorsoDestinazione);
        if (!dirBackup.exists()) dirBackup.mkdirs();

        String nomefile = "hrp_backup_" + LocalDateTime.now().format(FMT)
            + "_" + UUID.randomUUID().toString().substring(0, 8) + ".db";
        File destinazione = new File(dirBackup, nomefile);

        // Flush WAL e copia atomica
        try {
            DatabaseConnection.getConnection()
                    .createStatement().execute("PRAGMA wal_checkpoint(FULL)");
        } catch (Exception e) {
            log.warn("WAL checkpoint fallito: {}", e.getMessage());
        }
        Files.copy(sorgente.toPath(), destinazione.toPath(), StandardCopyOption.REPLACE_EXISTING);
        log.info("Backup eseguito: {} ({} bytes)", destinazione.getAbsolutePath(),
                destinazione.length());

        registraBackupLog(destinazione, "OK", null);
        auditLog.registra(TipoAuditLog.BACKUP, "DATABASE", null,
                "Backup eseguito: " + nomefile);

        int mantieni = Integer.parseInt(AppConfig.getInstance().get("backup.keep.count", "10"));
        pulisciBackupVecchi(mantieni);

        return destinazione.getAbsolutePath();
    }

    /**
     * Ripristino il database sovrascrivendo il file corrente con il backup indicato, dopo aver chiuso la connessione attiva.
     *
     * @param percorsoBackup percorso assoluto del file di backup da ripristinare
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws IOException se il file di backup non esiste o la copia fallisce
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void ripristina(String percorsoBackup) throws DatabaseException, IOException, RemoteException {
        File backup = new File(percorsoBackup);
        if (!backup.exists()) {
            throw new IOException("File backup non trovato: " + percorsoBackup);
        }
        String dbPath = AppConfig.getInstance().get("db.path",
                "src/main/resources/database/hrp.db");
        DatabaseConnection.chiudiTutteLeConnessioni();
        Files.copy(backup.toPath(), Paths.get(dbPath), StandardCopyOption.REPLACE_EXISTING);
        log.info("Database ripristinato da: {}", percorsoBackup);
    }

    /**
     * Restituisco la lista dei file di backup presenti nella cartella configurata, ordinati per data di modifica decrescente.
     *
     * @return lista dei file di backup disponibili, vuota se la cartella non esiste
     * @throws IOException in caso di errore durante la lettura della cartella
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<File> elencaBackup() throws IOException, RemoteException {
        String backupPath = AppConfig.getInstance().get("backup.path", "backup/");
        File dir = new File(backupPath);
        if (!dir.exists()) return List.of();
        File[] files = dir.listFiles(f -> f.getName().endsWith(".db"));
        if (files == null) return List.of();
        return Arrays.stream(files)
                .sorted(Comparator.comparingLong(File::lastModified).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Elimino i file di backup più vecchi mantenendo solo i più recenti fino al numero indicato.
     *
     * @param mantieni numero di backup recenti da conservare
     * @throws IOException in caso di errore durante l'eliminazione dei file
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void pulisciBackupVecchi(int mantieni) throws IOException, RemoteException {
        List<File> backups = elencaBackup();
        if (backups.size() <= mantieni) return;
        List<File> daEliminare = backups.subList(mantieni, backups.size());
        for (File f : daEliminare) {
            Files.deleteIfExists(f.toPath());
            log.info("Backup vecchio eliminato: {}", f.getName());
        }
    }

    /**
     * Inserisco un record nella tabella {@code backup_log} con i metadati dell'operazione di backup appena eseguita.
     *
     * @param file file di backup creato
     * @param esito esito dell'operazione (es. "OK" o "ERRORE")
     * @param errore messaggio di errore in caso di fallimento, altrimenti null
     */
    private void registraBackupLog(File file, String esito, String errore) {
        try (var conn = DatabaseConnection.getConnection();
             var ps = conn.prepareStatement("""
                     INSERT INTO backup_log (timestamp, percorso, dimensione, esito, messaggio)
                     VALUES (?,?,?,?,?)
                     """)) {
            ps.setString(1, LocalDateTime.now().toString());
            ps.setString(2, file.getAbsolutePath());
            ps.setLong(3, file.length());
            ps.setString(4, esito);
            ps.setString(5, errore);
            ps.executeUpdate();
        } catch (Exception e) {
            log.warn("Impossibile registrare backup log: {}", e.getMessage());
        }
    }
}
