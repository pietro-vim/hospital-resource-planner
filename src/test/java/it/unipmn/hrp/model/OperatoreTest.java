package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link Operatore}, che rappresenta un operatore sanitario
 * con le sue informazioni anagrafiche, matricola e reparto di appartenenza.
 * Utilizza unit test puri per controllare costruttori, getter/setter e la corretta gestione
 * di valori null, vuoti e molto lunghi.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("Operatore Model - Operator Entity")
class OperatoreTest {

    private final Operatore operatore = new Operatore();

    /**
     * Verifica che il costruttore no-arg crei un oggetto non nullo.
     */
    @Test
    @DisplayName("Operatore default constructor creates empty object")
    void testDefaultConstructor() {
        Operatore o = new Operatore();

        assertNotNull(o, "Operatore should be created");
    }

    /**
     * Verifica che il nome dell'operatore sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setNome and getNome work correctly")
    void testNomeProperty() {
        operatore.setNome("Mario");

        assertEquals("Mario", operatore.getNome(), "Nome should be set and retrieved");
    }

    /**
     * Verifica che il cognome dell'operatore sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setCognome and getCognome work correctly")
    void testCognomeProperty() {
        operatore.setCognome("Rossi");

        assertEquals("Rossi", operatore.getCognome(), "Cognome should be set and retrieved");
    }

    /**
     * Verifica che la matricola dell'operatore sia impostata e recuperata correttamente.
     */
    @Test
    @DisplayName("setMatricola and getMatricola work correctly")
    void testMatricolaProperty() {
        operatore.setMatricola("OP001234");

        assertEquals("OP001234", operatore.getMatricola(), "Matricola should be set and retrieved");
    }

    /**
     * Verifica che l'identificativo del reparto di appartenenza sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setIdReparto and getIdReparto work correctly")
    void testIdRepartoProperty() {
        operatore.setIdReparto(3);

        assertEquals(3, operatore.getIdReparto(), "IdReparto should be set and retrieved");
    }

    /**
     * Verifica che l'indirizzo email dell'operatore sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setEmail and getEmail work correctly")
    void testEmailProperty() {
        operatore.setEmail("mario.rossi@example.com");

        assertEquals("mario.rossi@example.com", operatore.getEmail(), "Email should be set and retrieved");
    }

    /**
     * Verifica che il numero di telefono dell'operatore sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setTelefono and getTelefono work correctly")
    void testTelefonoProperty() {
        operatore.setTelefono("3331234567");

        assertEquals("3331234567", operatore.getTelefono(), "Telefono should be set and retrieved");
    }

    /**
     * Verifica che la data di nascita dell'operatore sia impostata e recuperata correttamente.
     */
    @Test
    @DisplayName("setDataNascita and getDataNascita work correctly")
    void testDataNascitaProperty() {
        LocalDate dob = LocalDate.of(1985, 6, 15);
        operatore.setDataNascita(dob);

        assertEquals(dob, operatore.getDataNascita(), "DataNascita should be set and retrieved");
    }

    /**
     * Verifica che un nome vuoto venga accettato senza eccezioni.
     */
    @Test
    @DisplayName("Empty nome is accepted")
    void testEmptyNome() {
        operatore.setNome("");

        assertEquals("", operatore.getNome(), "Empty nome should be accepted");
    }

    /**
     * Verifica che un nome null venga accettato e conservato come null.
     */
    @Test
    @DisplayName("Null nome is accepted")
    void testNullNome() {
        operatore.setNome(null);

        assertNull(operatore.getNome(), "Null nome should be accepted");
    }

    /**
     * Verifica che un nome molto lungo venga accettato e conservato integralmente.
     */
    @Test
    @DisplayName("Long nome is accepted")
    void testLongNome() {
        String longName = "A".repeat(500);
        operatore.setNome(longName);

        assertEquals(longName, operatore.getNome(), "Long nome should be accepted");
    }

    /**
     * Verifica che due istanze di {@link Operatore} mantengano uno stato indipendente l'una dall'altra.
     */
    @Test
    @DisplayName("Multiple operatori have independent state")
    void testMultipleOperatoriIndependence() {
        Operatore op1 = new Operatore();
        Operatore op2 = new Operatore();

        op1.setNome("Mario");
        op2.setNome("Luigi");

        assertEquals("Mario", op1.getNome(), "Op1 nome should be Mario");
        assertEquals("Luigi", op2.getNome(), "Op2 nome should be Luigi");
    }
}
