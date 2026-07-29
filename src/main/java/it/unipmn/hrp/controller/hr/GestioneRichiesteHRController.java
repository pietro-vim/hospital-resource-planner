package it.unipmn.hrp.controller.hr;

import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.controller.BaseController;
import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controller HR per la gestione centralizzata di tutte le richieste di ferie, permessi e scambi.
 * Permetto al responsabile HR di approvare o rifiutare le richieste di qualsiasi reparto,
 * filtrando per tipo o reparto tramite {@link it.unipmn.hrp.service.interfaces.IGestioneRichiesteService}.
 * Mostro anche la coda delle richieste in attesa di approvazione dei capi reparto.
 *
 * @author Ossama Boulakhdar
 */
public class GestioneRichiesteHRController extends BaseController {

    private IGestioneRichiesteService richiesteService;

    @FXML private TableView<RichiestaGestioneDTO>           richiesteTable;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colId;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colRichiedente;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colTipo;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colPeriodo;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colDescrizione;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colMotivazione;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colStato;
    @FXML private TextField                                 motivazioneField;
    @FXML private ComboBox<String>                          filtroTipoCombo;
    @FXML private ComboBox<Reparto>                         filtroRepartoCombo;

    @FXML private TableView<RichiestaGestioneDTO>           capiTable;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colIdCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colRichiedenteCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colTipoCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colPeriodoCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colDescrizioneCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colMotivazioneCapi;
    @FXML private TableColumn<RichiestaGestioneDTO, String> colStatoCapi;

    private final ObservableList<RichiestaGestioneDTO> tutti  = FXCollections.observableArrayList();
    private final ObservableList<RichiestaGestioneDTO> visibili = FXCollections.observableArrayList();

    private final ObservableList<RichiestaGestioneDTO> tuttiCapi  = FXCollections.observableArrayList();
    private final ObservableList<RichiestaGestioneDTO> visibiliCapi = FXCollections.observableArrayList();

