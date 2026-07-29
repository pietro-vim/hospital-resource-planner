package it.unipmn.hrp.controller.personale;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Controller del personale sanitario per la proposta e l'accettazione di scambi di turno.
 * Permetto all'operatore di selezionare un proprio turno e proporre uno scambio con un collega,
 * e di accettare o rifiutare le proposte ricevute. Uso direttamente
 * {@link it.unipmn.hrp.dao.impl.TurnoDAOImpl} per caricare i turni disponibili
 * e {@link it.unipmn.hrp.service.interfaces.IGestioneRichiesteService} per le operazioni di scambio.
 *
 * @author Ossama Boulakhdar
 */
public class ScambioTurniController extends PersonaleBaseController {

    private static final Logger log = LoggerFactory.getLogger(ScambioTurniController.class);

    private IGestioneRichiesteService richiesteService;
    private final TurnoDAO turnoDAO = new TurnoDAOImpl();
    private final OperatoreDAO operatoreDAO = new OperatoreDAOImpl();

    @FXML private ComboBox<Turno> turnoProponenteCombo;
    @FXML private ComboBox<Operatore> operatoreDestinatarioCombo;
    @FXML private ComboBox<Turno> turnoDesideratoCombo;
    @FXML private TextField noteField;

    @FXML private TableView<RichiestaScambio> scambiRicevutiTable;
    @FXML private TableColumn<RichiestaScambio, String> colProponente;
    @FXML private TableColumn<RichiestaScambio, String> colTuoTurno;
    @FXML private TableColumn<RichiestaScambio, String> colSuoTurno;
    @FXML private TableColumn<RichiestaScambio, String> colStato;

