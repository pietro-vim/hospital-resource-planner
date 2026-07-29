package it.unipmn.hrp.controller.caporeparto;

import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Gestisco la schermata di approvazione e rifiuto delle richieste del proprio reparto,
 * riservata al ruolo CAPO_REPARTO. Mostro in una TableView tutte le richieste in attesa
 * (ferie, permessi, scambi turno) relative al reparto del capo corrente.
 * Interagisco con {@link IGestioneRichiesteService} per le operazioni di approvazione e rifiuto
 * e con {@link IRepartoService} per recuperare il reparto associato al capo autenticato.
 * Offro anche metodi di compatibilità backward per l'uso programmatico del controller.
 *
 * @author Ossama Boulakhdar
 */
public class GestioneRichiesteController extends CapoRepartoBaseController {

    private IGestioneRichiesteService richiesteService;
    private IRepartoService repartoService;

    @FXML private TableView<RichiestaGestioneDTO>               richiesteTable;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colId;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colRichiedente;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colDestinatario;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colTipo;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colPeriodo;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colDescrizione;
    @FXML private TableColumn<RichiestaGestioneDTO, String>     colStato;
    @FXML private TextField                                      motivazioneField;

    private final ObservableList<RichiestaGestioneDTO> datiRichieste = FXCollections.observableArrayList();

    /**
     * Inizializzo la schermata: ottengo i riferimenti ai service tramite RMI, configuro
     * le colonne della tabella e carico le richieste in attesa del reparto corrente.
     */
    @FXML
    public void initialize() {
        try {
            richiesteService = ServiceLocator.getGestioneRichiesteService();
            repartoService = ServiceLocator.getRepartoService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi richieste: " + e.getMessage());
            return;
        }
        colId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getIdRichiesta())));
        colRichiedente.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRichiedente()));
        colDestinatario.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getDestinatario() != null ? d.getValue().getDestinatario() : ""));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        colPeriodo.setCellValueFactory(d -> {
            RichiestaGestioneDTO dto = d.getValue();
            String periodo = (dto.getDataInizio() != null ? dto.getDataInizio().toString() : "?") +
                             " - " +
                             (dto.getDataFine()   != null ? dto.getDataFine().toString()   : "?");
            return new SimpleStringProperty(periodo);
        });
        colDescrizione.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDescrizioneRichiesta() != null ? d.getValue().getDescrizioneRichiesta() : ""));
        colStato.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        richiesteTable.setItems(datiRichieste);
        caricaRichieste();
    }

    /**
     * Carica richieste.
     */
    private void caricaRichieste() {
        try {
            datiRichieste.setAll(richiesteService.getRichiesteInAttesaReparto(getIdRepartoCorrente()));
        } catch (DatabaseException | RemoteException e) {
            mostraErrore("Errore caricamento richieste: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Aggiorna ricaricando l'elenco delle richieste in attesa dal server.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleAggiorna(ActionEvent event) { caricaRichieste(); }

    /**
     * Gestisco il click sul pulsante Approva per approvare la richiesta selezionata nella tabella.
     * Se nessuna riga è selezionata mostro un messaggio informativo.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleApprova(ActionEvent event) {
        RichiestaGestioneDTO sel = richiesteTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una richiesta dalla tabella."); return; }
        try {
            richiesteService.approvaRichiesta(sel.getIdRichiesta());
            caricaRichieste();
            mostraInfo("Richiesta approvata.");
        } catch (DatabaseException | RemoteException e) { mostraErrore(e.getMessage()); }
    }

    /**
     * Gestisco il click sul pulsante Rifiuta per rifiutare la richiesta selezionata,
     * richiedendo obbligatoriamente la compilazione del campo motivazione prima di procedere.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleRifiuta(ActionEvent event) {
        RichiestaGestioneDTO sel = richiesteTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una richiesta dalla tabella."); return; }
        String motivazione = motivazioneField != null ? motivazioneField.getText().trim() : "";
        if (motivazione.isEmpty()) { mostraInfo("Inserisci una motivazione prima di rifiutare."); return; }
        try {
            richiesteService.rifiutaRichiesta(sel.getIdRichiesta(), motivazione);
            caricaRichieste();
            mostraInfo("Richiesta rifiutata.");
        } catch (DatabaseException | RemoteException e) { mostraErrore(e.getMessage()); }
    }

    /**
     * Restituisce id reparto corrente.
     * @return id reparto corrente
     */
    private int getIdRepartoCorrente() {
        try {
            if (getUtenteCorrente() == null) return 0;
            Reparto r = repartoService.getRepartoCapo(getUtenteCorrente().getIdOperatore());
            return r != null ? r.getId() : 0;
        } catch (DatabaseException | RemoteException e) { return 0; }
    }

    // deleghe backward-compat
    /**
     * Recupero le richieste in attesa per il reparto indicato delegando al service RMI.
     *
     * @param idReparto identificativo del reparto di cui caricare le richieste
     * @return lista di {@link RichiestaGestioneDTO} in attesa per il reparto
     * @throws DatabaseException in caso di errore di accesso ai dati o errore remoto RMI
     */
    public List<RichiestaGestioneDTO> caricaRichiesteInAttesa(int idReparto) throws DatabaseException {
        try {
            return richiesteService.getRichiesteInAttesaReparto(idReparto);
        } catch (RemoteException e) {
            throw new DatabaseException("Errore remoto caricando richieste in attesa", e);
        }
    }
    /**
     * Approvo la richiesta con l'identificativo fornito delegando al service RMI.
     *
     * @param idRichiesta identificativo della richiesta da approvare
     * @throws DatabaseException in caso di errore di accesso ai dati o errore remoto RMI
     */
    public void approva(int idRichiesta) throws DatabaseException {
        try {
            richiesteService.approvaRichiesta(idRichiesta);
        } catch (RemoteException e) {
            throw new DatabaseException("Errore remoto approvando richiesta", e);
        }
    }
    /**
     * Rifiuto la richiesta con l'identificativo fornito con la motivazione specificata.
     *
     * @param idRichiesta identificativo della richiesta da rifiutare
     * @param mot         testo della motivazione del rifiuto
     * @throws DatabaseException in caso di errore di accesso ai dati o errore remoto RMI
     */
    public void rifiuta(int idRichiesta, String mot) throws DatabaseException {
        try {
            richiesteService.rifiutaRichiesta(idRichiesta, mot);
        } catch (RemoteException e) {
            throw new DatabaseException("Errore remoto rifiutando richiesta", e);
        }
    }
    /**
     * Approvo lo scambio turno accettando la proposta come destinatario tramite il service RMI.
     *
     * @param idRichiesta identificativo della richiesta di scambio da approvare
     * @throws DatabaseException in caso di errore di accesso ai dati o errore remoto RMI
     */
    public void approvaScambio(int idRichiesta) throws DatabaseException {
        try {
            richiesteService.accettaScambioDestinatario(idRichiesta);
        } catch (RemoteException e) {
            throw new DatabaseException("Errore remoto approvando scambio", e);
        }
    }
}
