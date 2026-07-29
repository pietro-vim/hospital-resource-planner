package it.unipmn.hrp.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.Chart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Controller della dashboard home riservata al ruolo CAPO_REPARTO.
 * Gestisco la schermata iniziale del capo reparto mostrando le informazioni
 * principali del proprio reparto, il numero di operatori assegnati e le
 * statistiche mensili sui turni tramite un grafico a torta animato.
 * Carico inoltre l'elenco dei turni previsti nei prossimi sette giorni
 * per offrire una visione immediata della pianificazione imminente.
 * Interagisco con {@link RepartoDAO}, {@link TurnoDAO} e {@link OperatoreDAO}
 * per recuperare i dati direttamente dal livello di persistenza.
 *
 * @author Ossama Boulakhdar
 * @author Pietro Mezzatesta
 */
public class CapoRepartoHomeDashboardController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(CapoRepartoHomeDashboardController.class);

    @FXML private Label repartoNomeLabel;
    @FXML private Label repartoCodiceLabel;
    @FXML private Label repartoDescrizioneLabel;
    @FXML private Label numOperatoriLabel;

    @FXML private Label turniAssegnatiLabel;
    @FXML private Label turniConfermatiLabel;
    @FXML private Label turniConfermatiPercentLabel;
    @FXML private Label richiesteSospesesLabel;
    @FXML private Label coberturaMeseLabel;

    @FXML private BarChart<String, Number> turniStatisticheChart;

    @FXML private VBox turniProssimimiContainer;

    private RepartoDAO repartoDAO;
    private TurnoDAO turnoDAO;
    private OperatoreDAO operatoreDAO;

    private Reparto repartoCorrente;

    /**
     * Inizializza i DAO, prepara il grafico per l'animazione e avvia il caricamento
     * dei dati del reparto, delle statistiche sui turni e dei turni prossimi.
     */
    @FXML
    public void initialize() {
        try {
            repartoDAO = new RepartoDAOImpl();
            turnoDAO = new TurnoDAOImpl();
            operatoreDAO = new OperatoreDAOImpl();

            // Inizializza grafico con opacity 0 per animazione
            if (turniStatisticheChart != null) {
                turniStatisticheChart.setOpacity(0);
            }

            caricaDatiReparto();
            caricaStatisticheTurni();
            caricaTurniProssimi();
        } catch (Exception e) {
            log.error("Errore inizializzazione dashboard capo reparto", e);
            mostraErrore("Errore nel caricamento della dashboard: " + e.getMessage());
        }
    }

    /**
     * Recupera il reparto di cui l'utente corrente è capo e aggiorna le label descrittive.
     */
    private void caricaDatiReparto() {
        try {
            var utente = getUtenteCorrente();
            if (utente == null) return;

            // Cerca il reparto dove l'utente è capo
            List<Reparto> reparti = repartoDAO.findAll();
            for (Reparto r : reparti) {
                if (r.getIdCapoReparto() == utente.getIdOperatore()) {
                    repartoCorrente = r;
                    break;
                }
            }

            if (repartoCorrente != null) {
                repartoNomeLabel.setText(repartoCorrente.getNome());
                repartoCodiceLabel.setText("Codice: " + repartoCorrente.getCodice());
                repartoDescrizioneLabel.setText(repartoCorrente.getDescrizione() != null ? 
                    repartoCorrente.getDescrizione() : "");

                // Conta operatori nel reparto
                List<Operatore> operatori = operatoreDAO.findAll();
                long numOp = operatori.stream()
                    .filter(o -> o.getIdReparto() == repartoCorrente.getId())
                    .count();
                numOperatoriLabel.setText(String.valueOf(numOp));
            }
        } catch (Exception e) {
            log.error("Errore caricamento dati reparto", e);
        }
    }

    /**
     * Calcola i turni assegnati e confermati del mese corrente e popola il grafico a torta.
     */
    private void caricaStatisticheTurni() {
        try {
            if (repartoCorrente == null) return;

            int meseCorrente = LocalDate.now().getMonthValue();
            int annoCorrente = LocalDate.now().getYear();

            LocalDate inizio = LocalDate.of(annoCorrente, meseCorrente, 1);
            LocalDate fine = inizio.plusMonths(1).minusDays(1);

            // Carica turni del reparto per il mese
            List<Turno> turniMese = turnoDAO.findByRepartoEPeriodo(
                repartoCorrente.getId(), inizio, fine);

            int turniAssegnati = turniMese.size();
            int turniConfermati = (int) turniMese.stream().filter(Turno::isConfermato).count();
            int turniInAttesa = turniAssegnati - turniConfermati;

            turniAssegnatiLabel.setText(String.valueOf(turniAssegnati));
            turniConfermatiLabel.setText(String.valueOf(turniConfermati));
            if (turniAssegnati > 0) {
                turniConfermatiPercentLabel.setText(
                    String.format("%.0f%%", (turniConfermati * 100.0) / turniAssegnati));
            } else {
                turniConfermatiPercentLabel.setText("0%");
            }

            // Calcola richieste in sospeso e copertura
            richiesteSospesesLabel.setText(String.valueOf(Math.max(0, turniInAttesa)));
            int cobertura = turniAssegnati > 0 ? (turniConfermati * 100) / turniAssegnati : 0;
            coberturaMeseLabel.setText(cobertura + "%");

            if (turniStatisticheChart != null) {
                XYChart.Series<String, Number> s1 = new XYChart.Series<>();
                s1.setName("Turni Confermati");
                s1.getData().add(new XYChart.Data<>("Turni Confermati", Math.max(0, turniConfermati)));
                XYChart.Series<String, Number> s2 = new XYChart.Series<>();
                s2.setName("Turni In Attesa");
                s2.getData().add(new XYChart.Data<>("Turni In Attesa", Math.max(0, turniInAttesa)));
                turniStatisticheChart.getData().setAll(s1, s2);
                turniStatisticheChart.setTitle("Stato Turni - " + repartoCorrente.getNome());
                animaGraficoAvanzato(turniStatisticheChart, 200, 800);
            }

        } catch (Exception e) {
            log.error("Errore caricamento statistiche turni", e);
        }
    }

    /**
     * Esegue un'animazione di entrata sul grafico con fade-in, scala e rotazione.
     *
     * @param chart     il grafico da animare
     * @param delayMs   ritardo iniziale in millisecondi prima dell'avvio
     * @param durationMs durata complessiva dell'animazione in millisecondi
     */
    private void animaGraficoAvanzato(Chart chart, int delayMs, int durationMs) {
        chart.setOpacity(0);
        Timeline animation = new Timeline(
            new KeyFrame(Duration.millis(delayMs), e -> chart.setOpacity(0)),
            new KeyFrame(Duration.millis(delayMs + durationMs), e -> chart.setOpacity(1))
        );
        animation.setCycleCount(1);
        animation.play();
    }

    /**
     * Carica e visualizza i turni del reparto previsti nei prossimi sette giorni.
     */
    private void caricaTurniProssimi() {
        try {
            if (repartoCorrente == null) return;

            LocalDate oggi = LocalDate.now();
            LocalDate tra7Giorni = oggi.plusDays(7);

            List<Turno> turniProssimi = turnoDAO.findByRepartoEPeriodo(
                repartoCorrente.getId(), oggi, tra7Giorni);

            turniProssimimiContainer.getChildren().clear();

            if (turniProssimi.isEmpty()) {
                Label emptyLabel = new Label("Nessun turno previsto nei prossimi 7 giorni");
                emptyLabel.setStyle("-fx-text-fill: #888888; -fx-font-size: 12;");
                turniProssimimiContainer.getChildren().add(emptyLabel);
            } else {
                for (Turno turno : turniProssimi) {
                    VBox turnoBox = creaTurnoBox(turno);
                    turniProssimimiContainer.getChildren().add(turnoBox);
                }
            }
        } catch (Exception e) {
            log.error("Errore caricamento turni prossimi", e);
        }
    }

    /**
     * Costruisce un pannello grafico che rappresenta un singolo turno con data, tipo, operatore e stato.
     *
     * @param turno il turno di cui creare la card visuale
     * @return il contenitore VBox popolato con le informazioni del turno
     */
    private VBox creaTurnoBox(Turno turno) {
        VBox box = new VBox();
        box.setStyle("-fx-background-color: linear-gradient(to right, #1a3a52, #0f2940); " +
                    "-fx-border-color: #00d4d4; -fx-border-width: 1; -fx-border-radius: 8; " +
                    "-fx-padding: 12; -fx-spacing: 8;");

        Label dataLabel = new Label(turno.getData().toString());
        dataLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #00d4d4;");

        Label tipoLabel = new Label("Turno: " + turno.getTipo().toString());
        tipoLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #b0d4e8;");

        Label operatoreLabel = new Label();
        try {
            Optional<Operatore> opOpt = operatoreDAO.findById(turno.getIdOperatore());
            if (opOpt.isPresent()) {
                Operatore op = opOpt.get();
                operatoreLabel.setText("Operatore: " + op.getCognome() + " " + op.getNome());
            }
        } catch (Exception e) {
            log.warn("Errore caricamento operatore turno", e);
        }
        operatoreLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #7a9db8;");

        Label statoLabel = new Label(turno.isConfermato() ? "Confermato" : "In Attesa");
        statoLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " +
                           (turno.isConfermato() ? "#00ff88" : "#ff9900") + ";");

        box.getChildren().addAll(dataLabel, tipoLabel, operatoreLabel, statoLabel);
        return box;
    }
}
