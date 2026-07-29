package it.unipmn.hrp.controller.caporeparto;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.impl.ExportService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

/**
 * Gestisco la schermata delle statistiche del reparto riservata al ruolo CAPO_REPARTO.
 * Mostro le ore lavorate per operatore, la distribuzione per tipo di turno e un grafico a torta
 * della copertura calcolati tramite {@link IStatisticheService} per il periodo selezionato.
 * Permetto l'esportazione in formato CSV e PDF tramite {@link ExportService} (RF11).
 * Utilizzo {@link IRepartoService} per ricavare il reparto del capo autenticato e includerlo
 * nel titolo del documento esportato.
 *
 * @author Pietro Mezzatesta
 */
public class StatisticheRepartoController extends CapoRepartoBaseController {

    private IStatisticheService statisticheService;
    private IRepartoService repartoService;
    private ExportService exportService;

    @FXML private DatePicker                                      dataInizioPicker;
    @FXML private DatePicker                                      dataFinePicker;
    @FXML private TableView<Map.Entry<String, Integer>>           oreTable;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colOperatore;
    @FXML private TableColumn<Map.Entry<String, Integer>, String> colOre;
    @FXML private Label                                           labelMattino;
    @FXML private Label                                           labelPomeriggio;
    @FXML private Label                                           labelNotte;
    @FXML private Label                                           labelRiposo;
    @FXML private PieChart                                        coperturaChart;
    @FXML private Label                                           coperturaDettaglioLabel;
    @FXML private Label                                           labelTargetVal;
    @FXML private Label                                           labelCoperteVal;
    @FXML private Label                                           labelScopertVal;
    @FXML private Label                                           labelCoperturaPct;

    private final ObservableList<Map.Entry<String, Integer>> datiOre  = FXCollections.observableArrayList();
    private final ObservableList<Map.Entry<String, Integer>> datiDist = FXCollections.observableArrayList();
    private Map<String, Integer>              lastOre              = new LinkedHashMap<>();
    private Map<String, Integer>              lastDist             = new LinkedHashMap<>();
    private Map<String, Map<String, Integer>> lastDistPerOperatore = new LinkedHashMap<>();
    private int    lastOreTarget   = 0;
    private int    lastOreCoperte  = 0;
    private int    lastOreScoperte = 0;
    private LocalDate lastInizio   = null;
    private LocalDate lastFine     = null;

