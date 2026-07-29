package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoSkill;

/**
 * Test della classe {@link Skill}.
 * Verifica costruzione, getter, setter e il costruttore a tre argomenti
 * dell'entità che rappresenta una competenza professionale degli operatori.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("Skill Model - Skill Entity")
class SkillTest {

    private final Skill skill = new Skill();

    /**
     * Verifica che il costruttore predefinito crei un oggetto {@link Skill} non nullo.
     */
    @Test
    @DisplayName("Skill default constructor creates empty object")
    void testDefaultConstructor() {
        Skill s = new Skill();
        assertNotNull(s, "Skill should be created");
    }

    /**
     * Verifica che {@code setNome()} e {@code getNome()} memorizzino
     * e restituiscano correttamente il nome della skill.
     */
    @Test
    @DisplayName("setNome and getNome work correctly")
    void testNomeProperty() {
        skill.setNome("Echocardiography");
        assertEquals("Echocardiography", skill.getNome(), "Nome should be set and retrieved");
    }

    /**
     * Verifica che {@code setCodice()} e {@code getCodice()} memorizzino
     * e restituiscano correttamente il codice identificativo della skill.
     */
    @Test
    @DisplayName("setCodice and getCodice work correctly")
    void testCodiceProperty() {
        skill.setCodice("ECO_CARD");
        assertEquals("ECO_CARD", skill.getCodice(), "Codice should be set and retrieved");
    }

    /**
     * Verifica che {@code setDescrizione()} e {@code getDescrizione()} memorizzino
     * e restituiscano correttamente la descrizione estesa della skill.
     */
    @Test
    @DisplayName("setDescrizione and getDescrizione work correctly")
    void testDescrizioneProperty() {
        skill.setDescrizione("Echocardiographic examination skill");
        assertEquals("Echocardiographic examination skill", skill.getDescrizione(), "Descrizione should be set and retrieved");
    }

    /**
     * Verifica che {@code setTipo()} e {@code getTipo()} memorizzino
     * e restituiscano correttamente il tipo della skill.
     */
    @Test
    @DisplayName("setTipo and getTipo work correctly")
    void testTipoProperty() {
        skill.setTipo(TipoSkill.CLINICA);
        assertEquals(TipoSkill.CLINICA, skill.getTipo(), "Tipo should be set and retrieved");
    }

    /**
     * Verifica che il costruttore a tre argomenti imposti correttamente
     * codice, nome e tipo della skill.
     */
    @Test
    @DisplayName("3-arg constructor sets codice, nome and tipo")
    void testParametrizedConstructor() {
        Skill s = new Skill("ECO", "Ecografia", TipoSkill.CLINICA);
        assertEquals("ECO", s.getCodice());
        assertEquals("Ecografia", s.getNome());
        assertEquals(TipoSkill.CLINICA, s.getTipo());
    }

    /**
     * Verifica che {@code setId()} e {@code getId()} memorizzino
     * e restituiscano correttamente l'identificativo numerico della skill.
     */
    @Test
    @DisplayName("setId and getId work correctly")
    void testIdProperty() {
        skill.setId(42);
        assertEquals(42, skill.getId());
    }

}
