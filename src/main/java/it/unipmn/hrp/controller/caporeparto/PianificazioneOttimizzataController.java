package it.unipmn.hrp.controller.caporeparto;

import java.io.File;
import java.io.IOException;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.PropostaTurnoDTO;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IPianificazioneOttimizzataService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.stage.FileChooser;

/**
 * Gestisco la schermata di pianificazione automatica ottimizzata dei turni, riservata al ruolo
 * CAPO_REPARTO. Genero proposte di turno per il proprio reparto rispettando i vincoli di riposo
 * minimo, copertura minima e skill matching tramite {@link IPianificazioneOttimizzataService}.
 * Permetto di verificare la conformità al CCNL Sanità e al D.Lgs. 66/2003 sia sulle proposte
 * in memoria sia sul piano già confermato nel database. Supporto l'esportazione del piano
 * in formato CSV e PDF tramite {@link ExportService}.
 *
 * @author Pietro Mezzatesta
 */
public class PianificazioneOttimizzataController extends CapoRepartoBaseController {

    private static final Logger log = LoggerFactory.getLogger(PianificazioneOttimizzataController.class);

    private IPianificazioneOttimizzataService pianifService;
    private IRepartoService                   repartoService;
    private ExportService                     exportService;

    @FXML private DatePicker                               dalPicker;
    @FXML private DatePicker                               alPicker;
    @FXML private Label                                    infoLabel;
    @FXML private TableView<PropostaTurnoDTO>              propsteTable;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colData;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colTipo;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colOperatore;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colReparto;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colPunteggio;
    @FXML private TableColumn<PropostaTurnoDTO, String>    colMotivazione;
    @FXML private TextArea                                  violazioniArea;

    private final ObservableList<PropostaTurnoDTO> proposte = FXCollections.observableArrayList();
    private int idRepartoCorrente = -1;

