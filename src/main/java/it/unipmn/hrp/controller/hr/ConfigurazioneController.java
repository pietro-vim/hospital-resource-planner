package it.unipmn.hrp.controller.hr;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.impl.ConfigAppDAOImpl;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.ConfigApp;
import it.unipmn.hrp.service.interfaces.IBackupService;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.DatabaseConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.TextFieldTableCell;

/**
 * Controller HR per la configurazione dell'applicazione e la gestione dei backup del database.
 * Permetto di visualizzare e modificare i parametri di configurazione memorizzati nella tabella
 * {@code config_app} tramite {@link it.unipmn.hrp.dao.impl.ConfigAppDAOImpl}, e di avviare
 * backup manuali o schedulati tramite {@link it.unipmn.hrp.service.interfaces.IBackupService}.
 *
 * @author Pietro Mezzatesta
 */
public class ConfigurazioneController extends HRBaseController {

    private IBackupService  backupService;
    private final ConfigAppDAOImpl configDAO     = new ConfigAppDAOImpl();

    @FXML private TableView<File>    backupTable;
    @FXML private TableColumn<File, String> colBkFile;
    @FXML private TableColumn<File, String> colBkData;
    @FXML private TableColumn<File, String> colBkDim;
    @FXML private Label              backupStatusLabel;

    @FXML private TableView<ConfigApp>        configTable;
    @FXML private TableColumn<ConfigApp, String> colCfgChiave;
    @FXML private TableColumn<ConfigApp, String> colCfgValore;
    @FXML private TableColumn<ConfigApp, String> colCfgDescrizione;

    private final ObservableList<File>      backupFiles = FXCollections.observableArrayList();
    private final ObservableList<ConfigApp> configs     = FXCollections.observableArrayList();

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            backupService = ServiceLocator.getBackupService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio backup: " + e.getMessage());
            return;
        }
        colBkFile.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getName()));
        colBkData.setCellValueFactory(d -> {
            long ts = d.getValue().lastModified();
            LocalDateTime ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault());
            return new SimpleStringProperty(ldt.format(FMT));
        });
        colBkDim.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%.1f KB", d.getValue().length() / 1024.0)));
        backupTable.setItems(backupFiles);

        colCfgChiave.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getChiave()));
        colCfgValore.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getValore()));
        colCfgValore.setCellFactory(TextFieldTableCell.forTableColumn());
        colCfgValore.setOnEditCommit(e -> {
            e.getRowValue().setValore(e.getNewValue());
        });
        colCfgDescrizione.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getDescrizione() != null
                        ? d.getValue().getDescrizione() : ""));
        configTable.setItems(configs);
        configTable.setEditable(true);

        caricaBackup();
        caricaConfig();
    }

    /**
     * Carica backup.
     */
    private void caricaBackup() {
        try {
            backupFiles.setAll(backupService.elencaBackup());
        } catch (IOException e) {
            backupStatusLabel.setText("Impossibile leggere directory backup: " + e.getMessage());
        }
    }

    /**
     * Carica config.
     */
    private void caricaConfig() {
        try {
            configs.setAll(configDAO.findAll());
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento config: " + e.getMessage());
        }
    }

    /**
     * Gestisce esegui backup.
     * @param event event
     */
    @FXML
    public void handleEseguiBackup(ActionEvent event) {
        try {
            String path = backupService.eseguiBackup();
            backupStatusLabel.setText("Backup salvato in: " + path);
            caricaBackup();
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore backup: " + e.getMessage());
        }
    }

    /**
     * Gestisce ripristina.
     * @param event event
     */
    @FXML
    public void handleRipristina(ActionEvent event) {
        File sel = backupTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un backup da ripristinare."); return; }
        DatabaseConnection.chiudiTutteLeConnessioni();
        try {
            backupService.ripristina(sel.getAbsolutePath());
            DatabaseConnection.getConnection();
            AppConfig.getInstance().caricaDaDatabase();
            caricaConfig();
            caricaBackup();
            mostraInfo("Database ripristinato da: " + sel.getName());
            backupStatusLabel.setText("Ripristino completato da: " + sel.getName());
        } catch (DatabaseException | IOException e) {
            mostraErrore("Errore ripristino: " + e.getMessage());
        }
    }

    /**
     * Gestisce aggiorna bk.
     * @param event event
     */
    @FXML
    public void handleAggiornaBk(ActionEvent event) { caricaBackup(); }

    /**
     * Gestisce aggiorna config.
     * @param event event
     */
    @FXML
    public void handleAggiornaConfig(ActionEvent event) { caricaConfig(); }

    /**
     * Gestisce salva config.
     * @param event event
     */
    @FXML
    public void handleSalvaConfig(ActionEvent event) {
        int salvati = 0;
        for (ConfigApp cfg : configs) {
            try {
                configDAO.setValore(cfg.getChiave(), cfg.getValore());
                salvati++;
            } catch (DatabaseException e) {
                mostraErrore("Errore salvataggio chiave '" + cfg.getChiave() + "': " + e.getMessage());
                return;
            }
        }
        mostraInfo("Salvate " + salvati + " voci di configurazione.");
    }
}
