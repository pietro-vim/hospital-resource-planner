package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per la gestione centralizzata delle richieste.
 * Verifica che approvazione, rifiuto e filtraggio delle richieste di ferie,
 * permessi e scambi funzionino correttamente con mock di IGestioneRichiesteService.
 *
 * @author Pietro Mezzatesta
 */
class GestioneRichiesteHRControllerTest extends JavaFxTestBase {

    static class TestableController extends GestioneRichiesteHRController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneRichiesteService richiesteServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        richiesteServiceMock = mock(IGestioneRichiesteService.class);
        setField(controller, "richiesteService", richiesteServiceMock);

        ComboBox<String> filtroTipoCombo = new ComboBox<>();
        filtroTipoCombo.getItems().setAll("TUTTI", "FERIE", "PERMESSO", "SCAMBIO");
        filtroTipoCombo.setValue("TUTTI");
        setField(controller, "filtroTipoCombo", filtroTipoCombo);

        ComboBox<Reparto> filtroRepartoCombo = new ComboBox<>();
        filtroRepartoCombo.setValue(null);
        setField(controller, "filtroRepartoCombo", filtroRepartoCombo);

        setField(controller, "richiesteTable",   new TableView<>());
        setField(controller, "capiTable",        new TableView<>());
        setField(controller, "motivazioneField", new TextField());
    }

    // ─── handleApprova / handleRifiuta ────────────────────────────────────────

    @Test
    void handleApprova_mostraMessaggioInformativoSenzaChiamareServizio() {
        controller.handleApprova(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleRifiuta_mostraMessaggioInformativoSenzaChiamareServizio() {
        controller.handleRifiuta(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    // ─── handleAggiorna ───────────────────────────────────────────────────────

    @Test
    void handleAggiorna_ricaricaRichiesteDalServizio() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(1, "FERIE");
        when(richiesteServiceMock.getTutteRichieste()).thenReturn(List.of(dto));

        controller.handleAggiorna(new ActionEvent());

        verify(richiesteServiceMock).getTutteRichieste();
    }

    @Test
    void handleAggiorna_filtroTipoFerie_mostraSoloFerie() throws Exception {
        RichiestaGestioneDTO ferie    = buildRichiesta(1, "FERIE");
        RichiestaGestioneDTO permesso = buildRichiesta(2, "PERMESSO");
        when(richiesteServiceMock.getTutteRichieste()).thenReturn(List.of(ferie, permesso));

        ComboBox<String> filtroTipo = getField(controller, "filtroTipoCombo");
        filtroTipo.setValue("FERIE");

        controller.handleAggiorna(new ActionEvent());

        ObservableList<RichiestaGestioneDTO> visibili = getField(controller, "visibili");
        assertEquals(1, visibili.size());
        assertEquals("FERIE", visibili.get(0).getTipo());
    }

    @Test
    void handleAggiorna_filtroTUTTI_mostraTutte() throws Exception {
        when(richiesteServiceMock.getTutteRichieste()).thenReturn(
                List.of(buildRichiesta(1, "FERIE"), buildRichiesta(2, "PERMESSO"), buildRichiesta(3, "SCAMBIO")));

        controller.handleAggiorna(new ActionEvent());

        ObservableList<RichiestaGestioneDTO> visibili = getField(controller, "visibili");
        assertEquals(3, visibili.size());
    }

    @Test
    void handleAggiorna_erroreServizio_nonPropagaEccezione() throws Exception {
        when(richiesteServiceMock.getTutteRichieste()).thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleAggiorna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    @Test
    void handleAggiorna_erroreRemoto_nonPropagaEccezione() throws Exception {
        when(richiesteServiceMock.getTutteRichieste()).thenThrow(new java.rmi.RemoteException("timeout"));

        assertDoesNotThrow(() -> controller.handleAggiorna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleApprovaCapi ────────────────────────────────────────────────────

    @Test
    void handleApprovaCapi_nessunaSelezione_mostraInfoSenzaChiamareServizio() {
        controller.handleApprovaCapi(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleApprovaCapi_conSelezione_approvaRichiestaEricarica() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(42, "FERIE");
        TableView<RichiestaGestioneDTO> capiTable = getField(controller, "capiTable");
        capiTable.setItems(FXCollections.observableArrayList(dto));
        capiTable.getSelectionModel().select(0);

        when(richiesteServiceMock.getTutteRichieste()).thenReturn(List.of());
        when(richiesteServiceMock.getRichiesteCapiDaApprovare()).thenReturn(List.of());

        controller.handleApprovaCapi(new ActionEvent());

        verify(richiesteServiceMock).approvaRichiesta(42);
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleApprovaCapi_erroreDB_nonPropagaEccezione() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(10, "PERMESSO");
        TableView<RichiestaGestioneDTO> capiTable = getField(controller, "capiTable");
        capiTable.setItems(FXCollections.observableArrayList(dto));
        capiTable.getSelectionModel().select(0);

        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).approvaRichiesta(anyInt());

        assertDoesNotThrow(() -> controller.handleApprovaCapi(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleRifiutaCapi ────────────────────────────────────────────────────

    @Test
    void handleRifiutaCapi_nessunaSelezione_mostraInfoSenzaChiamareServizio() {
        controller.handleRifiutaCapi(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleRifiutaCapi_senzaMotivazione_mostraInfoSenzaChiamareServizio() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(5, "SCAMBIO");
        TableView<RichiestaGestioneDTO> capiTable = getField(controller, "capiTable");
        capiTable.setItems(FXCollections.observableArrayList(dto));
        capiTable.getSelectionModel().select(0);

        controller.handleRifiutaCapi(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleRifiutaCapi_conMotivazione_rifiutaEricarica() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(33, "FERIE");
        TableView<RichiestaGestioneDTO> capiTable = getField(controller, "capiTable");
        capiTable.setItems(FXCollections.observableArrayList(dto));
        capiTable.getSelectionModel().select(0);

        TextField motivazioneField = getField(controller, "motivazioneField");
        motivazioneField.setText("Insufficiente copertura reparto");

        when(richiesteServiceMock.getTutteRichieste()).thenReturn(List.of());
        when(richiesteServiceMock.getRichiesteCapiDaApprovare()).thenReturn(List.of());

        controller.handleRifiutaCapi(new ActionEvent());

        verify(richiesteServiceMock).rifiutaRichiesta(33, "Insufficiente copertura reparto");
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleRifiutaCapi_erroreDB_nonPropagaEccezione() throws Exception {
        RichiestaGestioneDTO dto = buildRichiesta(7, "PERMESSO");
        TableView<RichiestaGestioneDTO> capiTable = getField(controller, "capiTable");
        capiTable.setItems(FXCollections.observableArrayList(dto));
        capiTable.getSelectionModel().select(0);

        TextField motivazioneField = getField(controller, "motivazioneField");
        motivazioneField.setText("Motivo valido");

        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).rifiutaRichiesta(anyInt(), any());

        assertDoesNotThrow(() -> controller.handleRifiutaCapi(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static RichiestaGestioneDTO buildRichiesta(int id, String tipo) {
        return new RichiestaGestioneDTO(id, "Rossi Mario", tipo,
                LocalDate.now(), LocalDate.now().plusDays(5), StatoRichiesta.IN_ATTESA);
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
