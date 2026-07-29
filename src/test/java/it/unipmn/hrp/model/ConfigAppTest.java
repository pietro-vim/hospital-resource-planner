package it.unipmn.hrp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link ConfigApp}, che modella una voce di configurazione
 * dell'applicazione con chiave, valore, descrizione e data di ultima modifica.
 * Utilizza unit test puri per controllare i costruttori e l'accesso ai campi tramite getter/setter.
 *
 * @author Pietro Mezzatesta
 */
class ConfigAppTest {

    /**
     * Verifica che il costruttore con chiave e valore imposti correttamente i campi e inizializzi
     * automaticamente il timestamp di ultima modifica.
     */
    @Test
    void testConstructorSetsValuesAndUltimaModifica() {
        ConfigApp c = new ConfigApp("key", "value");

        assertEquals("key", c.getChiave());
        assertEquals("value", c.getValore());
        assertNotNull(c.getUltimaModifica());
    }

    /**
     * Verifica che i setter e getter aggiornino e restituiscano correttamente chiave, valore e descrizione.
     */
    @Test
    void testSettersAndGetters() {
        ConfigApp c = new ConfigApp();
        c.setChiave("k");
        c.setValore("v");
        c.setDescrizione("d");
        assertEquals("k", c.getChiave());
        assertEquals("v", c.getValore());
        assertEquals("d", c.getDescrizione());
    }
}
