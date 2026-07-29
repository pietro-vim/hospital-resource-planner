package it.unipmn.hrp.controller.hr;

import java.rmi.RemoteException;
import java.util.HashMap;
import java.util.Map;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IGestioneUtentiAvanzataService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Gestisco la schermata di amministrazione avanzata degli utenti del sistema, riservata al ruolo HR.
 * Consento di creare nuovi utenti associandoli a un operatore esistente, di abilitare o disabilitare
 * account, di sbloccare utenti bloccati per troppi tentativi di accesso falliti e di reimpostare
 * la password con un valore temporaneo. Interagisco con {@link IGestioneUtentiAvanzataService}
 * per tutte le operazioni sugli utenti e con {@link OperatoreDAO} per la visualizzazione
 * degli operatori ancora privi di account.
 *
 * @author Pietro Mezzatesta
 */
public class GestioneUtentiController extends HRBaseController {

    private IGestioneUtentiAvanzataService utentiService;
    private final OperatoreDAO operatoreDAO = new OperatoreDAOImpl();
    private final Map<Integer, String> nomiOperatori = new HashMap<>();

    @FXML private TableView<Utente>              utentiTableLeft;
    @FXML private TableColumn<Utente, String>    colIdLeft;
    @FXML private TableColumn<Utente, String>    colUsernameLeft;
    @FXML private TableColumn<Utente, String>    colNomeCompletoLeft;
    @FXML private TableColumn<Utente, String>    colRuoloLeft;
    @FXML private TableColumn<Utente, String>    colAttivoLeft;

    @FXML private TableView<Operatore>           operatoriDaAssociareTable;
    @FXML private TableColumn<Operatore, String> colOpId;
    @FXML private TableColumn<Operatore, String> colOpNome;
    @FXML private TableColumn<Operatore, String> colOpCognome;
    @FXML private TableColumn<Operatore, String> colOpMatricola;

    @FXML private TextField                      newUsernameField;
    @FXML private PasswordField                  newPasswordField;
    @FXML private ComboBox<Ruolo>                ruoloCombo;
    @FXML private TextField                      idOperatoreField;
    @FXML private Label                          idOperatoreHintLabel;

    private final ObservableList<Utente> dati = FXCollections.observableArrayList();
    private final ObservableList<Operatore> operatoriDaAssociare = FXCollections.observableArrayList();

