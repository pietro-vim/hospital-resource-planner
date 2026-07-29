package it.unipmn.hrp.controller.caporeparto;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RichiestaDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.util.StringConverter;

/**
 * Gestisco la schermata di richiesta scambio turno riservata al ruolo CAPO_REPARTO,
 * che permette al capo di proporre uno scambio di turno tra due operatori del proprio reparto.
 * Carico gli operatori del reparto tramite DAO e i relativi turni dinamicamente al cambio selezione.
 * Interagisco con {@link IGestioneRichiesteService} per creare le richieste di scambio e mostro
 * lo storico degli scambi nella tabella. Utilizzo {@link IRepartoService} per recuperare
 * il reparto associato al capo autenticato.
 *
 * @author Ossama Boulakhdar
 */
public class RichiesteScambioController extends CapoRepartoBaseController {

    private static final Logger log = LoggerFactory.getLogger(RichiesteScambioController.class);

    private IGestioneRichiesteService richiesteService;
    private IRepartoService repartoService;
    private final TurnoDAO turnoDAO = new TurnoDAOImpl();
    private final OperatoreDAO operatoreDAO = new OperatoreDAOImpl();
    private final RichiestaDAO richiestaDAO = new RichiestaDAOImpl();

    @FXML private ComboBox<Operatore> operatore1Combo;
    @FXML private ComboBox<Turno> turno1Combo;
    @FXML private ComboBox<Operatore> operatore2Combo;
    @FXML private ComboBox<Turno> turno2Combo;
    @FXML private TextArea noteArea;
    @FXML private TableView<RichiestaScambio> storicoTable;
    @FXML private TableColumn<RichiestaScambio, String> colOperatore1;
    @FXML private TableColumn<RichiestaScambio, String> colTurno1;
    @FXML private TableColumn<RichiestaScambio, String> colOperatore2;
    @FXML private TableColumn<RichiestaScambio, String> colTurno2;
    @FXML private TableColumn<RichiestaScambio, String> colDescrizione;
    @FXML private TableColumn<RichiestaScambio, String> colStato;

    private final ObservableList<RichiestaScambio> datiStorico = FXCollections.observableArrayList();
    private final Map<Integer, Operatore> operatoriById = new HashMap<>();
    private final Map<Integer, Turno> turniById = new HashMap<>();
    private List<Operatore> operatoriReparto;