    /**
     * Inizializzo la schermata: ottengo i riferimenti ai service tramite RMI, configuro le tabelle,
     * imposto l'intervallo di date predefinito al mese corrente e visualizzo il grafico di copertura
     * iniziale.
     */
    @FXML
    public void initialize() {
        try {
            statisticheService = ServiceLocator.getStatisticheService();
            repartoService = ServiceLocator.getRepartoService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizio statistiche: " + e.getMessage());
            return;
        }
        try {
            exportService = new ExportService();
        } catch (java.rmi.RemoteException e) {
            mostraErrore("Errore inizializzazione export: " + e.getMessage());
            return;
        }
        colOperatore.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKey()));
        colOre.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getValue())));
        oreTable.setItems(datiOre);
        dataInizioPicker.setValue(LocalDate.now().withDayOfMonth(1));
        dataFinePicker.setValue(LocalDate.now());
        refreshGraficoCopertura(LocalDate.now().withDayOfMonth(1), LocalDate.now());
    }

    /**
     * Gestisco il click sul pulsante Calcola richiedendo al service le statistiche per il periodo
     * selezionato e aggiornando le tabelle ore, distribuzione e il grafico a torta della copertura.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleCalcola(ActionEvent event) {
        LocalDate inizio = dataInizioPicker.getValue();
        LocalDate fine   = dataFinePicker.getValue();
        if (inizio == null || fine == null) { mostraInfo("Specifica il periodo."); return; }
        try {
            int idReparto = getIdRepartoCorrente();
            lastInizio = inizio;
            lastFine   = fine;
            lastOre = statisticheService.getOreLavorateReparto(idReparto, inizio, fine);
            datiOre.setAll(new ArrayList<>(lastOre.entrySet()));
            if (idReparto > 0) {
                lastDist = statisticheService.getDistribuzionePerTipoTurnoReparto(idReparto, inizio, fine);
                datiDist.setAll(new ArrayList<>(lastDist.entrySet()));
                if (labelMattino    != null) labelMattino.setText(String.valueOf(lastDist.getOrDefault("MATTINO", 0)));
                if (labelPomeriggio != null) labelPomeriggio.setText(String.valueOf(lastDist.getOrDefault("POMERIGGIO", 0)));
                if (labelNotte      != null) labelNotte.setText(String.valueOf(lastDist.getOrDefault("NOTTE", 0)));
                if (labelRiposo     != null) labelRiposo.setText(String.valueOf(lastDist.getOrDefault("RIPOSO", 0)));
                lastDistPerOperatore = statisticheService.getDistribuzionePerOperatoreETipoTurno(idReparto, inizio, fine);
            } else {
                lastDist = new LinkedHashMap<>();
                datiDist.clear();
                lastDistPerOperatore = new LinkedHashMap<>();
            }
            refreshGraficoCopertura(inizio, fine);
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore calcolo statistiche: " + e.getMessage());
        }
    }

    /**
     * Gestisco il click sul pulsante Esporta CSV aprendo un selettore di file e salvando
     * le statistiche del reparto in formato CSV con ore, distribuzione e copertura.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaCSV(ActionEvent event) {
        if (lastOre.isEmpty()) { mostraInfo("Calcola prima le statistiche."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva CSV"); fc.setInitialFileName("statistiche_reparto.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportStatisticheCSV(
                buildTitolo(), buildSottotitolo(),
                lastOre, lastOreTarget, lastOreCoperte, lastOreScoperte,
                lastDist, lastDistPerOperatore, f.toPath());
            mostraInfo("CSV salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export: " + e.getMessage()); }
    }

    /**
     * Gestisco il click sul pulsante Esporta PDF aprendo un selettore di file e salvando
     * le statistiche del reparto in formato PDF con ore, distribuzione e copertura.
     *
     * @param event l'evento di azione generato dal pulsante
     */
    @FXML
    public void handleEsportaPDF(ActionEvent event) {
        if (lastOre.isEmpty()) { mostraInfo("Calcola prima le statistiche."); return; }
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva PDF"); fc.setInitialFileName("statistiche_reparto.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File f = fc.showSaveDialog(((Node) event.getSource()).getScene().getWindow());
        if (f == null) return;
        try {
            exportService.exportStatistichePDF(
                buildTitolo(), buildSottotitolo(),
                lastOre, lastOreTarget, lastOreCoperte, lastOreScoperte,
                lastDist, lastDistPerOperatore, f.toPath());
            mostraInfo("PDF salvato: " + f.getName());
        } catch (IOException e) { mostraErrore("Errore export: " + e.getMessage()); }
    }

    private String buildTitolo() {
        try {
            if (getUtenteCorrente() == null) return "Statistiche Reparto";
            Reparto r = repartoService.getRepartoCapo(getUtenteCorrente().getIdOperatore());
            if (r != null) return "Statistiche Reparto - " + r.getNome();
        } catch (Exception ignored) { }
        return "Statistiche Reparto";
    }

    private String buildSottotitolo() {
        if (lastInizio != null && lastFine != null) return "Dal " + lastInizio + " al " + lastFine;
        return null;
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
        } catch (DatabaseException | java.rmi.RemoteException e) { return 0; }
    }

    /**
     * Recupero la mappa delle ore lavorate per operatore del reparto indicato nel periodo specificato.
     *
     * @param idReparto identificativo del reparto
     * @param inizio    data di inizio del periodo
     * @param fine      data di fine del periodo
     * @return mappa con chiave nome operatore e valore ore lavorate
     * @throws DatabaseException        in caso di errore di accesso ai dati
     * @throws java.rmi.RemoteException in caso di errore nella comunicazione RMI
     */
    public Map<String, Integer> getOreLavorateReparto(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, java.rmi.RemoteException {
        return statisticheService.getOreLavorateReparto(idReparto, inizio, fine);
    }
    /**
     * Restituisce distribuzione turni operatore.
     * @param idOperatore id operatore
     * @param inizio inizio
     * @param fine fine
     * @return dtribuzione turni operatore
     */
    public Map<String, Integer> getDistribuzioneTurniOperatore(int idOperatore, LocalDate inizio, LocalDate fine) throws DatabaseException, java.rmi.RemoteException {
        return statisticheService.getDistribuzionePerTipoTurno(idOperatore, inizio, fine);
    }

    /**
     * Aggiorna grafico copertura.
     * @param inizio inizio
     * @param fine fine
     */
    private void refreshGraficoCopertura(LocalDate inizio, LocalDate fine) {
        int giorniPeriodo = (int) Math.max(1, ChronoUnit.DAYS.between(inizio, fine) + 1);
        lastOreTarget  = giorniPeriodo * 24; // copertura teorica reparto (3 turni da 8h)
        lastOreCoperte = lastOre.values().stream().mapToInt(Integer::intValue).sum();
        lastOreScoperte = Math.max(0, lastOreTarget - lastOreCoperte);
        int oreTarget   = lastOreTarget;
        int oreCoperte  = lastOreCoperte;
        int oreScoperte = lastOreScoperte;
        int oreExtra = Math.max(0, oreCoperte - oreTarget);

        ObservableList<PieChart.Data> datiChart = FXCollections.observableArrayList(
                new PieChart.Data("Ore coperte", Math.max(oreCoperte - oreExtra, 0)),
                new PieChart.Data("Ore da coprire", oreScoperte)
        );
        if (oreExtra > 0) {
            datiChart.add(new PieChart.Data("Ore extra", oreExtra));
        }
        coperturaChart.setData(datiChart);

        double coperturaPercent = oreTarget > 0 ? (Math.min(oreCoperte, oreTarget) * 100.0) / oreTarget : 100.0;
        if (labelTargetVal    != null) labelTargetVal.setText(oreTarget + " h");
        if (labelCoperteVal   != null) labelCoperteVal.setText(oreCoperte + " h");
        if (labelScopertVal   != null) labelScopertVal.setText(oreScoperte + " h");
        if (labelCoperturaPct != null) labelCoperturaPct.setText(String.format("%.1f%%", coperturaPercent));
        coperturaDettaglioLabel.setText(String.format(
                "Target: %d h | Coperte: %d h | Scoperte: %d h | Copertura: %.1f%%",
                oreTarget, oreCoperte, oreScoperte, coperturaPercent));
    }
}