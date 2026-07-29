package it.unipmn.hrp.controller.hr;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Contratto;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.IMonitoraggioService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

/**
 * Gestisco la schermata di monitoraggio delle scadenze di certificazioni e contratti,
 * riservata al ruolo HR. Evidenzio in rosso le certificazioni già scadute e in giallo
 * quelle in scadenza entro un numero di giorni configurabile (predefinito 60, RF8).
 * Offro filtri per reparto, operatore e tipo sia per le certificazioni sia per i contratti,
 * e permetto di esportare i dati visualizzati in formato CSV o PDF. Interagisco con
 * {@link IMonitoraggioService}, {@link IGestioneAnagraficaService} e {@link IRepartoService}.
 *
 * @author Pietro Mezzatesta
 */
public class MonitoraggioScadenzeController extends HRBaseController {

    /** RF8: preavviso di default 60 giorni. */
    private static final int DEFAULT_PREAVVISO_GIORNI = 60;

    private IMonitoraggioService monitoraggioService;
    private IGestioneAnagraficaService anagraficaService;
    private IRepartoService repartoService;
    private ExportService exportService;

    @FXML private Spinner<Integer> giorniSpinner;

    @FXML private ComboBox<Reparto>           certRepartoCombo;
    @FXML private ComboBox<Operatore>          certOperatoreCombo;
    @FXML private ComboBox<TipoCertificazione> certTipoCombo;
    @FXML private TableView<Certificazione>    certificazioniTable;
    @FXML private TableColumn<Certificazione, String> colCertOperatore;
    @FXML private TableColumn<Certificazione, String> colCertTipo;
    @FXML private TableColumn<Certificazione, String> colCertScadenza;
    @FXML private TableColumn<Certificazione, String> colCertEnte;

    @FXML private ComboBox<Reparto>    contrRepartoCombo;
    @FXML private ComboBox<Operatore>  contrOperatoreCombo;
    @FXML private ComboBox<TipoContratto> contrTipoCombo;
    @FXML private TableView<Contratto>    contrattiTable;
    @FXML private TableColumn<Contratto, String> colContrOperatore;
    @FXML private TableColumn<Contratto, String> colContrTipo;
    @FXML private TableColumn<Contratto, String> colContrFine;
    @FXML private TableColumn<Contratto, String> colContrOre;

    private final ObservableList<Certificazione> datiCert  = FXCollections.observableArrayList();
    private final ObservableList<Contratto>       datiContr = FXCollections.observableArrayList();
    private final Map<Integer, String>  nomiOp      = new HashMap<>();
    private final Map<Integer, Integer> repartoByOp = new HashMap<>();

    private List<Certificazione> tuttiCert     = new ArrayList<>();
    private List<Contratto>      tuttiContr    = new ArrayList<>();
    private List<Reparto>        tuttiReparti  = new ArrayList<>();
    private List<Operatore>      tuttiOperatori = new ArrayList<>();

