package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.PreferenzaTurno;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TableView;

@DisplayName("PianificazioneTurniController - utility methods via reflection")
/**
 * Test del controller capo reparto per la pianificazione manuale dei turni.
 * Verifica che salvataggio, eliminazione e visualizzazione del piano settimanale
 * si comportino correttamente con mock dei service.
 *
 * @author Pietro Mezzatesta
 */
class PianificazioneTurniControllerTest extends JavaFxTestBase {

    static class TestableController extends PianificazioneTurniController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneTurniService turniServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        turniServiceMock = mock(IGestioneTurniService.class);
        setField(controller, "turniService",     turniServiceMock);
        setField(controller, "dataInizioPicker", new DatePicker());
        setField(controller, "dataFinePicker",   new DatePicker());
        setField(controller, "violazioniArea",   new TextArea());
        setField(controller, "turniTable",       new TableView<TurnoCompletoDTO>());
    }

    // ─── utility: calcolaOre ──────────────────────────────────────────────────

    @Test
    void calcolaOre_tipiTurno_restituisceOreCorrette() throws Exception {
        Method m = PianificazioneTurniController.class.getDeclaredMethod("calcolaOre", TipoTurno.class);
        m.setAccessible(true);

        assertEquals(7,  m.invoke(controller, TipoTurno.MATTINO));
        assertEquals(7,  m.invoke(controller, TipoTurno.POMERIGGIO));
        assertEquals(10, m.invoke(controller, TipoTurno.NOTTE));
        assertEquals(0,  m.invoke(controller, TipoTurno.RIPOSO));
        assertEquals(0,  m.invoke(controller, (Object) null));
    }

    @Test
    void formatPreferenze_elencaGiorniETipiTurno() throws Exception {
        Method m = PianificazioneTurniController.class.getDeclaredMethod("formatPreferenze", List.class);
        m.setAccessible(true);

        PreferenzaTurno p1 = new PreferenzaTurno(1, 1, TipoTurno.MATTINO);
        PreferenzaTurno p2 = new PreferenzaTurno(1, 3, TipoTurno.NOTTE);

        String out = (String) m.invoke(controller, List.of(p1, p2));
        assertTrue(out.contains("Lun:"), "Deve contenere etichetta Lun");
        assertTrue(out.contains("MATTINO(1)"));
        assertTrue(out.contains("NOTTE(1)"));
    }

    // ─── getPianoTurni ────────────────────────────────────────────────────────

    @Test
    void getPianoTurni_delegaAlServizio() throws Exception {
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 7);
        when(turniServiceMock.getPianoTurniReparto(2, dal, al)).thenReturn(List.of());

        List<TurnoCompletoDTO> result = controller.getPianoTurni(2, dal, al);

        assertNotNull(result);
        verify(turniServiceMock).getPianoTurniReparto(2, dal, al);
    }

    @Test
    void getPianoTurni_erroreDB_propagaEccezione() throws Exception {
        when(turniServiceMock.getPianoTurniReparto(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class,
                () -> controller.getPianoTurni(1, LocalDate.now(), LocalDate.now().plusDays(6)));
    }

    // ─── assegnaTurno ─────────────────────────────────────────────────────────

    @Test
    void assegnaTurno_delegaAlServizio() throws Exception {
        Turno t = mock(Turno.class);
        controller.assegnaTurno(t);
        verify(turniServiceMock).assegnaTurno(t);
    }

    @Test
    void assegnaTurno_erroreValidazione_propagaEccezione() throws Exception {
        Turno t = mock(Turno.class);
        doThrow(new ValidazioneTurnoException("turno invalido")).when(turniServiceMock).assegnaTurno(t);
        assertThrows(ValidazioneTurnoException.class, () -> controller.assegnaTurno(t));
    }

    // ─── rimuoviTurno ─────────────────────────────────────────────────────────

    @Test
    void rimuoviTurno_delegaAlServizio() throws Exception {
        controller.rimuoviTurno(5);
        verify(turniServiceMock).rimuoviTurno(5);
    }

    @Test
    void rimuoviTurno_erroreDB_propagaEccezione() throws Exception {
        doThrow(new DatabaseException("db ko")).when(turniServiceMock).rimuoviTurno(anyInt());
        assertThrows(DatabaseException.class, () -> controller.rimuoviTurno(1));
    }

    // ─── handleCaricaPiano ────────────────────────────────────────────────────

    @Test
    void handleCaricaPiano_dataNull_mostraInfo() {
        // dataInizioPicker senza valore → null
        controller.handleCaricaPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere la data");
        verifyNoInteractions(turniServiceMock);
    }

    // ─── handleVerificaPiano ─────────────────────────────────────────────────

    @Test
    void handleVerificaPiano_dateNull_mostraInfo() {
        controller.handleVerificaPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleVerificaPiano_dateInvertite_mostraInfo() throws Exception {
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.of(2025, 7, 31)));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.of(2025, 7, 1)));
        controller.handleVerificaPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleVerificaPiano_nessunReparto_mostraInfo() throws Exception {
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.of(2025, 7, 1)));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.of(2025, 7, 7)));
        // nessuna sessione → getIdRepartoCorrente() = 0 ≤ 0
        controller.handleVerificaPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
    }

    // ─── handleEsportaCSV / handleEsportaPDF (dati vuoti) ────────────────────

    @Test
    void handleEsportaCSV_datiVuoti_mostraInfo() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(turniServiceMock);
    }

    @Test
    void handleEsportaPDF_datiVuoti_mostraInfo() {
        controller.handleEsportaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(turniServiceMock);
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
}
