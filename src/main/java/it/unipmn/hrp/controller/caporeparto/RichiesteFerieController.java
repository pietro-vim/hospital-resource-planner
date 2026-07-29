package it.unipmn.hrp.controller.caporeparto;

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
 * Gestisco la schermata di richiesta ferie per il ruolo CAPO_REPARTO, che permette al capo di
 * inviare richieste ferie a HR per se stesso. Mostro lo storico delle proprie richieste ferie
 * in una TableView e verifico in anticipo la disponibilità dei giorni rimanenti e la sovrapposizione
 * con ferie di colleghi tramite {@link IGestioneRichiesteService}.
 * Offro anche metodi di compatibilità backward per l'uso programmatico del controller.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class RichiesteFerieController extends CapoRepartoBaseController {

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
     * Inizializzo la schermata: ottengo il riferimento a {@link IGestioneRichiesteService} tramite RMI,
     * configuro le colonne della tabella dello storico e carico le richieste ferie dell'utente corrente.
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
     * Creo e invio una nuova richiesta ferie per l'operatore indicato tramite il service RMI.
     *
     * @param idOperatore identificativo dell'operatore richiedente
     * @param inizio      data di inizio del periodo di ferie
     * @param fine        data di fine del periodo di ferie
     * @param note        eventuali note aggiuntive alla richiesta
     * @throws DatabaseException   in caso di errore di accesso ai dati
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI
     */
    public void richiediFerie(int idOperatore, LocalDate inizio, LocalDate fine, String note)
            throws DatabaseException, java.rmi.RemoteException {
        RichiestaFerie r = new RichiestaFerie(0, idOperatore, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, note, inizio, fine);
        richiesteService.creaRichiestaFerie(r);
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
     * Gestisco il click sul pulsante Invia per validare le date selezionate, verificare
     * i giorni ferie rimanenti e l'assenza di sovrapposizioni, quindi inviare la richiesta a HR.
     *
     * @param event l'evento di azione generato dal pulsante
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
            richiediFerie(getUtenteCorrente().getIdOperatore(), inizio, fine, note);
            mostraInfo("Richiesta ferie inviata a HR.");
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