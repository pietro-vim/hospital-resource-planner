package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

/**
 * Test del controller capo reparto per la visualizzazione delle statistiche del reparto.
 * Verifica che il caricamento dei dati aggregati e il calcolo delle ore lavorate
 * producano i risultati attesi usando mock di IStatisticheService.
 *
 * @author Pietro Mezzatesta
 */
class StatisticheRepartoControllerTest extends JavaFxTestBase {

    static class TestableController extends StatisticheRepartoController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IStatisticheService statisticheServiceMock;
    private IRepartoService     repartoServiceMock;
    private Label               coperturaDettaglioLabel;
    private PieChart            coperturaChart;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        statisticheServiceMock = mock(IStatisticheService.class);
        repartoServiceMock     = mock(IRepartoService.class);

        setField(controller, "statisticheService",      statisticheServiceMock);
        setField(controller, "repartoService",          repartoServiceMock);
        setField(controller, "dataInizioPicker",        new DatePicker());
        setField(controller, "dataFinePicker",          new DatePicker());
        coperturaChart = new PieChart();
        setField(controller, "coperturaChart",          coperturaChart);
        coperturaDettaglioLabel = new Label();
        setField(controller, "coperturaDettaglioLabel", coperturaDettaglioLabel);
    }

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().chiudiSessione();
    }

    // ─── getOreLavorateReparto ────────────────────────────────────────────────

    @Test
    void getOreLavorateReparto_delegaAlServizio() throws Exception {
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        Map<String, Integer> attesi = Map.of("Rossi Mario", 160, "Bianchi Anna", 140);
        when(statisticheServiceMock.getOreLavorateReparto(2, dal, al)).thenReturn(attesi);

        Map<String, Integer> result = controller.getOreLavorateReparto(2, dal, al);

        assertEquals(attesi, result);
        verify(statisticheServiceMock).getOreLavorateReparto(2, dal, al);
    }

    @Test
    void getOreLavorateReparto_restituisceMappaVuota() throws Exception {
        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenReturn(Map.of());

        assertTrue(controller.getOreLavorateReparto(1, LocalDate.now(), LocalDate.now()).isEmpty());
    }

    @Test
    void getOreLavorateReparto_erroreDB_propagaEccezione() throws Exception {
        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class,
                () -> controller.getOreLavorateReparto(1, LocalDate.now(), LocalDate.now()));
    }

    // ─── getDistribuzioneTurniOperatore ───────────────────────────────────────

    @Test
    void getDistribuzioneTurniOperatore_delegaAlServizio() throws Exception {
        LocalDate dal = LocalDate.of(2025, 5, 1);
        LocalDate al  = LocalDate.of(2025, 5, 31);
        Map<String, Integer> attesi = Map.of("MATTINO", 12, "POMERIGGIO", 8, "NOTTE", 4);
        when(statisticheServiceMock.getDistribuzionePerTipoTurno(5, dal, al)).thenReturn(attesi);

        Map<String, Integer> result = controller.getDistribuzioneTurniOperatore(5, dal, al);

        assertEquals(attesi, result);
        verify(statisticheServiceMock).getDistribuzionePerTipoTurno(5, dal, al);
    }

    @Test
    void getDistribuzioneTurniOperatore_erroreDB_propagaEccezione() throws Exception {
        when(statisticheServiceMock.getDistribuzionePerTipoTurno(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class,
                () -> controller.getDistribuzioneTurniOperatore(1, LocalDate.now(), LocalDate.now()));
    }

    @Test
    void getDistribuzioneTurniOperatore_erroreRemoto_propagaEccezione() throws Exception {
        when(statisticheServiceMock.getDistribuzionePerTipoTurno(anyInt(), any(), any()))
                .thenThrow(new java.rmi.RemoteException("timeout"));

        assertThrows(java.rmi.RemoteException.class,
                () -> controller.getDistribuzioneTurniOperatore(1, LocalDate.now(), LocalDate.now()));
    }

    // ─── handleCalcola ────────────────────────────────────────────────────────

    @Test
    void handleCalcola_dateNull_mostraInfoESaltaServizi() {
        // dataInizioPicker e dataFinePicker senza valore → null
        controller.handleCalcola(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di specificare il periodo");
        verifyNoInteractions(statisticheServiceMock);
    }

    @Test
    void handleCalcola_senzaSessione_chiamaServizioConReparto0() throws Exception {
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dataInizioPicker", new DatePicker(dal));
        setField(controller, "dataFinePicker",   new DatePicker(al));

        Map<String, Integer> ore = new LinkedHashMap<>();
        ore.put("Rossi Mario", 160);
        ore.put("Bianchi Anna", 140);
        when(statisticheServiceMock.getOreLavorateReparto(0, dal, al)).thenReturn(ore);

        controller.handleCalcola(new ActionEvent());

        verify(statisticheServiceMock).getOreLavorateReparto(0, dal, al);
        // idReparto=0 → nessuna chiamata alle distribuzioni
        verify(statisticheServiceMock, never()).getDistribuzionePerTipoTurnoReparto(anyInt(), any(), any());

        ObservableList<Map.Entry<String, Integer>> datiOre = getField(controller, "datiOre");
        assertEquals(2, datiOre.size());
        assertFalse(coperturaDettaglioLabel.getText().isBlank(), "Label copertura deve essere valorizzata");
    }

    @Test
    void handleCalcola_conSessioneEReparto_chiamaTuttiServizi() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dataInizioPicker", new DatePicker(dal));
        setField(controller, "dataFinePicker",   new DatePicker(al));

        Reparto repartoMock = mock(Reparto.class);
        when(repartoMock.getId()).thenReturn(3);
        when(repartoServiceMock.getRepartoCapo(4)).thenReturn(repartoMock);

        Map<String, Integer> ore  = Map.of("Rossi Mario", 160);
        Map<String, Integer> dist = Map.of("MATTINO", 15, "NOTTE", 8);
        Map<String, Map<String, Integer>> distOp = Map.of("Rossi Mario", Map.of("MATTINO", 15));

        when(statisticheServiceMock.getOreLavorateReparto(3, dal, al)).thenReturn(ore);
        when(statisticheServiceMock.getDistribuzionePerTipoTurnoReparto(3, dal, al)).thenReturn(dist);
        when(statisticheServiceMock.getDistribuzionePerOperatoreETipoTurno(3, dal, al)).thenReturn(distOp);

        controller.handleCalcola(new ActionEvent());

        verify(statisticheServiceMock).getOreLavorateReparto(3, dal, al);
        verify(statisticheServiceMock).getDistribuzionePerTipoTurnoReparto(3, dal, al);
        verify(statisticheServiceMock).getDistribuzionePerOperatoreETipoTurno(3, dal, al);

        ObservableList<Map.Entry<String, Integer>> datiDist = getField(controller, "datiDist");
        assertEquals(2, datiDist.size());
    }

    @Test
    void handleCalcola_erroreDB_nonPropagaEccezione() throws Exception {
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.now()));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.now()));

        when(statisticheServiceMock.getOreLavorateReparto(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleCalcola(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleEsportaCSV / handleEsportaPDF (dati vuoti) ────────────────────

    @Test
    void handleEsportaCSV_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di calcolare prima");
        verifyNoInteractions(statisticheServiceMock);
    }

    @Test
    void handleEsportaPDF_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di calcolare prima");
        verifyNoInteractions(statisticheServiceMock);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static void apriSessione(int id, String username, int idOp, Ruolo ruolo) {
        SessionManager.getInstance().apriSessione(new UtenteSessioneDTO(id, username, ruolo, idOp));
    }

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
