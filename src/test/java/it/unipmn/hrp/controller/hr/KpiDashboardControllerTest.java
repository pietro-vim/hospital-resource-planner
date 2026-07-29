package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.KpiRepartoDTO;
import it.unipmn.hrp.service.interfaces.IKpiService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

/**
 * Test del controller HR per la dashboard KPI di reparto.
 * Verifica che il caricamento degli indicatori di prestazione e la selezione
 * del reparto aggiornino correttamente la vista usando mock di IStatisticheService.
 *
 * @author Pietro Mezzatesta
 */
class KpiDashboardControllerTest extends JavaFxTestBase {

    static class TestableController extends KpiDashboardController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IKpiService kpiServiceMock;
    private ObservableList<KpiRepartoDTO> dati;
    private Label riepilogoLabel;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        kpiServiceMock = mock(IKpiService.class);

        setField(controller, "kpiService", kpiServiceMock);

        dati = FXCollections.observableArrayList();
        setField(controller, "dati", dati);
        riepilogoLabel = new Label();
        setField(controller, "riepilogoLabel", riepilogoLabel);
        setField(controller, "kpiTable", new TableView<>());
        setField(controller, "dalPicker", new DatePicker());
        setField(controller, "alPicker",  new DatePicker());
    }

    // ─── handleGeneraKpi ──────────────────────────────────────────────────────

    @Test
    void handleGeneraKpi_dateNull_nonChiamaServizio() throws Exception {
        controller.handleGeneraKpi(new ActionEvent());
        verifyNoInteractions(kpiServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare le date");
    }

    @Test
    void handleGeneraKpi_dalDopoAl_nonChiamaServizio() throws Exception {
        setField(controller, "dalPicker", new DatePicker(LocalDate.of(2025, 6, 30)));
        setField(controller, "alPicker",  new DatePicker(LocalDate.of(2025, 6, 1)));

        controller.handleGeneraKpi(new ActionEvent());

        verifyNoInteractions(kpiServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare che le date sono invertite");
    }

    @Test
    void handleGeneraKpi_dateValide_popola_dati() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        KpiRepartoDTO kpi = buildKpi("Pronto Soccorso", 80, 4, 95.0, 120, 8);
        when(kpiServiceMock.getKpiTuttiReparti(inizio, fine)).thenReturn(List.of(kpi));

        controller.handleGeneraKpi(new ActionEvent());

        assertEquals(1, dati.size());
        assertEquals("Pronto Soccorso", dati.get(0).getNomeReparto());
        verify(kpiServiceMock).getKpiTuttiReparti(inizio, fine);
    }

    @Test
    void handleGeneraKpi_piuReparti_calcolaRiepilogoCorrettamente() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        KpiRepartoDTO k1 = buildKpi("PS",       80, 0, 100.0, 200, 0);
        KpiRepartoDTO k2 = buildKpi("Ortopedia", 70, 5, 93.3, 180, 4);
        when(kpiServiceMock.getKpiTuttiReparti(inizio, fine)).thenReturn(List.of(k1, k2));

        controller.handleGeneraKpi(new ActionEvent());

        assertEquals(2, dati.size());
        String riepilogo = riepilogoLabel.getText();
        assertTrue(riepilogo.contains("2"), "Deve indicare 2 reparti: " + riepilogo);
    }

    @Test
    void handleGeneraKpi_nessunoRisultato_datiVuoti() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        when(kpiServiceMock.getKpiTuttiReparti(inizio, fine)).thenReturn(List.of());

        controller.handleGeneraKpi(new ActionEvent());

        assertTrue(dati.isEmpty());
    }

    @Test
    void handleGeneraKpi_erroreServizio_nonPropagaEccezione() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        when(kpiServiceMock.getKpiTuttiReparti(any(), any()))
                .thenThrow(new it.unipmn.hrp.exception.DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleGeneraKpi(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty(), "Deve registrare l'errore");
    }

    @Test
    void handleGeneraKpi_erroreRemoto_nonPropagaEccezione() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        when(kpiServiceMock.getKpiTuttiReparti(any(), any()))
                .thenThrow(new java.rmi.RemoteException("timeout"));

        assertDoesNotThrow(() -> controller.handleGeneraKpi(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty(), "Deve registrare l'errore remoto");
    }

    @Test
    void handleGeneraKpi_oreStraordinario_sommateCorrettamente() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(inizio));
        setField(controller, "alPicker",  new DatePicker(fine));

        KpiRepartoDTO k1 = buildKpi("PS",       80, 0, 100.0, 200, 12);
        KpiRepartoDTO k2 = buildKpi("Ortopedia", 70, 5, 90.0, 180, 8);
        when(kpiServiceMock.getKpiTuttiReparti(inizio, fine)).thenReturn(List.of(k1, k2));

        controller.handleGeneraKpi(new ActionEvent());

        String riepilogo = riepilogoLabel.getText();
        assertTrue(riepilogo.contains("20"), "Ore straordinario totali (12+8=20): " + riepilogo);
    }

    // ─── handleEsportaCSV / handleEsportaPDF (dati vuoti) ────────────────────

    @Test
    void handleEsportaCSV_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di generare prima i KPI");
        verifyNoInteractions(kpiServiceMock);
    }

    @Test
    void handleEsportaPDF_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di generare prima i KPI");
        verifyNoInteractions(kpiServiceMock);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static KpiRepartoDTO buildKpi(String nome, int turniPian, int turniScop,
                                          double copertura, int oreOrd, int oreStr) {
        KpiRepartoDTO k = new KpiRepartoDTO(nome);
        k.setTotaleTurniPianificati(turniPian);
        k.setTurniScoperti(turniScop);
        k.setPercentualeCopertura(copertura);
        k.setOreOrdinarie(oreOrd);
        k.setOreStrordinario(oreStr);
        return k;
    }

    private static void setField(Object obj, String name, Object value) throws Exception {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try { Field f = cls.getDeclaredField(name); f.setAccessible(true); f.set(obj, value); return; }
            catch (NoSuchFieldException e) { cls = cls.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }
}
