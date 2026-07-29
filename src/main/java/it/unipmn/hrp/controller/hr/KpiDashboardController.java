package it.unipmn.hrp.controller.hr;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dto.KpiRepartoDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IKpiService;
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
 * Gestisco la dashboard dei KPI ospedalieri, accessibile esclusivamente al ruolo HR.
 * Permetto di calcolare e visualizzare per ogni reparto la percentuale di copertura turni,
 * le ore ordinarie e straordinarie, il totale assenze e il tasso di turnover, su un
 * intervallo di date selezionabile dall'utente. Interagisco con {@link IKpiService}
 * per il calcolo degli indicatori e con {@link ExportService} per l'esportazione
 * dei risultati in formato CSV e PDF.
 *
 * @author Ossama Boulakhdar
 */
public class KpiDashboardController extends HRBaseController {

        private IKpiService kpiService;
        private ExportService exportService;

    @FXML private DatePicker                           dalPicker;
    @FXML private DatePicker                           alPicker;
    @FXML private TableView<KpiRepartoDTO>             kpiTable;
    @FXML private TableColumn<KpiRepartoDTO, String>   colReparto;
    @FXML private TableColumn<KpiRepartoDTO, String>   colTurniPian;
    @FXML private TableColumn<KpiRepartoDTO, String>   colTurniScop;
    @FXML private TableColumn<KpiRepartoDTO, String>   colCopertura;
    @FXML private TableColumn<KpiRepartoDTO, String>   colOreOrd;
    @FXML private TableColumn<KpiRepartoDTO, String>   colOreStr;
    @FXML private TableColumn<KpiRepartoDTO, String>   colAssenze;
    @FXML private TableColumn<KpiRepartoDTO, String>   colTurnover;
    @FXML private Label                                riepilogoLabel;

    private final ObservableList<KpiRepartoDTO> dati = FXCollections.observableArrayList();

    /**
     * Inizializzo il controller recuperando i servizi necessari, configurando le colonne
     * della tabella KPI e impostando l'intervallo di date predefinito al mese corrente.
     */
    @FXML
    public void initialize() {
                try {
                        kpiService = ServiceLocator.getKpiService();
                        exportService = new ExportService();
                } catch (Exception e) {
                        mostraErrore("Errore connessione servizio KPI: " + e.getMessage());
                        return;
                }
        colReparto.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNomeReparto()));
        colTurniPian.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getTotaleTurniPianificati())));
        colTurniScop.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getTurniScoperti())));
        colCopertura.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%.1f%%", d.getValue().getPercentualeCopertura())));
        colOreOrd.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getOreOrdinarie())));
        colOreStr.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getOreStrordinario())));
        colAssenze.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getTotaleAssenze())));
        colTurnover.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%.1f%%", d.getValue().getTassoTurnover())));
        kpiTable.setItems(dati);

        // Default: mese corrente
        dalPicker.setValue(LocalDate.now().withDayOfMonth(1));
        alPicker.setValue(LocalDate.now());
    }

    private static final String[] KPI_HEADERS = {
        "Reparto", "Turni Pianif.", "Turni Scoperti", "Copertura %",
        "Ore Ordinarie", "Ore Straord.", "Assenze", "Turnover %"
    };

    private List<String[]> kpiToRows() {
        List<String[]> rows = new ArrayList<>();
        for (KpiRepartoDTO k : dati) {
            rows.add(new String[]{
                k.getNomeReparto(),
                String.valueOf(k.getTotaleTurniPianificati()),
                String.valueOf(k.getTurniScoperti()),
                String.format("%.1f%%", k.getPercentualeCopertura()),
                String.valueOf(k.getOreOrdinarie()),
                String.valueOf(k.getOreStrordinario()),
                String.valueOf(k.getTotaleAssenze()),
                String.format("%.1f%%", k.getTassoTurnover())
            });
        }
        return rows;
    }

    /**
     * Esporto i dati KPI visualizzati in un file CSV scelto dall'HR tramite finestra di salvataggio.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV"
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (dati.isEmpty()) { mostraInfo("Genera prima i KPI."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV"); fc.setInitialFileName("kpi_reparti.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportCSVRows("KPI Reparti", KPI_HEADERS, kpiToRows(), f.toPath());
            mostraInfo("CSV salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export CSV: " + e.getMessage()); }
    }

    /**
     * Genero un documento PDF con i dati KPI visualizzati e lo salvo nel percorso
     * scelto dall'HR tramite finestra di selezione.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta PDF"
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (dati.isEmpty()) { mostraInfo("Genera prima i KPI."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF"); fc.setInitialFileName("kpi_reparti.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportPDFRows("KPI Reparti", null, KPI_HEADERS, kpiToRows(), null,
                    true, new float[]{140f, 88f, 88f, 88f, 88f, 88f, 88f, 88f}, f.toPath());
            mostraInfo("PDF salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export PDF: " + e.getMessage()); }
    }

    /**
     * Avvio il calcolo dei KPI per l'intervallo di date selezionato e popolo
     * la tabella con i risultati per reparto, aggiornando anche il riepilogo testuale.
     *
     * @param event evento JavaFX generato dal pulsante "Genera KPI"
     */
    @FXML
    public void handleGeneraKpi(ActionEvent event) {
        LocalDate dal = dalPicker.getValue();
        LocalDate al  = alPicker.getValue();
        if (dal == null || al == null) { mostraInfo("Seleziona intervallo di date."); return; }
        if (dal.isAfter(al)) { mostraInfo("La data inizio deve essere prima della data fine."); return; }
        try {
            List<KpiRepartoDTO> risultati = kpiService.getKpiTuttiReparti(dal, al);
            dati.setAll(risultati);
            double coperturaTotale = risultati.stream()
                    .mapToDouble(KpiRepartoDTO::getPercentualeCopertura).average().orElse(0);
            int oreStraordTotali = risultati.stream()
                    .mapToInt(KpiRepartoDTO::getOreStrordinario).sum();
            riepilogoLabel.setText(String.format(
                    "Reparti: %d | Copertura media: %.1f%% | Ore straordinario totali: %d",
                    risultati.size(), coperturaTotale, oreStraordTotali));
                } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore calcolo KPI: " + e.getMessage());
        }
    }
}
