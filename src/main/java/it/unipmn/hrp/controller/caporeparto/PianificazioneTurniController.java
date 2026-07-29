package it.unipmn.hrp.controller.caporeparto;

import java.io.File;
import java.io.IOException;
import java.rmi.RemoteException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dao.PreferenzaTurnoDAO;
import it.unipmn.hrp.dao.impl.PreferenzaTurnoDAOImpl;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.PreferenzaTurno;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import it.unipmn.hrp.service.interfaces.IPianificazioneOttimizzataService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

/**
 * Gestisco la schermata di pianificazione manuale dei turni del proprio reparto, riservata al ruolo
 * CAPO_REPARTO. Permetto di visualizzare il piano settimanale, assegnare nuovi turni tramite
 * dialogo, rimuovere turni esistenti e verificare la conformità al CCNL Sanità.
 * Interagisco con {@link IGestioneTurniService} per le operazioni sui turni,
 * con {@link IGestioneAnagraficaService} per l'elenco degli operatori e con
 * {@link IPianificazioneOttimizzataService} per l'analisi CCNL. Supporto import/export CSV e PDF.
 *
 * @author Ossama Boulakhdar
 */
public class PianificazioneTurniController extends CapoRepartoBaseController {

    private IGestioneTurniService            turniService;
    private IGestioneAnagraficaService       anagraficaService;
    private IRepartoService                  repartoService;
    private IPianificazioneOttimizzataService pianifService;
    private ExportService                    exportService;
    private final PreferenzaTurnoDAO         preferenzaDAO = new PreferenzaTurnoDAOImpl();

    @FXML private DatePicker                             dataInizioPicker;
    @FXML private DatePicker                             dataFinePicker;
    @FXML private TextArea                               violazioniArea;
    @FXML private TableView<TurnoCompletoDTO>            turniTable;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colData;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colTurno;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colOperatore;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colPreferenze;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colOre;
    @FXML private TableColumn<TurnoCompletoDTO, String>  colConferm;

    private final ObservableList<TurnoCompletoDTO> datiTurni = FXCollections.observableArrayList();
    private final java.util.Map<Integer, String> preferenzeOperatori = new java.util.HashMap<>();

