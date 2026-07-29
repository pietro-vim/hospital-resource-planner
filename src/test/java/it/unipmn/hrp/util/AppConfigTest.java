package it.unipmn.hrp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link AppConfig}, responsabile della configurazione
 * dell'applicazione HRP tramite un singleton. I test coprono la lettura di chiavi con e senza
 * valore di default, la sovrascrittura in memoria e la modalità produzione.
 * Non viene utilizzato alcun database reale: le proprietà sono gestite interamente in memoria.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("AppConfig - configurazione applicazione")
class AppConfigTest {

    /**
     * Verifica che {@code getInstance()} restituisca sempre la stessa istanza singleton.
     */
    @Test
    void getInstance_isSingleton() {
        assertSame(AppConfig.getInstance(), AppConfig.getInstance());
    }

    /**
     * Verifica che la lettura di una chiave assente restituisca il valore di default fornito.
     */
    @Test
    void get_returnsDefaultWhenKeyMissing() {
        AppConfig cfg = AppConfig.getInstance();
        assertEquals("11", cfg.get("pianif.riposo.min.ore", "11"));
        assertEquals("dev", cfg.get("env", "dev"));
    }

    /**
     * Verifica che {@code set()} sovrascriva correttamente il valore in memoria
     * e che la successiva lettura con {@code get()} restituisca il nuovo valore.
     */
    @Test
    void set_overridesInMemoryValue() {
        AppConfig cfg = AppConfig.getInstance();
        cfg.set("test.key.coverage", "valore");
        assertEquals("valore", cfg.get("test.key.coverage"));
    }

    /**
     * Verifica che {@code isProduzione()} restituisca {@code false} quando la chiave
     * {@code env} è impostata su {@code dev}.
     */
    @Test
    void isProduzione_falseInDev() {
        AppConfig cfg = AppConfig.getInstance();
        String prev = cfg.get("env");
        cfg.set("env", "dev");
        assertFalse(cfg.isProduzione());
        if (prev != null) {
            cfg.set("env", prev);
        }
    }

    /**
     * Verifica che {@code isProduzione()} restituisca {@code true} quando la chiave
     * {@code env} è impostata su {@code prod}.
     */
    @Test
    void isProduzione_trueWhenEnvProd() {
        AppConfig cfg = AppConfig.getInstance();
        cfg.set("env", "prod");
        assertTrue(cfg.isProduzione());
        cfg.set("env", "dev");
    }

    /**
     * Verifica che {@code caricaDaDatabase()} non lanci eccezioni durante l'esecuzione.
     */
    @Test
    void caricaDaDatabase_doesNotThrow() {
        AppConfig.getInstance().caricaDaDatabase();
    }

    /**
     * Verifica che {@code get()} senza default restituisca {@code null}
     * per una chiave inesistente.
     */
    @Test
    void get_withoutDefault_returnsNullForUnknownKey() {
        assertEquals(null, AppConfig.getInstance().get("chiave.inesistente.xyz"));
    }
}