    /**
     * Inizializzo il controller recuperando il servizio utenti, costruendo la mappa
     * degli operatori per la risoluzione dei nomi e configurando entrambe le tabelle della schermata.
     */
    @FXML
    public void initialize() {
        try {
            utentiService = ServiceLocator.getGestioneUtentiAvanzataService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio utenti: " + e.getMessage());
            return;
        }
        // Carica mappa idOperatore → nomeCompleto
        try {
            for (Operatore op : operatoreDAO.findAll()) {
                nomiOperatori.put(op.getId(), op.getNome() + " " + op.getCognome());
            }
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento operatori: " + e.getMessage());
        }

        // Configurazione tabella sinistra - Utenti Associati
        colIdLeft.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colUsernameLeft.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getUsername()));
        colNomeCompletoLeft.setCellValueFactory(d -> {
            int idOp = d.getValue().getIdOperatore();
            String nome = idOp > 0 ? nomiOperatori.getOrDefault(idOp, "—") : "—";
            return new SimpleStringProperty(nome);
        });
        colRuoloLeft.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getRuolo() != null
                        ? d.getValue().getRuolo().name() : ""));
        colAttivoLeft.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().isAttivo() ? "Sì" : "No"));
        utentiTableLeft.setItems(dati);

        // Configurazione tabella destra - Operatori da Associare
        colOpId.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colOpNome.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNome()));
        colOpCognome.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getCognome()));
        colOpMatricola.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getMatricola() != null ? d.getValue().getMatricola() : "—"));
        operatoriDaAssociareTable.setItems(operatoriDaAssociare);

        ruoloCombo.setItems(FXCollections.observableArrayList(Ruolo.values()));

        ruoloCombo.valueProperty().addListener((obs, oldV, newV) -> {
            boolean isHR = newV == Ruolo.HR;
            idOperatoreHintLabel.setVisible(isHR);
            idOperatoreHintLabel.setManaged(isHR);
            if (isHR) idOperatoreField.clear();
        });

        operatoriDaAssociareTable.setOnMouseClicked(e -> {
            Operatore sel = operatoriDaAssociareTable.getSelectionModel().getSelectedItem();
            if (sel != null) idOperatoreField.setText(String.valueOf(sel.getId()));
        });

        caricaUtenti();
    }

    /**
     * Carica utenti.
     */
    private void caricaUtenti() {
        try {
            dati.setAll(utentiService.getTuttiGliUtenti());
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento utenti: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore comunicazione con il servizio utenti: " + e.getMessage());
        }
        caricaOperatoriDaAssociare();
    }

    /**
     * Carica operatori da associare.
     */
    private void caricaOperatoriDaAssociare() {
        try {
            // Carica tutti gli operatori
            var tuttiOperatori = operatoreDAO.findAll();
            // Carica tutti gli utenti con id_operatore associato
            var utentiConOperatore = utentiService.getTuttiGliUtenti().stream()
                    .filter(u -> u.getIdOperatore() > 0)
                    .map(Utente::getIdOperatore)
                    .collect(java.util.stream.Collectors.toSet());
            // Filtra gli operatori che NON hanno un utente associato
            var operatoriLiberi = tuttiOperatori.stream()
                    .filter(op -> !utentiConOperatore.contains(op.getId()))
                    .sorted(java.util.Comparator.comparingInt(Operatore::getId))
                    .collect(java.util.stream.Collectors.toList());
            operatoriDaAssociare.setAll(operatoriLiberi);
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento operatori da associare: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore comunicazione con il servizio utenti: " + e.getMessage());
        }
    }

    /**
     * Ricarico l'elenco degli utenti e degli operatori non ancora associati aggiornando entrambe le tabelle.
     *
     * @param event evento JavaFX generato dal pulsante "Aggiorna"
     */
    @FXML
    public void handleAggiorna(ActionEvent event) { caricaUtenti(); }

    /**
     * Disabilito l'account dell'utente selezionato impedendo futuri accessi al sistema.
     *
     * @param event evento JavaFX generato dal pulsante "Disabilita"
     */
    @FXML
    public void handleDisabilita(ActionEvent event) {
        Utente sel = utentiTableLeft.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un utente."); return; }
        try {
            utentiService.disabilitaUtente(sel.getId());
            caricaUtenti();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore: " + e.getMessage());
        }
    }

    /**
     * Riabilito l'account dell'utente selezionato ripristinando la possibilità di accesso al sistema.
     *
     * @param event evento JavaFX generato dal pulsante "Riabilita"
     */
    @FXML
    public void handleRiabilita(ActionEvent event) {
        Utente sel = utentiTableLeft.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un utente."); return; }
        try {
            utentiService.riabilitaUtente(sel.getId());
            caricaUtenti();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore: " + e.getMessage());
        }
    }

    /**
     * Sblocco l'account dell'utente selezionato azzerando il contatore dei tentativi
     * falliti e rimuovendo il lockout attivo.
     *
     * @param event evento JavaFX generato dal pulsante "Sblocca"
     */
    @FXML
    public void handleSblocca(ActionEvent event) {
        Utente sel = utentiTableLeft.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un utente."); return; }
        try {
            utentiService.sblocca(sel.getId());
            mostraInfo("Account sbloccato (reset tentativi falliti e lockout).");
            caricaUtenti();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore: " + e.getMessage());
        }
    }

    /**
     * Reimposto la password dell'utente selezionato a un valore temporaneo
     * generato automaticamente e mostro la nuova password all'HR in un messaggio informativo.
     *
     * @param event evento JavaFX generato dal pulsante "Reset Password"
     */
    @FXML
    public void handleResetPassword(ActionEvent event) {
        Utente sel = utentiTableLeft.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un utente."); return; }
        // Genera password temporanea standard
        String tmpPwd = "Temp@" + sel.getId();
        try {
            utentiService.resetPassword(sel.getId(), tmpPwd);
            mostraInfo("Password reimpostata a: " + tmpPwd);
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore reset password: " + e.getMessage());
        }
    }

    /**
     * Creo un nuovo utente nel sistema con username, password, ruolo e, se richiesto,
     * l'associazione a un operatore esistente tramite il relativo ID.
     *
     * @param event evento JavaFX generato dal pulsante "Crea Utente"
     */
    @FXML
    public void handleCreaUtente(ActionEvent event) {
        String username = newUsernameField.getText().trim();
        String password = newPasswordField.getText();
        Ruolo  ruolo    = ruoloCombo.getValue();
        String idOpStr  = idOperatoreField.getText().trim();
        if (username.isEmpty() || password.isEmpty() || ruolo == null) {
            mostraInfo("Username, password e ruolo sono obbligatori."); return;
        }
        int idOp = 0;
        if (!idOpStr.isEmpty()) {
            try { idOp = Integer.parseInt(idOpStr); }
            catch (NumberFormatException ex) { mostraInfo("ID Operatore non valido."); return; }
            if (idOp <= 0) { mostraInfo("ID Operatore non valido."); return; }
        }
        if ((ruolo == Ruolo.CAPO_REPARTO || ruolo == Ruolo.PERSONALE_SANITARIO) && idOp <= 0) {
            mostraInfo("Per questo ruolo è obbligatorio indicare un ID Operatore valido.");
            return;
        }
        Utente u = new Utente();
        u.setUsername(username);
        u.setRuolo(ruolo);
        u.setIdOperatore(idOp > 0 ? idOp : 0);
        try {
            utentiService.creaUtente(u, password);
            newUsernameField.clear(); newPasswordField.clear(); idOperatoreField.clear();
            caricaUtenti();
            mostraInfo("Utente creato con successo.");
        } catch (DatabaseException | RemoteException | IllegalArgumentException e) {
            mostraErrore("Errore creazione utente: " + e.getMessage());
        }
    }
}
