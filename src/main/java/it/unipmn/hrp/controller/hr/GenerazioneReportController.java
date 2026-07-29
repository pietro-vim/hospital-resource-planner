package it.unipmn.hrp.controller.hr;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Controller HR per la generazione di report sulle ore lavorate per reparto.
 * Interrogo {@link it.unipmn.hrp.service.interfaces.IStatisticheService} per aggregare i dati
 * per periodo e reparto, li visualizzo in tabella e grafico a torta, e permetto l'esportazione
 * in PDF o CSV tramite {@link it.unipmn.hrp.service.impl.ExportService}.
 *
 * @author Ossama Boulakhdar
 */
public class GenerazioneReportController extends HRBaseController {

    private IStatisticheService statisticheService;
    private IRepartoService repartoService;
    private ExportService exportService;

    // explicit constructor to handle potential RemoteException from superclass
    public GenerazioneReportController() throws java.rmi.RemoteException {
        super();
    }

    @FXML private ComboBox<String>                                repartoCombo;
    @FXML private DatePicker                                      dataInizioPicker;
    @FXML private DatePicker                                      dataFinePicker;
    @FXML private TableView<Map.Entry<String, Integer>>           reportTable;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colOperatore;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colOre;
    @FXML private PieChart                                        coperturaChart;
    @FXML private Label                                           coperturaDettaglioLabel;
    @FXML private Label                                           labelTargetVal;
    @FXML private Label                                           labelCoperteVal;
    @FXML private Label                                           labelScopertVal;
    @FXML private Label                                           labelCoperturaPct;

    private final ObservableList<Map.Entry<String, Integer>> datiReport = FXCollections.observableArrayList();
    private final Map<String, Integer> repartiMap = new LinkedHashMap<>();
    private       Map<String, Integer> lastReport = new LinkedHashMap<>();

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            statisticheService = ServiceLocator.getStatisticheService();
            repartoService = ServiceLocator.getRepartoService();
            // ExportService may throw RemoteException in its constructor; initialize here
            try {
                exportService = new ExportService();
            } catch (java.rmi.RemoteException ex) {
                mostraErrore("Errore inizializzazione export service: " + ex.getMessage());
                exportService = new ExportService(); // attempt to create again or leave null
            }
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi report: " + e.getMessage());
            return;
        }
        colOperatore.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKey()));
        colOre.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getValue())));
        reportTable.setItems(datiReport);
        try {
            for (Reparto r : repartoService.getTuttiReparti()) {
                repartiMap.put(r.getNome(), r.getId());
                repartoCombo.getItems().add(r.getNome());
            }
        } catch (DatabaseException | java.rmi.RemoteException ignored) {}
        dataInizioPicker.setValue(LocalDate.now().withDayOfMonth(1));
        dataFinePicker.setValue(LocalDate.now());
        refreshGraficoCopertura(LocalDate.now().withDayOfMonth(1), LocalDate.now());
    }

    /**
     * Gestisce genera report.
     * @param event event
     */
    @FXML
    public void handleGeneraReport(ActionEvent event) {
        if (repartoCombo.getValue() == null) { mostraInfo("Seleziona un reparto."); return; }
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        if (inizio == null || fine == null) { mostraInfo("Specifica il periodo."); return; }
        int idReparto = repartiMap.getOrDefault(repartoCombo.getValue(), 0);
        try {
            lastReport = statisticheService.getOreLavorateReparto(idReparto, inizio, fine);
            datiReport.setAll(new ArrayList<>(lastReport.entrySet()));
            refreshGraficoCopertura(inizio, fine);
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore generazione report: " + e.getMessage());
        }
    }

    /**
     * Gestisce esporta c s v.
     * @param event event
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (lastReport.isEmpty()) { mostraInfo("Genera prima il report."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV"); fc.setInitialFileName("report_ore.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportCSV(lastReport, "Report Ore Lavorate", "Operatore", "Ore", f.toPath());
            mostraInfo("CSV salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export CSV: " + e.getMessage()); }
    }

    /**
     * Gestisce esporta p d f.
     * @param event event
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (lastReport.isEmpty()) { mostraInfo("Genera prima il report."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF"); fc.setInitialFileName("report_ore.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportPDF(lastReport, "Report Ore Lavorate", "Operatore", "Ore", f.toPath());
            mostraInfo("PDF salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export PDF: " + e.getMessage()); }
    }

    public Map<String, Integer> getReportOreLavorateReparto(
            int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, java.rmi.RemoteException {
        return statisticheService.getOreLavorateReparto(idReparto, inizio, fine);
    }

    /**
     * Aggiorna grafico copertura.
     * @param inizio inizio
     * @param fine fine
     */
    private void refreshGraficoCopertura(LocalDate inizio, LocalDate fine) {
        int giorniPeriodo = (int) Math.max(1, ChronoUnit.DAYS.between(inizio, fine) + 1);
        int oreTarget = giorniPeriodo * 24; // copertura teorica reparto (3 turni da 8h)
        int oreCoperte = lastReport.values().stream().mapToInt(Integer::intValue).sum();
        int oreScoperte = Math.max(0, oreTarget - oreCoperte);
        int oreExtra = Math.max(0, oreCoperte - oreTarget);

        ObservableList<PieChart.Data> datiChart = FXCollections.observableArrayList(
                new PieChart.Data("Ore coperte", Math.max(oreCoperte - oreExtra, 0)),
                new PieChart.Data("Ore da coprire", oreScoperte)
        );
        if (oreExtra > 0) {
            datiChart.add(new PieChart.Data("Ore extra", oreExtra));
        }
        coperturaChart.setData(datiChart);

        double coperturaPercent = oreTarget > 0 ? (Math.min(oreCoperte, oreTarget) * 100.0) / oreTarget : 100.0;
        if (labelTargetVal    != null) labelTargetVal.setText(oreTarget + " h");
        if (labelCoperteVal   != null) labelCoperteVal.setText(oreCoperte + " h");
        if (labelScopertVal   != null) labelScopertVal.setText(oreScoperte + " h");
        if (labelCoperturaPct != null) labelCoperturaPct.setText(String.format("%.1f%%", coperturaPercent));
        coperturaDettaglioLabel.setText(String.format(
                "Target: %d h | Coperte: %d h | Scoperte: %d h | Copertura: %.1f%%",
                oreTarget, oreCoperte, oreScoperte, coperturaPercent));
    }
}