    /**
     * Inizializzo il controller recuperando i servizi, caricando operatori e reparti,
     * configurando tabelle e filtri, e avviando il primo caricamento con il preavviso predefinito.
     */
    @FXML
    public void initialize() {
        try {
            monitoraggioService = ServiceLocator.getMonitoraggioService();
            anagraficaService   = ServiceLocator.getGestioneAnagraficaService();
            repartoService      = ServiceLocator.getRepartoService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi monitoraggio: " + e.getMessage());
            return;
        }

        giorniSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, DEFAULT_PREAVVISO_GIORNI));

        try {
            tuttiOperatori = anagraficaService.getTuttiOperatori();
            tuttiOperatori.forEach(op -> {
                nomiOp.put(op.getId(), op.getNomeCompleto());
                repartoByOp.put(op.getId(), op.getIdReparto());
            });
            tuttiReparti = repartoService.getTuttiReparti();
        } catch (DatabaseException | java.rmi.RemoteException ignored) {}

        setupCertTable();
        setupContrTable();
        setupFiltriCert();
        setupFiltriContr();

        aggiorna(DEFAULT_PREAVVISO_GIORNI);
    }

    // ── Setup tabelle ────────────────────────────────────────────────────────

    private void setupCertTable() {
        colCertOperatore.setCellValueFactory(d -> new SimpleStringProperty(
                nomiOp.getOrDefault(d.getValue().getIdOperatore(), "ID " + d.getValue().getIdOperatore())));
        colCertTipo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipo() != null ? d.getValue().getTipo().name() : ""));
        colCertScadenza.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataScadenza() != null ? d.getValue().getDataScadenza().toString() : "N/D"));
        colCertEnte.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEnte() != null ? d.getValue().getEnte() : ""));

        // RF8: rosso = scaduta, giallo = in scadenza entro N giorni
        certificazioniTable.setRowFactory(tv -> new TableRow<Certificazione>() {
            /**
             * Aggiorna item.
             * @param c c
             * @param empty empty
             */
            @Override
            protected void updateItem(Certificazione c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) { setStyle(""); return; }
                if (!c.isValida())
                    setStyle("-fx-background-color: rgba(178, 64, 64, 0.85);");
                else if (c.isInScadenza(giorniSpinner.getValue()))
                    setStyle("-fx-background-color: rgba(158, 112, 46, 0.85);");
                else
                    setStyle("");
            }
        });
        certificazioniTable.setItems(datiCert);
    }

    private void setupContrTable() {
        colContrOperatore.setCellValueFactory(d -> new SimpleStringProperty(
                nomiOp.getOrDefault(d.getValue().getIdOperatore(), "ID " + d.getValue().getIdOperatore())));
        colContrTipo.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipo() != null ? d.getValue().getTipo().name() : ""));
        colContrFine.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataFine() != null ? d.getValue().getDataFine().toString() : "Indeterminato"));
        colContrOre.setCellValueFactory(d -> new SimpleStringProperty(
                String.valueOf(d.getValue().getOreSettimanali())));
        contrattiTable.setItems(datiContr);
    }

    // ── Setup filtri ─────────────────────────────────────────────────────────

    private void setupFiltriCert() {
        certRepartoCombo.setConverter(repartoConverter());
        certRepartoCombo.setItems(FXCollections.observableArrayList(withNull(tuttiReparti)));
        certRepartoCombo.setValue(null);

        certOperatoreCombo.setConverter(operatoreConverter());
        ricaricaOperatoriCombo(certRepartoCombo, certOperatoreCombo);

        certTipoCombo.setConverter(new StringConverter<>() {
            @Override public String toString(TipoCertificazione t) { return t == null ? "Tutti" : t.name(); }
            @Override public TipoCertificazione fromString(String s) { return null; }
        });
        certTipoCombo.setItems(FXCollections.observableArrayList(withNull(List.of(TipoCertificazione.values()))));
        certTipoCombo.setValue(null);

        certRepartoCombo.valueProperty().addListener((obs, old, val) -> {
            ricaricaOperatoriCombo(certRepartoCombo, certOperatoreCombo);
            applyFiltriCert();
        });
        certOperatoreCombo.valueProperty().addListener((obs, old, val) -> applyFiltriCert());
        certTipoCombo.valueProperty().addListener((obs, old, val) -> applyFiltriCert());
    }

    private void setupFiltriContr() {
        contrRepartoCombo.setConverter(repartoConverter());
        contrRepartoCombo.setItems(FXCollections.observableArrayList(withNull(tuttiReparti)));
        contrRepartoCombo.setValue(null);

        contrOperatoreCombo.setConverter(operatoreConverter());
        ricaricaOperatoriCombo(contrRepartoCombo, contrOperatoreCombo);

        contrTipoCombo.setConverter(new StringConverter<>() {
            @Override public String toString(TipoContratto t) { return t == null ? "Tutti" : t.name(); }
            @Override public TipoContratto fromString(String s) { return null; }
        });
        contrTipoCombo.setItems(FXCollections.observableArrayList(withNull(List.of(TipoContratto.values()))));
        contrTipoCombo.setValue(null);

        contrRepartoCombo.valueProperty().addListener((obs, old, val) -> {
            ricaricaOperatoriCombo(contrRepartoCombo, contrOperatoreCombo);
            applyFiltriContr();
        });
        contrOperatoreCombo.valueProperty().addListener((obs, old, val) -> applyFiltriContr());
        contrTipoCombo.valueProperty().addListener((obs, old, val) -> applyFiltriContr());
    }

    private void ricaricaOperatoriCombo(ComboBox<Reparto> repartoCombo, ComboBox<Operatore> opCombo) {
        Reparto rep = repartoCombo.getValue();
        List<Operatore> filtrati = rep == null
                ? tuttiOperatori
                : tuttiOperatori.stream().filter(o -> o.getIdReparto() == rep.getId()).toList();
        opCombo.setItems(FXCollections.observableArrayList(withNull(filtrati)));
        opCombo.setValue(null);
    }

    // ── Applicazione filtri ──────────────────────────────────────────────────

    private void applyFiltriCert() {
        Reparto rep      = certRepartoCombo.getValue();
        Operatore op     = certOperatoreCombo.getValue();
        TipoCertificazione tipo = certTipoCombo.getValue();
        datiCert.setAll(tuttiCert.stream()
                .filter(c -> rep  == null || rep.getId()  == repartoByOp.getOrDefault(c.getIdOperatore(), -1))
                .filter(c -> op   == null || c.getIdOperatore() == op.getId())
                .filter(c -> tipo == null || c.getTipo() == tipo)
                .toList());
    }

    private void applyFiltriContr() {
        Reparto rep   = contrRepartoCombo.getValue();
        Operatore op  = contrOperatoreCombo.getValue();
        TipoContratto tipo = contrTipoCombo.getValue();
        datiContr.setAll(tuttiContr.stream()
                .filter(c -> rep  == null || rep.getId()  == repartoByOp.getOrDefault(c.getIdOperatore(), -1))
                .filter(c -> op   == null || c.getIdOperatore() == op.getId())
                .filter(c -> tipo == null || c.getTipo() == tipo)
                .toList());
    }

    // ── Aggiornamento dati ───────────────────────────────────────────────────

    private void aggiorna(int giorni) {
        try {
            tuttiCert  = monitoraggioService.getCertificazioniInScadenza(giorni);
            tuttiContr = monitoraggioService.getContrattiInScadenza(giorni);
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento scadenze: " + e.getMessage());
            return;
        }
        applyFiltriCert();
        applyFiltriContr();
    }

    /**
     * Ricarico i dati di scadenze applicando il numero di giorni di preavviso
     * impostato nello spinner e aggiorno entrambe le tabelle.
     *
     * @param event evento JavaFX generato dal pulsante "Aggiorna"
     */
    @FXML
    public void handleAggiorna(ActionEvent event) {
        aggiorna(giorniSpinner.getValue());
    }

    // ── Export certificazioni ────────────────────────────────────────────────

    /**
     * Esporto in formato CSV le certificazioni attualmente visualizzate nella tabella,
     * applicando i filtri attivi, e salvo il file nel percorso scelto dall'utente.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV" nella sezione certificazioni
     */
    @FXML
    public void handleEsportaCertCSV(ActionEvent event) {
        Path dest = scegliFile("Salva certificazioni CSV", "CSV", "*.csv");
        if (dest == null) return;
        try {
            getExportService().exportCSVRows(
                    "Scadenze Certificazioni",
                    new String[]{"Operatore", "Tipo", "Scade il", "Ente"},
                    datiCert.stream().map(c -> new String[]{
                        nomiOp.getOrDefault(c.getIdOperatore(), "ID " + c.getIdOperatore()),
                        c.getTipo() != null ? c.getTipo().name() : "",
                        c.getDataScadenza() != null ? c.getDataScadenza().toString() : "N/D",
                        c.getEnte() != null ? c.getEnte() : ""
                    }).toList(),
                    dest);
            mostraInfo("CSV certificazioni esportato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Genero un PDF con le certificazioni attualmente visualizzate applicando i filtri attivi
     * e lo salvo nel percorso scelto dall'utente tramite finestra di selezione.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta PDF" nella sezione certificazioni
     */
    @FXML
    public void handleEsportaCertPDF(ActionEvent event) {
        Path dest = scegliFile("Salva certificazioni PDF", "PDF", "*.pdf");
        if (dest == null) return;
        try {
            getExportService().exportPDFRows(
                    "Scadenze Certificazioni",
                    new String[]{"Operatore", "Tipo", "Scade il", "Ente"},
                    datiCert.stream().map(c -> new String[]{
                        nomiOp.getOrDefault(c.getIdOperatore(), "ID " + c.getIdOperatore()),
                        c.getTipo() != null ? c.getTipo().name() : "",
                        c.getDataScadenza() != null ? c.getDataScadenza().toString() : "N/D",
                        c.getEnte() != null ? c.getEnte() : ""
                    }).toList(),
                    dest);
            mostraInfo("PDF certificazioni esportato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione PDF: " + e.getMessage());
        }
    }

    // ── Export contratti ─────────────────────────────────────────────────────

    /**
     * Esporto in formato CSV i contratti attualmente visualizzati nella tabella,
     * applicando i filtri attivi, e salvo il file nel percorso scelto dall'utente.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta CSV" nella sezione contratti
     */
    @FXML
    public void handleEsportaContrCSV(ActionEvent event) {
        Path dest = scegliFile("Salva contratti CSV", "CSV", "*.csv");
        if (dest == null) return;
        try {
            getExportService().exportCSVRows(
                    "Scadenze Contratti",
                    new String[]{"Operatore", "Tipo", "Scade il", "Ore/sett."},
                    datiContr.stream().map(c -> new String[]{
                        nomiOp.getOrDefault(c.getIdOperatore(), "ID " + c.getIdOperatore()),
                        c.getTipo() != null ? c.getTipo().name() : "",
                        c.getDataFine() != null ? c.getDataFine().toString() : "Indeterminato",
                        String.valueOf(c.getOreSettimanali())
                    }).toList(),
                    dest);
            mostraInfo("CSV contratti esportato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Genero un PDF con i contratti attualmente visualizzati applicando i filtri attivi
     * e lo salvo nel percorso scelto dall'utente tramite finestra di selezione.
     *
     * @param event evento JavaFX generato dal pulsante "Esporta PDF" nella sezione contratti
     */
    @FXML
    public void handleEsportaContrPDF(ActionEvent event) {
        Path dest = scegliFile("Salva contratti PDF", "PDF", "*.pdf");
        if (dest == null) return;
        try {
            getExportService().exportPDFRows(
                    "Scadenze Contratti",
                    new String[]{"Operatore", "Tipo", "Scade il", "Ore/sett."},
                    datiContr.stream().map(c -> new String[]{
                        nomiOp.getOrDefault(c.getIdOperatore(), "ID " + c.getIdOperatore()),
                        c.getTipo() != null ? c.getTipo().name() : "",
                        c.getDataFine() != null ? c.getDataFine().toString() : "Indeterminato",
                        String.valueOf(c.getOreSettimanali())
                    }).toList(),
                    dest);
            mostraInfo("PDF contratti esportato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione PDF: " + e.getMessage());
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private ExportService getExportService() throws java.rmi.RemoteException {
        if (exportService == null) exportService = new ExportService();
        return exportService;
    }

    private Path scegliFile(String titolo, String tipo, String glob) {
        FileChooser fc = new FileChooser();
        fc.setTitle(titolo);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tipo, glob));
        var file = fc.showSaveDialog(certificazioniTable.getScene().getWindow());
        return file != null ? file.toPath() : null;
    }

    private static <T> List<T> withNull(List<T> items) {
        List<T> result = new ArrayList<>();
        result.add(null);
        result.addAll(items);
        return result;
    }

    private StringConverter<Reparto> repartoConverter() {
        return new StringConverter<>() {
            @Override public String toString(Reparto r) { return r == null ? "Tutti" : r.getNome(); }
            @Override public Reparto fromString(String s) { return null; }
        };
    }

    private StringConverter<Operatore> operatoreConverter() {
        return new StringConverter<>() {
            @Override public String toString(Operatore o) { return o == null ? "Tutti" : o.getNomeCompleto(); }
            @Override public Operatore fromString(String s) { return null; }
        };
    }

    // ── Deleghe backward-compat ──────────────────────────────────────────────

    /**
     * Restituisco l'elenco delle certificazioni in scadenza entro il preavviso predefinito di 60 giorni.
     *
     * @return lista di certificazioni in scadenza o già scadute
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI con il servizio
     */
    public List<Certificazione> getCertificazioniInScadenza() throws DatabaseException, java.rmi.RemoteException {
        return monitoraggioService.getCertificazioniInScadenza(DEFAULT_PREAVVISO_GIORNI);
    }

    /**
     * Restituisco l'elenco dei contratti in scadenza entro il preavviso predefinito di 60 giorni.
     *
     * @return lista di contratti in scadenza o già scaduti
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI con il servizio
     */
    public List<Contratto> getContrattiInScadenza() throws DatabaseException, java.rmi.RemoteException {
        return monitoraggioService.getContrattiInScadenza(DEFAULT_PREAVVISO_GIORNI);
    }
}
