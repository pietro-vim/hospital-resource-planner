package it.unipmn.hrp.controller.personale;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

/**
 * Gestisco la schermata di richiesta ferie per il ruolo PERSONALE_SANITARIO.
 * Permetto all'operatore di selezionare un intervallo di date e inviare una richiesta ferie,
 * verificando preventivamente che i giorni rimanenti siano sufficienti e che non esistano
 * sovrapposizioni con le ferie di colleghi dello stesso reparto. Mostro lo storico delle
 * richieste inviate e interagisco con {@link IGestioneRichiesteService} per la creazione,
 * il recupero e la descrizione delle richieste.
 *
 * @author Ossama Boulakhdar
 */
public class RichiesteFerieController extends PersonaleBaseController {

    private IGestioneRichiesteService richiesteService;

    @FXML private DatePicker dataInizioPicker;
    @FXML private DatePicker dataFinePicker;
    @FXML private TextArea noteArea;
    @FXML private TableView<Richiesta> storicoTable;
    @FXML private TableColumn<Richiesta, String> colInizio;
    @FXML private TableColumn<Richiesta, String> colFine;
    @FXML private TableColumn<Richiesta, String> colGiorni;
    @FXML private TableColumn<Richiesta, String> colDescrizione;
    @FXML private TableColumn<Richiesta, String> colStato;

    private final ObservableList<Richiesta> datiStorico = FXCollections.observableArrayList();

    /**
     * Inizializzo il controller recuperando il servizio richieste, configurando le colonne
     * della tabella storico e caricando le richieste ferie già inviate dall'operatore.
     */
    @FXML
    public void initialize() {
        try {
            richiesteService = ServiceLocator.getGestioneRichiesteService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio richieste: " + e.getMessage());
            return;
        }
        colInizio.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaFerie rf) {
                return new SimpleStringProperty(rf.getDataInizio() != null ? rf.getDataInizio().toString() : "");
            }
            return new SimpleStringProperty("");
        });
        colFine.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaFerie rf) {
                return new SimpleStringProperty(rf.getDataFine() != null ? rf.getDataFine().toString() : "");
            }
            return new SimpleStringProperty("");
        });
        colGiorni.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaFerie rf) {
                return new SimpleStringProperty(String.valueOf(rf.getGiorni()));
            }
            return new SimpleStringProperty("");
        });
        // FIX: aggiunto return nel ramo catch per risolvere "missing return value"
        colDescrizione.setCellValueFactory(d -> {
            if (d.getValue() instanceof RichiestaFerie rf) {
                try {
                    return new SimpleStringProperty(richiesteService.getDescrizioneRichiesta(rf));
                } catch (DatabaseException | java.rmi.RemoteException ex) {
                    System.getLogger(RichiesteFerieController.class.getName())
                        .log(System.Logger.Level.ERROR, (String) null, ex);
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

    /**
     * Creo e invio una richiesta ferie per l'operatore indicato con il periodo e le note specificati.
     *
     * @param idOperatore identificatore dell'operatore che invia la richiesta
     * @param inizio data di inizio del periodo di ferie
     * @param fine data di fine del periodo di ferie
     * @param note testo libero opzionale di motivazione
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI con il servizio
     */
    public void richiestiFerie(int idOperatore, LocalDate inizio, LocalDate fine, String note)
            throws DatabaseException, java.rmi.RemoteException {
        RichiestaFerie r = new RichiestaFerie(0, idOperatore, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, note, inizio, fine);
        richiesteService.creaRichiestaFerie(r);
    }

    /**
     * Restituisco l'elenco di tutte le richieste inviate dall'operatore indicato.
     *
     * @param idOperatore identificatore dell'operatore di cui recuperare lo storico
     * @return lista di richieste dell'operatore in ordine cronologico
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI con il servizio
     */
    public List<Richiesta> storicoRichieste(int idOperatore) throws DatabaseException, java.rmi.RemoteException {
        return richiesteService.getRichiesteOperatore(idOperatore);
    }

    /**
     * Valido le date selezionate, verifico la disponibilità di giorni ferie e l'assenza di
     * sovrapposizioni con colleghi, poi invio la richiesta ferie al servizio.
     *
     * @param event evento JavaFX generato dal pulsante "Invia"
     */
    @FXML
    public void handleInvia(ActionEvent event) {
        if (getUtenteCorrente() == null) return;
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine = dataFinePicker.getValue();
        if (inizio == null || fine == null) {
            mostraInfo("Seleziona le date di inizio e fine.");
            return;
        }
        if (fine.isBefore(inizio)) {
            mostraInfo("La data fine deve essere uguale o successiva all'inizio.");
            return;
        }
        int idOp = getUtenteCorrente().getIdOperatore();
        long giorniRichiesti = fine.toEpochDay() - inizio.toEpochDay() + 1;
        try {
            int rimanenti = richiesteService.getGiorniFerieRimanenti(idOp, inizio.getYear());
            if (giorniRichiesti > rimanenti) {
                mostraInfo("Richiesta non inoltrata, giorni di ferie rimasti: " + rimanenti);
                return;
            }
            if (richiesteService.hasFerieCollegaSovrapposte(idOp, inizio, fine)) {
                mostraInfo("Esiste già una richiesta di ferie per questo periodo nel reparto.");
                return;
            }
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore verifica ferie: " + e.getMessage());
            return;
        }
        String note = noteArea != null ? noteArea.getText().trim() : "";
        try {
            RichiestaFerie r = new RichiestaFerie(
                    0,
                    getUtenteCorrente().getIdOperatore(),
                    LocalDate.now(),
                    StatoRichiesta.IN_ATTESA,
                    note,
                    inizio,
                    fine);
            richiesteService.creaRichiestaFerie(r);
            mostraInfo("Richiesta ferie inviata.");
            dataInizioPicker.setValue(null);
            dataFinePicker.setValue(null);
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
                            .filter(r -> r instanceof RichiestaFerie)
                            .toList());
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento storico: " + e.getMessage());
        }
    }
}