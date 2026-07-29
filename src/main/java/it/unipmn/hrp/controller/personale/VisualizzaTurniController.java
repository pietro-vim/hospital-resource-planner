package it.unipmn.hrp.controller.personale;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Controller del personale sanitario per la consultazione del proprio piano turni.
 * Mostro i turni assegnati nel periodo selezionato con data, tipo, reparto e ore lavorate,
 * caricandoli tramite {@link it.unipmn.hrp.service.interfaces.IGestioneTurniService} via RMI.
 * Permetto l'esportazione del piano in formato PDF tramite {@link it.unipmn.hrp.service.impl.ExportService}.
 *
 * @author Pietro Mezzatesta
 */
public class VisualizzaTurniController extends PersonaleBaseController {

    private IGestioneTurniService turniService;
    private ExportService exportService;

    @FXML private DatePicker                            dataInizioPicker;
    @FXML private DatePicker                            dataFinePicker;
    @FXML private TableView<TurnoCompletoDTO>           turniTable;
    @FXML private TableColumn<TurnoCompletoDTO, String> colData;
    @FXML private TableColumn<TurnoCompletoDTO, String> colTurno;
    @FXML private TableColumn<TurnoCompletoDTO, String> colReparto;
    @FXML private TableColumn<TurnoCompletoDTO, String> colOre;

    private final ObservableList<TurnoCompletoDTO> datiTurni = FXCollections.observableArrayList();

    /**
     * Inizializza ialize.
     */
    @FXML
    public void initialize() {
        try {
            turniService  = ServiceLocator.getGestioneTurniService();
            exportService = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio turni: " + e.getMessage());
            return;
        }
    colData.setCellValueFactory(d -> new SimpleStringProperty(
        d.getValue().getData() != null ? d.getValue().getData().toString() : ""));
    colTurno.setCellValueFactory(d -> new SimpleStringProperty(
        d.getValue().getTipoTurno() != null ? d.getValue().getTipoTurno().name() : ""));
    colReparto.setCellValueFactory(d -> new SimpleStringProperty(
        d.getValue().getNomeReparto() != null ? d.getValue().getNomeReparto() : ""));
    colOre.setCellValueFactory(d -> new SimpleStringProperty(
        String.valueOf(calcolaOre(d.getValue().getTipoTurno()))));
    turniTable.setItems(datiTurni);
    dataInizioPicker.setValue(LocalDate.now().withDayOfMonth(1));
    dataFinePicker.setValue(LocalDate.now());
    }

    /**
     * Restituisce miei turni.
     * @param idOperatore id operatore
     * @param inizio inizio
     * @param fine fine
     * @return miei turni
     */
    public List<TurnoCompletoDTO> getMieiTurni(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, java.rmi.RemoteException {
        return turniService.getPianoTurniOperatore(idOperatore, inizio, fine);
    }

    /**
     * Gestisce carica.
     * @param event event
     */
    @FXML
    public void handleCarica(ActionEvent event) {
        if (getUtenteCorrente() == null) return;
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine = dataFinePicker.getValue();
        if (inizio == null || fine == null) {
            mostraInfo("Specifica il periodo.");
            return;
        }
        try {
            datiTurni.setAll(turniService.getPianoTurniOperatore(getUtenteCorrente().getIdOperatore(), inizio, fine));
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento turni: " + e.getMessage());
        }
    }

    /**
     * Esporta i turni visualizzati in CSV.
     * @param event event
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (datiTurni.isEmpty()) { mostraInfo("Nessun turno da esportare. Carica prima il periodo."); return; }
        Path dest = scegliFile("Salva turni CSV", "CSV", "*.csv");
        if (dest == null) return;
        try {
            exportService.exportCSVRows(
                    "Calendario Turni",
                    new String[]{"Data", "Turno", "Reparto", "Ore"},
                    datiTurni.stream().map(t -> new String[]{
                        t.getData() != null ? t.getData().toString() : "",
                        t.getTipoTurno() != null ? t.getTipoTurno().name() : "",
                        t.getNomeReparto() != null ? t.getNomeReparto() : "",
                        String.valueOf(calcolaOre(t.getTipoTurno()))
                    }).toList(),
                    dest);
            mostraInfo("CSV esportato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione CSV: " + e.getMessage());
        }
    }

    /**
     * Stampa il calendario turni in PDF.
     * @param event event
     */
    @FXML
    public void handleStampaPDF(ActionEvent event) {
        if (datiTurni.isEmpty()) { mostraInfo("Nessun turno da stampare. Carica prima il periodo."); return; }
        Path dest = scegliFile("Salva calendario PDF", "PDF", "*.pdf");
        if (dest == null) return;
        String nome = getUtenteCorrente() != null ? getUtenteCorrente().getUsername() : "";
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        String sottotitolo = (inizio != null && fine != null)
                ? "Periodo: " + inizio + " – " + fine + (nome.isEmpty() ? "" : "   Operatore: " + nome)
                : "";
        int totOre = datiTurni.stream().mapToInt(t -> calcolaOre(t.getTipoTurno())).sum();
        try {
            exportService.exportPDFRows(
                    "Calendario Turni",
                    sottotitolo,
                    new String[]{"Data", "Turno", "Reparto", "Ore"},
                    datiTurni.stream().map(t -> new String[]{
                        t.getData() != null ? t.getData().toString() : "",
                        t.getTipoTurno() != null ? t.getTipoTurno().name() : "",
                        t.getNomeReparto() != null ? t.getNomeReparto() : "",
                        String.valueOf(calcolaOre(t.getTipoTurno()))
                    }).toList(),
                    "Totale ore: " + totOre,
                    dest);
            mostraInfo("PDF salvato: " + dest.getFileName());
        } catch (IOException e) {
            mostraErrore("Errore esportazione PDF: " + e.getMessage());
        }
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

    private Path scegliFile(String titolo, String tipo, String glob) {
        FileChooser fc = new FileChooser();
        fc.setTitle(titolo);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(tipo, glob));
        var file = fc.showSaveDialog(turniTable.getScene().getWindow());
        return file != null ? file.toPath() : null;
    }
}
