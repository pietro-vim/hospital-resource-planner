package it.unipmn.hrp.util;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.chart.PieChart;
import javafx.util.Duration;

/**
 * Estendo {@link javafx.scene.chart.PieChart} aggiungendo animazioni fluide di ingresso
 * (fade-in, rotazione, scala) per migliorare l'esperienza visiva nelle schermate di statistiche.
 * Esisto perché il PieChart standard di JavaFX non offre transizioni di apparizione,
 * e volevo che i grafici del cruscotto HR si presentassero in modo dinamico all'utente.
 * Utilizzo {@link javafx.animation.Timeline} e {@link javafx.animation.KeyFrame} per
 * costruire le animazioni in modo dichiarativo senza dipendere da librerie esterne.
 *
 * @author Pietro Mezzatesta
 */
public class AnimatedChart extends PieChart {

    /**
     * Costruisco il grafico animato applicando il padding di default.
     */
    public AnimatedChart() {
        super();
        setStyle("-fx-padding: 25;");
    }

    /**
     * Avvio un'animazione di comparsa graduale del grafico che porta l'opacità da 0 a 1.
     *
     * @param delayMs    ritardo iniziale in millisecondi prima di avviare l'animazione
     * @param durationMs durata dell'animazione di fade-in in millisecondi
     */
    public void animateFadeIn(int delayMs, int durationMs) {
        setOpacity(0);
        
        Timeline fadeIn = new Timeline(
            new KeyFrame(Duration.millis(delayMs), e -> setOpacity(0)),
            new KeyFrame(Duration.millis(delayMs + durationMs), 
                e -> setOpacity(1))
        );
        fadeIn.setCycleCount(1);
        fadeIn.play();
    }

    /**
     * Avvio un'animazione di rotazione del grafico da 0 a 360 gradi.
     *
     * @param delayMs       ritardo iniziale in millisecondi prima dell'avvio
     * @param spinDurationMs durata della rotazione completa in millisecondi
     */
    public void animateSpinning(int delayMs, int spinDurationMs) {
        Timeline spinning = new Timeline(
            new KeyFrame(Duration.millis(delayMs), e -> setRotate(0)),
            new KeyFrame(Duration.millis(delayMs + spinDurationMs), 
                e -> setRotate(360))
        );
        spinning.setCycleCount(1);
        spinning.play();
    }

    /**
     * Avvio un'animazione di ingrandimento del grafico da scala 0.8 a 1.0 (effetto zoom-in).
     *
     * @param delayMs        ritardo iniziale in millisecondi prima dell'avvio
     * @param scaleDurationMs durata dell'animazione di scala in millisecondi
     */
    public void animateScale(int delayMs, int scaleDurationMs) {
        Timeline scale = new Timeline(
            new KeyFrame(Duration.millis(delayMs), 
                e -> {
                    setScaleX(0.8);
                    setScaleY(0.8);
                }),
            new KeyFrame(Duration.millis(delayMs + scaleDurationMs), 
                e -> {
                    setScaleX(1.0);
                    setScaleY(1.0);
                })
        );
        scale.setCycleCount(1);
        scale.play();
    }

    /**
     * Avvio la sequenza completa di animazioni (fade-in, scala e rotazione) in parallelo
     * per ottenere un effetto di comparsa ricco e fluido.
     *
     * @param delayMs ritardo iniziale in millisecondi prima di avviare la sequenza
     */
    public void animateComplete(int delayMs) {
        animateFadeIn(delayMs, 500);
        animateScale(delayMs + 100, 600);
        animateSpinning(delayMs + 100, 400);
    }
}
