package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

/**
 * Test del controller HR per la generazione di report sulle ore lavorate.
 * Verifica che il caricamento dei reparti, l'aggregazione dei dati e l'export
 * siano eseguiti correttamente con mock di IStatisticheService e IRepartoService.
 *
 * @author Pietro Mezzatesta
 */
class GenerazioneReportControllerTest extends JavaFxTestBase {

    static class TestableController extends GenerazioneReportController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        TestableController() throws java.rmi.RemoteException { super(); }
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController  controller;
    private IStatisticheService statisticheServiceMock;
    private Label               coperturaDettaglioLabel;
    private PieChart            coperturaChart;
    private ComboBox<String>    repartoCombo;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        statisticheServiceMock = mock(IStatisticheService.class);
        setField(controller, "statisticheService", statisticheServiceMock);

        repartoCombo = new ComboBox<>();
        repartoCombo.getItems().add("Pronto Soccorso");
        setField(controller, "repartoCombo", repartoCombo);

        setField(controller, "dataInizioPicker", new DatePicker());
        setField(controller, "dataFinePicker",   new DatePicker());

        coperturaChart = new PieChart();
        setField(controller, "coperturaChart", coperturaChart);

        coperturaDettaglioLabel = new Label();
        setField(controller, "coperturaDettaglioLabel", coperturaDettaglioLabel);
    }

    // ─── getReportOreLavorateReparto ──────────────────────────────────────────

    @Test
    void getReportOreLavorateReparto_delegaAlServizio() throws Exception {
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        Map<String, Integer> attesi = Map.of("Rossi Mario", 160);
        when(statisticheServiceMock.getOreLavorateReparto(2, dal, al)).thenReturn(attesi);

        Map<String, Integer> result = controller.getReportOreLavorateReparto(2, dal, al);

        assertEquals(attesi, result);
        verify(statisticheServiceMock).getOreLavorateReparto(2, dal, al);
    }

    @Test
    void getReportOreLavorateReparto_erroreDB_propagaEccezione() throws Exception {
        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class,
                () -> controller.getReportOreLavorateReparto(1, LocalDate.now(), LocalDate.now()));
    }

    @Test
    void getReportOreLavorateReparto_erroreRemoto_propagaEccezione() throws Exception {
        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenThrow(new java.rmi.RemoteException("timeout"));

        assertThrows(java.rmi.RemoteException.class,
                () -> controller.getReportOreLavorateReparto(1, LocalDate.now(), LocalDate.now()));
    }

    // ─── handleGeneraReport ───────────────────────────────────────────────────

    @Test
    void handleGeneraReport_repartoNull_mostraInfo() {
        // repartoCombo senza valore selezionato
        controller.handleGeneraReport(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(statisticheServiceMock);
    }

    @Test
    void handleGeneraReport_dateNull_mostraInfo() {
        repartoCombo.setValue("Pronto Soccorso");
        // picker senza valore → null
        controller.handleGeneraReport(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(statisticheServiceMock);
    }

    @Test
    void handleGeneraReport_campiValidi_popolaDatiReport() throws Exception {
        repartoCombo.setValue("Pronto Soccorso");

        // Aggiungi il reparto nella mappa interna
        Map<String, Integer> repartiMap = getField(controller, "repartiMap");
        repartiMap.put("Pronto Soccorso", 2);

        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dataInizioPicker", new DatePicker(dal));
        setField(controller, "dataFinePicker",   new DatePicker(al));

        Map<String, Integer> ore = new LinkedHashMap<>();
        ore.put("Rossi Mario", 160);
        ore.put("Bianchi Anna", 140);
        when(statisticheServiceMock.getOreLavorateReparto(2, dal, al)).thenReturn(ore);

        controller.handleGeneraReport(new ActionEvent());

        verify(statisticheServiceMock).getOreLavorateReparto(2, dal, al);

        ObservableList<Map.Entry<String, Integer>> datiReport = getField(controller, "datiReport");
        assertEquals(2, datiReport.size());
        assertFalse(coperturaDettaglioLabel.getText().isBlank(), "Label copertura deve essere valorizzata");
    }

    @Test
    void handleGeneraReport_erroreDB_mostraErrore() throws Exception {
        repartoCombo.setValue("Pronto Soccorso");
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.now()));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.now()));

        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleGeneraReport(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleEsportaCSV / handleEsportaPDF (report vuoto) ──────────────────

    @Test
    void handleEsportaCSV_reportVuoto_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di generare prima il report");
        verifyNoInteractions(statisticheServiceMock);
    }

    @Test
    void handleEsportaPDF_reportVuoto_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di generare prima il report");
        verifyNoInteractions(statisticheServiceMock);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static void setField(Object obj, String name, Object value) throws Exception {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try { Field f = cls.getDeclaredField(name); f.setAccessible(true); f.set(obj, value); return; }
            catch (NoSuchFieldException e) { cls = cls.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object obj, String name) throws Exception {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try { Field f = cls.getDeclaredField(name); f.setAccessible(true); return (T) f.get(obj); }
            catch (NoSuchFieldException e) { cls = cls.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }
}
