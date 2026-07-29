package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Test unitari per il modello {@link it.unipmn.hrp.model.Utente}.
 * Verifica costruttori, getter, setter, la gestione dell'hash della password e il ruolo.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("Utente – costruttore, getter, setter e gestione password")
class UtenteTest {

    @Test
    @DisplayName("il costruttore predefinito crea un oggetto vuoto")
    void testDefaultConstructor() {
        Utente u = new Utente();

        assertNotNull(u, "L'utente deve essere creato");
    }

    @Test
    @DisplayName("il costruttore con parametri imposta tutte le proprietà")
    void testConstructorWithParameters() {
        Utente u = new Utente(1, "testuser", "hash123", Ruolo.HR, 5);

        assertEquals(1, u.getId(), "L'ID deve essere impostato");
        assertEquals("testuser", u.getUsername(), "Lo username deve essere impostato");
        assertEquals("hash123", u.getPasswordHash(), "L'hash della password deve essere impostato");
        assertEquals(Ruolo.HR, u.getRuolo(), "Il ruolo deve essere impostato");
        assertEquals(5, u.getIdOperatore(), "L'ID operatore deve essere impostato");
    }

    @Test
    @DisplayName("setUsername e getUsername funzionano correttamente")
    void testUsernameProperty() {
        Utente utente = new Utente();
        utente.setUsername("mario.rossi");

        assertEquals("mario.rossi", utente.getUsername(), "Lo username deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setPasswordHash e getPasswordHash funzionano correttamente")
    void testPasswordHashProperty() {
        Utente utente = new Utente();
        utente.setPasswordHash("$2a$12$...");

        assertEquals("$2a$12$...", utente.getPasswordHash(), "L'hash della password deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setRuolo e getRuolo funzionano correttamente")
    void testRuoloProperty() {
        Utente utente = new Utente();
        utente.setRuolo(Ruolo.CAPO_REPARTO);

        assertEquals(Ruolo.CAPO_REPARTO, utente.getRuolo(), "Il ruolo deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setIdOperatore e getIdOperatore funzionano correttamente")
    void testIdOperatoreProperty() {
        Utente utente = new Utente();
        utente.setIdOperatore(42);

        assertEquals(42, utente.getIdOperatore(), "IdOperatore deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setAttivo e isAttivo funzionano correttamente")
    void testAttivoProperty() {
        Utente utente = new Utente();
        utente.setAttivo(true);
        assertTrue(utente.isAttivo(), "Attivo deve essere true");

        utente.setAttivo(false);
        assertFalse(utente.isAttivo(), "Attivo deve essere false");
    }

    @Test
    @DisplayName("tutti i ruoli possono essere assegnati")
    void testAllRolesAssignment() {
        Utente utente = new Utente();
        for (Ruolo role : Ruolo.values()) {
            utente.setRuolo(role);
            assertEquals(role, utente.getRuolo(), "Deve accettare il ruolo: " + role);
        }
    }

    @Test
    @DisplayName("username vuoto viene accettato")
    void testEmptyUsername() {
        Utente utente = new Utente();
        utente.setUsername("");

        assertEquals("", utente.getUsername(), "Lo username vuoto deve essere accettato");
    }

    @Test
    @DisplayName("username molto lungo viene accettato")
    void testLongUsername() {
        String longUsername = "A".repeat(500);
        Utente utente = new Utente();
        utente.setUsername(longUsername);

        assertEquals(longUsername, utente.getUsername(), "Lo username molto lungo deve essere accettato");
    }

    @Test
    @DisplayName("hash password vuoto viene accettato")
    void testEmptyPasswordHash() {
        Utente utente = new Utente();
        utente.setPasswordHash("");

        assertEquals("", utente.getPasswordHash(), "L'hash vuoto deve essere accettato");
    }

    @Test
    @DisplayName("hash password molto lungo viene accettato")
    void testLongPasswordHash() {
        String longHash = "B".repeat(1000);
        Utente utente = new Utente();
        utente.setPasswordHash(longHash);

        assertEquals(longHash, utente.getPasswordHash(), "L'hash molto lungo deve essere accettato");
    }

    @Test
    @DisplayName("ID operatore zero viene gestito")
    void testZeroOperatorId() {
        Utente utente = new Utente();
        utente.setIdOperatore(0);

        assertEquals(0, utente.getIdOperatore(), "L'ID operatore zero deve essere accettato");
    }

    @Test
    @DisplayName("ID operatore negativo viene gestito")
    void testNegativeOperatorId() {
        Utente utente = new Utente();
        utente.setIdOperatore(-1);

        assertEquals(-1, utente.getIdOperatore(), "L'ID operatore negativo deve essere accettato");
    }

    @Test
    @DisplayName("più istanze utente hanno stato indipendente")
    void testMultipleUsersIndependence() {
        Utente u1 = new Utente();
        Utente u2 = new Utente();

        u1.setUsername("user1");
        u2.setUsername("user2");

        assertEquals("user1", u1.getUsername(), "Lo username di u1 deve essere indipendente");
        assertEquals("user2", u2.getUsername(), "Lo username di u2 deve essere indipendente");
    }

    @Test
    @DisplayName("lo stato dell'utente include lo stato attivo")
    void testUserActiveStatus() {
        Utente utente = new Utente();
        utente.setUsername("testuser");
        utente.setRuolo(Ruolo.HR);
        utente.setAttivo(true);

        assertEquals("testuser", utente.getUsername());
        assertEquals(Ruolo.HR, utente.getRuolo());
        assertTrue(utente.isAttivo(), "L'utente deve essere attivo");
    }
}
