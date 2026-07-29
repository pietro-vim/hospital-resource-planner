package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test della classe {@link Reparto}.
 * Verifica costruzione, getter, setter e le proprietà dell'entità reparto ospedaliero.
 * Si assicura che valori normali, nulli, vuoti e negativi vengano gestiti correttamente.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("Reparto Model - Department Entity")
class RepartoTest {

    private final Reparto reparto = new Reparto();

    /**
     * Verifica che il costruttore predefinito crei un oggetto {@link Reparto} non nullo.
     */
    @Test
    @DisplayName("Reparto default constructor creates empty object")
    void testDefaultConstructor() {
        Reparto r = new Reparto();
        
        assertNotNull(r, "Reparto should be created");
    }

    /**
     * Verifica che {@code setNome()} e {@code getNome()} memorizzino e restituiscano
     * correttamente il nome del reparto.
     */
    @Test
    @DisplayName("setNome and getNome work correctly")
    void testNomeProperty() {
        reparto.setNome("Cardiologia");
        
        assertEquals("Cardiologia", reparto.getNome(), "Nome should be set and retrieved");
    }

    /**
     * Verifica che {@code setDescrizione()} e {@code getDescrizione()} memorizzino
     * e restituiscano correttamente la descrizione del reparto.
     */
    @Test
    @DisplayName("setDescrizione and getDescrizione work correctly")
    void testDescrizioneProperty() {
        reparto.setDescrizione("Cardiology Department");
        
        assertEquals("Cardiology Department", reparto.getDescrizione(), 
            "Descrizione should be set and retrieved");
    }

    /**
     * Verifica che {@code setId()} e {@code getId()} memorizzino e restituiscano
     * correttamente l'identificativo numerico del reparto.
     */
    @Test
    @DisplayName("setId and getId work correctly")
    void testIdProperty() {
        reparto.setId(5);
        
        assertEquals(5, reparto.getId(), "Id should be set and retrieved");
    }

    /**
     * Verifica che il campo nome accetti una stringa vuota senza eccezioni.
     */
    @Test
    @DisplayName("Empty nome is accepted")
    void testEmptyNome() {
        reparto.setNome("");
        
        assertEquals("", reparto.getNome(), "Empty nome should be accepted");
    }

    /**
     * Verifica che il campo nome accetti il valore null senza eccezioni.
     */
    @Test
    @DisplayName("Null nome is accepted")
    void testNullNome() {
        reparto.setNome(null);
        
        assertNull(reparto.getNome(), "Null nome should be accepted");
    }

    /**
     * Verifica che il campo nome accetti stringhe di lunghezza eccessiva senza troncamenti.
     */
    @Test
    @DisplayName("Long nome is accepted")
    void testLongNome() {
        String longName = "A".repeat(500);
        reparto.setNome(longName);
        
        assertEquals(longName, reparto.getNome(), "Long nome should be accepted");
    }

    /**
     * Verifica che il campo descrizione accetti una stringa vuota senza eccezioni.
     */
    @Test
    @DisplayName("Empty descrizione is accepted")
    void testEmptyDescrizione() {
        reparto.setDescrizione("");
        
        assertEquals("", reparto.getDescrizione(), "Empty descrizione should be accepted");
    }

    /**
     * Verifica che il campo descrizione accetti stringhe molto lunghe senza troncamenti.
     */
    @Test
    @DisplayName("Long descrizione is accepted")
    void testLongDescrizione() {
        String longDesc = "B".repeat(5000);
        reparto.setDescrizione(longDesc);
        
        assertEquals(longDesc, reparto.getDescrizione(), "Long descrizione should be accepted");
    }

    /**
     * Verifica che il campo nome accetti caratteri speciali come parentesi, punti e trattini.
     */
    @Test
    @DisplayName("Special characters in nome are accepted")
    void testSpecialCharsInNome() {
        reparto.setNome("Cardiologia - RepartoN.1 (Principale)");
        
        assertEquals("Cardiologia - RepartoN.1 (Principale)", reparto.getNome(), 
            "Special characters should be accepted");
    }

    /**
     * Verifica che l'identificativo zero venga memorizzato e restituito correttamente.
     */
    @Test
    @DisplayName("Zero ID is handled")
    void testZeroId() {
        reparto.setId(0);
        
        assertEquals(0, reparto.getId(), "Zero ID should be stored");
    }

    /**
     * Verifica che un identificativo negativo venga memorizzato e restituito correttamente.
     */
    @Test
    @DisplayName("Negative ID is handled")
    void testNegativeId() {
        reparto.setId(-1);
        
        assertEquals(-1, reparto.getId(), "Negative ID should be stored");
    }

    /**
     * Verifica che due istanze di {@link Reparto} mantengano stati indipendenti
     * e che la modifica di una non influenzi l'altra.
     */
    @Test
    @DisplayName("Multiple reparti have independent state")
    void testMultipleRepartiIndependence() {
        Reparto r1 = new Reparto();
        Reparto r2 = new Reparto();
        
        r1.setNome("Cardiologia");
        r2.setNome("Neurologia");
        
        assertEquals("Cardiologia", r1.getNome(), "R1 nome should be independent");
        assertEquals("Neurologia", r2.getNome(), "R2 nome should be independent");
    }

}