    /**
     * Inizializzo la schermata: ottengo i riferimenti ai service tramite RMI, configuro i converter
     * per i combo box di operatori e turni, imposto le colonne della tabella storico e carico
     * gli operatori del reparto corrente.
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
        setupConverters();
        setupTable();
        caricaDatiIniziali();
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
                return t == null ? "" : t.getData() + " " + t.getTipo();
            }
            /**
             * from String.
             * @param s s
             * @return from string
             */
            @Override public Turno fromString(String s) { return null; }
        };

        StringConverter<Operatore> operatoreConverter = new StringConverter<>() {
            /**
             * to String.
             * @param o o
             * @return to string
             */
            @Override public String toString(Operatore o) {
                return o == null ? "" : o.getNome() + " " + o.getCognome();
            }
            /**
             * from String.
             * @param s s
             * @return from string
             */
            @Override public Operatore fromString(String s) { return null; }
        };

        turno1Combo.setConverter(turnoConverter);
        turno2Combo.setConverter(turnoConverter);
        operatore1Combo.setConverter(operatoreConverter);
        operatore2Combo.setConverter(operatoreConverter);

        operatore1Combo.valueProperty().addListener((obs, old, neu) -> {
            if (neu != null) caricaTurniOperatore(neu.getId(), turno1Combo);
        });
        operatore2Combo.valueProperty().addListener((obs, old, neu) -> {
            if (neu != null) caricaTurniOperatore(neu.getId(), turno2Combo);
        });
    }

    /**
     * Configura table.
     */
    private void setupTable() {
        colOperatore1.setCellValueFactory(d -> {
            RichiestaScambio rs = d.getValue();
            Operatore o = operatoriById.get(rs.getIdOperatore());
            return new SimpleStringProperty(o != null ? o.getNome() + " " + o.getCognome() : "ID " + rs.getIdOperatore());
        });
        colTurno1.setCellValueFactory(d -> {
            RichiestaScambio rs = d.getValue();
            Turno t = turniById.get(rs.getIdTurnoProponente());
            return new SimpleStringProperty(t != null ? t.getData() + " " + t.getTipo() : "ID " + rs.getIdTurnoProponente());
        });
        colOperatore2.setCellValueFactory(d -> {
            RichiestaScambio rs = d.getValue();
            Operatore o = operatoriById.get(rs.getIdOperatoreDesiderato());
            return new SimpleStringProperty(o != null ? o.getNome() + " " + o.getCognome() : "ID " + rs.getIdOperatoreDesiderato());
        });
        colTurno2.setCellValueFactory(d -> {
            RichiestaScambio rs = d.getValue();
            Turno t = turniById.get(rs.getIdTurnoDesiderato());
            return new SimpleStringProperty(t != null ? t.getData() + " " + t.getTipo() : "ID " + rs.getIdTurnoDesiderato());
        });
        // FIX: aggiunto return nel ramo catch per risolvere "missing return value"
        colDescrizione.setCellValueFactory(d -> {
            try {
                return new SimpleStringProperty(richiesteService.getDescrizioneRichiesta(d.getValue()));
            } catch (DatabaseException | java.rmi.RemoteException e) {
                log.debug("Errore caricamento descrizione richiesta", e);
                return new SimpleStringProperty("Errore caricamento descrizione");
            }
        });
        colStato.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStato() != null ? d.getValue().getStato().name() : ""));
        storicoTable.setItems(datiStorico);
    }

    /**
     * Carica dati iniziali.
     */
    private void caricaDatiIniziali() {
        try {
            int idReparto = getIdRepartoCorrente();
            operatoriReparto = operatoreDAO.findByReparto(idReparto);
            operatore1Combo.setItems(FXCollections.observableArrayList(operatoriReparto));
            operatore2Combo.setItems(FXCollections.observableArrayList(operatoriReparto));

            operatoriReparto.forEach(o -> operatoriById.put(o.getId(), o));

            caricaStorico();
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento dati: " + e.getMessage());
        }
    }

    /**
     * Carica turni operatore.
     * @param idOperatore id operatore
     * @param combo combo
     */
    private void caricaTurniOperatore(int idOperatore, ComboBox<Turno> combo) {
        try {
            List<Turno> turni = turnoDAO.findByOperatore(idOperatore);
            turni.forEach(t -> turniById.put(t.getId(), t));
            combo.setItems(FXCollections.observableArrayList(turni));
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento turni: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Invia validando la selezione di entrambi gli operatori e
     * i rispettivi turni, poi creo la richiesta di scambio tramite il service e aggiorno lo storico.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleInvia(ActionEvent event) {
        if (getUtenteCorrente() == null) return;

        Operatore op1 = operatore1Combo.getValue();
        Turno turno1 = turno1Combo.getValue();
        Operatore op2 = operatore2Combo.getValue();
        Turno turno2 = turno2Combo.getValue();

        if (op1 == null || turno1 == null || op2 == null || turno2 == null) {
            mostraInfo("Seleziona tutti i campi: operatore1, turno1, operatore2, turno2.");
            return;
        }

        if (op1.getId() == op2.getId()) {
            mostraInfo("Non puoi scambiare tra lo stesso operatore.");
            return;
        }

        String note = noteArea != null ? noteArea.getText().trim() : "";
        try {
            RichiestaScambio r = new RichiestaScambio(
                    0,
                    op1.getId(),
                    LocalDate.now(),
                    StatoRichiesta.IN_ATTESA,
                    note,
                    turno1.getId(),
                    turno2.getId(),
                    op2.getId());
            richiesteService.creaRichiestaScambio(r);
            // Diagnostic log: who proposed and who is recipient
            log.debug("Proposta scambio creata da operatoreId={} destinatarioId={}", op1.getId(), op2.getId());
            mostraInfo("Richiesta scambio inviata.");
            operatore1Combo.setValue(null);
            turno1Combo.setValue(null);
            operatore2Combo.setValue(null);
            turno2Combo.setValue(null);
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
        try {
            // Carica tutti gli scambi turno del reparto (proposizioni tra operatori)
            List<RichiestaScambio> scambi = richiestaDAO.findAll().stream()
                    .filter(r -> r instanceof RichiestaScambio)
                    .map(r -> (RichiestaScambio) r)
                    .toList();
            datiStorico.setAll(scambi);
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento storico: " + e.getMessage());
        }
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
        } catch (DatabaseException | java.rmi.RemoteException e) {
            return 0;
        }
    }
}