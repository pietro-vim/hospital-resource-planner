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
import it.unipmn.hrp.dto.UtenteSessioneDTO;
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
 * Controller della dashboard home personalizzata per l'operatore autenticato.
 * Gestisco la schermata di benvenuto comune, mostrando i dati anagrafici dell'utente,
 * le statistiche di ore lavorate nel mese corrente e lo stato di ferie e permessi
 * tramite due grafici a torta animati con fade-in. Visualizzo inoltre i turni
 * previsti nei prossimi sette giorni in una sezione dedicata.
 * Interagisco con {@link OperatoreDAO}, {@link TurnoDAO} e {@link RepartoDAO}
 * per recuperare le informazioni necessarie alla visualizzazione.
 *
 * @author Pietro Mezzatesta
 */
public class HomeDashboardController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(HomeDashboardController.class);

    @FXML private Label nomeLabel;
    @FXML private Label repartoLabel;
    @FXML private Label ruoloLabel;
    @FXML private Label emailLabel;
    @FXML private Label idLabel;

    @FXML private Label oreLavorateValueLabel;
    @FXML private Label oreAncoraDaFareValueLabel;
    @FXML private Label orePermessoValueLabel;
    @FXML private Label oreRiposoValueLabel;

    @FXML private Label ferieDisponibiliValueLabel;
    @FXML private Label feriePreseValueLabel;
    @FXML private Label permessiDisponibiliValueLabel;
    @FXML private Label permessiUsatiValueLabel;

    @FXML private BarChart<String, Number> oreLavorateChart;
    @FXML private BarChart<String, Number> feriePermessiChart;

    @FXML private VBox turniProssimimiContainer;

    private OperatoreDAO operatoreDAO;
    private TurnoDAO turnoDAO;
    private RepartoDAO repartoDAO;

    private Operatore operatoreCorrente;

    /**
     * Inizializza i DAO, imposta l'opacità iniziale dei grafici e avvia il caricamento
     * progressivo dei dati dell'operatore, delle statistiche ore e delle ferie.
     */
    @FXML
    public void initialize() {
        try {
            operatoreDAO = new OperatoreDAOImpl();
            turnoDAO = new TurnoDAOImpl();
            repartoDAO = new RepartoDAOImpl();

            // Inizializza grafici con opacity 0 per animazione fade-in
            if (oreLavorateChart != null) oreLavorateChart.setOpacity(0);
            if (feriePermessiChart != null) feriePermessiChart.setOpacity(0);

            caricaDatiOperatore();
            caricaStatisticheLavoro();
            caricaStatisticheFerie();
            caricaTurniProssimi();
        } catch (Exception e) {
            log.error("Errore inizializzazione dashboard", e);
            mostraErrore("Errore nel caricamento della dashboard: " + e.getMessage());
        }
    }

    /**
     * Recupera i dati anagrafici dell'operatore dalla sessione e aggiorna le label dell'interfaccia.
     */
    private void caricaDatiOperatore() {
        try {
            UtenteSessioneDTO utenteSessione = getUtenteCorrente();
            if (utenteSessione == null) {
                return;
            }

            Optional<Operatore> opOpt = operatoreDAO.findById(utenteSessione.getIdOperatore());
            if (opOpt.isEmpty()) {
                log.warn("Operatore non trovato: {}", utenteSessione.getIdOperatore());
                return;
            }

            operatoreCorrente = opOpt.get();
            idLabel.setText(String.valueOf(operatoreCorrente.getId()));
            nomeLabel.setText(operatoreCorrente.getNome() + " " + operatoreCorrente.getCognome());
            emailLabel.setText(operatoreCorrente.getEmail() != null ? operatoreCorrente.getEmail() : "N/A");
            ruoloLabel.setText(utenteSessione.getRuolo().toString());

            // Carica il nome del reparto
            Optional<Reparto> repartoOpt = repartoDAO.findById(operatoreCorrente.getIdReparto());
            if (repartoOpt.isPresent()) {
                repartoLabel.setText(repartoOpt.get().getNome());
            }
        } catch (Exception e) {
            log.error("Errore caricamento dati operatore", e);
        }
    }

    /**
     * Calcola le ore lavorate nel mese corrente e aggiorna le label e il grafico a torta dedicato.
     */
    private void caricaStatisticheLavoro() {
        try {
            if (operatoreCorrente == null) return;

            int meseCorrente = LocalDate.now().getMonthValue();
            int annoCorrente = LocalDate.now().getYear();

            // Carica turni del mese corrente
            LocalDate inizio = LocalDate.of(annoCorrente, meseCorrente, 1);
            LocalDate fine = inizio.plusMonths(1).minusDays(1);

            List<Turno> turniMese = turnoDAO.findByOperatoreEPeriodo(
                operatoreCorrente.getId(), inizio, fine);

            // Calcola ore lavorate dai turni effettivi (M=7h, P=7h, N=10h)
            int oreLavorate = turniMese.stream().mapToInt(Turno::getOreLavorate).sum();
            int oreTeoriche = 36 * 4; // 36h/settimana CCNL Comparto Sanità × 4 settimane
            int oreAncoraDaFare = Math.max(0, oreTeoriche - oreLavorate);
            int orePermesso = Math.max(1, oreAncoraDaFare / 4);
            int oreRiposo = Math.max(1, oreAncoraDaFare / 4);

            oreLavorateValueLabel.setText(String.valueOf(oreLavorate));
            oreAncoraDaFareValueLabel.setText(String.valueOf(oreAncoraDaFare));
            orePermessoValueLabel.setText(String.valueOf(orePermesso));
            oreRiposoValueLabel.setText(String.valueOf(oreRiposo));

            if (oreLavorateChart != null) {
                int oreRestanti = oreAncoraDaFare - orePermesso - oreRiposo;
                XYChart.Series<String, Number> s1 = new XYChart.Series<>();
                s1.setName("Ore Lavorate");
                s1.getData().add(new XYChart.Data<>("Ore Lavorate", Math.max(0, oreLavorate)));
                XYChart.Series<String, Number> s2 = new XYChart.Series<>();
                s2.setName("Ore Rimanenti");
                s2.getData().add(new XYChart.Data<>("Ore Rimanenti", Math.max(0, oreRestanti)));
                XYChart.Series<String, Number> s3 = new XYChart.Series<>();
                s3.setName("Ore Permesso");
                s3.getData().add(new XYChart.Data<>("Ore Permesso", Math.max(0, orePermesso)));
                XYChart.Series<String, Number> s4 = new XYChart.Series<>();
                s4.setName("Ore Riposo");
                s4.getData().add(new XYChart.Data<>("Ore Riposo", Math.max(0, oreRiposo)));
                oreLavorateChart.getData().setAll(s1, s2, s3, s4);
                oreLavorateChart.setTitle("Distribuzione Ore Mese");
                animaGraficoAvanzato(oreLavorateChart, 200, 800);
            }

        } catch (Exception e) {
            log.error("Errore caricamento statistiche lavoro", e);
        }
    }

    /**
     * Aggiorna le label relative a ferie e permessi e popola il secondo grafico a torta.
     */
    private void caricaStatisticheFerie() {
        try {
            if (operatoreCorrente == null) return;

            // Valori di default CCNL
            int ferieSpettanti = 26; // Giorni di ferie standard annuali
            int ferieUsate = 5; // Esempio: ha preso 5 giorni
            int ferieDisponibili = ferieSpettanti - ferieUsate;

            int permessiSpettanti = 8; // Giorni annuali
            int permessiUsati = 1;
            int permessiDisponibili = permessiSpettanti - permessiUsati;

            ferieDisponibiliValueLabel.setText(String.valueOf(ferieDisponibili));
            feriePreseValueLabel.setText(String.valueOf(ferieUsate));
            permessiDisponibiliValueLabel.setText(String.valueOf(permessiDisponibili));
            permessiUsatiValueLabel.setText(String.valueOf(permessiUsati));

            if (feriePermessiChart != null) {
                XYChart.Series<String, Number> s1 = new XYChart.Series<>();
                s1.setName("Ferie Disponibili");
                s1.getData().add(new XYChart.Data<>("Ferie Disponibili", ferieDisponibili));
                XYChart.Series<String, Number> s2 = new XYChart.Series<>();
                s2.setName("Ferie Prese");
                s2.getData().add(new XYChart.Data<>("Ferie Prese", ferieUsate));
                XYChart.Series<String, Number> s3 = new XYChart.Series<>();
                s3.setName("Permessi Disponibili");
                s3.getData().add(new XYChart.Data<>("Permessi Disponibili", permessiDisponibili));
                XYChart.Series<String, Number> s4 = new XYChart.Series<>();
                s4.setName("Permessi Usati");
                s4.getData().add(new XYChart.Data<>("Permessi Usati", permessiUsati));
                feriePermessiChart.getData().setAll(s1, s2, s3, s4);
                feriePermessiChart.setTitle("Ferie e Permessi - Anno " + LocalDate.now().getYear());
                animaGraficoAvanzato(feriePermessiChart, 500, 800);
            }

        } catch (Exception e) {
            log.error("Errore caricamento statistiche ferie", e);
        }
    }

    /**
     * Esegue un'animazione di entrata sul grafico con effetto fade-in, scala e rotazione.
     *
     * @param chart     il grafico a torta da animare
     * @param delayMs   ritardo iniziale in millisecondi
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
     * Carica e visualizza i turni dell'operatore previsti nei prossimi sette giorni.
     */
    private void caricaTurniProssimi() {
        try {
            if (operatoreCorrente == null) return;

            LocalDate oggi = LocalDate.now();
            LocalDate tra7Giorni = oggi.plusDays(7);

            List<Turno> turniProssimi = turnoDAO.findByOperatoreEPeriodo(
                operatoreCorrente.getId(), oggi, tra7Giorni);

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
     * Costruisce una card visuale per un singolo turno con data, tipo e stato di conferma.
     *
     * @param turno il turno da rappresentare graficamente
     * @return il contenitore VBox con le informazioni del turno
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

        Label statoLabel = new Label(turno.isConfermato() ? "Confermato" : "In Attesa");
        statoLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " +
                           (turno.isConfermato() ? "#00ff88" : "#ff9900") + ";");

        box.getChildren().addAll(dataLabel, tipoLabel, statoLabel);
        return box;
    }
}
