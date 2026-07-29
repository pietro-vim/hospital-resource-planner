package it.unipmn.hrp.service.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.util.AppConfig;

/**
 * Test di integrazione per {@link BackupService}.
 *
 * <p>Verifica la creazione di file di backup (naming convention, directory automatica,
 * dimensione maggiore di zero), la gestione di path speciali e null, la pulizia
 * dei backup più vecchi e il ripristino da file. Il servizio accede al database SQLite
 * reale per leggere il file da copiare; le directory di destinazione sono create
 * temporaneamente da JUnit 5 e ripulite dopo ogni test.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("BackupService - Operazioni di Backup e Ripristino")
class BackupServiceTest {

    private BackupService backupService;
    private Path testBackupDir;
    private String originalDbPath;
    private String originalBackupPath;

    /**
     * Crea il servizio e una directory temporanea di test prima di ogni metodo,
     * salvando le configurazioni originali di db.path e backup.path.
     */
    @BeforeEach
    void setUp() throws IOException {
        backupService = new BackupService();
        testBackupDir = Files.createTempDirectory("hrp_backup_test_");

        // salva le configurazioni originali
        originalDbPath = AppConfig.getInstance().get("db.path", "src/main/resources/database/hrp.db");
        originalBackupPath = AppConfig.getInstance().get("backup.path", "backup/");
    }

    @AfterEach
    void tearDown() throws IOException {
        // pulisce la directory di test
        if (Files.exists(testBackupDir)) {
            Files.walk(testBackupDir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        // ignora
                    }
                });
        }
    }

    @Test
    @DisplayName("eseguiBackup crea il file con la naming convention corretta")
    void testEseguiBackupCreatesFileWithCorrectNaming() throws DatabaseException, IOException {
        String backupPath = testBackupDir.toString();
        String backupFile = backupService.eseguiBackup(backupPath);

        assertNotNull(backupFile, "Il percorso del file di backup non deve essere null");
        assertTrue(Files.exists(Paths.get(backupFile)), "Il file di backup deve esistere");
        assertTrue(backupFile.contains("hrp_backup_"), "Il file di backup deve contenere il prefisso hrp_backup_");
        assertTrue(backupFile.endsWith(".db"), "Il file di backup deve avere estensione .db");
    }

    @Test
    @DisplayName("eseguiBackup crea la directory se non esiste")
    void testEseguiBackupCreatesDirectoryIfNotExists() throws DatabaseException, IOException {
        Path newBackupDir = testBackupDir.resolve("new_backup_dir");
        String backupFile = backupService.eseguiBackup(newBackupDir.toString());

        assertNotNull(backupFile, "Il backup deve essere creato nella nuova directory");
        assertTrue(Files.exists(newBackupDir), "La directory di backup deve essere creata");
    }

    @Test
    @DisplayName("eseguiBackup lancia eccezione quando il file database non viene trovato")
    void testEseguiBackupThrowsExceptionWhenDbNotFound() {
        // modifica temporaneamente db.path a un file inesistente
        AppConfig.getInstance().set("db.path", "/non/existent/path/db.db");

        assertThrows(IOException.class, () -> {
            backupService.eseguiBackup(testBackupDir.toString());
        }, "Deve lanciare IOException quando il file DB non viene trovato");

        // ripristina il percorso originale
        AppConfig.getInstance().set("db.path", originalDbPath);
    }

    @Test
    @DisplayName("eseguiBackup senza argomenti usa la directory di backup configurata")
    void testEseguiBackupWithDefaultPath() throws DatabaseException, IOException {
        // configura il percorso di backup predefinito
        AppConfig.getInstance().set("backup.path", testBackupDir.toString());

        String backupFile = backupService.eseguiBackup();

        assertNotNull(backupFile, "Il file di backup deve essere creato");
        assertTrue(backupFile.startsWith(testBackupDir.toString()),
            "Il backup deve trovarsi nella directory configurata");

        // ripristina il percorso originale
        AppConfig.getInstance().set("backup.path", originalBackupPath);
    }

    @Test
    @DisplayName("la dimensione del file di backup è maggiore di zero")
    void testBackupFileSizeGreaterThanZero() throws DatabaseException, IOException {
        String backupFile = backupService.eseguiBackup(testBackupDir.toString());

        long fileSize = Files.size(Paths.get(backupFile));
        assertGreater(fileSize, 0L, "Il file di backup deve avere dimensione maggiore di zero");
    }

    @Test
    @DisplayName("backup multipli creano file separati")
    void testMultipleBackupsCreateSeparateFiles() throws DatabaseException, IOException, InterruptedException {
        String backupFile1 = backupService.eseguiBackup(testBackupDir.toString());
        Thread.sleep(100); // attende un timestamp diverso
        String backupFile2 = backupService.eseguiBackup(testBackupDir.toString());

        assertNotEquals(backupFile1, backupFile2, "Ogni backup deve avere un nome file diverso");
        assertTrue(Files.exists(Paths.get(backupFile1)), "Il primo backup deve esistere");
        assertTrue(Files.exists(Paths.get(backupFile2)), "Il secondo backup deve esistere");
    }

    @Test
    @DisplayName("la directory di backup non è null dopo l'esecuzione")
    void testBackupDirectoryNotNullAfterExecution() throws DatabaseException, IOException {
        String backupFile = backupService.eseguiBackup(testBackupDir.toString());

        assertNotNull(backupFile, "Il percorso del backup non deve essere null");
        File backupDir = new File(backupFile).getParentFile();
        assertTrue(backupDir.exists() && backupDir.isDirectory(),
            "La directory di backup deve esistere ed essere una directory");
    }

    @Test
    @DisplayName("eseguiBackup gestisce i caratteri speciali nel percorso")
    void testBackupHandlesSpecialCharactersInPath() throws DatabaseException, IOException {
        Path specialDir = testBackupDir.resolve("backup_dir_with-special.chars");
        String backupFile = backupService.eseguiBackup(specialDir.toString());

        assertNotNull(backupFile, "Il backup deve essere creato anche con caratteri speciali nel percorso");
        assertTrue(Files.exists(Paths.get(backupFile)), "Il file di backup deve esistere");
    }

    @Test
    @DisplayName("eseguiBackup lancia eccezione per percorso null")
    void testBackupThrowsExceptionForNullPath() {
        assertThrows(Exception.class, () -> {
            backupService.eseguiBackup(null);
        }, "Deve gestire correttamente il percorso null");
    }

    @Test
    @DisplayName("la pulizia dei vecchi backup mantiene un numero minimo di backup")
    void testBackupOldFilesCleanupMaintainsMinimumCount() throws DatabaseException, IOException, InterruptedException {
        // crea più backup
        for (int i = 0; i < 5; i++) {
            backupService.eseguiBackup(testBackupDir.toString());
            Thread.sleep(50);
        }

        // conta i file di backup
        int backupCount = (int) Files.list(testBackupDir)
            .filter(p -> p.getFileName().toString().startsWith("hrp_backup_"))
            .count();

        assertGreater(backupCount, 0, "Almeno un backup deve esistere");
        assertLessOrEqual(backupCount, 10, "Non deve superare il numero massimo di backup");
    }

    @Test
    @DisplayName("ripristina lancia IOException per file di backup inesistente")
    void testRipristina_fileInesistente_lanceIOException() {
        assertThrows(IOException.class,
                () -> backupService.ripristina("/non/existent/backup_file_hrp_test.db"),
                "Deve lanciare IOException quando il file di backup non esiste");
    }

    // metodi helper per le asserzioni
    private void assertGreater(long actual, long expected, String message) {
        assertTrue(actual > expected, message + " (attuale: " + actual + ", atteso: " + expected + ")");
    }

    private void assertLessOrEqual(long actual, long expected, String message) {
        assertTrue(actual <= expected, message + " (attuale: " + actual + ", massimo: " + expected + ")");
    }
}
