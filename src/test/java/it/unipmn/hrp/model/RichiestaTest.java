package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Test della classe astratta {@link Richiesta}, verificata tramite l'implementazione concreta
 * {@link RichiestaFerie}. Verifica la costruzione, i getter, i setter e la gestione dello stato
 * inclusi i casi limite di note nulle, date passate e identificativi a zero.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("Richiesta - Classe Modello Richiesta")
class RichiestaTest {

    private final Richiesta richiesta = new RichiestaFerie();

    /**
     * Verifica che il costruttore predefinito crei un oggetto {@link Richiesta} non nullo.
     */
    @Test
    @DisplayName("Il costruttore predefinito crea un oggetto vuoto")
    void testDefaultConstructor() {
        Richiesta r = new RichiestaFerie();

        assertNotNull(r, "L'oggetto Richiesta deve essere creato");
    }

    /**
     * Verifica che {@code setIdOperatore()} e {@code getIdOperatore()} memorizzino
     * e restituiscano correttamente l'identificativo dell'operatore associato.
     */
    @Test
    @DisplayName("setIdOperatore e getIdOperatore funzionano correttamente")
    void testIdOperatoreProperty() {
        richiesta.setIdOperatore(99);

        assertEquals(99, richiesta.getIdOperatore(), "IdOperatore deve essere impostato e restituito");
    }

    /**
     * Verifica che {@code setDataRichiesta()} e {@code getDataRichiesta()} memorizzino
     * e restituiscano correttamente la data di presentazione della richiesta.
     */
    @Test
    @DisplayName("setDataRichiesta e getDataRichiesta funzionano correttamente")
    void testDataRichiestaProperty() {
        LocalDate date = LocalDate.now();
        richiesta.setDataRichiesta(date);

        assertEquals(date, richiesta.getDataRichiesta(), "DataRichiesta deve essere impostata e restituita");
    }

    /**
     * Verifica che {@code setNote()} e {@code getNote()} memorizzino
     * e restituiscano correttamente il campo note.
     */
    @Test
    @DisplayName("setNote e getNote funzionano correttamente")
    void testNoteProperty() {
        richiesta.setNote("Test note");

        assertEquals("Test note", richiesta.getNote(), "Le note devono essere impostate e restituite");
    }

    /**
     * Verifica che {@code setId()} e {@code getId()} memorizzino
     * e restituiscano correttamente l'identificativo della richiesta.
     */
    @Test
    @DisplayName("setId e getId funzionano correttamente")
    void testIdProperty() {
        richiesta.setId(42);

        assertEquals(42, richiesta.getId(), "L'id deve essere impostato e restituito");
    }

    /**
     * Verifica che una data nel passato venga accettata e memorizzata correttamente.
     */
    @Test
    @DisplayName("Le date di richiesta nel passato sono accettate")
    void testPastDate() {
        LocalDate past = LocalDate.now().minusDays(30);
        richiesta.setDataRichiesta(past);

        assertEquals(past, richiesta.getDataRichiesta(), "Le date passate devono essere accettate");
    }

    /**
     * Verifica che una data futura venga accettata e memorizzata correttamente.
     */
    @Test
    @DisplayName("Le date di richiesta future sono accettate")
    void testFutureDate() {
        LocalDate future = LocalDate.now().plusDays(30);
        richiesta.setDataRichiesta(future);

        assertEquals(future, richiesta.getDataRichiesta(), "Le date future devono essere accettate");
    }

    /**
     * Verifica che il campo note accetti una stringa vuota senza eccezioni.
     */
    @Test
    @DisplayName("La nota vuota è accettata")
    void testEmptyNote() {
        richiesta.setNote("");

        assertEquals("", richiesta.getNote(), "La nota vuota deve essere accettata");
    }

    /**
     * Verifica che il campo note accetti il valore null senza eccezioni.
     */
    @Test
    @DisplayName("La nota null è accettata")
    void testNullNote() {
        richiesta.setNote(null);

        assertNull(richiesta.getNote(), "La nota null deve essere accettata");
    }

    /**
     * Verifica che il campo note accetti stringhe molto lunghe senza troncamenti.
     */
    @Test
    @DisplayName("Le note molto lunghe sono accettate")
    void testLongNote() {
        String longNote = "A".repeat(5000);
        richiesta.setNote(longNote);

        assertEquals(longNote, richiesta.getNote(), "Le note lunghe devono essere accettate");
    }

    /**
     * Verifica che l'identificativo zero venga memorizzato e restituito correttamente.
     */
    @Test
    @DisplayName("L'ID zero è gestito correttamente")
    void testZeroId() {
        richiesta.setId(0);

        assertEquals(0, richiesta.getId(), "L'ID zero deve essere memorizzato");
    }

    /**
     * Verifica che due istanze di {@link Richiesta} mantengano stati indipendenti
     * e che la modifica delle note di una non influenzi l'altra.
     */
    @Test
    @DisplayName("Più richieste hanno stato indipendente")
    void testMultipleRequestsIndependence() {
        Richiesta r1 = new RichiestaFerie();
        Richiesta r2 = new RichiestaFerie();

        r1.setNote("Request 1");
        r2.setNote("Request 2");

        assertEquals("Request 1", r1.getNote(), "La nota di R1 deve essere indipendente");
        assertEquals("Request 2", r2.getNote(), "La nota di R2 deve essere indipendente");
    }

    /**
     * Verifica che {@code setStato()} aggiorni correttamente lo stato e che
     * {@code isInAttesa()} restituisca {@code true} solo per IN_ATTESA.
     */
    @Test
    @DisplayName("setStato e isInAttesa funzionano correttamente")
    void testSetStatoEIsInAttesa() {
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        assertTrue(richiesta.isInAttesa(), "Richiesta IN_ATTESA deve restituire true");

        richiesta.setStato(StatoRichiesta.APPROVATA);
        assertFalse(richiesta.isInAttesa(), "Richiesta APPROVATA non deve essere in attesa");
    }
}
