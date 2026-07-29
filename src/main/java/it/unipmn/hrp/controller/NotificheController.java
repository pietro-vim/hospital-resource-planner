package it.unipmn.hrp.controller;

import java.rmi.RemoteException;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import it.unipmn.hrp.service.interfaces.INotificaService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

/**
 * Gestisco la schermata delle notifiche in-app, accessibile a tutti i ruoli (HR, CAPO_REPARTO,
 * PERSONALE_SANITARIO). Mostro l'elenco delle notifiche dell'utente corrente in una TableView
 * e aggiorno il badge con il conteggio dei messaggi non letti. Interagisco con
 * {@link INotificaService} tramite RMI per recuperare, segnare come lette ed eliminare le notifiche.
 * Offro anche un callback {@code onAggiornamento} per notificare altri componenti dell'interfaccia
 * quando lo stato delle notifiche cambia.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class NotificheController extends BaseController {

    private INotificaService notificaService;

    @FXML private Label                         badgeNonLette;
    @FXML private TableView<Notifica>           notificheTable;
    @FXML private TableColumn<Notifica, String> colTipo;
    @FXML private TableColumn<Notifica, String> colTitolo;
    @FXML private TableColumn<Notifica, String> colMessaggio;
    @FXML private TableColumn<Notifica, String> colData;
    @FXML private TableColumn<Notifica, String> colLetta;

    private final ObservableList<Notifica> dati = FXCollections.observableArrayList();
    private Runnable onAggiornamento;

    /**
     * Imposto il callback richiamato ogni volta che lo stato letto/non letto di una notifica cambia,
     * consentendo ad altri componenti dell'interfaccia di aggiornarsi di conseguenza.
     *
     * @param callback il {@link Runnable} da eseguire dopo ogni aggiornamento dello stato notifiche
     */
    public void setOnAggiornamento(Runnable callback) { this.onAggiornamento = callback; }

    /**
     * Inizializzo la schermata: ottengo il riferimento a {@link INotificaService} tramite RMI,
     * configuro le colonne della TableView e carico le notifiche dell'utente corrente.
     */
    @FXML
    public void initialize() {
        try {
            this.notificaService = ServiceLocator.getNotificaService();
        } catch (RemoteException e) {
            mostraErrore("Impossibile inizializzare il servizio notifiche: " + e.getMessage());
            return;
        } catch (Exception e) {
            mostraErrore("Impossibile inizializzare il servizio notifiche: " + e.getMessage());
            return;
        }
        colTipo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipo() != null
                        ? d.getValue().getTipo().name() : ""));
        colTitolo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTitolo()));
        colMessaggio.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getMessaggio()));
        colMessaggio.setCellFactory(col -> {
            TableCell<Notifica, String> cell = new TableCell<>() {
                private final Label wrapped = new Label();
                {
                    wrapped.setWrapText(true);
                    wrapped.maxWidthProperty().bind(col.widthProperty().subtract(10));
                    setPrefHeight(USE_COMPUTED_SIZE);
                }

                /**
                 * Aggiorno la cella del messaggio con testo a capo automatico.
                 *
                 * @param item  il testo del messaggio da visualizzare
                 * @param empty indica se la riga è vuota
                 */
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setGraphic(null);
                    } else {
                        wrapped.setText(item);
                        setGraphic(wrapped);
                    }
                }
            };
            return cell;
        });
        colData.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTimestamp() != null
                        ? d.getValue().getTimestamp().toString().replace("T", " ").substring(0, 16) : ""));
        colLetta.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().isLetta() ? "Si" : "No"));
        notificheTable.setRowFactory(tv -> {
            TableRow<Notifica> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    Notifica n = row.getItem();
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Messaggio notifica");
                    alert.setHeaderText(n.getTitolo());
                    alert.setContentText(n.getMessaggio());
                    styleAlert(alert);
                    alert.showAndWait();
                }
            });
            return row;
        });
        notificheTable.setItems(dati);
        caricaNotifiche();
    }

    /**
     * Carica notifiche.
     */
    private void caricaNotifiche() {
        int idUtente = getIdUtenteCorrente();
        if (idUtente <= 0) return;
        try {
            dati.setAll(notificaService.getNotificheUtente(idUtente));
            int nonLette = notificaService.countNonLette(idUtente);
            badgeNonLette.setText(nonLette > 0
                    ? nonLette + " non lette" : "Nessuna notifica non letta");
            if (onAggiornamento != null) onAggiornamento.run();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore caricamento notifiche: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Aggiorna ricaricando l'elenco delle notifiche dal server.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleAggiorna(ActionEvent event) {
        caricaNotifiche();
    }

    /**
     * Gestisco il click sul pulsante Segna come letta per la notifica selezionata nella tabella.
     * Se nessuna riga è selezionata mostro un messaggio informativo.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleSegnaLetta(ActionEvent event) {
        Notifica sel = notificheTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una notifica."); return; }
        try {
            notificaService.segnaLetta(sel.getId());
            caricaNotifiche();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore(e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Segna tutte come lette marcando come lette tutte
     * le notifiche dell'utente corrente con una singola chiamata al service.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleSegnaLetteTutte(ActionEvent event) {
        int idUtente = getIdUtenteCorrente();
        if (idUtente <= 0) return;
        try {
            notificaService.segnaLetteTutte(idUtente);
            caricaNotifiche();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore(e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Elimina per rimuovere definitivamente la notifica selezionata.
     * Se nessuna riga è selezionata mostro un messaggio informativo.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleElimina(ActionEvent event) {
        Notifica sel = notificheTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una notifica da eliminare."); return; }
        try {
            notificaService.eliminaNotifica(sel.getId());
            caricaNotifiche();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore(e.getMessage());
        }
    }

    /**
     * Restituisce id utente corrente.
     * @return id utente corrente
     */
    private int getIdUtenteCorrente() {
        var u = sessionManager.getUtenteCorrente();
        return u != null ? u.getId() : -1;
    }
}
