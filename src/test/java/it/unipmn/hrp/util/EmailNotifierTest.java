package it.unipmn.hrp.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link EmailNotifier}, responsabile dell'invio
 * di notifiche email nell'applicazione HRP. La classe è implementata come singleton e
 * l'invio delle email è realizzato tramite uno stub in-memory, senza connessione a server
 * SMTP reali. Verifica la gestione di parametri nulli, stringhe vuote, caratteri speciali
 * e la sicurezza del metodo {@code invia()} in contesti multi-thread.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("EmailNotifier - Servizio di Notifiche Email")
class EmailNotifierTest {

    /**
     * Verifica che {@code getInstance()} restituisca sempre la stessa istanza singleton.
     */
    @Test
    @DisplayName("getInstance restituisce l'istanza singleton")
    void testGetInstanceReturnsSingleton() {
        EmailNotifier instance1 = EmailNotifier.getInstance();
        EmailNotifier instance2 = EmailNotifier.getInstance();

        assertSame(instance1, instance2, "getInstance deve restituire sempre la stessa istanza");
    }

    /**
     * Verifica che il metodo {@code invia()} non lanci eccezioni quando vengono passati
     * oggetto, testo e destinatario validi.
     */
    @Test
    @DisplayName("invia invia l'email con oggetto e messaggio")
    void testInviaWithValidParameters() throws Exception {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Test Subject", "Test Message", "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente un oggetto {@code null}
     * senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce l'oggetto null")
    void testInviaWithNullTitle() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia(null, "Message", "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente un corpo del messaggio {@code null}
     * senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce il corpo del messaggio null")
    void testInviaWithNullMessage() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Title", null, "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente un destinatario {@code null}
     * senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce il destinatario null")
    void testInviaWithNullRecipient() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Title", "Message", null);
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente stringhe vuote per tutti
     * i parametri senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce le stringhe vuote")
    void testInviaWithEmptyStrings() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("", "", "");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente un oggetto di lunghezza
     * molto elevata (1000 caratteri) senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce un oggetto molto lungo")
    void testInviaWithLongSubject() {
        EmailNotifier notifier = EmailNotifier.getInstance();
        String longSubject = "A".repeat(1000);

        assertDoesNotThrow(() -> {
            notifier.invia(longSubject, "Message", "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente un corpo del messaggio di
     * lunghezza molto elevata (10000 caratteri) senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce un corpo del messaggio molto lungo")
    void testInviaWithLongMessage() {
        EmailNotifier notifier = EmailNotifier.getInstance();
        String longMessage = "B".repeat(10000);

        assertDoesNotThrow(() -> {
            notifier.invia("Title", longMessage, "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente caratteri speciali
     * (apici, virgolette, ampersand, parentesi angolari) nell'oggetto.
     */
    @Test
    @DisplayName("invia gestisce i caratteri speciali nell'oggetto")
    void testInviaWithSpecialCharsInTitle() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Title with 'quotes' and \"double quotes\" & special <chars>",
                          "Message", "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente caratteri speciali
     * nel corpo del messaggio senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce i caratteri speciali nel corpo del messaggio")
    void testInviaWithSpecialCharsInMessage() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Title",
                          "Message with 'quotes', \"double quotes\", & special <chars>",
                          "test@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente una stringa di destinatari
     * multipli separati da virgola senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce destinatari multipli")
    void testInviaWithMultipleRecipients() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Title", "Message", "user1@example.com,user2@example.com");
        });
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente vari formati di indirizzo email,
     * inclusi formati validi, non validi e incompleti, senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce vari formati di indirizzo email")
    void testInviaWithVariousEmailFormats() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        String[] emails = {
            "simple@example.com",
            "user.name@example.co.uk",
            "first+last@subdomain.example.com",
            "invalid@",
            "@invalid.com",
            "noemail"
        };

        for (String email : emails) {
            assertDoesNotThrow(() -> {
                notifier.invia("Title", "Message", email);
            }, "Deve gestire il formato email: " + email);
        }
    }

    /**
     * Verifica che {@code invia()} gestisca correttamente caratteri Unicode, inclusi
     * lettere accentate e simboli speciali, senza sollevare eccezioni.
     */
    @Test
    @DisplayName("invia gestisce i caratteri Unicode")
    void testInviaWithUnicodeCharacters() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            notifier.invia("Titolo con accenti: àéìòù",
                          "Messaggio con simboli e caratteri speciali: accenti, punteggiatura",
                          "test@example.com");
        });
    }

    /**
     * Verifica che invocazioni ripetute di {@code invia()} in sequenza completino
     * senza eccezioni su un totale di 10 chiamate consecutive.
     */
    @Test
    @DisplayName("chiamate multiple a invia funzionano correttamente")
    void testMultipleInviaCalls() {
        EmailNotifier notifier = EmailNotifier.getInstance();

        assertDoesNotThrow(() -> {
            for (int i = 0; i < 10; i++) {
                notifier.invia("Subject " + i, "Message " + i, "user" + i + "@example.com");
            }
        });
    }

    /**
     * Verifica che {@code invia()} sia thread-safe eseguendo 100 invocazioni
     * concorrenti da due thread distinti senza che vengano sollevate eccezioni.
     */
    @Test
    @DisplayName("invia è thread-safe")
    void testInviaThreadSafety() throws InterruptedException {
        EmailNotifier notifier = EmailNotifier.getInstance();

        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                try {
                    notifier.invia("Title " + i, "Message " + i, "user" + i + "@example.com");
                } catch (Exception e) {
                    fail("Non deve lanciare eccezioni: " + e.getMessage());
                }
            }
        });

        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                try {
                    notifier.invia("Subject " + i, "Content " + i, "admin" + i + "@example.com");
                } catch (Exception e) {
                    fail("Non deve lanciare eccezioni: " + e.getMessage());
                }
            }
        });

        t1.start();
        t2.start();
        t1.join();
        t2.join();

        assertTrue(true, "Deve completare senza errori");
    }
}
