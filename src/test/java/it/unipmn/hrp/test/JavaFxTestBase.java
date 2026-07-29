package it.unipmn.hrp.test;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;

/**
 * Classe base per i test JUnit 5 che richiedono il toolkit JavaFX inizializzato.
 * Avvio la piattaforma JavaFX nel metodo {@code @BeforeAll} usando {@link javafx.application.Platform#startup},
 * ignorando l'eccezione se il toolkit è già attivo, per evitare errori nei test che creano nodi JavaFX.
 *
 * @author Ossama Boulakhdar
 */
public class JavaFxTestBase {

    @BeforeAll
    public static void initJfx() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // already started
        }
    }
}
