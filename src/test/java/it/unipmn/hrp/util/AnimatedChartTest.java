package it.unipmn.hrp.util;

import javafx.scene.chart.PieChart;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.test.JavaFxTestBase;

/**
 * Verifica il comportamento della classe {@link AnimatedChart}, che estende {@link PieChart}
 * aggiungendo animazioni grafiche (fade-in, spinning, scala e completamento).
 * I test vengono eseguiti in ambiente JavaFX tramite la classe base {@code JavaFxTestBase};
 * non viene utilizzato alcun database.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("AnimatedChart - animazioni grafico")
class AnimatedChartTest extends JavaFxTestBase {

    /**
     * Verifica che il costruttore crei correttamente l'oggetto e che tutti i metodi
     * di animazione (fade-in, spinning, scala e completamento) non sollevino eccezioni.
     */
    @Test
    void constructor_andAnimations_runWithoutError() {
        AnimatedChart chart = new AnimatedChart();
        chart.getData().add(new PieChart.Data("A", 30));
        chart.getData().add(new PieChart.Data("B", 70));

        assertNotNull(chart);
        assertDoesNotThrow(() -> chart.animateFadeIn(0, 50));
        assertDoesNotThrow(() -> chart.animateSpinning(0, 50));
        assertDoesNotThrow(() -> chart.animateScale(0, 50));
        assertDoesNotThrow(() -> chart.animateComplete(0));
    }
}
