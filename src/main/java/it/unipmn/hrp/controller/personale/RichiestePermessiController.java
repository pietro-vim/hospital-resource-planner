package it.unipmn.hrp.controller.personale;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

/**
 * Controller del personale sanitario per la richiesta di permessi e il monitoraggio del loro stato.
 * Permetto all'operatore di inviare nuove richieste specificando data, tipo di permesso e ore,
 * e di consultare lo storico delle richieste passate con il relativo stato di approvazione.
 * Mi appoggio a {@link it.unipmn.hrp.service.interfaces.IGestioneRichiesteService} via RMI.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestePermessiController extends PersonaleBaseController {

    private IGestioneRichiesteService richiesteService;

    @FXML private DatePicker dataPicker;
    @FXML private ComboBox<TipoPermesso> tipoPermessoCombo;
    @FXML private Spinner<Integer> oreSpinner;
    @FXML private TextArea noteArea;
    @FXML private TableView<Richiesta> storicoTable;
    @FXML private TableColumn<Richiesta, String> colData;
    @FXML private TableColumn<Richiesta, String> colTipo;
    @FXML private TableColumn<Richiesta, String> colOre;
    @FXML private TableColumn<Richiesta, String> colDescrizione;
    @FXML private TableColumn<Richiesta, String> colStato;

    private final ObservableList<Richiesta> datiStorico = FXCollections.observableArrayList();

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            richiesteService = ServiceLocator.getGestioneRichiesteService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio richieste: " + e.getMessage());
            return;
        }
        oreSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 24, 8));
        tipoPermessoCombo.getItems().setAll(TipoPermesso.values());
        colData.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaPermesso rp) {
                return new SimpleStringProperty(rp.getData() != null ? rp.getData().toString() : "");
            }
            return new SimpleStringProperty("");
        });
        colTipo.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaPermesso rp) {
                return new SimpleStringProperty(rp.getTipoPermesso() != null ? rp.getTipoPermesso().name() : "");
            }
            return new SimpleStringProperty("");
        });
        colOre.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaPermesso rp) {
                return new SimpleStringProperty(String.valueOf(rp.getOrePermesso()));
            }
            return new SimpleStringProperty("");
        });
        colDescrizione.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaPermesso rp) {
                try {
                    return new SimpleStringProperty(richiesteService.getDescrizioneRichiesta(rp));
                } catch (DatabaseException | java.rmi.RemoteException ex) {
                    System.getLogger(RichiestePermessiController.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                    return new SimpleStringProperty("Errore caricamento descrizione");
                }
            }
            return new SimpleStringProperty("");
        });
        colStato.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        storicoTable.setItems(datiStorico);
        try { caricaStorico(); } catch (Exception e) { /* rimandato all'UI */ }
    }

    public void richiediPermesso(int idOperatore, LocalDate data, TipoPermesso tipo,
            int orePermesso, String note) throws DatabaseException, java.rmi.RemoteException {
        RichiestaPermesso richiesta = new RichiestaPermesso(
            0, idOperatore, LocalDate.now(), StatoRichiesta.IN_ATTESA, note,
            data, tipo, orePermesso);
        richiesteService.creaRichiestaPermesso(richiesta);
    }

    /**
     * Storico richieste.
     * @param idOperatore id operatore
     * @return storico richieste
     */
    public List<Richiesta> storicoRichieste(int idOperatore) throws DatabaseException, java.rmi.RemoteException {
        return richiesteService.getRichiesteOperatore(idOperatore);
    }

    /**
     * Gestisce invia.
     * @param event event
     */
    @FXML
    public void handleInvia(ActionEvent event) {
        if (getUtenteCorrente() == null) return;
        if (dataPicker.getValue() == null || tipoPermessoCombo.getValue() == null || oreSpinner.getValue() == null) {
            mostraInfo("Compila data, tipo e ore del permesso.");
            return;
        }
        String note = noteArea != null ? noteArea.getText().trim() : "";
        try {
            richiediPermesso(getUtenteCorrente().getIdOperatore(), dataPicker.getValue(),
                    tipoPermessoCombo.getValue(), oreSpinner.getValue(), note);
            mostraInfo("Richiesta permesso inviata.");
            dataPicker.setValue(null);
            tipoPermessoCombo.setValue(null);
            if (noteArea != null) noteArea.clear();
            caricaStorico();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore invio richiesta: " + e.getMessage());
        }
    }

    /**
     * Carica storico.
     */
    private void caricaStorico() {
        if (getUtenteCorrente() == null) return;
        try {
            datiStorico.setAll(
                    richiesteService.getRichiesteOperatore(getUtenteCorrente().getIdOperatore())
                            .stream()
                            .filter(r -> r instanceof RichiestaPermesso)
                            .toList());
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento storico: " + e.getMessage());
        }
    }
}