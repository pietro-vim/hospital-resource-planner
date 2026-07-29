package it.unipmn.hrp.controller.hr;

import java.time.LocalDate;
import java.rmi.RemoteException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.ContrattoDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.impl.ContrattoDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Contratto;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Controller HR per la gestione anagrafica del personale sanitario.
 * Permetto di registrare nuovi operatori, modificare i loro dati anagrafici e contrattuali,
 * assegnare o cambiare il reparto di appartenenza ed eliminare le anagrafiche non più attive.
 * Mi appoggio a {@link it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService} via RMI
 * e utilizzo direttamente {@link it.unipmn.hrp.dao.impl.RepartoDAOImpl} per popolare le combo.
 *
 * @author Pietro Mezzatesta
 */
public class GestionePersonaleController extends HRBaseController {

    private static final Logger log = LoggerFactory.getLogger(GestionePersonaleController.class);

    private IGestioneAnagraficaService anagraficaService;
    private final RepartoDAO repartoDAO = new RepartoDAOImpl();
    private final ContrattoDAO contrattoDAO = new ContrattoDAOImpl();
    private final Map<Integer, String> repartoNomi = new HashMap<>();

    /**
     * Operatore Dialog Result.
     * @param operatore operatore
     * @param dataFineContratto data fine contratto
     * @param oreSettimanali ore settimanali
     * @return operatore dialog result
     */
    private record OperatoreDialogResult(Operatore operatore, LocalDate dataFineContratto, int oreSettimanali) {}

    @FXML private TextField                          searchField;
    @FXML private TableView<Operatore>               operatoriTable;
    @FXML private TableColumn<Operatore, String>     colMatricola;
    @FXML private TableColumn<Operatore, String>     colNome;
    @FXML private TableColumn<Operatore, String>     colCognome;
    @FXML private TableColumn<Operatore, String>     colCF;
    @FXML private TableColumn<Operatore, String>     colReparto;
    @FXML private TableColumn<Operatore, String>     colContratto;