    private final ObservableList<RichiestaScambio> datiScambiRicevuti = FXCollections.observableArrayList();
    private final Map<Integer, Operatore> operatoriById = new HashMap<>();
    private final Map<Integer, Turno> turniById = new HashMap<>();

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
        setupConverters();
        setupTable();
        caricaDatiIniziali();
    }

    /**
     * Propone uno scambio di turno con un altro operatore.
     * @param idOperatoreProponente   id di chi propone lo scambio
     * @param idTurnoProponente       id del turno che si vuole cedere
     * @param idOperatoreDesiderato   id del collega con cui si vuole scambiare
     * @param idTurnoDesiderato       id del turno del collega
     * @param note                    motivazione
     */
    public void proponiScambio(int idOperatoreProponente, int idTurnoProponente,
                               int idOperatoreDesiderato, int idTurnoDesiderato,
                               String note) throws DatabaseException, java.rmi.RemoteException {
        RichiestaScambio r = new RichiestaScambio(
                0, idOperatoreProponente, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, note,
                idTurnoProponente, idTurnoDesiderato,
                idOperatoreDesiderato);
        richiesteService.creaRichiestaScambio(r);
    }

    /** Accetta uno scambio turno proposto da un collega. */
    public void accettaScambio(int idRichiesta) throws DatabaseException, java.rmi.RemoteException {
        richiesteService.accettaScambioDestinatario(idRichiesta);
    }

    /** Rifiuta uno scambio turno proposto da un collega. */
    public void rifiutaScambio(int idRichiesta) throws DatabaseException, java.rmi.RemoteException {
        richiesteService.rifiutaScambioDestinatario(idRichiesta);
    }

    /**
     * Gestisce proponi.
     * @param event event
     */
    @FXML
    public void handleProponi(ActionEvent event) {
        if (getUtenteCorrente() == null) return;
        Turno mioTurno = turnoProponenteCombo.getValue();
        Operatore collega = operatoreDestinatarioCombo.getValue();
        Turno turnoCollega = turnoDesideratoCombo.getValue();
        if (mioTurno == null || collega == null || turnoCollega == null) {
            mostraInfo("Seleziona il tuo turno, un collega e il turno desiderato.");
            return;
        }
        if (collega.getId() == getUtenteCorrente().getIdOperatore()) {
            mostraInfo("Non puoi proporre uno scambio verso te stesso.");
            return;
        }
        String note = noteField != null ? noteField.getText().trim() : "";
        try {
            proponiScambio(getUtenteCorrente().getIdOperatore(), mioTurno.getId(), collega.getId(), turnoCollega.getId(), note);
            mostraInfo("Scambio proposto correttamente.");
            if (noteField != null) noteField.clear();
            ricaricaScambiRicevuti();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore proposta scambio: " + e.getMessage());
        }
    }

    /**
     * Gestisce accetta.
     * @param event event
     */
    @FXML
    public void handleAccetta(ActionEvent event) {
        RichiestaScambio sel = scambiRicevutiTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostraInfo("Seleziona uno scambio ricevuto dalla tabella.");
            return;
        }
        try {
            accettaScambio(sel.getId());
            mostraInfo("Scambio accettato.");
            ricaricaScambiRicevuti();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore accettazione scambio: " + e.getMessage());
        }
    }

    /**
     * Gestisce rifiuta.
     * @param event event
     */
    @FXML
    public void handleRifiuta(ActionEvent event) {
        RichiestaScambio sel = scambiRicevutiTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostraInfo("Seleziona uno scambio ricevuto dalla tabella.");
            return;
        }
        try {
            rifiutaScambio(sel.getId());
            mostraInfo("Scambio rifiutato.");
            ricaricaScambiRicevuti();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore rifiuto scambio: " + e.getMessage());
        }
    }

    /**
     * Configura converters.
     */
    private void setupConverters() {
        StringConverter<Turno> turnoConverter = new StringConverter<>() {
            /**
             * to String.
             * @param t t
             * @return to string
             */
            @Override public String toString(Turno t) {
                return t == null ? "" : "#" + t.getId() + " - " + t.getData() + " " + t.getTipo();
            }
            /**
             * from String.
             * @param string string
             * @return from string
             */
            @Override public Turno fromString(String string) { return null; }
        };
        turnoProponenteCombo.setConverter(turnoConverter);
        turnoDesideratoCombo.setConverter(turnoConverter);

        operatoreDestinatarioCombo.setConverter(new StringConverter<>() {
            /**
             * to String.
             * @param o o
             * @return to string
             */
            @Override public String toString(Operatore o) {
                return o == null ? "" : o.getNomeCompleto();
            }
            /**
             * from String.
             * @param string string
             * @return from string
             */
            @Override public Operatore fromString(String string) { return null; }
        });
    }

    /**
     * Configura table.
     */
    private void setupTable() {
        colProponente.setCellValueFactory(d -> new SimpleStringProperty(getNomeOperatore(d.getValue().getIdOperatore())));
        colTuoTurno.setCellValueFactory(d -> new SimpleStringProperty(getDescrizioneTurno(d.getValue().getIdTurnoDesiderato())));
        colSuoTurno.setCellValueFactory(d -> new SimpleStringProperty(getDescrizioneTurno(d.getValue().getIdTurnoProponente())));
        colStato.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        scambiRicevutiTable.setItems(datiScambiRicevuti);
    }

    /**
     * Carica dati iniziali.
     */
    private void caricaDatiIniziali() {
        if (getUtenteCorrente() == null) return;
        try {
            operatoriById.clear();
            turniById.clear();

            for (Operatore op : operatoreDAO.findAll()) {
                operatoriById.put(op.getId(), op);
            }

            for (Turno t : turnoDAO.findAll()) {
                turniById.put(t.getId(), t);
            }

            turnoProponenteCombo.setItems(FXCollections.observableArrayList(
                    turnoDAO.findByOperatore(getUtenteCorrente().getIdOperatore())));

            // Filtra colleghi: solo dello STESSO REPARTO
            int idOperatoreCorrente = getUtenteCorrente().getIdOperatore();
            Operatore operatoreCorrente = operatoreDAO.findById(idOperatoreCorrente).orElse(null);

            if (operatoreCorrente == null) {
                mostraErrore("Operatore non trovato per l'utente corrente. Contattare l'amministratore.");
                return;
            }

            ObservableList<Operatore> colleghi = FXCollections.observableArrayList(
                    operatoreDAO.findAll().stream()
                            .filter(o -> o.getId() != idOperatoreCorrente)
                            .filter(o -> o.getIdReparto() == operatoreCorrente.getIdReparto())
                            .toList());
            operatoreDestinatarioCombo.setItems(colleghi);

            operatoreDestinatarioCombo.getSelectionModel().selectedItemProperty().addListener((obs, oldOp, newOp) -> {
                if (newOp == null) {
                    turnoDesideratoCombo.getItems().clear();
                    return;
                }
                try {
                    turnoDesideratoCombo.setItems(FXCollections.observableArrayList(turnoDAO.findByOperatore(newOp.getId())));
                } catch (DatabaseException e) {
                    mostraErrore("Errore caricamento turni collega: " + e.getMessage());
                }
            });

            ricaricaScambiRicevuti();
        } catch (DatabaseException e) {
            mostraErrore("Errore inizializzazione scambi: " + e.getMessage());
        }
    }

    /**
     * ricarica Scambi Ricevuti.
     */
    private void ricaricaScambiRicevuti() {
        if (getUtenteCorrente() == null) return;
        try {
            int idOp = getUtenteCorrente().getIdOperatore();
            log.debug("Ricarica scambi ricevuti per utente sessione idOperatore={}", idOp);
            var scambi = richiesteService.getScambiRicevutiInAttesa(idOp);
            log.debug("Scambi recuperati count={}", scambi.size());
            datiScambiRicevuti.setAll(scambi);
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento scambi ricevuti: " + e.getMessage());
        }
    }

    /**
     * Restituisce nome operatore.
     * @param idOperatore id operatore
     * @return nome operatore
     */
    private String getNomeOperatore(int idOperatore) {
        Operatore op = operatoriById.get(idOperatore);
        return op != null ? op.getNomeCompleto() : "ID " + idOperatore;
    }

    /**
     * Restituisce descrizione turno.
     * @param idTurno id turno
     * @return descrizione turno
     */
    private String getDescrizioneTurno(int idTurno) {
        Turno t = turniById.get(idTurno);
        return t != null ? ("#" + t.getId() + " - " + t.getData() + " " + t.getTipo()) : ("ID " + idTurno);
    }
}

