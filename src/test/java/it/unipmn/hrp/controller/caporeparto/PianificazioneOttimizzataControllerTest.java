package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.AnalisiCoperturaPeriodo;
import it.unipmn.hrp.dto.PropostaTurnoDTO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IPianificazioneOttimizzataService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

/**
 * Test del controller capo reparto per la pianificazione ottimizzata dei turni.
 * Verifica la generazione automatica del piano turni e la gestione degli errori
 * tramite una sottoclasse che bypassa i dialoghi JavaFX.
 *
 * @author Ossama Boulakhdar
 */
class PianificazioneOttimizzataControllerTest extends JavaFxTestBase {

    static class TestableController extends PianificazioneOttimizzataController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IPianificazioneOttimizzataService pianifServiceMock;
    private Label infoLabel;
    private TextArea violazioniArea;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        pianifServiceMock = mock(IPianificazioneOttimizzataService.class);

        setField(controller, "pianifService",  pianifServiceMock);
        infoLabel = new Label();
        setField(controller, "infoLabel",      infoLabel);
        setField(controller, "dalPicker",      new DatePicker());
        setField(controller, "alPicker",       new DatePicker());
        violazioniArea = new TextArea();
        setField(controller, "violazioniArea", violazioniArea);
    }

    // ─── handleGeneraPiano ────────────────────────────────────────────────────

    @Test
    void handleGeneraPiano_nessunReparto_mostraInfoEnonChiamaServizio() {
        // idRepartoCorrente = -1 by default
        controller.handleGeneraPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare che non c'è un reparto associato");
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleGeneraPiano_dateNull_mostraInfo() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        // picker vuoti → null
        controller.handleGeneraPiano(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare le date");
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleGeneraPiano_dateInvertite_mostraInfo() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        setField(controller, "dalPicker", new DatePicker(LocalDate.of(2025, 6, 30)));
        setField(controller, "alPicker",  new DatePicker(LocalDate.of(2025, 6, 1)));

        controller.handleGeneraPiano(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare che la data inizio è dopo la data fine");
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleGeneraPiano_dateValide_popolaProposte() throws Exception {
        setField(controller, "idRepartoCorrente", 3);
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        PropostaTurnoDTO p1 = buildProposta(dal,                TipoTurno.MATTINO);
        PropostaTurnoDTO p2 = buildProposta(dal.plusDays(1),    TipoTurno.NOTTE);
        when(pianifServiceMock.generaPianoOttimizzato(3, dal, al)).thenReturn(List.of(p1, p2));

        controller.handleGeneraPiano(new ActionEvent());

        ObservableList<PropostaTurnoDTO> proposte = getField(controller, "proposte");
        assertEquals(2, proposte.size());
        verify(pianifServiceMock).generaPianoOttimizzato(3, dal, al);
    }

    @Test
    void handleGeneraPiano_risultatoVuoto_mostraInfoENessunaPropostaInLista() throws Exception {
        setField(controller, "idRepartoCorrente", 2);
        LocalDate dal = LocalDate.of(2025, 7, 1);
        LocalDate al  = LocalDate.of(2025, 7, 31);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        when(pianifServiceMock.generaPianoOttimizzato(anyInt(), any(), any())).thenReturn(List.of());

        controller.handleGeneraPiano(new ActionEvent());

        ObservableList<PropostaTurnoDTO> proposte = getField(controller, "proposte");
        assertTrue(proposte.isEmpty());
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleGeneraPiano_erroreDB_nonPropagaEccezione() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        setField(controller, "dalPicker", new DatePicker(LocalDate.now()));
        setField(controller, "alPicker",  new DatePicker(LocalDate.now().plusDays(7)));

        when(pianifServiceMock.generaPianoOttimizzato(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleGeneraPiano(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    @Test
    void handleGeneraPiano_erroreRemoto_nonPropagaEccezione() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        setField(controller, "dalPicker", new DatePicker(LocalDate.now()));
        setField(controller, "alPicker",  new DatePicker(LocalDate.now().plusDays(7)));

        when(pianifServiceMock.generaPianoOttimizzato(anyInt(), any(), any()))
                .thenThrow(new java.rmi.RemoteException("timeout"));

        assertDoesNotThrow(() -> controller.handleGeneraPiano(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleConfermaTutto ──────────────────────────────────────────────────

    @Test
    void handleConfermaTutto_proposteVuote_mostraInfoSenzaChiamareServizio() {
        controller.handleConfermaTutto(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleConfermaTutto_conProposte_confermaPianoECancellaLista() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        LocalDate dal = LocalDate.now();
        LocalDate al  = dal.plusDays(7);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        when(pianifServiceMock.generaPianoOttimizzato(1, dal, al))
                .thenReturn(List.of(buildProposta(dal, TipoTurno.MATTINO)));

        controller.handleGeneraPiano(new ActionEvent());

        ObservableList<PropostaTurnoDTO> proposte = getField(controller, "proposte");
        assertEquals(1, proposte.size());

        controller.handleConfermaTutto(new ActionEvent());

        verify(pianifServiceMock).confermaPiano(argThat(list -> list.size() == 1));
        assertTrue(proposte.isEmpty(), "Le proposte devono essere azzerate dopo la conferma");
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleConfermaTutto_erroreDB_nonPropagaEccezione() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        LocalDate dal = LocalDate.now();
        LocalDate al  = dal.plusDays(7);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        when(pianifServiceMock.generaPianoOttimizzato(1, dal, al))
                .thenReturn(List.of(buildProposta(dal, TipoTurno.NOTTE)));
        controller.handleGeneraPiano(new ActionEvent());

        doThrow(new DatabaseException("db ko")).when(pianifServiceMock).confermaPiano(any());

        assertDoesNotThrow(() -> controller.handleConfermaTutto(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleVerificaCopertura ──────────────────────────────────────────────

    @Test
    void handleVerificaCopertura_nessunReparto_nonChiamaServizio() {
        controller.handleVerificaCopertura(new ActionEvent());
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleVerificaCopertura_dateNull_nonChiamaServizio() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        // picker vuoti
        controller.handleVerificaCopertura(new ActionEvent());
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleVerificaCopertura_pianoDalDB_conforme_aggiornainfoLabel() throws Exception {
        setField(controller, "idRepartoCorrente", 2);
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        AnalisiCoperturaPeriodo analisi = new AnalisiCoperturaPeriodo(List.of(), List.of());
        when(pianifServiceMock.analizzaCopertura(2, dal, al)).thenReturn(analisi);

        controller.handleVerificaCopertura(new ActionEvent());

        verify(pianifServiceMock).analizzaCopertura(2, dal, al);
        assertTrue(infoLabel.getText().contains("conforme"),
                "Label deve indicare conformità: " + infoLabel.getText());
    }

    @Test
    void handleVerificaCopertura_conViolazioni_mostraDettagliViolazioni() throws Exception {
        setField(controller, "idRepartoCorrente", 2);
        LocalDate dal = LocalDate.of(2025, 6, 1);
        LocalDate al  = LocalDate.of(2025, 6, 30);
        setField(controller, "dalPicker", new DatePicker(dal));
        setField(controller, "alPicker",  new DatePicker(al));

        AnalisiCoperturaPeriodo analisi = new AnalisiCoperturaPeriodo(
                List.of("2025-06-01: NOTTE scoperta"),
                List.of("Riposo minimo violato"));
        when(pianifServiceMock.analizzaCopertura(2, dal, al)).thenReturn(analisi);

        controller.handleVerificaCopertura(new ActionEvent());

        assertTrue(violazioniArea.getText().contains("LACUNE"),
                "Area deve mostrare le lacune: " + violazioniArea.getText());
        assertTrue(violazioniArea.getText().contains("VIOLAZIONI"),
                "Area deve mostrare le violazioni: " + violazioniArea.getText());
    }

    @Test
    void handleVerificaCopertura_erroreDB_nonPropagaEccezione() throws Exception {
        setField(controller, "idRepartoCorrente", 1);
        setField(controller, "dalPicker", new DatePicker(LocalDate.now()));
        setField(controller, "alPicker",  new DatePicker(LocalDate.now().plusDays(7)));

        when(pianifServiceMock.analizzaCopertura(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleVerificaCopertura(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleEsportaCSV / handleEsportaPDF (proposte vuote) ────────────────

    @Test
    void handleEsportaCSV_proposteVuote_mostraInfoSenzaChiamareServizio() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(pianifServiceMock);
    }

    @Test
    void handleEsportaPDF_proposteVuote_mostraInfoSenzaChiamareServizio() {
        controller.handleEsportaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(pianifServiceMock);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static PropostaTurnoDTO buildProposta(LocalDate data, TipoTurno tipo) {
        return new PropostaTurnoDTO(data, tipo, 1, "Rossi Mario", 3, "Pronto Soccorso", 0.85);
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
