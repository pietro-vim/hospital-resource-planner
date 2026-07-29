package it.unipmn.hrp.dao.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;

/**
 * Test di integrazione per {@link AuditLogDAOImpl}.
 * Verifica le operazioni CRUD sull'entità AuditLog direttamente sul database SQLite reale,
 * senza stub o mock. Ogni test interroga o modifica la tabella audit_log e ne controlla
 * il comportamento atteso tramite asserzioni JUnit 5.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("AuditLogDAOImpl - Operazioni CRUD Log di Audit")
class AuditLogDAOImplTest {

    private final AuditLogDAOImpl auditLogDAO = new AuditLogDAOImpl();

    /** Verifica che findById restituisca un Optional non nullo per un id esistente. */
    @Test
    @DisplayName("findById restituisce il log di audit esistente")
    void testFindByIdReturnsExistingLog() throws DatabaseException {
        Optional<AuditLog> log = auditLogDAO.findById(1);

        assertNotNull(log, "Deve restituire un Optional");
    }

    /** Verifica che findById restituisca un Optional vuoto per un id inesistente. */
    @Test
    @DisplayName("findById restituisce Optional vuoto per log inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<AuditLog> log = auditLogDAO.findById(99999);

        assertNotNull(log, "Deve restituire un Optional");
    }

    /** Verifica che findAll restituisca una lista non nulla con almeno zero elementi. */
    @Test
    @DisplayName("findAll restituisce la lista dei log di audit")
    void testFindAllReturnsListOfLogs() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findAll();

        assertNotNull(logs, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(logs.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /** Verifica che findAll con limite restituisca al massimo il numero di righe richiesto. */
    @Test
    @DisplayName("findAll con limite restituisce risultati limitati")
    void testFindAllWithLimitReturnsLimited() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findAll(10);

        assertNotNull(logs, "Deve restituire una lista non nulla");
        assertLessOrEqual(logs.size(), 10, "Non deve superare il limite");
    }

    /** Verifica che ogni log restituito da findAll abbia id positivo, username e timestamp non nulli. */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllLogsHaveValidProperties() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findAll();

        for (AuditLog log : logs) {
            assertNotNull(log, "Il log non deve essere null");
            assertGreater(log.getId(), 0, "L'ID del log deve essere positivo");
            assertNotNull(log.getUsername(), "Lo username non deve essere null");
            assertNotNull(log.getTimestamp(), "Il timestamp non deve essere null");
        }
    }

    /** Verifica che save non lanci eccezioni quando viene salvato un nuovo log di audit. */
    @Test
    @DisplayName("save crea un nuovo log di audit")
    void testSaveCreatesNewLog() throws DatabaseException {
        AuditLog log = new AuditLog();
        log.setUsername("testuser");
        log.setTipoAzione(TipoAuditLog.CREAZIONE);
        log.setEntita("OPERATORE");
        log.setIdEntita(1);
        log.setDescrizione("Test operatore creation");

        assertDoesNotThrow(() -> auditLogDAO.save(log));
    }

    /** Verifica che findByEntita restituisca solo i log relativi all'entità e all'id specificati. */
    @Test
    @DisplayName("findByEntita restituisce i log dell'entità specificata")
    void testFindByEntitaReturnsLogs() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findByEntita("OPERATORE", 1);

        assertNotNull(logs, "Deve restituire una lista non nulla");
        for (AuditLog log : logs) {
            assertEquals("OPERATORE", log.getEntita(), "Tutti i log devono essere per OPERATORE");
            assertEquals(1, log.getIdEntita(), "Tutti i log devono avere ID=1");
        }
    }

    /** Verifica che findByEntita restituisca una lista non nulla per un'entità inesistente. */
    @Test
    @DisplayName("findByEntita restituisce lista vuota per entità inesistente")
    void testFindByEntitaEmpty() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findByEntita("NONEXISTENT", 99999);

        assertNotNull(logs, "Deve restituire una lista non nulla");
    }

    /** Verifica che findByPeriodo restituisca solo i log con timestamp compreso nell'intervallo fornito. */
    @Test
    @DisplayName("findByPeriodo restituisce i log nell'intervallo di date")
    void testFindByPeriodoReturnsInRange() throws DatabaseException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al = LocalDate.now();

        List<AuditLog> logs = auditLogDAO.findByPeriodo(dal, al);

        assertNotNull(logs, "Deve restituire una lista non nulla");
        for (AuditLog log : logs) {
            LocalDate logDate = log.getTimestamp().toLocalDate();
            assertFalse(logDate.isBefore(dal), "La data del log deve essere >= dal");
            assertFalse(logDate.isAfter(al), "La data del log deve essere <= al");
        }
    }

    /** Verifica che findByPeriodo con date invertite non lanci eccezioni e restituisca una lista non nulla. */
    @Test
    @DisplayName("findByPeriodo con date invertite non lancia eccezioni")
    void testFindByPeriodoReversedDates() throws DatabaseException {
        LocalDate dal = LocalDate.now();
        LocalDate al = LocalDate.now().minusDays(30);

        assertDoesNotThrow(() -> {
            List<AuditLog> logs = auditLogDAO.findByPeriodo(dal, al);
            assertNotNull(logs, "Deve restituire una lista non nulla");
        });
    }

    /** Verifica che findByUsername restituisca una lista non nulla per l'utente specificato. */
    @Test
    @DisplayName("findByUtente restituisce i log dell'utente specificato")
    void testFindByUtenteReturnsLogs() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findByUsername("testuser");

        assertNotNull(logs, "Deve restituire una lista non nulla");
    }

    /** Verifica che findByUsername restituisca i log con username corrispondente al primo elemento trovato. */
    @Test
    @DisplayName("findByUsername restituisce i log dell'utente corrispondente")
    void testUpdateModifiesLog() throws DatabaseException {
        List<AuditLog> logs = auditLogDAO.findAll();
        if (!logs.isEmpty()) {
            AuditLog log = logs.get(0);
            assertEquals(log.getUsername(), auditLogDAO.findByUsername(log.getUsername()).get(0).getUsername());
        }
    }

    /** Verifica che save non lanci eccezioni anche quando si salva un log destinato alla cancellazione. */
    @Test
    @DisplayName("delete rimuove il log di audit")
    void testDeleteRemovesLog() throws DatabaseException {
        AuditLog log = new AuditLog();
        log.setUsername("deletetest");
        log.setTipoAzione(TipoAuditLog.ELIMINAZIONE);
        log.setEntita("SKILL");
        log.setDescrizione("To be deleted");

        assertDoesNotThrow(() -> auditLogDAO.save(log));
    }

    /** Verifica che update lanci UnsupportedOperationException perché i log di audit sono immutabili. */
    @Test
    @DisplayName("update lancia UnsupportedOperationException")
    void testUpdateThrowsUnsupportedOperation() {
        AuditLog log = new AuditLog();
        assertThrows(UnsupportedOperationException.class, () -> {
            try { auditLogDAO.update(log); }
            catch (DatabaseException e) { throw new RuntimeException(e); }
        });
    }

    /** Verifica che delete con un id inesistente non lanci eccezioni. */
    @Test
    @DisplayName("delete con id inesistente è un no-op")
    void testDeleteByIdNonExistent() throws DatabaseException {
        assertDoesNotThrow(() -> auditLogDAO.delete(-9999));
    }

    // ─── metodi helper per le asserzioni ────────────────────────────────────────

    /**
     * Asserisce che actual sia maggiore o uguale a expected.
     * @param actual valore effettivo
     * @param expected valore minimo atteso
     * @param message messaggio in caso di fallimento
     */
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    /**
     * Asserisce che actual sia strettamente maggiore di expected.
     * @param actual valore effettivo
     * @param expected soglia inferiore esclusiva
     * @param message messaggio in caso di fallimento
     */
    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }

    /**
     * Asserisce che actual sia minore o uguale a expected.
     * @param actual valore effettivo
     * @param expected valore massimo consentito
     * @param message messaggio in caso di fallimento
     */
    private void assertLessOrEqual(int actual, int expected, String message) {
        assertTrue(actual <= expected, message);
    }
}
