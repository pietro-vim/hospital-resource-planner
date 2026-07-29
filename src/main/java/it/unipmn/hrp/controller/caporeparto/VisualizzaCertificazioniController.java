package it.unipmn.hrp.controller.caporeparto;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.impl.CertificazioneDAOImpl;
import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.IImportExportService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Controller del capo reparto per la gestione delle certificazioni professionali del proprio reparto.
 * Permetto di visualizzare le certificazioni degli operatori, filtrare per nome, esportare in CSV o PDF
 * e importare certificazioni da file CSV. Lavoro con {@link it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService}
 * per i dati anagrafici e con {@link it.unipmn.hrp.service.impl.ExportService} per le esportazioni.
 *
 * @author Ossama Boulakhdar
 */
public class VisualizzaCertificazioniController extends CapoRepartoBaseController {

    private IGestioneAnagraficaService anagraficaService;
    private IRepartoService repartoService;
    private IImportExportService importExportService;
    private ExportService exportService;

    private final CertificazioneDAO certDAO = new CertificazioneDAOImpl();

    @FXML private ComboBox<String>               operatoreCombo;
    @FXML private TableView<Certificazione>      certificazioniTable;
    @FXML private TableColumn<Certificazione, String> colOperatore;
    @FXML private TableColumn<Certificazione, String> colTipo;
    @FXML private TableColumn<Certificazione, String> colRilascio;
    @FXML private TableColumn<Certificazione, String> colScadenza;
    @FXML private TableColumn<Certificazione, String> colEnte;
    @FXML private TableColumn<Certificazione, String> colValida;

    private final ObservableList<Certificazione> datiCert  = FXCollections.observableArrayList();
    private final List<Operatore>                operatori = new ArrayList<>();