    /**
     * Inizializzo la schermata: ottengo i riferimenti ai service tramite RMI, configuro le colonne
     * della tabella dei turni con testo a capo, imposto i date picker sulla settimana corrente
     * e registro la tabella con la lista osservabile.
     */
    @FXML
    public void initialize() {
        try {
            turniService      = ServiceLocator.getGestioneTurniService();
            anagraficaService = ServiceLocator.getGestioneAnagraficaService();
            repartoService    = ServiceLocator.getRepartoService();
            pianifService     = ServiceLocator.getPianificazioneOttimizzataService();
            exportService     = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi turni: " + e.getMessage());
            return;
        }
        colData.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getData() != null ? d.getValue().getData().toString() : ""));
        colTurno.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTipoTurno() != null ? d.getValue().getTipoTurno().name() : ""));
        colOperatore.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getNomeOperatore() + " " + d.getValue().getCognomeOperatore()));
        colPreferenze.setCellValueFactory(d -> new SimpleStringProperty(
            preferenzeOperatori.getOrDefault(d.getValue().getIdOperatore(), "Nessuna preferenza registrata")));
        colOre.setCellValueFactory(d -> new SimpleStringProperty(
                String.valueOf(calcolaOre(d.getValue().getTipoTurno()))));
        colConferm.setCellValueFactory(d -> new SimpleStringProperty("Si"));
        abilitaTestoCompletoCelle(colData);
        abilitaTestoCompletoCelle(colTurno);
        abilitaTestoCompletoCelle(colOperatore);
        abilitaTestoCompletoCelle(colPreferenze);
        abilitaTestoCompletoCelle(colOre);
        abilitaTestoCompletoCelle(colConferm);
        turniTable.setItems(datiTurni);
        turniTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        turniTable.setFixedCellSize(-1);
        dataInizioPicker.setValue(LocalDate.now().with(DayOfWeek.MONDAY));
        dataFinePicker.setValue(LocalDate.now().with(DayOfWeek.MONDAY).plusDays(6));
    }

    /**
     * Gestisco il click sul pulsante Carica Piano caricando i turni del reparto
     * per l'intervallo di date selezionato dai due date picker.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleCaricaPiano(ActionEvent event) {
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        if (inizio == null || fine == null) { mostraInfo("Seleziona sia la data di inizio sia la data di fine."); return; }
        if (inizio.isAfter(fine)) { mostraInfo("La data di inizio deve precedere la data di fine."); return; }
        try {
            int idReparto = getIdRepartoCorrente();
            datiTurni.setAll(turniService.getPianoTurniReparto(idReparto, inizio, fine));
            caricaPreferenzeOperatori();
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento turni: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante il caricamento dei turni: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Assegna aprendo un dialogo per la creazione di un nuovo turno
     * e salvandolo tramite il service se l'utente conferma la selezione di operatore, data e tipo.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleAssegna(ActionEvent event) {
        int idReparto = getIdRepartoCorrente();
        List<Operatore> operatori;
        try {
            operatori = anagraficaService.getOperatoriReparto(idReparto);
        } catch (DatabaseException e) {
            mostraErrore("Errore caricamento operatori: " + e.getMessage());
            return;
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante il caricamento degli operatori: " + e.getMessage());
            return;
        }
        mostraDialogNuovoTurno(operatori).ifPresent(turno -> {
            try {
                turniService.assegnaTurno(turno);
                handleCaricaPiano(event);
            } catch (DatabaseException e) {
                mostraErrore("Errore salvataggio turno: " + e.getMessage());
            } catch (ValidazioneTurnoException e) {
                mostraErrore("Turno non valido: " + e.getMessage());
            } catch (RemoteException e) {
                mostraErrore("Errore remoto durante l'assegnazione del turno: " + e.getMessage());
            }
        });
    }

    /**
     * Gestisco il click sul pulsante Rimuovi per eliminare il turno selezionato nella tabella
     * tramite il service e aggiornando la lista visibile.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleRimuovi(ActionEvent event) {
        TurnoCompletoDTO sel = turniTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona un turno dalla tabella."); return; }
        try {
            turniService.rimuoviTurno(sel.getIdTurno());
            datiTurni.remove(sel);
            mostraInfo("Turno rimosso con successo.");
        } catch (DatabaseException e) {
            mostraErrore("Errore rimozione turno: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante la rimozione del turno: " + e.getMessage());
        }
    }

    /**
     * Mostra dialog nuovo turno.
     * @param operatori operatori
     * @return mostra dialog nuovo turno
     */
    private Optional<Turno> mostraDialogNuovoTurno(List<Operatore> operatori) {
        Dialog<Turno> dialog = new Dialog<>();
        dialog.setTitle("Assegna Turno");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        styleDialog(dialog);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(8);

        ComboBox<Operatore> operatoreCombo = new ComboBox<>(FXCollections.observableArrayList(operatori));
        operatoreCombo.setCellFactory(lv -> new ListCell<>() {
            /**
             * Aggiorna item.
             * @param op op
             * @param empty empty
             */
            @Override protected void updateItem(Operatore op, boolean empty) {
                super.updateItem(op, empty);
                setText(empty || op == null ? null : op.getNome() + " " + op.getCognome());
            }
        });
        operatoreCombo.setButtonCell(new ListCell<>() {
            /**
             * Aggiorna item.
             * @param op op
             * @param empty empty
             */
            @Override protected void updateItem(Operatore op, boolean empty) {
                super.updateItem(op, empty);
                setText(empty || op == null ? null : op.getNome() + " " + op.getCognome());
            }
        });
        if (!operatori.isEmpty()) operatoreCombo.setValue(operatori.get(0));

        DatePicker   dataDP = new DatePicker(LocalDate.now());
        ComboBox<TipoTurno> tipoCombo = new ComboBox<>(FXCollections.observableArrayList(TipoTurno.values()));
        tipoCombo.setValue(TipoTurno.MATTINO);
        grid.add(new Label("Operatore:"),  0, 0); grid.add(operatoreCombo, 1, 0);
        grid.add(new Label("Data:"),       0, 1); grid.add(dataDP,         1, 1);
        grid.add(new Label("Tipo turno:"), 0, 2); grid.add(tipoCombo,      1, 2);
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Operatore op = operatoreCombo.getValue();
            if (op == null) { mostraErrore("Seleziona un operatore."); return null; }
            return new Turno(0, dataDP.getValue(), tipoCombo.getValue(), op.getId(), getIdRepartoCorrente());
        });
        return dialog.showAndWait();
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

    /**
     * Calcola ore.
     * @param tipo tipo
     * @return calcola ore
     */
    private int calcolaOre(TipoTurno tipo) {
        if (tipo == null) return 0;
        return switch (tipo) {
            case MATTINO, POMERIGGIO -> 7;
            case NOTTE -> 10;
            case RIPOSO -> 0;
        };
    }

    /**
     * Carica preferenze operatori.
     */
    private void caricaPreferenzeOperatori() throws DatabaseException {
        preferenzeOperatori.clear();
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (TurnoCompletoDTO turno : datiTurni) {
            ids.add(turno.getIdOperatore());
        }
        for (Integer idOp : ids) {
            preferenzeOperatori.put(idOp, formatPreferenze(preferenzaDAO.findByOperatore(idOp)));
        }
        turniTable.refresh();
    }

    /**
     * Formatta preferenze.
     * @param preferenze preferenze
     * @return ormat preferenze
     */
    private String formatPreferenze(List<PreferenzaTurno> preferenze) {
        if (preferenze == null || preferenze.isEmpty()) {
            return "Nessuna preferenza registrata";
        }
        java.util.Map<Integer, java.util.List<String>> perGiorno = new java.util.TreeMap<>();
        for (PreferenzaTurno pref : preferenze) {
            perGiorno.computeIfAbsent(pref.getGiornoSettimana(), k -> new java.util.ArrayList<>())
                    .add(pref.getTipoTurno() + "(" + pref.getPeso() + ")");
        }
        String[] giorni = {"", "Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom"};
        StringBuilder sb = new StringBuilder();
        for (var entry : perGiorno.entrySet()) {
            if (sb.length() > 0) sb.append(" | ");
            String giorno = entry.getKey() >= 1 && entry.getKey() <= 7 ? giorni[entry.getKey()] : String.valueOf(entry.getKey());
            sb.append(giorno).append(": ").append(String.join(", ", entry.getValue()));
        }
        return sb.toString();
    }

    /**
     * Abilita testo completo celle.
     * @param colonna colonna
     */
    private void abilitaTestoCompletoCelle(TableColumn<TurnoCompletoDTO, String> colonna) {
        colonna.setCellFactory(column -> new TableCell<>() {
            /**
             * Aggiorna item.
             * @param item item
             * @param empty empty
             */
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                    setWrapText(false);
                } else {
                    setText(item);
                    setTooltip(new Tooltip(item));
                    setWrapText(true);
                }
            }
        });
    }

    /**
     * Gestisco il click sul pulsante Cancella Piano eliminando tutti i turni del reparto nel periodo
     * selezionato, previa doppia conferma da parte dell'utente per prevenire cancellazioni accidentali.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleCancellaPiano(ActionEvent event) {
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        if (inizio == null || fine == null) {
            mostraInfo("Seleziona sia la data di inizio sia la data di fine.");
            return;
        }
        if (inizio.isAfter(fine)) {
            mostraInfo("La data di inizio deve precedere la data di fine.");
            return;
        }
        int idReparto = getIdRepartoCorrente();
        if (idReparto <= 0) {
            mostraInfo("Nessun reparto associato a questo capo reparto.");
            return;
        }

        // Prima conferma
        Alert prima = new Alert(AlertType.CONFIRMATION);
        prima.setTitle("Cancella Piano");
        prima.setHeaderText("Sei sicuro di voler cancellare il piano?");
        prima.setContentText("Verranno eliminati tutti i turni del reparto dal "
                + inizio + " al " + fine + ".\nL'operazione non è reversibile.");
        styleDialog(prima);
        if (prima.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        // Seconda conferma
        Alert seconda = new Alert(AlertType.CONFIRMATION);
        seconda.setTitle("Conferma definitiva");
        seconda.setHeaderText("Conferma cancellazione definitiva");
        seconda.setContentText("Questa è l'ultima conferma. I turni selezionati verranno eliminati permanentemente.");
        styleDialog(seconda);
        if (seconda.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        try {
            int eliminati = turniService.cancellaPiano(idReparto, inizio, fine);
            datiTurni.clear();
            violazioniArea.clear();
            mostraInfo("Piano cancellato: " + eliminati + " turno/i eliminato/i.");
        } catch (DatabaseException e) {
            mostraErrore("Errore cancellazione piano: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante la cancellazione del piano: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Verifica Piano analizzando la conformità del piano turni
     * al CCNL Sanità per il periodo compreso tra i date picker e visualizzando il risultato
     * nella TextArea delle violazioni.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleVerificaPiano(ActionEvent event) {
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        if (inizio == null || fine == null) {
            mostraInfo("Seleziona sia la data di inizio sia la data di fine.");
            return;
        }
        if (inizio.isAfter(fine)) {
            mostraInfo("La data di inizio deve precedere la data di fine.");
            return;
        }
        int idReparto = getIdRepartoCorrente();
        if (idReparto <= 0) {
            mostraInfo("Nessun reparto associato a questo capo reparto.");
            return;
        }
        try {
            AnalisiCoperturaPeriodo analisi = pianifService.analizzaCopertura(idReparto, inizio, fine);
            StringBuilder sb = new StringBuilder();
            if (analisi.isConforme()) {
                sb.append("Piano CONFORME: nessuna lacuna di copertura e nessuna violazione CCNL.");
            } else {
                if (!analisi.getLacuneCopertura().isEmpty()) {
                    sb.append("── LACUNE DI COPERTURA ──\n");
                    analisi.getLacuneCopertura().forEach(l -> sb.append("  - ").append(l).append('\n'));
                }
                if (!analisi.getViolazioniCCNL().isEmpty()) {
                    sb.append("\n── VIOLAZIONI / AVVISI CCNL ──\n");
                    analisi.getViolazioniCCNL().forEach(v -> sb.append("  - ").append(v).append('\n'));
                }
            }
            violazioniArea.setText(sb.toString());
        } catch (DatabaseException e) {
            mostraErrore("Errore analisi CCNL: " + e.getMessage());
        } catch (java.rmi.RemoteException e) {
            mostraErrore("Errore remoto durante l'analisi CCNL: " + e.getMessage());
        }
    }

    private static final String[] TURNI_HEADERS = {"data", "tipo_turno", "id_operatore", "operatore"};

    private List<String[]> turniToRows() {
        List<String[]> rows = new ArrayList<>();
        for (TurnoCompletoDTO t : datiTurni) {
            rows.add(new String[]{
                t.getData().toString(),
                t.getTipoTurno().name(),
                String.valueOf(t.getIdOperatore()),
                t.getNomeOperatore() + " " + t.getCognomeOperatore()
            });
        }
        return rows;
    }

    private String getNomeRepartoCorrente() {
        try {
            if (getUtenteCorrente() == null) return "";
            Reparto r = repartoService.getRepartoCapo(getUtenteCorrente().getIdOperatore());
            return r != null ? r.getNome() : "";
        } catch (DatabaseException | RemoteException e) { return ""; }
    }

    /**
     * Gestisco il click sul pulsante Esporta CSV aprendo un selettore di file e salvando
     * il piano turni corrente in formato CSV con il nome del reparto come titolo.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (datiTurni.isEmpty()) { mostraInfo("Carica prima il piano turni."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV"); fc.setInitialFileName("piano_turni.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            String nomeReparto = getNomeRepartoCorrente();
            String titolo = nomeReparto.isBlank() ? "Piano Turni" : "Piano Turni - " + nomeReparto;
            exportService.exportCSVRows(titolo, TURNI_HEADERS, turniToRows(), f.toPath());
            mostraInfo("CSV salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export CSV: " + e.getMessage()); }
    }

    /**
     * Gestisco il click sul pulsante Esporta PDF aprendo un selettore di file e salvando il piano
     * turni in formato PDF includendo il nome reparto, l'intervallo di date e l'analisi CCNL.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (datiTurni.isEmpty()) { mostraInfo("Carica prima il piano turni."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF"); fc.setInitialFileName("piano_turni.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            String nomeReparto = getNomeRepartoCorrente();
            String titolo = nomeReparto.isBlank() ? "Piano Turni" : "Piano Turni - " + nomeReparto;
            LocalDate inizio = dataInizioPicker.getValue();
            LocalDate fine   = dataFinePicker.getValue();
            String sottotitolo = (inizio != null && fine != null)
                    ? "Dal " + inizio + " al " + fine : null;
            String analisi = violazioniArea.getText();
            String extraText = (analisi != null && !analisi.isBlank()) ? analisi : null;
            exportService.exportPDFRows(titolo, sottotitolo, TURNI_HEADERS, turniToRows(), extraText, f.toPath());
            mostraInfo("PDF salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export PDF: " + e.getMessage()); }
    }

    /**
     * Gestisco il click sul pulsante Importa CSV aprendo un selettore di file e importando
     * i turni dal file CSV selezionato. Il formato atteso per riga è:
     * {@code data;tipo_turno;id_operatore;id_reparto[;operatore_ignorato][;reparto_ignorato]}.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleImportaCsv(ActionEvent event) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Importa CSV piano turni");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File f = fc.showOpenDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            List<String[]> righe = exportService.leggiCSVRows(f.toPath());
            int importati = 0;
            List<String> errori = new ArrayList<>();
            for (int i = 0; i < righe.size(); i++) {
                String[] r = righe.get(i);
                if (r.length < 4) { errori.add("Riga " + (i + 1) + ": colonne insufficienti"); continue; }
                try {
                    LocalDate data   = LocalDate.parse(r[0].trim());
                    TipoTurno tipo   = TipoTurno.valueOf(r[1].trim().toUpperCase());
                    int idOp         = Integer.parseInt(r[2].trim());
                    int idRep        = Integer.parseInt(r[3].trim());
                    turniService.assegnaTurno(new it.unipmn.hrp.model.Turno(0, data, tipo, idOp, idRep));
                    importati++;
                } catch (Exception ex) {
                    errori.add("Riga " + (i + 1) + ": " + ex.getMessage());
                }
            }
            handleCaricaPiano(event);
            String msg = "Importati " + importati + " turni.";
            if (!errori.isEmpty()) msg += "\nErrori (" + errori.size() + "):\n" + String.join("\n", errori.subList(0, Math.min(5, errori.size())));
            mostraInfo(msg);
        } catch (IOException e) { mostraErrore("Errore lettura CSV: " + e.getMessage()); }
    }

    // deleghe backward-compat
    /**
     * Recupero il piano turni del reparto indicato per l'intervallo di date specificato.
     *
     * @param idReparto identificativo del reparto
     * @param inizio    data di inizio dell'intervallo
     * @param fine      data di fine dell'intervallo
     * @return lista di {@link TurnoCompletoDTO} compresi nell'intervallo
     * @throws DatabaseException in caso di errore di accesso ai dati
     * @throws RemoteException   in caso di errore nella comunicazione RMI
     */
    public List<TurnoCompletoDTO> getPianoTurni(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException {
        return turniService.getPianoTurniReparto(idReparto, inizio, fine);
    }
    /**
     * Assegno il turno fornito tramite il service RMI.
     *
     * @param turno il {@link Turno} da assegnare
     * @throws DatabaseException         in caso di errore di accesso ai dati
     * @throws ValidazioneTurnoException se il turno non supera le regole di validazione
     * @throws RemoteException           in caso di errore nella comunicazione RMI
     */
    public void assegnaTurno(Turno turno) throws DatabaseException, ValidazioneTurnoException, RemoteException { turniService.assegnaTurno(turno); }

    /**
     * Rimuovo il turno con l'identificativo fornito tramite il service RMI.
     *
     * @param idTurno identificativo del turno da rimuovere
     * @throws DatabaseException in caso di errore di accesso ai dati
     * @throws RemoteException   in caso di errore nella comunicazione RMI
     */
    public void rimuoviTurno(int idTurno) throws DatabaseException, RemoteException { turniService.rimuoviTurno(idTurno); }
}
