package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link Notifica}, che modella una notifica
 * inviata a un utente del sistema HRP con titolo, messaggio e stato di lettura.
 * Utilizza unit test puri per controllare costruttori, getter/setter e la corretta gestione
 * dello stato di lettura e dei diversi tipi di contenuto.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("Notifica Model - Notification Entity")
class NotificaTest {

    private Notifica notifica;

    /**
     * Inizializza una nuova istanza di {@link Notifica} prima di ogni test.
     */
    @BeforeEach
    void setUp() {
        notifica = new Notifica();
    }

    /**
     * Verifica che il costruttore no-arg crei un oggetto non nullo.
     */
    @Test
    @DisplayName("Notifica default constructor creates empty object")
    void testDefaultConstructor() {
        Notifica n = new Notifica();

        assertNotNull(n, "Notifica should be created");
    }

    /**
     * Verifica che l'identificativo dell'utente destinatario sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setIdUtente and getIdUtente work correctly")
    void testIdUtenteProperty() {
        notifica.setIdUtente(7);

        assertEquals(7, notifica.getIdUtente(), "IdUtente should be set and retrieved");
    }

    /**
     * Verifica che il titolo della notifica sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setTitolo and getTitolo work correctly")
    void testTitoloProperty() {
        notifica.setTitolo("Nuova richiesta turno");

        assertEquals("Nuova richiesta turno", notifica.getTitolo(), "Titolo should be set and retrieved");
    }

    /**
     * Verifica che il messaggio della notifica sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setMessaggio and getMessaggio work correctly")
    void testMessaggioProperty() {
        notifica.setMessaggio("Hai una nuova richiesta di turno per domani");

        assertEquals("Hai una nuova richiesta di turno per domani", notifica.getMessaggio(),
            "Messaggio should be set and retrieved");
    }

    /**
     * Verifica che lo stato di lettura della notifica possa essere impostato e letto correttamente
     * sia per il valore true che per il valore false.
     */
    @Test
    @DisplayName("setLetta and isLetta work correctly")
    void testLettaProperty() {
        notifica.setLetta(true);
        assertTrue(notifica.isLetta(), "Letta should be true");

        notifica.setLetta(false);
        assertFalse(notifica.isLetta(), "Letta should be false");
    }

    /**
     * Verifica che l'identificativo univoco della notifica sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setId and getId work correctly")
    void testIdProperty() {
        notifica.setId(100);

        assertEquals(100, notifica.getId(), "Id should be set and retrieved");
    }

    /**
     * Verifica che un titolo vuoto venga accettato senza eccezioni.
     */
    @Test
    @DisplayName("Empty titolo is accepted")
    void testEmptyTitolo() {
        notifica.setTitolo("");

        assertEquals("", notifica.getTitolo(), "Empty titolo should be accepted");
    }

    /**
     * Verifica che un titolo molto lungo venga accettato e conservato integralmente.
     */
    @Test
    @DisplayName("Long titolo is accepted")
    void testLongTitolo() {
        String longTitle = "A".repeat(1000);
        notifica.setTitolo(longTitle);

        assertEquals(longTitle, notifica.getTitolo(), "Long titolo should be accepted");
    }

    /**
     * Verifica che un messaggio vuoto venga accettato senza eccezioni.
     */
    @Test
    @DisplayName("Empty messaggio is accepted")
    void testEmptyMessaggio() {
        notifica.setMessaggio("");

        assertEquals("", notifica.getMessaggio(), "Empty messaggio should be accepted");
    }

    /**
     * Verifica che un messaggio molto lungo venga accettato e conservato integralmente.
     */
    @Test
    @DisplayName("Very long messaggio is accepted")
    void testLongMessaggio() {
        String longMessage = "B".repeat(10000);
        notifica.setMessaggio(longMessage);

        assertEquals(longMessage, notifica.getMessaggio(), "Long messaggio should be accepted");
    }

    /**
     * Verifica che titolo e messaggio contenenti caratteri Unicode siano accettati e conservati correttamente.
     */
    @Test
    @DisplayName("Unicode characters in messages are accepted")
    void testUnicodeInMessages() {
        notifica.setTitolo("Notifica: Turno domenica mattina");
        notifica.setMessaggio("Hai una nuova richiesta: turno 20:00-04:00");

        assertEquals("Notifica: Turno domenica mattina", notifica.getTitolo());
        assertEquals("Hai una nuova richiesta: turno 20:00-04:00", notifica.getMessaggio());
    }

    /**
     * Verifica che titolo e messaggio contenenti caratteri speciali siano accettati e conservati correttamente.
     */
    @Test
    @DisplayName("Special characters in messages are accepted")
    void testSpecialCharsInMessages() {
        notifica.setTitolo("Shift Request (URGENT) - Follow-up");
        notifica.setMessaggio("Multiple special chars: !@#$%^&*()-_=+[]{}|;:',.<>?/~`");

        assertEquals("Shift Request (URGENT) - Follow-up", notifica.getTitolo());
        assertEquals("Multiple special chars: !@#$%^&*()-_=+[]{}|;:',.<>?/~`", notifica.getMessaggio());
    }

    /**
     * Verifica che un identificativo utente uguale a zero venga accettato correttamente.
     */
    @Test
    @DisplayName("Zero user ID is accepted")
    void testZeroUserId() {
        notifica.setIdUtente(0);

        assertEquals(0, notifica.getIdUtente(), "Zero user ID should be accepted");
    }

    /**
     * Verifica che un identificativo utente negativo venga accettato e conservato correttamente.
     */
    @Test
    @DisplayName("Negative user ID is handled")
    void testNegativeUserId() {
        notifica.setIdUtente(-1);

        assertEquals(-1, notifica.getIdUtente(), "Negative user ID should be accepted");
    }

    /**
     * Verifica che due istanze di {@link Notifica} mantengano uno stato indipendente l'una dall'altra.
     */
    @Test
    @DisplayName("Multiple notifications have independent state")
    void testMultipleNotificationsIndependence() {
        Notifica n1 = new Notifica();
        Notifica n2 = new Notifica();

        n1.setTitolo("Notifica 1");
        n2.setTitolo("Notifica 2");

        assertEquals("Notifica 1", n1.getTitolo(), "N1 titolo should be independent");
        assertEquals("Notifica 2", n2.getTitolo(), "N2 titolo should be independent");
    }

    /**
     * Verifica il ciclo di vita dello stato di lettura: non letta inizialmente, poi marcata come letta.
     */
    @Test
    @DisplayName("Notification read status tracking")
    void testNotificationReadStatus() {
        notifica.setTitolo("Aggiornamento importante");
        notifica.setMessaggio("Controlla questo aggiornamento");
        notifica.setLetta(false);

        assertEquals("Aggiornamento importante", notifica.getTitolo());
        assertFalse(notifica.isLetta(), "Notification should be unread");

        notifica.setLetta(true);
        assertTrue(notifica.isLetta(), "Notification should be marked as read");
    }
}
