package it.unipmn.hrp.controller.personale;

import it.unipmn.hrp.dao.impl.PreferenzaTurnoDAOImpl;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.PreferenzaTurno;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/**
 * Gestisco la schermata delle preferenze di turno, accessibile al ruolo PERSONALE_SANITARIO.
 * Permetto all'operatore in sessione di indicare le proprie preferenze per giorno della settimana,
 * tipo di turno e peso, in modo che il pianificatore possa tenerne conto nella costruzione
 * del piano turni. Interagisco direttamente con {@link PreferenzaTurnoDAOImpl} per
 * il salvataggio, la rimozione singola e la cancellazione massiva delle preferenze.
 *
 * @author Pietro Mezzatesta
 */
public class PreferenzeTurniController extends PersonaleBaseController {

    private final PreferenzaTurnoDAOImpl prefDAO = new PreferenzaTurnoDAOImpl();

    @FXML private ComboBox<String>                    giornoCombo;
    @FXML private ComboBox<TipoTurno>                 tipoTurnoCombo;
    @FXML private Spinner<Integer>                    pesoSpinner;
    @FXML private TableView<PreferenzaTurno>          prefsTable;
    @FXML private TableColumn<PreferenzaTurno, String> colGiorno;
    @FXML private TableColumn<PreferenzaTurno, String> colTipoTurno;
    @FXML private TableColumn<PreferenzaTurno, String> colPeso;

    private final ObservableList<PreferenzaTurno> dati = FXCollections.observableArrayList();

    private static final List<String> GIORNI = List.of(
            "Lunedì", "Martedì", "Mercoledì", "Giovedì", "Venerdì", "Sabato", "Domenica");

    /**
     * Inizializzo il controller popolando i combo box di giorno e tipo turno,
     * configurando le colonne della tabella e caricando le preferenze esistenti.
     */
    @FXML
    public void initialize() {
        giornoCombo.setItems(FXCollections.observableArrayList(GIORNI));
        tipoTurnoCombo.setItems(FXCollections.observableArrayList(TipoTurno.values()));

        colGiorno.setCellValueFactory(d -> {
            int g = d.getValue().getGiornoSettimana();
            String nome = (g >= 1 && g <= 7) ? GIORNI.get(g - 1) : String.valueOf(g);
            return new SimpleStringProperty(nome);
        });
        colTipoTurno.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipoTurno() != null
                        ? d.getValue().getTipoTurno().name() : ""));
        colPeso.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getPeso())));
        prefsTable.setItems(dati);

        caricaPreferenze();
    }

    /**
     * Restituisco l'identificatore dell'operatore associato all'utente attualmente in sessione.
     *
     * @return id dell'operatore corrente, oppure -1 se nessun utente è in sessione
     */
    private int getIdOperatoreCorrente() {
        var u = sessionManager.getUtenteCorrente();
        return u != null ? u.getIdOperatore() : -1;
    }

    /**
     * Carico dal database le preferenze di turno dell'operatore in sessione
     * e aggiorno la lista osservabile della tabella.
     */
    private void caricaPreferenze() {
        int idOp = getIdOperatoreCorrente();
        if (idOp <= 0) return;
        try {
            dati.setAll(prefDAO.findByOperatore(idOp));
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento preferenze: " + e.getMessage());
        }
    }

    /**
     * Salvo una nuova preferenza di turno per l'operatore in sessione con giorno, tipo e peso selezionati.
     *
     * @param event evento JavaFX generato dal pulsante "Aggiungi"
     */
    @FXML
    public void handleAggiungi(ActionEvent event) {
        String giorno = giornoCombo.getValue();
        TipoTurno tipo = tipoTurnoCombo.getValue();
        if (giorno == null || tipo == null) { mostraInfo("Seleziona giorno e tipo turno."); return; }
        int idOp = getIdOperatoreCorrente();
        if (idOp <= 0) { mostraInfo("Utente non identificato."); return; }
        int giornoNum = GIORNI.indexOf(giorno) + 1;
        int peso = pesoSpinner.getValue();
        PreferenzaTurno pref = new PreferenzaTurno(idOp, giornoNum, tipo);
        pref.setPeso(peso);
        try {
            prefDAO.save(pref);
            caricaPreferenze();
        } catch (DatabaseException e) {
            mostraErrore("Errore salvataggio preferenza: " + e.getMessage());
        }
    }

    /**
     * Elimino la preferenza di turno selezionata nella tabella dall'elenco dell'operatore.
     *
     * @param event evento JavaFX generato dal pulsante "Rimuovi"
     */
    @FXML
    public void handleRimuovi(ActionEvent event) {
        PreferenzaTurno sel = prefsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una preferenza da rimuovere."); return; }
        try {
            prefDAO.delete(sel.getId());
            caricaPreferenze();
        } catch (DatabaseException e) {
            mostraErrore("Errore eliminazione preferenza: " + e.getMessage());
        }
    }

    /**
     * Elimino tutte le preferenze di turno dell'operatore in sessione svuotando
     * completamente la tabella e il relativo record nel database.
     *
     * @param event evento JavaFX generato dal pulsante "Rimuovi Tutte"
     */
    @FXML
    public void handleRimuoviTutte(ActionEvent event) {
        int idOp = getIdOperatoreCorrente();
        if (idOp <= 0) return;
        try {
            prefDAO.deleteByOperatore(idOp);
            dati.clear();
        } catch (DatabaseException e) {
            mostraErrore("Errore rimozione preferenze: " + e.getMessage());
        }
    }
}
