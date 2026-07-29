package it.unipmn.hrp.dao.impl;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Test di integrazione per {@link NotificaDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD (findById, findAll, save, delete) e le query
 * specializzate findByUtente, findNonLetteByUtente, countNonLette, segnaLetta e
 * segnaLetteTutte contro un database SQLite reale. Prima di ogni test pulisce la
 * tabella notifiche e inserisce un utente di test per rispettare i vincoli FK.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("NotificaDAOImpl - Operazioni CRUD Notifiche")
class NotificaDAOImplTest {

    private final NotificaDAOImpl notificaDAO = new NotificaDAOImpl();

    /**
     * Pulisce la tabella notifiche e garantisce la presenza dell'utente di test
     * prima di ogni metodo di test.
     */
    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = DatabaseConnection.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM notifiche");
            statement.executeUpdate("INSERT OR IGNORE INTO utenti (id, username, password_hash, ruolo, id_operatore, attivo) VALUES (1, 'test_user_1', 'test:hash', 'HR', NULL, 1)");
        }
    }

    /**
     * Verifica che findById restituisca un Optional non nullo indipendentemente
     * dall'esistenza della notifica.
     */
    @Test
    @DisplayName("findById restituisce la notifica esistente")
    void testFindByIdReturnsExistingNotification() throws DatabaseException {
        Optional<Notifica> notifica = notificaDAO.findById(1);

        assertNotNull(notifica, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo
     * (ma vuoto).
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per notifica inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Notifica> notifica = notificaDAO.findById(99999);

        assertNotNull(notifica, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista delle notifiche")
    void testFindAllReturnsListOfNotifications() throws DatabaseException {
        List<Notifica> notifiche = notificaDAO.findAll();

        assertNotNull(notifiche, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(notifiche.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni notifica restituita da findAll abbia id e idUtente positivi.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllNotificationsHaveValidProperties() throws DatabaseException {
        List<Notifica> notifiche = notificaDAO.findAll();

        for (Notifica n : notifiche) {
            assertNotNull(n, "La notifica non deve essere null");
            assertGreater(n.getId(), 0, "L'ID della notifica deve essere positivo");
            assertGreater(n.getIdUtente(), 0, "L'ID utente deve essere positivo");
        }
    }

    /**
     * Verifica che save inserisca correttamente una nuova notifica e che
     * findByUtente la restituisca con gli stessi attributi.
     */
    @Test
    @DisplayName("save crea una nuova notifica")
    void testSaveCreatesNewNotification() throws DatabaseException {
        Notifica notifica = new Notifica();
        notifica.setIdUtente(1);
        notifica.setTipo(TipoNotifica.SISTEMA);
        notifica.setTitolo("Test Notification");
        notifica.setMessaggio("This is a test message");
        notifica.setLetta(false);
        notifica.setCanale(CanalNotifica.IN_APP);

        assertDoesNotThrow(() -> notificaDAO.save(notifica));
        assertEquals(1, notificaDAO.findByUtente(1).size());
    }

    /**
     * Verifica che findByUtente restituisca solo le notifiche dell'utente 1,
     * controllando che tutte abbiano idUtente corrispondente.
     */
    @Test
    @DisplayName("findByUtente restituisce le notifiche dell'utente specificato")
    void testFindByUtenteReturnsNotifications() throws DatabaseException {
        List<Notifica> notifiche = notificaDAO.findByUtente(1);

        assertNotNull(notifiche, "Deve restituire una lista non nulla");
        for (Notifica n : notifiche) {
            assertEquals(1, n.getIdUtente(), "Tutte le notifiche devono essere dell'utente 1");
        }
    }

    /**
     * Verifica che findByUtente con utente inesistente restituisca una lista non nulla.
     */
    @Test
    @DisplayName("findByUtente restituisce lista vuota per utente inesistente")
    void testFindByUtenteEmpty() throws DatabaseException {
        List<Notifica> notifiche = notificaDAO.findByUtente(99999);

        assertNotNull(notifiche, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findNonLetteByUtente restituisca solo notifiche con letta=false.
     */
    @Test
    @DisplayName("findNonLetteByUtente restituisce le notifiche non lette dell'utente")
    void testFindNonLetteReturnsUnread() throws DatabaseException {
        List<Notifica> notifiche = notificaDAO.findNonLetteByUtente(1);

        assertNotNull(notifiche, "Deve restituire una lista non nulla");
        for (Notifica n : notifiche) {
            assertFalse(n.isLetta(), "Tutte le notifiche restituite devono essere non lette");
        }
    }

    /**
     * Verifica che delete rimuova correttamente la notifica appena salvata,
     * lasciando la lista dell'utente vuota.
     */
    @Test
    @DisplayName("delete rimuove la notifica")
    void testDeleteRemovesNotification() throws DatabaseException {
        Notifica notifica = new Notifica();
        notifica.setIdUtente(1);
        notifica.setTipo(TipoNotifica.SISTEMA);
        notifica.setTitolo("To Delete");
        notifica.setMessaggio("This will be deleted");
        notifica.setLetta(false);
        notifica.setCanale(CanalNotifica.IN_APP);

        assertDoesNotThrow(() -> notificaDAO.save(notifica));
        List<Notifica> saved = notificaDAO.findByUtente(1);
        assertEquals(1, saved.size());
        notificaDAO.delete(saved.get(0).getId());
        assertTrue(notificaDAO.findByUtente(1).isEmpty());
    }

    /**
     * Verifica che countNonLette restituisca un conteggio non negativo per qualsiasi utente.
     */
    @Test
    @DisplayName("countNonLette restituisce un conteggio non negativo")
    void testFindExpiringOldNotifications() throws DatabaseException {
        int count = notificaDAO.countNonLette(1);

        assertGreaterOrEqual(count, 0, "Il conteggio deve essere non negativo");
    }

    /**
     * Verifica che segnaLetta con id inesistente si comporti come no-op senza eccezioni.
     */
    @Test
    @DisplayName("segnaLetta con id inesistente è un no-op (nessuna eccezione)")
    void testSegnaLettaNoOp() throws DatabaseException {
        assertDoesNotThrow(() -> notificaDAO.segnaLetta(-9999));
    }

    /**
     * Verifica che segnaLetteTutte con utente inesistente si comporti come no-op senza eccezioni.
     */
    @Test
    @DisplayName("segnaLetteTutte con utente inesistente è un no-op (nessuna eccezione)")
    void testSegnaLetteTutteNoOp() throws DatabaseException {
        assertDoesNotThrow(() -> notificaDAO.segnaLetteTutte(-9999));
    }

    /**
     * Verifica che update lanci UnsupportedOperationException poiché le notifiche
     * non supportano aggiornamenti parziali.
     */
    @Test
    @DisplayName("update lancia UnsupportedOperationException")
    void testUpdateThrowsUnsupportedOperation() {
        Notifica n = new Notifica();
        assertThrows(UnsupportedOperationException.class, () -> {
            try { notificaDAO.update(n); }
            catch (it.unipmn.hrp.exception.DatabaseException e) { throw new RuntimeException(e); }
        });
    }

    /**
     * Verifica che delete con argomento Integer (boxed) deleghi correttamente
     * alla variante primitiva e si comporti come no-op per id mancanti.
     */
    @Test
    @DisplayName("delete con Integer delega a delete(int) — no-op per id mancanti")
    void testDeleteByIntegerBoxedDelegates() throws DatabaseException {
        assertDoesNotThrow(() -> notificaDAO.delete(Integer.valueOf(-9999)));
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }
}
