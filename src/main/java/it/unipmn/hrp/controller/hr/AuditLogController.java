package it.unipmn.hrp.controller.hr;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controller HR per la visualizzazione dell'audit trail del sistema.
 * Mostro i log di tutte le azioni effettuate dagli utenti, permettendo di filtrare per periodo,
 * per nome utente e per tipo di azione tramite {@link it.unipmn.hrp.service.interfaces.IAuditLogService}.
 * Uso una {@link javafx.collections.transformation.FilteredList} per applicare i filtri in tempo reale
 * senza ricaricare i dati dal server.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class AuditLogController extends HRBaseController {

    private IAuditLogService auditLogService;

    @FXML private DatePicker                    dalPicker;
    @FXML private DatePicker                    alPicker;
    @FXML private TextField                     cercaUtenteField;
    @FXML private ComboBox<String>              tipoCombo;
    @FXML private Label                         countLabel;
    @FXML private TableView<AuditLog>           auditTable;
    @FXML private TableColumn<AuditLog, String> colTimestamp;
    @FXML private TableColumn<AuditLog, String> colUtente;
    @FXML private TableColumn<AuditLog, String> colAzione;
    @FXML private TableColumn<AuditLog, String> colEntita;
    @FXML private TableColumn<AuditLog, String> colDescrizione;
    @FXML private TableColumn<AuditLog, String> colVecchio;
    @FXML private TableColumn<AuditLog, String> colNuovo;

    private final ObservableList<AuditLog> dati = FXCollections.observableArrayList();
    private FilteredList<AuditLog> datiFiltrati;

    /** Inizializza controller. */
    @FXML
    public void initialize() {
        try {
            auditLogService = ServiceLocator.getAuditLogService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio audit: " + e.getMessage());
            return;
        }

        colTimestamp.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTimestamp() != null
                        ? d.getValue().getTimestamp().toString().replace("T", " ").substring(0, 16) : ""));
        colUtente.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getUsername()));
        colAzione.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipoAzione() != null
                        ? d.getValue().getTipoAzione().name() : ""));
        colEntita.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getEntita()));
        colDescrizione.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getDescrizione()));
        colVecchio.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getVecchioValore() != null
                        ? d.getValue().getVecchioValore() : ""));
        colNuovo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNuovoValore() != null
                        ? d.getValue().getNuovoValore() : ""));

        // Popola il ComboBox con "Tutti" + ogni valore di TipoAuditLog
        tipoCombo.getItems().add("Tutti");
        for (TipoAuditLog t : TipoAuditLog.values()) tipoCombo.getItems().add(t.name());
        tipoCombo.setValue("Tutti");

        // FilteredList: la tabella mostra sempre il sottoinsieme filtrato di dati
        datiFiltrati = new FilteredList<>(dati, p -> true);
        auditTable.setItems(datiFiltrati);

        // Listener real-time: aggiorna il predicato a ogni modifica
        cercaUtenteField.textProperty().addListener((obs, old, nv) -> aggiornaFiltro());
        tipoCombo.valueProperty().addListener((obs, old, nv) -> aggiornaFiltro());

        dalPicker.setValue(LocalDate.now().minusDays(7));
        alPicker.setValue(LocalDate.now());
        caricaUltime();
    }

    /**
     * Gestisce ultime.
     * @param event event
     */
    @FXML
    public void handleUltime(ActionEvent event) {
        caricaUltime();
    }

    /**
     * Gestisce cerca per periodo.
     * @param event event
     */
    @FXML
    public void handleCerca(ActionEvent event) {
        LocalDate dal = dalPicker.getValue();
        LocalDate al  = alPicker.getValue();
        if (dal == null || al == null) { mostraInfo("Seleziona intervallo di date."); return; }
        try {
            List<AuditLog> risultati = auditLogService.getByPeriodo(dal, al);
            dati.setAll(risultati);
            aggiornaFiltro();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore ricerca audit: " + e.getMessage());
        }
    }

    /**
     * Gestisce reset filtri: svuota i campi di ricerca e ricarica le ultime 100 righe.
     * @param event event
     */
    @FXML
    public void handleReset(ActionEvent event) {
        cercaUtenteField.clear();
        tipoCombo.setValue("Tutti");
        caricaUltime();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void caricaUltime() {
        try {
            dati.setAll(auditLogService.getUltime(100));
            aggiornaFiltro();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento audit: " + e.getMessage());
        }
    }

    private void aggiornaFiltro() {
        String testo = cercaUtenteField.getText();
        String tipo  = tipoCombo.getValue();

        datiFiltrati.setPredicate(entry -> {
            boolean matchUtente = testo == null || testo.isBlank()
                    || (entry.getUsername() != null
                        && entry.getUsername().toLowerCase().contains(testo.toLowerCase().trim()));
            boolean matchTipo = tipo == null || "Tutti".equals(tipo)
                    || (entry.getTipoAzione() != null && entry.getTipoAzione().name().equals(tipo));
            return matchUtente && matchTipo;
        });

        int visibili = datiFiltrati.size();
        int totali   = dati.size();
        countLabel.setText(visibili == totali
                ? totali + " risultati"
                : visibili + " / " + totali + " risultati");
    }
}
