package it.unipmn.hrp.controller.hr;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.dto.CsvOperatoreDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IImportExportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

/**
 * Gestisco la schermata di importazione ed esportazione dati in formato CSV e PDF,
 * accessibile esclusivamente al ruolo HR. Permetto di esportare e reimportare sia
 * l'anagrafica degli operatori sia le certificazioni di tutto il personale, senza
 * alcuna restrizione sull'insieme degli operatori accessibili. Interagisco con
 * {@link IImportExportService} per le operazioni di lettura, scrittura e persistenza
 * dei file CSV, e con {@link ExportService} per la generazione dei documenti PDF.
 *
 * @author Pietro Mezzatesta
 */
public class ImportExportController extends HRBaseController {

    private IImportExportService importExportService;
    private ExportService exportService;
    private final OperatoreDAO operatoreDAO = new OperatoreDAOImpl();

    // ─── Sezione operatori ────────────────────────────────────────────────────
    @FXML private TextField                              csvFileField;
    @FXML private TableView<CsvOperatoreDTO>             csvPreviewTable;
    @FXML private TableColumn<CsvOperatoreDTO, String>   colCsvNome;
    @FXML private TableColumn<CsvOperatoreDTO, String>   colCsvCognome;
    @FXML private TableColumn<CsvOperatoreDTO, String>   colCsvCf;
    @FXML private TableColumn<CsvOperatoreDTO, String>   colCsvEmail;
    @FXML private TableColumn<CsvOperatoreDTO, String>   colCsvReparto;
    @FXML private Label                                  statusLabel;

    // ─── Sezione certificazioni ───────────────────────────────────────────────
    @FXML private TextField                                   csvCertFileField;
    @FXML private TableView<CsvCertificazioneDTO>             csvCertPreviewTable;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertMatricola;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertTipo;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertRilascio;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertScadenza;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertEnte;
    @FXML private TableColumn<CsvCertificazioneDTO, String>   colCertErrore;

    private final ObservableList<CsvOperatoreDTO>         csvDati     = FXCollections.observableArrayList();
    private final ObservableList<CsvCertificazioneDTO>    csvCertDati = FXCollections.observableArrayList();
    private File csvSelezionato;
    private File csvCertSelezionato;