    /**
     * Inizializzo la schermata: ottengo i riferimenti ai service tramite RMI, configuro le colonne
     * della tabella delle proposte, imposto l'intervallo di date predefinito e recupero il reparto
     * associato al capo corrente per mostrarlo nell'etichetta informativa.
     */
    @FXML
    public void initialize() {
        try {
            this.pianifService  = ServiceLocator.getPianificazioneOttimizzataService();
            this.repartoService = ServiceLocator.getRepartoService();
            this.exportService  = new ExportService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi pianificazione: " + e.getMessage());
            return;
        }
        colData.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getData() != null
                        ? d.getValue().getData().toString() : ""));
        colTipo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipo() != null
                        ? d.getValue().getTipo().name() : ""));
        colOperatore.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNomeOperatore()));
        colReparto.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNomeReparto()));
        colPunteggio.setCellValueFactory(d ->
                new SimpleStringProperty(String.format("%.2f", d.getValue().getPunteggio())));
        colMotivazione.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getMotivazione() != null
                        ? d.getValue().getMotivazione() : ""));
        propsteTable.setItems(proposte);

        dalPicker.setValue(LocalDate.now().withDayOfMonth(1));
        alPicker.setValue(LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1));

        // Recupera reparto del capo corrente
        var utente = sessionManager.getUtenteCorrente();
        if (utente != null) {
            log.debug("initialize pianificazione ottimizzata - utente id={}", utente.getIdOperatore());
            try {
                Reparto rep = repartoService.getRepartoCapo(utente.getIdOperatore());
                if (rep != null) {
                    idRepartoCorrente = rep.getId();
                    infoLabel.setText("Reparto: " + rep.getNome());
                    log.debug("Reparto trovato: id={} nome={}", rep.getId(), rep.getNome());
                } else {
                    infoLabel.setText("Nessun reparto associato a questo capo.");
                    log.debug("Nessun reparto trovato per capo id={}", utente.getIdOperatore());
                }
            } catch (RemoteException e) {
                infoLabel.setText("Errore recupero reparto: " + e.getMessage());
                log.debug("Errore recupero reparto remoto", e);
            } catch (DatabaseException e) {
                infoLabel.setText("Errore recupero reparto: " + e.getMessage());
                log.debug("Errore recupero reparto", e);
            }
        }

        if (infoLabel.getText() == null || infoLabel.getText().isBlank()) {
            infoLabel.setText("Pronto per generare il piano ottimizzato.");
        }
    }

    /**
     * Gestisco il click sul pulsante Genera Piano richiedendo al service la generazione ottimizzata
     * dei turni per il periodo selezionato nei date picker e mostrandole nella tabella delle proposte.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleGeneraPiano(ActionEvent event) {
        if (idRepartoCorrente <= 0) {
            infoLabel.setText("Nessun reparto associato a questo capo reparto.");
            mostraInfo("Nessun reparto associato.");
            return;
        }
        LocalDate dal = dalPicker.getValue();
        LocalDate al  = alPicker.getValue();
        if (dal == null || al == null) {
            infoLabel.setText("Seleziona un intervallo di date valido.");
            mostraInfo("Seleziona l'intervallo di date.");
            return;
        }
        if (dal.isAfter(al)) {
            infoLabel.setText("La data di inizio deve essere precedente alla data di fine.");
            mostraInfo("La data inizio deve essere prima della data fine.");
            return;
        }
        try {
            infoLabel.setText("Generazione piano in corso...");
            List<PropostaTurnoDTO> risultati = pianifService.generaPianoOttimizzato(idRepartoCorrente, dal, al);
            proposte.setAll(risultati);
            if (risultati.isEmpty()) {
                infoLabel.setText("Nessuna proposta generata per l'intervallo selezionato.");
                mostraInfo("Nessuna proposta generata. Verifica che il reparto abbia operatori attivi, operatori abilitati e vincoli compatibili.");
            } else {
                infoLabel.setText("Generate " + risultati.size() + " proposte di turno.");
            }
        } catch (DatabaseException e) {
            mostraErrore("Errore generazione piano: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante la generazione del piano: " + e.getMessage());
        } catch (RuntimeException e) {
            infoLabel.setText("Errore imprevisto durante la generazione.");
            mostraErrore("Errore imprevisto durante la generazione del piano: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Conferma Tutto per salvare definitivamente nel database
     * tutte le proposte di turno attualmente visualizzate nella tabella.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleConfermaTutto(ActionEvent event) {
        if (proposte.isEmpty()) { mostraInfo("Nessuna proposta da confermare."); return; }
        try {
            pianifService.confermaPiano(new ArrayList<>(proposte));
            mostraInfo("Piano confermato e turni salvati: " + proposte.size() + " turni.");
            proposte.clear();
        } catch (DatabaseException e) {
            mostraErrore("Errore conferma piano: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante la conferma del piano: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Verifica Copertura analizzando la conformità del piano
     * al CCNL Sanità e al D.Lgs. 66/2003 per il periodo selezionato nei date picker.
     * Se sono presenti proposte in memoria le analizzo direttamente, altrimenti verifico
     * il piano già confermato nel database.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleVerificaCopertura(ActionEvent event) {
        if (idRepartoCorrente <= 0) {
            infoLabel.setText("Nessun reparto associato a questo capo reparto.");
            return;
        }
        LocalDate dal = dalPicker.getValue();
        LocalDate al  = alPicker.getValue();
        if (dal == null || al == null) {
            infoLabel.setText("Seleziona un intervallo di date valido.");
            return;
        }
        if (dal.isAfter(al)) {
            infoLabel.setText("La data di inizio deve precedere la data di fine.");
            return;
        }
        try {
            infoLabel.setText("Analisi conformità CCNL in corso…");
            AnalisiCoperturaPeriodo analisi;
            if (!proposte.isEmpty()) {
                // Proposte in memoria: non ancora salvate in DB → analizza direttamente la lista
                analisi = pianifService.analizzaConformitaProposte(new ArrayList<>(proposte), dal, al);
            } else {
                // Nessuna proposta aperta: verifica il piano già confermato sul DB
                analisi = pianifService.analizzaCopertura(idRepartoCorrente, dal, al);
            }
            mostraRisultatiAnalisi(analisi);
        } catch (DatabaseException e) {
            mostraErrore("Errore analisi CCNL: " + e.getMessage());
        } catch (RemoteException e) {
            mostraErrore("Errore remoto durante l'analisi CCNL: " + e.getMessage());
        } catch (RuntimeException e) {
            mostraErrore("Errore imprevisto: " + e.getMessage());
        }
    }

    private static final String[] PROP_HEADERS = {"data", "tipo_turno", "operatore", "reparto", "punteggio"};

    private List<String[]> propostToRows() {
        List<String[]> rows = new ArrayList<>();
        for (PropostaTurnoDTO p : proposte) {
            rows.add(new String[]{
                p.getData() != null ? p.getData().toString() : "",
                p.getTipo() != null ? p.getTipo().name() : "",
                p.getNomeOperatore() != null ? p.getNomeOperatore() : "",
                p.getNomeReparto() != null ? p.getNomeReparto() : "",
                String.format("%.2f", p.getPunteggio())
            });
        }
        return rows;
    }

    /**
     * Gestisco il click sul pulsante Esporta CSV aprendo un selettore di file e salvando
     * le proposte del piano ottimizzato corrente in formato CSV.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (proposte.isEmpty()) { mostraInfo("Genera prima il piano."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV"); fc.setInitialFileName("piano_ottimizzato.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportCSVRows("Piano Turni Ottimizzato", PROP_HEADERS, propostToRows(), f.toPath());
            mostraInfo("CSV salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export CSV: " + e.getMessage()); }
    }

    /**
     * Gestisco il click sul pulsante Esporta PDF aprendo un selettore di file e salvando
     * le proposte del piano ottimizzato corrente in formato PDF.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (proposte.isEmpty()) { mostraInfo("Genera prima il piano."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF"); fc.setInitialFileName("piano_ottimizzato.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportPDFRows("Piano Turni Ottimizzato", PROP_HEADERS, propostToRows(), f.toPath());
            mostraInfo("PDF salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export PDF: " + e.getMessage()); }
    }

    /** Popola la TextArea con il risultato dell'analisi e aggiorna l'infoLabel. */
    private void mostraRisultatiAnalisi(AnalisiCoperturaPeriodo analisi) {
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
        int nLacune     = analisi.getLacuneCopertura().size();
        int nViolazioni = analisi.getViolazioniCCNL().size();
        infoLabel.setText(analisi.isConforme()
                ? "Piano conforme al CCNL Sanità."
                : nLacune + " lacuna/e di copertura, " + nViolazioni + " violazione/avviso CCNL.");
    }
}