    private IRepartoService repartoService;
    private final Reparto tuttiReparti = new Reparto(0, "TUTTI", "", "", 0);

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            richiesteService = ServiceLocator.getGestioneRichiesteService();
            repartoService = ServiceLocator.getRepartoService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi richieste HR: " + e.getMessage());
            return;
        }
        colId.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getIdRichiesta())));
        colRichiedente.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getRichiedente()));
        colTipo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipo()));
        colPeriodo.setCellValueFactory(d -> {
            RichiestaGestioneDTO dto = d.getValue();
            String s = (dto.getDataInizio() != null ? dto.getDataInizio().toString() : "?")
                     + " - "
                     + (dto.getDataFine()   != null ? dto.getDataFine().toString()   : "?");
            return new SimpleStringProperty(s);
        });
        colDescrizione.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getDescrizioneRichiesta() != null
                ? d.getValue().getDescrizioneRichiesta() : ""));
        colMotivazione.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getMotivazioneEsito() != null
                ? d.getValue().getMotivazioneEsito() : ""));
        colStato.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStato() != null
                        ? d.getValue().getStato().name() : ""));

        filtroTipoCombo.getItems().setAll("TUTTI", "FERIE", "PERMESSO", "SCAMBIO");
        filtroTipoCombo.setValue("TUTTI");
        filtroTipoCombo.setOnAction(e -> applicaFiltro());

        // reparto filter
        filtroRepartoCombo.getItems().add(tuttiReparti);
        try {
            for (Reparto r : repartoService.getTuttiReparti()) {
                filtroRepartoCombo.getItems().add(r);
            }
        } catch (DatabaseException | RemoteException ex) {
            // ignore, leave empty
        }
        filtroRepartoCombo.setButtonCell(repartoCell());
        filtroRepartoCombo.setCellFactory(listView -> repartoCell());
        filtroRepartoCombo.setValue(tuttiReparti);
        filtroRepartoCombo.setOnAction(e -> applicaFiltro());

        richiesteTable.setItems(visibili);

        // capi table setup
        colIdCapi.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getIdRichiesta())));
        colRichiedenteCapi.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRichiedente()));
        colTipoCapi.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        colPeriodoCapi.setCellValueFactory(d -> {
            RichiestaGestioneDTO dto = d.getValue();
            String s = (dto.getDataInizio() != null ? dto.getDataInizio().toString() : "?")
                     + " - "
                     + (dto.getDataFine()   != null ? dto.getDataFine().toString()   : "?");
            return new SimpleStringProperty(s);
        });
        colDescrizioneCapi.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getDescrizioneRichiesta() != null
                ? d.getValue().getDescrizioneRichiesta() : ""));
        colMotivazioneCapi.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getMotivazioneEsito() != null
                ? d.getValue().getMotivazioneEsito() : ""));
        colStatoCapi.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        capiTable.setItems(visibiliCapi);

        caricaRichieste();
        caricaRichiesteCapi();
    }

    /**
     * Carica richieste.
     */
    private void caricaRichieste() {
        try {
            List<RichiestaGestioneDTO> lista = richiesteService.getTutteRichieste();
            tutti.setAll(lista);
            applicaFiltro();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore caricamento richieste: " + e.getMessage());
        }
    }

    /**
     * Carica richieste capi.
     */
    private void caricaRichiesteCapi() {
        try {
            List<RichiestaGestioneDTO> lista = richiesteService.getRichiesteCapiDaApprovare();
            tuttiCapi.setAll(lista);
            visibiliCapi.setAll(tuttiCapi);
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore caricamento richieste capi: " + e.getMessage());
        }
    }

    /**
     * Applica filtro.
     */
    private void applicaFiltro() {
        String filtroTipo = filtroTipoCombo.getValue();
        Reparto filtroReparto = filtroRepartoCombo.getValue();
        visibili.setAll(tutti.stream().filter(r -> {
            boolean okTipo = (filtroTipo == null || filtroTipo.equals("TUTTI")) || filtroTipo.equals(r.getTipo());
            boolean okReparto = (filtroReparto == null)
                    || filtroReparto.getId() == 0
                    || r.getIdReparto() == filtroReparto.getId()
                    || (r.getRepartoNome() != null && r.getRepartoNome().equalsIgnoreCase(filtroReparto.getNome()));
            return okTipo && okReparto;
        }).toList());
    }

    /**
     * reparto Cell.
     * @return reparto cell
     */
    private ListCell<Reparto> repartoCell() {
        return new ListCell<>() {
            /**
             * Aggiorna item.
             * @param item item
             * @param empty empty
             */
            @Override
            protected void updateItem(Reparto item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else if (item.getId() == 0) {
                    setText("TUTTI");
                } else {
                    setText(item.getNome());
                }
            }
        };
    }

    /**
     * Gestisce aggiorna.
     * @param event event
     */
    @FXML
    public void handleAggiorna(ActionEvent event) {
        caricaRichieste();
    }

    /**
     * Gestisce approva.
     * @param event event
     */
    @FXML
    public void handleApprova(ActionEvent event) {
        // This action is reserved for capi requests (use right-side table)
        mostraInfo("Usare i controlli sulla destra per approvare le richieste dei capi reparto.");
    }

    /**
     * Gestisce rifiuta.
     * @param event event
     */
    @FXML
    public void handleRifiuta(ActionEvent event) {
        // This action is reserved for capi requests (use right-side controls)
        mostraInfo("Usare i controlli sulla destra per rifiutare le richieste dei capi reparto.");
    }

    /**
     * Gestisce approva capi.
     * @param event event
     */
    @FXML
    public void handleApprovaCapi(ActionEvent event) {
        RichiestaGestioneDTO sel = capiTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una richiesta dalla tabella dei capi."); return; }
        try {
            richiesteService.approvaRichiesta(sel.getIdRichiesta());
            mostraInfo("Richiesta #" + sel.getIdRichiesta() + " approvata.");
            caricaRichieste();
            caricaRichiesteCapi();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore approvazione: " + e.getMessage());
        }
    }

    /**
     * Gestisce rifiuta capi.
     * @param event event
     */
    @FXML
    public void handleRifiutaCapi(ActionEvent event) {
        RichiestaGestioneDTO sel = capiTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una richiesta dalla tabella dei capi."); return; }
        String motivazione = motivazioneField != null ? motivazioneField.getText().trim() : "";
        if (motivazione.isEmpty()) { mostraInfo("Inserisci una motivazione prima di rifiutare."); return; }
        try {
            richiesteService.rifiutaRichiesta(sel.getIdRichiesta(), motivazione);
            mostraInfo("Richiesta #" + sel.getIdRichiesta() + " rifiutata.");
            if (motivazioneField != null) motivazioneField.clear();
            caricaRichieste();
            caricaRichiesteCapi();
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore rifiuto: " + e.getMessage());
        }
    }
}
