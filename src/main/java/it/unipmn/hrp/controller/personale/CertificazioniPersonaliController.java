package it.unipmn.hrp.controller.personale;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.impl.CertificazioneDAOImpl;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IImportExportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Gestisco la schermata delle certificazioni personali, accessibile al ruolo PERSONALE_SANITARIO.
 * Mostro l'elenco delle proprie certificazioni evidenziando in rosso quelle scadute e in giallo
 * quelle in scadenza entro 60 giorni, e permetto di esportarle in formato CSV o PDF.
 * Consento inoltre l'importazione di certificazioni da file CSV, garantendo che ogni riga
 * venga ricondotta alla matricola del solo operatore in sessione. Interagisco con
 * {@link IImportExportService} per import ed export e con {@link ExportService} per la generazione PDF.
 *
 * @author Ossama Boulakhdar
 */
public class CertificazioniPersonaliController extends PersonaleBaseController {

    private final CertificazioneDAO certificazioneDAO = new CertificazioneDAOImpl();
    private final OperatoreDAO      operatoreDAO      = new OperatoreDAOImpl();
    private IImportExportService importExportService;
    private ExportService        exportService;

    @FXML private TableView<Certificazione>             certificazioniTable;
    @FXML private TableColumn<Certificazione, String>   colTipo;
    @FXML private TableColumn<Certificazione, String>   colRilascio;
    @FXML private TableColumn<Certificazione, String>   colScadenza;
    @FXML private TableColumn<Certificazione, String>   colEnte;
    @FXML private TableColumn<Certificazione, String>   colValida;

    private final ObservableList<Certificazione> datiCertificazioni = FXCollections.observableArrayList();

