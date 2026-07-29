package it.unipmn.hrp.controller.caporeparto;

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
 * Gestisco la schermata di richiesta permessi per il ruolo CAPO_REPARTO, che permette al capo di
 * inviare richieste permesso a HR per se stesso. Mostro i campi per data, tipo permesso e ore,
 * e visualizzo lo storico delle proprie richieste permesso in una TableView.
 * Interagisco con {@link IGestioneRichiesteService} tramite RMI per creare le richieste e
 * recuperare lo storico. Offro anche metodi di compatibilità backward per l'uso programmatico.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestePermessiController extends CapoRepartoBaseController {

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
     * Inizializzo la schermata: ottengo il riferimento a {@link IGestioneRichiesteService} tramite RMI,
     * configuro lo spinner delle ore, il combo dei tipi permesso, le colonne della tabella storico
     * e carico le richieste permesso dell'utente corrente.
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
                } catch (DatabaseException | java.rmi.RemoteException e) {
                    e.printStackTrace();
                    return new SimpleStringProperty("Errore caricamento descrizione");
                }
            }
            return new SimpleStringProperty("");
        });
        colStato.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        storicoTable.setItems(datiStorico);
        try { caricaStorico(); } catch (Exception e) { /* delegato UI */ }
    }

    /**
     * Creo e invio una nuova richiesta permesso per l'operatore indicato tramite il service RMI.
     *
     * @param idOperatore identificativo dell'operatore richiedente
     * @param data        data del permesso richiesto
     * @param tipo        tipo di permesso (es. LEGGE_104, DONAZIONE_SANGUE, ecc.)
     * @param orePermesso numero di ore di permesso richieste
     * @param note        eventuali note aggiuntive alla richiesta
     * @throws DatabaseException        in caso di errore di accesso ai dati
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI
     */
    public void richiediPermesso(int idOperatore, LocalDate data, TipoPermesso tipo,
            int orePermesso, String note) throws DatabaseException, java.rmi.RemoteException {
        RichiestaPermesso richiesta = new RichiestaPermesso(
            0, idOperatore, LocalDate.now(), StatoRichiesta.IN_ATTESA, note,
            data, tipo, orePermesso);
        richiesteService.creaRichiestaPermesso(richiesta);
    }

    /**
     * Recupero lo storico di tutte le richieste dell'operatore indicato tramite il service RMI.
     *
     * @param idOperatore identificativo dell'operatore di cui recuperare lo storico
     * @return lista di {@link Richiesta} dell'operatore
     * @throws DatabaseException        in caso di errore di accesso ai dati
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI
     */
    public List<Richiesta> storicoRichieste(int idOperatore) throws DatabaseException, java.rmi.RemoteException {
        return richiesteService.getRichiesteOperatore(idOperatore);
    }

    /**
     * Gestisco il click sul pulsante Invia validando i campi obbligatori (data, tipo e ore)
     * e inviando la richiesta permesso a HR, poi aggiorno lo storico visualizzato.
     *
     * @param event l'evento di azione generato dal pulsante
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
            mostraInfo("Richiesta permesso inviata a HR.");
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