    private final ObservableList<Operatore> datiOperatori = FXCollections.observableArrayList();

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            anagraficaService = ServiceLocator.getGestioneAnagraficaService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio anagrafica: " + e.getMessage());
            return;
        }
        try {
            for (Reparto r : repartoDAO.findAll()) repartoNomi.put(r.getId(), r.getNome());
        } catch (DatabaseException e) { /* use IDs as fallback */ }
        colMatricola.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMatricola()));
        colNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colCognome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCognome()));
        colCF.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodiceFiscale()));
        colReparto.setCellValueFactory(d -> new SimpleStringProperty(
                repartoNomi.getOrDefault(d.getValue().getIdReparto(), String.valueOf(d.getValue().getIdReparto()))));
        colContratto.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipoContratto() != null ? d.getValue().getTipoContratto().name() : ""));
        operatoriTable.setItems(datiOperatori);
        caricaTutti();
    }

    /**
     * Carica tutti.
     */
    private void caricaTutti() {
        try {
            datiOperatori.setAll(anagraficaService.getTuttiOperatori());
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento operatori: " + e.getMessage());
        }
    }

    /**
     * Gestisce cerca.
     * @param event event
     */
    @FXML
    public void handleCerca(ActionEvent event) {
        String filtro = searchField.getText().trim().toLowerCase();
        if (filtro.isEmpty()) { caricaTutti(); return; }
        try {
            List<Operatore> tutti = anagraficaService.getTuttiOperatori();
            datiOperatori.setAll(tutti.stream()
                    .filter(o -> o.getNomeCompleto().toLowerCase().contains(filtro)
                              || (o.getMatricola() != null && o.getMatricola().toLowerCase().contains(filtro)))
                    .collect(Collectors.toList()));
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore(e.getMessage());
        }
    }

    /**
     * Gestisce apri account.
     * @param event event
     */
    @FXML
    public void handleApriAccount(ActionEvent event) {
        Operatore sel = operatoriTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un operatore."); return; }
        // Mostra una finestra di sola lettura con i dettagli dell'operatore
        mostraDettagliOperatore(sel);
    }

    /**
     * Mostra dettagli operatore.
     * @param op op
     */
    private void mostraDettagliOperatore(Operatore op) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Dettagli operatore");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK);
        styleDialog(dialog);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(8);
        grid.add(new Label("Nome:"), 0, 0); grid.add(new Label(op.getNome()), 1, 0);
        grid.add(new Label("Cognome:"), 0, 1); grid.add(new Label(op.getCognome()), 1, 1);
        grid.add(new Label("Codice Fiscale:"), 0, 2); grid.add(new Label(op.getCodiceFiscale()), 1, 2);
        grid.add(new Label("Matricola:"), 0, 3); grid.add(new Label(op.getMatricola()), 1, 3);
        grid.add(new Label("Email:"), 0, 4); grid.add(new Label(op.getEmail() != null ? op.getEmail() : ""), 1, 4);
        grid.add(new Label("Telefono:"), 0, 5); grid.add(new Label(op.getTelefono() != null ? op.getTelefono() : ""), 1, 5);
        // reparto
        try {
            Optional<Reparto> r = repartoDAO.findById(op.getIdReparto());
            grid.add(new Label("Reparto:"), 0, 6); grid.add(new Label(r.map(Reparto::getNome).orElse("N/D")), 1, 6);
        } catch (DatabaseException ignored) { grid.add(new Label("Reparto:"), 0, 6); grid.add(new Label("N/D"), 1, 6); }
        // contratto
        try {
            Contratto contratto = contrattoDAO.findContattoAttivo(op.getId()).orElse(null);
            grid.add(new Label("Contratto:"), 0, 7); grid.add(new Label(contratto != null ? contratto.getTipo().name() : "N/D"), 1, 7);
            grid.add(new Label("Ore settimanali:"), 0, 8); grid.add(new Label(contratto != null ? String.valueOf(contratto.getOreSettimanali()) : "N/D"), 1, 8);
            grid.add(new Label("Data assunzione:"), 0, 9); grid.add(new Label(op.getDataAssunzione() != null ? op.getDataAssunzione().toString() : ""), 1, 9);
        } catch (DatabaseException ignored) {
            grid.add(new Label("Contratto:"), 0, 7); grid.add(new Label("N/D"), 1, 7);
        }
        // ruolo (se presente)
        try {
            var utenteDAO = new it.unipmn.hrp.dao.impl.UtenteDAOImpl();
            var u = utenteDAO.findByIdOperatore(op.getId());
            String ruolo = u.isPresent() ? u.get().getRuolo().name() : "OPERATORE_SANITARIO";
            grid.add(new Label("Ruolo:"), 0, 10); grid.add(new Label(ruolo), 1, 10);
        } catch (Exception ignored) { grid.add(new Label("Ruolo:"), 0, 10); grid.add(new Label("N/D"), 1, 10); }

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait();
    }

    /**
     * Gestisce nuovo.
     * @param event event
     */
    @FXML
    public void handleNuovo(ActionEvent event) {
        mostraDialogOperatore(null).ifPresent(result -> {
            try { anagraficaService.registraOperatore(result.operatore()); caricaTutti(); }
            catch (DatabaseException | java.rmi.RemoteException | IllegalArgumentException e) { mostraErrore(e.getMessage()); return; }

            try {
                Operatore appenaInserito = trovaPerMatricola(result.operatore().getMatricola());
                if (appenaInserito != null) {
                    salvaContratto(aggiustaPerId( result, appenaInserito.getId() ));
                }
                caricaTutti();
            } catch (DatabaseException e) {
                mostraErrore("Operatore creato, ma errore salvataggio contratto: " + e.getMessage());
            }
        });
    }

    /**
     * Gestisce modifica.
     * @param event event
     */
    @FXML
    public void handleModifica(ActionEvent event) {
        Operatore sel = operatoriTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un operatore dalla tabella."); return; }
        mostraDialogOperatore(sel).ifPresent(result -> {
            try {
                Operatore opModificato = result.operatore();
                log.debug("handleModifica - Prima: id={} idReparto={}", sel.getId(), sel.getIdReparto());
                log.debug("handleModifica - Dopo: id={} idReparto={}", opModificato.getId(), opModificato.getIdReparto());
                anagraficaService.modificaOperatore(opModificato);
                salvaContratto(result);
                caricaTutti();
                mostraInfo("Operatore modificato con successo.");
            } catch (DatabaseException | java.rmi.RemoteException | IllegalArgumentException e) {
                mostraErrore(e.getMessage());
            }
        });
    }

    /**
     * Gestisce elimina.
     * @param event event
     */
    @FXML
    public void handleElimina(ActionEvent event) {
        Operatore sel = operatoriTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un operatore dalla tabella."); return; }
        Alert conf = new Alert(Alert.AlertType.CONFIRMATION,
                "Eliminare " + sel.getNomeCompleto() + "?", ButtonType.OK, ButtonType.CANCEL);
        conf.setTitle("Conferma eliminazione");
        styleAlert(conf);
        conf.showAndWait().filter(r -> r == ButtonType.OK).ifPresent(r -> {
            try { anagraficaService.eliminaOperatore(sel.getId()); caricaTutti(); }
            catch (DatabaseException | java.rmi.RemoteException e) { mostraErrore(e.getMessage()); }
        });
    }

    /**
     * Mostra dialog operatore.
     * @param esistente esistente
     * @return mostra dialog operatore
     */
    private Optional<OperatoreDialogResult> mostraDialogOperatore(Operatore esistente) {
        // Load reparti for the combo box
        List<Reparto> reparti = java.util.Collections.emptyList();
        try { reparti = repartoDAO.findAll(); } catch (DatabaseException ignored) {}

        Contratto contrattoAttivo = null;
        if (esistente != null) {
            try {
                contrattoAttivo = contrattoDAO.findContattoAttivo(esistente.getId()).orElse(null);
            } catch (DatabaseException ignored) {}
        }

        Dialog<OperatoreDialogResult> dialog = new Dialog<>();
        dialog.setTitle(esistente == null ? "Nuovo Operatore" : "Modifica Operatore");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        styleDialog(dialog);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(8);

        TextField nomeF         = new TextField(esistente != null ? esistente.getNome() : "");
        TextField cognomeF      = new TextField(esistente != null ? esistente.getCognome() : "");
        TextField cfF           = new TextField(esistente != null ? esistente.getCodiceFiscale() : "");
        TextField matricolaF    = new TextField(esistente != null ? esistente.getMatricola() : "");
        ComboBox<Reparto> repartoBox = new ComboBox<>(FXCollections.observableArrayList(reparti));
        repartoBox.setConverter(new javafx.util.StringConverter<>() {
            /**
             * to String.
             * @param r r
             * @return to string
             */
            @Override public String toString(Reparto r) { return r == null ? "" : r.getNome(); }
            /**
             * from String.
             * @param s s
             * @return from string
             */
            @Override public Reparto fromString(String s) { return null; }
        });
        repartoBox.setPrefWidth(200);
        if (esistente != null) {
            reparti.stream().filter(r -> r.getId() == esistente.getIdReparto()).findFirst()
                   .ifPresent(repartoBox::setValue);
        }
        TextField emailF        = new TextField(esistente != null && esistente.getEmail() != null ? esistente.getEmail() : "");
        TextField telefonoF     = new TextField(esistente != null && esistente.getTelefono() != null ? esistente.getTelefono() : "");
        DatePicker dataNascitaDP = new DatePicker(esistente != null ? esistente.getDataNascita() : null);
        DatePicker dataAssunzDP  = new DatePicker(esistente != null && esistente.getDataAssunzione() != null
            ? esistente.getDataAssunzione() : LocalDate.now());
        ComboBox<TipoContratto> contrattoBox = new ComboBox<>();
        contrattoBox.getItems().addAll(TipoContratto.values());
        contrattoBox.setValue(esistente != null && esistente.getTipoContratto() != null
                ? esistente.getTipoContratto() : TipoContratto.TEMPO_INDETERMINATO);
        DatePicker dataFineContrattoDP = new DatePicker(contrattoAttivo != null ? contrattoAttivo.getDataFine() : null);
        TextField oreSettimanaliF = new TextField(String.valueOf(
            contrattoAttivo != null && contrattoAttivo.getOreSettimanali() > 0
                ? contrattoAttivo.getOreSettimanali()
                : defaultOre(contrattoBox.getValue())));
        oreSettimanaliF.setPromptText("Ore settimanali");
        aggiornaVisibilitaDataFine(contrattoBox, dataFineContrattoDP);
        contrattoBox.valueProperty().addListener((obs, oldV, newV) -> {
            aggiornaVisibilitaDataFine(contrattoBox, dataFineContrattoDP);
            if (newV != TipoContratto.PART_TIME && oreSettimanaliF.getText().isBlank()) {
            oreSettimanaliF.setText(String.valueOf(defaultOre(newV)));
            }
        });

        nomeF.setPromptText("Nome");               cognomeF.setPromptText("Cognome");
        cfF.setPromptText("Cod. Fiscale");          matricolaF.setPromptText("Matricola");
        emailF.setPromptText("Email");
        telefonoF.setPromptText("Telefono");

        grid.add(new Label("Nome:"),           0, 0); grid.add(nomeF,        1, 0);
        grid.add(new Label("Cognome:"),        0, 1); grid.add(cognomeF,     1, 1);
        grid.add(new Label("Cod. Fiscale:"),   0, 2); grid.add(cfF,          1, 2);
        grid.add(new Label("Matricola:"),      0, 3); grid.add(matricolaF,   1, 3);
        grid.add(new Label("Reparto:"),        0, 4); grid.add(repartoBox,   1, 4);
        grid.add(new Label("Email:"),          0, 5); grid.add(emailF,       1, 5);
        grid.add(new Label("Telefono:"),       0, 6); grid.add(telefonoF,    1, 6);
        grid.add(new Label("Data Nascita:"),   0, 7); grid.add(dataNascitaDP, 1, 7);
        grid.add(new Label("Data Assunzione:"),0, 8); grid.add(dataAssunzDP,  1, 8);
        grid.add(new Label("Contratto:"),      0, 9); grid.add(contrattoBox, 1, 9);
        grid.add(new Label("Fine Contratto:"), 0,10); grid.add(dataFineContrattoDP, 1,10);
        grid.add(new Label("Ore/sett.:"),      0,11); grid.add(oreSettimanaliF, 1,11);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            // Crea sempre una NUOVA istanza per evitare di modificare l'operatore esistente se validazioni falliscono
            Operatore op = new Operatore();
            if (esistente != null) {
                op.setId(esistente.getId());
            }
            // Assegna i valori dai field al nuovo operatore
            op.setNome(nomeF.getText().trim());
            op.setCognome(cognomeF.getText().trim());
            op.setCodiceFiscale(cfF.getText().trim().toUpperCase());
            op.setMatricola(matricolaF.getText().trim().toUpperCase());
            op.setEmail(emailF.getText().trim());
            op.setTelefono(telefonoF.getText().trim());
            op.setTipoContratto(contrattoBox.getValue());
            if (repartoBox.getValue() != null) op.setIdReparto(repartoBox.getValue().getId());

            op.setDataNascita(dataNascitaDP.getValue());
            op.setDataAssunzione(dataAssunzDP.getValue() != null ? dataAssunzDP.getValue() : LocalDate.now());

            // VALIDAZIONI: ora valida il nuovo operatore
            if (op.getDataNascita() != null && op.getDataNascita().isAfter(LocalDate.now())) {
                mostraErrore("La data di nascita non può essere successiva a oggi.");
                return null;
            }
            if (op.getDataNascita() != null && op.getDataNascita().isAfter(LocalDate.now().minusYears(16))) {
                mostraErrore("L'operatore deve avere almeno 16 anni di età.");
                return null;
            }
            if (op.getDataAssunzione() != null && op.getDataAssunzione().isAfter(LocalDate.now())) {
                mostraErrore("La data di assunzione non può essere successiva a oggi.");
                return null;
            }

            LocalDate dataFine = dataFineContrattoDP.getValue();
            if (richiedeDataFine(op.getTipoContratto()) && dataFine == null) {
                mostraErrore("Per il tipo di contratto selezionato è obbligatoria la data fine.");
                return null;
            }
            if (dataFine != null && op.getDataAssunzione() != null && dataFine.isBefore(op.getDataAssunzione())) {
                mostraErrore("La data fine contratto non può precedere la data di assunzione.");
                return null;
            }
            if (dataFine != null && richiedeDataFine(op.getTipoContratto()) && dataFine.isBefore(LocalDate.now())) {
                mostraErrore("La data di fine contratto deve essere successiva a oggi.");
                return null;
            }

            int oreSettimanali = defaultOre(op.getTipoContratto());
            if (!oreSettimanaliF.getText().isBlank()) {
                try {
                    oreSettimanali = Integer.parseInt(oreSettimanaliF.getText().trim());
                } catch (NumberFormatException ex) {
                    mostraErrore("Ore settimanali non valide.");
                    return null;
                }
            }
            if (oreSettimanali <= 0) {
                mostraErrore("Le ore settimanali devono essere maggiori di zero.");
                return null;
            }

            // Se tutte le validazioni passano, ritorna il nuovo operatore con i dati del dialog
            return new OperatoreDialogResult(op, dataFine, oreSettimanali);
        });
        return dialog.showAndWait();
    }

    /**
     * aggiusta Per Id.
     * @param source source
     * @param idOperatore id operatore
     * @return aggiusta per id
     */
    private OperatoreDialogResult aggiustaPerId(OperatoreDialogResult source, int idOperatore) {
        source.operatore().setId(idOperatore);
        return source;
    }

    /**
     * trova Per Matricola.
     * @param matricola matricola
     * @return rova per matricola
     */
    private Operatore trovaPerMatricola(String matricola) throws DatabaseException {
        if (matricola == null || matricola.isBlank()) {
            return null;
        }
        try {
            return anagraficaService.getTuttiOperatori().stream()
                    .filter(o -> matricola.equalsIgnoreCase(o.getMatricola()))
                    .findFirst()
                    .orElse(null);
        } catch (java.rmi.RemoteException e) {
            throw new DatabaseException(e.getMessage());
        }
    }

    /**
     * salva Contratto.
     * @param result result
     */
    private void salvaContratto(OperatoreDialogResult result) throws DatabaseException {
        Operatore op = result.operatore();
        if (op == null || op.getId() <= 0) {
            return;
        }

        Contratto contratto = contrattoDAO.findContattoAttivo(op.getId()).orElse(null);
        if (contratto == null) {
            contratto = new Contratto();
            contratto.setIdOperatore(op.getId());
            contratto.setDataInizio(op.getDataAssunzione());
        }
        contratto.setTipo(op.getTipoContratto());
        contratto.setDataFine(result.dataFineContratto());
        contratto.setOreSettimanali(result.oreSettimanali());

        // Validazione: data fine deve essere futura per contratti con termine
        if (result.dataFineContratto() != null && result.dataFineContratto().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La data di fine contratto deve essere successiva a oggi.");
        }

        if (contratto.getId() > 0) {
            contrattoDAO.update(contratto);
        } else {
            contrattoDAO.save(contratto);
        }
    }

    /**
     * Aggiorna visibilita data fine.
     * @param contrattoBox contratto box
     * @param dataFineContrattoDP data fine contratto dp
     */
    private void aggiornaVisibilitaDataFine(ComboBox<TipoContratto> contrattoBox, DatePicker dataFineContrattoDP) {
        boolean obbligatoria = richiedeDataFine(contrattoBox.getValue());
        dataFineContrattoDP.setDisable(!obbligatoria);
        if (!obbligatoria) {
            dataFineContrattoDP.setValue(null);
        }
    }

    /**
     * richiede Data Fine.
     * @param tipo tipo
     * @return richiede data fine
     */
    private boolean richiedeDataFine(TipoContratto tipo) {
        return tipo == TipoContratto.TEMPO_DETERMINATO
                || tipo == TipoContratto.PART_TIME
                || tipo == TipoContratto.INTERINALE;
    }

    /**
     * default Ore.
     * @param tipo tipo
     * @return efault ore
     */
    private int defaultOre(TipoContratto tipo) {
        return tipo == TipoContratto.PART_TIME ? 24 : 36;
    }

    // deleghe backward-compat
    /**
     * Restituisce tutti operatori.
     * @return tutti operatori
     */
    public List<Operatore> getTuttiOperatori() throws DatabaseException, RemoteException { return anagraficaService.getTuttiOperatori(); }
    /**
     * Restituisce operatore.
     * @param id id
     * @return operatore
     */
    public Optional<Operatore> getOperatore(int id) throws DatabaseException, RemoteException { return anagraficaService.getOperatore(id); }
    /**
     * Registra.
     * @param op op
     */
    public void registra(Operatore op) throws DatabaseException, RemoteException { anagraficaService.registraOperatore(op); }
    /**
     * Modifica.
     * @param op op
     */
    public void modifica(Operatore op) throws DatabaseException, RemoteException { anagraficaService.modificaOperatore(op); }
    /**
     * Elimina.
     * @param id id
     */
    public void elimina(int id) throws DatabaseException, RemoteException { anagraficaService.eliminaOperatore(id); }
}