    /** Inizializza controller. */
    @FXML
    public void initialize() {
        try {
            anagraficaService   = ServiceLocator.getGestioneAnagraficaService();
            repartoService      = ServiceLocator.getRepartoService();
            importExportService = ServiceLocator.getImportExportService();
            exportService       = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi: " + e.getMessage());
            return;
        }
        colOperatore.setCellValueFactory(d -> {
            Operatore op = operatori.stream()
                    .filter(o -> o.getId() == d.getValue().getIdOperatore()).findFirst().orElse(null);
            return new SimpleStringProperty(op != null ? op.getNomeCompleto() : "ID " + d.getValue().getIdOperatore());
        });
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipo() != null ? d.getValue().getTipo().name() : ""));
        colRilascio.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataRilascio() != null ? d.getValue().getDataRilascio().toString() : ""));
        colScadenza.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataScadenza() != null ? d.getValue().getDataScadenza().toString() : "N/D"));
        colEnte.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEnte()));
        colValida.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isValida() ? "Si" : "Scaduta"));

        // RF8: evidenzia in rosso/arancio certificazioni in scadenza
        certificazioniTable.setRowFactory(tv -> new TableRow<Certificazione>() {
            @Override protected void updateItem(Certificazione c, boolean empty) {
                super.updateItem(c, empty);
                if (!empty && c != null) {
                    if (!c.isValida())           setStyle("-fx-background-color: rgba(178, 64, 64, 0.85);");
                    else if (c.isInScadenza(60)) setStyle("-fx-background-color: rgba(158, 112, 46, 0.85);");
                    else                         setStyle("");
                } else setStyle("");
            }
        });
        certificazioniTable.setItems(datiCert);

        try {
            int idReparto = getIdRepartoCorrente();
            operatori.addAll(anagraficaService.getOperatoriReparto(idReparto));
            operatoreCombo.getItems().add("Tutti");
            operatori.forEach(op -> operatoreCombo.getItems().add(op.getNomeCompleto()));
            operatoreCombo.setValue("Tutti");
            caricaTutte();
        } catch (DatabaseException | java.rmi.RemoteException ignored) {}
    }

    /**
     * Gestisce filtra.
     * @param event event
     */
    @FXML
    public void handleFiltra(ActionEvent event) {
        String sel = operatoreCombo.getValue();
        if (sel == null || "Tutti".equals(sel)) { caricaTutte(); return; }
        operatori.stream().filter(op -> op.getNomeCompleto().equals(sel)).findFirst().ifPresent(op -> {
            try { datiCert.setAll(certDAO.findByOperatore(op.getId())); }
            catch (DatabaseException e) { mostraErrore(e.getMessage()); }
        });
    }

    /**
     * Esporta CSV delle certificazioni del reparto.
     * @param event event
     */
    @FXML
    public void handleEsportaCsv(ActionEvent event) {
        if (datiCert.isEmpty()) { mostraInfo("Nessuna certificazione da esportare."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV Certificazioni Reparto");
        fc.setInitialFileName("certificazioni_reparto.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File dest = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (dest == null) return;
        try {
            List<Integer> ids = operatori.stream().map(Operatore::getId).collect(Collectors.toList());
            String csv = importExportService.esportaCertificazioniCsv(ids);
            importExportService.salvaCsvFile(csv, dest);
            mostraInfo("CSV salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Esporta PDF delle certificazioni del reparto.
     * @param event event
     */
    @FXML
    public void handleEsportaPdf(ActionEvent event) {
        if (datiCert.isEmpty()) { mostraInfo("Nessuna certificazione da esportare."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF Certificazioni Reparto");
        fc.setInitialFileName("certificazioni_reparto.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File dest = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (dest == null) return;
        try {
            List<Integer> ids = operatori.stream().map(Operatore::getId).collect(Collectors.toList());
            String csv = importExportService.esportaCertificazioniCsv(ids);
            String[] headers = {"Matricola", "Operatore", "Tipo", "Rilascio", "Scadenza", "Ente", "Valida"};
            List<String[]> rows = parseCsvToRows(csv);
            exportService.exportPDFRows("Certificazioni Reparto", null, headers, rows, null,
                    true, new float[]{100f, 160f, 90f, 85f, 85f, 130f, 60f}, dest.toPath());
            mostraInfo("PDF salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione PDF: " + e.getMessage());
        }
    }

    /**
     * Importa CSV certificazioni (solo operatori del proprio reparto).
     * @param event event
     */
    @FXML
    public void handleImportaCsv(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleziona CSV Certificazioni");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File file = fc.showOpenDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) return;
        try {
            List<CsvCertificazioneDTO> lista = importExportService.leggiCsvCertificazioni(file);
            if (lista.isEmpty()) { mostraInfo("Nessuna riga valida nel file CSV."); return; }
            // restrizione: solo operatori del reparto corrente
            List<Integer> idConsentiti = operatori.stream().map(Operatore::getId).collect(Collectors.toList());
            int inseriti = importExportService.importaCertificazioniDaCsv(lista, idConsentiti);
            mostraInfo("Importate " + inseriti + "/" + lista.size() + " certificazioni.");
            caricaTutte();
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore importazione CSV: " + e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void caricaTutte() {
        try {
            datiCert.clear();
            for (Operatore op : operatori) datiCert.addAll(certDAO.findByOperatore(op.getId()));
        } catch (DatabaseException e) { mostraErrore(e.getMessage()); }
    }

    private int getIdRepartoCorrente() {
        try {
            if (getUtenteCorrente() == null) return 0;
            Reparto r = repartoService.getRepartoCapo(getUtenteCorrente().getIdOperatore());
            return r != null ? r.getId() : 0;
        } catch (DatabaseException | java.rmi.RemoteException e) { return 0; }
    }

    private List<String[]> parseCsvToRows(String csv) {
        List<String[]> rows = new ArrayList<>();
        String[] lines = csv.split("\n");
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) rows.add(lines[i].split(",", -1));
        }
        return rows;
    }

    // deleghe backward-compat
    /**
     * Restituisce operatori reparto.
     * @param idReparto id reparto
     * @return operatori reparto
     */
    public List<Operatore> getOperatoriReparto(int idReparto) throws DatabaseException, java.rmi.RemoteException {
        return anagraficaService.getOperatoriReparto(idReparto);
    }
    /**
     * Restituisce certificazioni operatore.
     * @param operatore operatore
     * @return certificazioni operatore
     */
    public List<Certificazione> getCertificazioniOperatore(Operatore operatore) {
        return operatore.getCertificazioni();
    }
}
