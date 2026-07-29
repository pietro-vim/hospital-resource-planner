package it.unipmn.hrp.controller.personale;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Controller del personale sanitario per la visualizzazione delle statistiche personali sulle ore lavorate.
 * Mostro la distribuzione per tipo di turno e le ore per reparto nel periodo selezionato,
 * interrogando {@link it.unipmn.hrp.service.interfaces.IStatisticheService} via RMI.
 * Permetto anche l'esportazione dei dati in PDF o CSV tramite {@link it.unipmn.hrp.service.impl.ExportService}.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class StatistichePersonaliController extends PersonaleBaseController {

    private IStatisticheService statisticheService;
    private ExportService exportService;

    @FXML private DatePicker dataInizioPicker;
    @FXML private DatePicker dataFinePicker;
    @FXML private Label oreTotaliLabel;
    @FXML private Label labelMattino;
    @FXML private Label labelPomeriggio;
    @FXML private Label labelNotte;
    @FXML private Label labelRiposo;
    @FXML private TableView<Map.Entry<String, Integer>> oreRepartoTable;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colReparto;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colOreReparto;

    private final ObservableList<Map.Entry<String, Integer>> datiOreReparto = FXCollections.observableArrayList();
    private Map<String, Integer> lastDistribuzione = new LinkedHashMap<>();

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            statisticheService = ServiceLocator.getStatisticheService();
            // initialize ExportService here to handle any checked exceptions from its constructor
            exportService = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio statistiche: " + e.getMessage());
            return;
        }
        colReparto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKey()));
        colOreReparto.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getValue())));
        oreRepartoTable.setItems(datiOreReparto);
        dataInizioPicker.setValue(LocalDate.now().withDayOfMonth(1));
        dataFinePicker.setValue(LocalDate.now());
    }

    /** Ore lavorate dall'operatore nel periodo indicato. */
    public int getOreLavorate(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, java.rmi.RemoteException {
        return statisticheService.getOreLavorateOperatore(idOperatore, inizio, fine);
    }

    /** Distribuzione dei propri turni per tipo (MATTINO, POMERIGGIO, NOTTE, RIPOSO) nel periodo. */
    public Map<String, Integer> getDistribuzioneTurni(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, java.rmi.RemoteException {
        return statisticheService.getDistribuzionePerTipoTurno(idOperatore, inizio, fine);
    }

    /**
     * Gestisce calcola.
     * @param event event
     */
    @FXML
    public void handleCalcola(ActionEvent event) {
        if (getUtenteCorrente() == null) return;
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine = dataFinePicker.getValue();
        if (inizio == null || fine == null) {
            mostraInfo("Specifica il periodo.");
            return;
        }
        try {
            int idOperatore = getUtenteCorrente().getIdOperatore();
            int oreTotali = statisticheService.getOreLavorateOperatore(idOperatore, inizio, fine);
            oreTotaliLabel.setText("Ore totali: " + oreTotali);
            lastDistribuzione = statisticheService.getDistribuzionePerTipoTurno(idOperatore, inizio, fine);
            labelMattino.setText(String.valueOf(lastDistribuzione.getOrDefault("MATTINO", 0)));
            labelPomeriggio.setText(String.valueOf(lastDistribuzione.getOrDefault("POMERIGGIO", 0)));
            labelNotte.setText(String.valueOf(lastDistribuzione.getOrDefault("NOTTE", 0)));
            labelRiposo.setText(String.valueOf(lastDistribuzione.getOrDefault("RIPOSO", 0)));
            Map<String, Integer> oreReparto = statisticheService.getOreLavoratePerReparto(idOperatore, inizio, fine);
            datiOreReparto.setAll(new ArrayList<>(oreReparto.entrySet()));
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore calcolo statistiche: " + e.getMessage());
        }
    }

    /**
     * Gestisce esporta c s v.
     * @param event event
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (lastDistribuzione.isEmpty()) {
            mostraInfo("Calcola prima le statistiche.");
            return;
        }
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salva CSV");
        fileChooser.setInitialFileName("statistiche_personali.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = fileChooser.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) return;
        try {
            exportService.exportCSV(lastDistribuzione, "Statistiche Personali", "Tipo turno", "Conteggio", file.toPath());
            mostraInfo("CSV salvato: " + file.getName());
        } catch (IOException e) {
            mostraErrore("Errore export CSV: " + e.getMessage());
        }
    }

    /**
     * Gestisce esporta p d f.
     * @param event event
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (lastDistribuzione.isEmpty()) {
            mostraInfo("Calcola prima le statistiche.");
            return;
        }
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salva PDF");
        fileChooser.setInitialFileName("statistiche_personali.pdf");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File file = fileChooser.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) return;
        try {
            exportService.exportPDF(lastDistribuzione, "Statistiche Personali", "Tipo turno", "Conteggio", file.toPath());
            mostraInfo("PDF salvato: " + file.getName());
        } catch (IOException e) {
            mostraErrore("Errore export PDF: " + e.getMessage());
        }
    }
}