    /**
     * Inizializzo il controller recuperando i servizi, configurando le colonne della tabella
     * con la logica di colorazione e caricando le certificazioni dell'utente in sessione.
     */
    @FXML
    public void initialize() {
        try {
            importExportService = ServiceLocator.getImportExportService();
            exportService       = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi: " + e.getMessage());
        }

        colTipo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipo() != null ? d.getValue().getTipo().name() : ""));
        colRilascio.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataRilascio() != null ? d.getValue().getDataRilascio().toString() : ""));
        colScadenza.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataScadenza() != null ? d.getValue().getDataScadenza().toString() : "N/D"));
        colEnte.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEnte()));
        colValida.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isValida() ? "Si" : "Scaduta"));

        certificazioniTable.setRowFactory(tv -> new TableRow<Certificazione>() {
            @Override
            protected void updateItem(Certificazione c, boolean empty) {
                super.updateItem(c, empty);
                if (!empty && c != null) {
                    if (!c.isValida())           setStyle("-fx-background-color: rgba(178, 64, 64, 0.85);");
                    else if (c.isInScadenza(60)) setStyle("-fx-background-color: rgba(158, 112, 46, 0.85);");
                    else                         setStyle("");
                } else setStyle("");
            }
        });

        certificazioniTable.setItems(datiCertificazioni);
        ricarica();
    }

    /**
     * Restituisco l'elenco delle certificazioni associate all'operatore indicato.
     *
     * @param idOperatore identificatore dell'operatore di cui recuperare le certificazioni
     * @return lista di certificazioni dell'operatore
     * @throws DatabaseException in caso di errore di accesso al database
     */
    public List<Certificazione> getMieCertificazioni(int idOperatore) throws DatabaseException {
        return certificazioneDAO.findByOperatore(idOperatore);
    }

    /**
     * Ricarico le certificazioni dell'utente in sessione aggiornando la tabella.
     *
     * @param event evento JavaFX generato dal pulsante "Aggiorna"
     */
    @FXML
    public void handleAggiorna(ActionEvent event) {
        ricarica();
    }

    /**
     * Esporto in formato CSV le sole certificazioni dell'utente in sessione
     * e le salvo nel file scelto tramite finestra di salvataggio.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV"
     */
    @FXML
    public void handleEsportaCsv(ActionEvent event) {
        if (datiCertificazioni.isEmpty()) { mostraInfo("Nessuna certificazione da esportare."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV Mie Certificazioni");
        fc.setInitialFileName("mie_certificazioni.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File dest = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (dest == null) return;
        try {
            int idOp = getUtenteCorrente().getIdOperatore();
            String csv = importExportService.esportaCertificazioniCsv(Collections.singletonList(idOp));
            importExportService.salvaCsvFile(csv, dest);
            mostraInfo("CSV salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Genero un documento PDF con le sole certificazioni dell'utente in sessione
     * e lo salvo nel file scelto tramite finestra di salvataggio.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta PDF"
     */
    @FXML
    public void handleEsportaPdf(ActionEvent event) {
        if (datiCertificazioni.isEmpty()) { mostraInfo("Nessuna certificazione da esportare."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF Mie Certificazioni");
        fc.setInitialFileName("mie_certificazioni.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File dest = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (dest == null) return;
        try {
            int idOp = getUtenteCorrente().getIdOperatore();
            String nomeOp = operatoreDAO.findById(idOp).map(Operatore::getNomeCompleto).orElse("");
            String csv    = importExportService.esportaCertificazioniCsv(Collections.singletonList(idOp));
            String[] headers = {"Tipo", "Rilascio", "Scadenza", "Ente", "Valida"};
            List<String[]> rows = parseCsvToPersonaleRows(csv);
            exportService.exportPDFRows("Le Mie Certificazioni", nomeOp, headers, rows, null,
                    false, null, dest.toPath());
            mostraInfo("PDF salvato: " + dest.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore esportazione PDF: " + e.getMessage());
        }
    }

    /**
     * Importo certificazioni da un file CSV forzando la matricola su quella dell'utente
     * in sessione, impedendo così l'inserimento di dati relativi ad altri operatori.
     *
     * @param event evento JavaFX generato dal pulsante "Importa CSV"
     */
    @FXML
    public void handleImportaCsv(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleziona CSV Mie Certificazioni");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File file = fc.showOpenDialog(((Node) event.getSource()).getScene().getWindow());
        if (file == null) return;
        try {
            List<CsvCertificazioneDTO> lista = importExportService.leggiCsvCertificazioni(file);
            if (lista.isEmpty()) { mostraInfo("Nessuna riga valida nel file CSV."); return; }
            int idOp = getUtenteCorrente().getIdOperatore();
            String miaMatricola = operatoreDAO.findById(idOp).map(Operatore::getMatricola).orElse("");
            // forza la matricola su ogni riga: il personale può importare solo le proprie
            for (CsvCertificazioneDTO dto : lista) dto.setMatricola(miaMatricola);
            int inseriti = importExportService.importaCertificazioniDaCsv(
                    lista, Collections.singletonList(idOp));
            mostraInfo("Importate " + inseriti + "/" + lista.size() + " certificazioni.");
            ricarica();
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore importazione CSV: " + e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void ricarica() {
        if (getUtenteCorrente() == null) return;
        try { datiCertificazioni.setAll(getMieCertificazioni(getUtenteCorrente().getIdOperatore())); }
        catch (DatabaseException e) { mostraErrore("Errore caricamento certificazioni: " + e.getMessage()); }
    }

    /**
     * Converte il CSV esportato (7 colonne) in righe a 5 colonne per il PDF personale
     * (scarta Matricola e Operatore, mantiene Tipo, Rilascio, Scadenza, Ente, Valida).
     */
    private List<String[]> parseCsvToPersonaleRows(String csv) {
        List<String[]> rows = new ArrayList<>();
        String[] lines = csv.split("\n");
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            String[] campi = lines[i].split(",", -1);
            if (campi.length >= 7) {
                rows.add(new String[]{campi[2], campi[3], campi[4], campi[5], campi[6]});
            }
        }
        return rows;
    }
}