    /**
     * Inizializzo il controller recuperando i servizi necessari e configurando
     * le colonne delle tabelle di anteprima per operatori e certificazioni.
     */
    @FXML
    public void initialize() {
        try {
            importExportService = ServiceLocator.getImportExportService();
            exportService = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio import/export: " + e.getMessage());
            return;
        }
        // colonne operatori
        colCsvNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colCsvCognome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCognome()));
        colCsvCf.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodiceFiscale()));
        colCsvEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colCsvReparto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodiceReparto()));
        csvPreviewTable.setItems(csvDati);

        // colonne certificazioni
        colCertMatricola.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMatricola()));
        colCertTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        colCertRilascio.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDataRilascio()));
        colCertScadenza.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDataScadenza()));
        colCertEnte.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEnte()));
        colCertErrore.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getErrore() != null ? d.getValue().getErrore() : ""));
        csvCertPreviewTable.setItems(csvCertDati);
    }

    // ═══════════════════════════════════ OPERATORI ════════════════════════════

    /**
     * Esporto l'anagrafica completa degli operatori in un file CSV scelto dall'HR tramite finestra di salvataggio.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV Operatori"
     */
    @FXML
    public void handleEsportaCsvOperatori(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV Operatori");
        fc.setInitialFileName("operatori.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File dest = fc.showSaveDialog(statusLabel.getScene().getWindow());
        if (dest == null) return;
        try {
            String csv = importExportService.esportaOperatoriCsv();
            importExportService.salvaCsvFile(csv, dest);
            statusLabel.setText("CSV salvato: " + dest.getAbsolutePath());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Apro la finestra di selezione file per scegliere un CSV di operatori
     * e ne mostro un'anteprima nella tabella dedicata.
     *
     * @param event evento JavaFX generato dal pulsante "Sfoglia"
     */
    @FXML
    public void handleSfoglia(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleziona file CSV Operatori");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File file = fc.showOpenDialog(csvFileField.getScene().getWindow());
        if (file != null) {
            csvSelezionato = file;
            csvFileField.setText(file.getAbsolutePath());
            try {
                csvDati.setAll(importExportService.leggiCsvOperatori(file));
                statusLabel.setText(csvDati.isEmpty()
                        ? "Nessuna riga valida trovata."
                        : "Anteprima: " + csvDati.size() + " operatori.");
            } catch (IOException e) {
                mostraErrore("Errore lettura CSV: " + e.getMessage());
            }
        }
    }

    /**
     * Importo nel database gli operatori presenti nell'anteprima CSV e mostro il conteggio
     * delle righe inserite con successo.
     *
     * @param event evento JavaFX generato dal pulsante "Importa CSV"
     */
    @FXML
    public void handleImportaCsv(ActionEvent event) {
        if (csvDati.isEmpty() && csvSelezionato != null) {
            try { csvDati.setAll(importExportService.leggiCsvOperatori(csvSelezionato)); }
            catch (IOException e) { mostraErrore("Errore lettura CSV: " + e.getMessage()); return; }
        }
        if (csvDati.isEmpty()) { mostraInfo("Carica prima un file CSV con righe valide."); return; }
        try {
            int inseriti = importExportService.importaOperatoriDaCsv(csvDati);
            statusLabel.setText("Importati " + inseriti + " operatori.");
            csvDati.clear(); csvFileField.clear(); csvSelezionato = null;
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore importazione: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════ CERTIFICAZIONI ══════════════════════

    /**
     * Esporto in formato CSV le certificazioni di tutti gli operatori, senza alcuna restrizione
     * di reparto, aprendo una finestra di salvataggio per scegliere la destinazione del file.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV Certificazioni"
     */
    @FXML
    public void handleEsportaCsvCertificazioni(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV Certificazioni");
        fc.setInitialFileName("certificazioni.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File dest = fc.showSaveDialog(statusLabel.getScene().getWindow());
        if (dest == null) return;
        try {
            List<Integer> tuttiGliId = operatoreDAO.findAll().stream()
                    .map(Operatore::getId).collect(Collectors.toList());
            String csv = importExportService.esportaCertificazioniCsv(tuttiGliId);
            importExportService.salvaCsvFile(csv, dest);
            statusLabel.setText("CSV certificazioni salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione CSV certificazioni: " + e.getMessage());
        }
    }

    /**
     * Genero un documento PDF contenente le certificazioni di tutti gli operatori
     * e lo salvo nel percorso scelto dall'HR tramite finestra di selezione.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta PDF Certificazioni"
     */
    @FXML
    public void handleEsportaPdfCertificazioni(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF Certificazioni");
        fc.setInitialFileName("certificazioni.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File dest = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (dest == null) return;
        try {
            List<Integer> tuttiGliId = operatoreDAO.findAll().stream()
                    .map(Operatore::getId).collect(Collectors.toList());
            String csv = importExportService.esportaCertificazioniCsv(tuttiGliId);
            String[] headers = {"Matricola", "Operatore", "Tipo", "Rilascio", "Scadenza", "Ente", "Valida"};
            List<String[]> rows = parseCsvToRows(csv);
            exportService.exportPDFRows("Certificazioni Personale", null, headers, rows, null,
                    true, new float[]{100f, 160f, 90f, 85f, 85f, 130f, 60f}, dest.toPath());
            statusLabel.setText("PDF certificazioni salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione PDF certificazioni: " + e.getMessage());
        }
    }

    /**
     * Apro la finestra di selezione file per scegliere un CSV di certificazioni
     * e ne mostro un'anteprima nella tabella dedicata.
     *
     * @param event evento JavaFX generato dal pulsante "Sfoglia" nella sezione certificazioni
     */
    @FXML
    public void handleSfogliaCert(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleziona file CSV Certificazioni");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File file = fc.showOpenDialog(csvCertFileField.getScene().getWindow());
        if (file != null) {
            csvCertSelezionato = file;
            csvCertFileField.setText(file.getAbsolutePath());
            try {
                csvCertDati.setAll(importExportService.leggiCsvCertificazioni(file));
                statusLabel.setText(csvCertDati.isEmpty()
                        ? "Nessuna riga valida trovata."
                        : "Anteprima: " + csvCertDati.size() + " certificazioni.");
            } catch (IOException e) {
                mostraErrore("Errore lettura CSV: " + e.getMessage());
            }
        }
    }

    /**
     * Importo nel database le certificazioni presenti nell'anteprima CSV senza alcuna restrizione
     * di operatore, poiché l'HR ha accesso all'intera anagrafica del personale.
     *
     * @param event evento JavaFX generato dal pulsante "Importa CSV Certificazioni"
     */
    @FXML
    public void handleImportaCsvCert(ActionEvent event) {
        if (csvCertDati.isEmpty() && csvCertSelezionato != null) {
            try { csvCertDati.setAll(importExportService.leggiCsvCertificazioni(csvCertSelezionato)); }
            catch (IOException e) { mostraErrore("Errore lettura CSV: " + e.getMessage()); return; }
        }
        if (csvCertDati.isEmpty()) { mostraInfo("Carica prima un file CSV certificazioni valido."); return; }
        try {
            // HR: nessuna restrizione (null = tutti consentiti)
            int inseriti = importExportService.importaCertificazioniDaCsv(csvCertDati, null);
            statusLabel.setText("Importate " + inseriti + "/" + csvCertDati.size() + " certificazioni.");
            csvCertDati.clear(); csvCertFileField.clear(); csvCertSelezionato = null;
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore importazione certificazioni: " + e.getMessage());
        }
    }

    // ─── Helper ───────────────────────────────────────────────────────────────

    /** Converte il CSV (senza intestazione) in righe per exportPDFRows. */
    private List<String[]> parseCsvToRows(String csv) {
        List<String[]> rows = new java.util.ArrayList<>();
        String[] lines = csv.split("\n");
        for (int i = 1; i < lines.length; i++) { // salta header
            if (!lines[i].isBlank()) rows.add(lines[i].split(",", -1));
        }
        return rows;
    }
}
