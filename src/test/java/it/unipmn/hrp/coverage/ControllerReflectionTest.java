package it.unipmn.hrp.coverage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import it.unipmn.hrp.test.JavaFxTestBase;

/**
 * Test di copertura via reflection per i controller JavaFX, mantenuto per compatibilità.
 * Questa classe è stata superata da {@link AllControllersCoverageTest} che usa
 * {@link ControllerExerciseHelper}; la mantengo per non perdere la copertura storica.
 *
 * @author Ossama Boulakhdar
 * @deprecated Usare {@link AllControllersCoverageTest} per i nuovi controller.
 */
public class ControllerReflectionTest extends JavaFxTestBase {

    private static final List<String> LEGACY_CONTROLLERS = List.of(
            "it.unipmn.hrp.controller.LoginController",
            "it.unipmn.hrp.controller.NotificheController",
            "it.unipmn.hrp.controller.caporeparto.RichiesteScambioController"
    );

    @TestFactory
    Collection<DynamicTest> controllerSmoke() {
        Collection<DynamicTest> tests = new ArrayList<>();
        for (String cname : LEGACY_CONTROLLERS) {
            tests.add(DynamicTest.dynamicTest("Controller exercise: " + cname, () ->
                    assertDoesNotThrow(() -> ControllerExerciseHelper.exercise(cname))));
        }
        return tests;
    }
}
