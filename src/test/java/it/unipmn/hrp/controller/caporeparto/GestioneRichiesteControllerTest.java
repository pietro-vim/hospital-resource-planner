package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller del capo reparto per la gestione delle richieste di ferie e permessi.
 * Verifica che approvazione, rifiuto e caricamento dati funzionino correttamente usando
 * una sottoclasse testabile che intercetta i dialoghi JavaFX.
 *
 * @author Pietro Mezzatesta
 */
class GestioneRichiesteControllerTest extends JavaFxTestBase {

    /** Sottoclasse che sostituisce i dialoghi UI con raccolta in-memory. */
    static class TestableController extends GestioneRichiesteController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneRichiesteService richiesteServiceMock;
    private IRepartoService repartoServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();

        richiesteServiceMock = mock(IGestioneRichiesteService.class);
        repartoServiceMock   = mock(IRepartoService.class);

        setField(controller, "richiesteService", richiesteServiceMock);
        setField(controller, "repartoService",   repartoServiceMock);

        setField(controller, "richiesteTable",   new TableView<>());
        setField(controller, "motivazioneField", new TextField());
    }

    // ─── caricaRichiesteInAttesa ──────────────────────────────────────────────

    @Test
    void caricaRichiesteInAttesa_delegaAlServizio() throws Exception {
        RichiestaGestioneDTO dto = buildDto(1, "Mancini Paolo", "FERIE");
        when(richiesteServiceMock.getRichiesteInAttesaReparto(5)).thenReturn(List.of(dto));

        List<RichiestaGestioneDTO> result = controller.caricaRichiesteInAttesa(5);

        assertEquals(1, result.size());
        assertEquals("Mancini Paolo", result.get(0).getRichiedente());
        verify(richiesteServiceMock).getRichiesteInAttesaReparto(5);
    }

    @Test
    void caricaRichiesteInAttesa_repartoVuoto_restituisceListaVuota() throws Exception {
        when(richiesteServiceMock.getRichiesteInAttesaReparto(99)).thenReturn(List.of());
        assertTrue(controller.caricaRichiesteInAttesa(99).isEmpty());
    }

    @Test
    void caricaRichiesteInAttesa_eccezioneRemota_lancia_DatabaseException() throws Exception {
        when(richiesteServiceMock.getRichiesteInAttesaReparto(anyInt()))
                .thenThrow(new java.rmi.RemoteException("rete giù"));
        assertThrows(DatabaseException.class, () -> controller.caricaRichiesteInAttesa(1));
    }

    // ─── approva ─────────────────────────────────────────────────────────────

    @Test
    void approva_delegaAlServizio() throws Exception {
        controller.approva(42);
        verify(richiesteServiceMock).approvaRichiesta(42);
    }

    @Test
    void approva_eccezioneRemota_lancia_DatabaseException() throws Exception {
        doThrow(new java.rmi.RemoteException("timeout"))
                .when(richiesteServiceMock).approvaRichiesta(anyInt());
        assertThrows(DatabaseException.class, () -> controller.approva(1));
    }

    // ─── rifiuta ─────────────────────────────────────────────────────────────

    @Test
    void rifiuta_delegaAlServizioConMotivazione() throws Exception {
        controller.rifiuta(7, "Organico insufficiente");
        verify(richiesteServiceMock).rifiutaRichiesta(7, "Organico insufficiente");
    }

    @Test
    void rifiuta_motivazioneVuota_delegaIgualmente() throws Exception {
        controller.rifiuta(3, "");
        verify(richiesteServiceMock).rifiutaRichiesta(3, "");
    }

    @Test
    void rifiuta_eccezioneRemota_lancia_DatabaseException() throws Exception {
        doThrow(new java.rmi.RemoteException("ko"))
                .when(richiesteServiceMock).rifiutaRichiesta(anyInt(), anyString());
        assertThrows(DatabaseException.class, () -> controller.rifiuta(1, "mot"));
    }

    // ─── approvaScambio ──────────────────────────────────────────────────────

    @Test
    void approvaScambio_delegaAlServizio() throws Exception {
        controller.approvaScambio(15);
        verify(richiesteServiceMock).accettaScambioDestinatario(15);
    }

    @Test
    void approvaScambio_eccezioneRemota_lancia_DatabaseException() throws Exception {
        doThrow(new java.rmi.RemoteException("ko"))
                .when(richiesteServiceMock).accettaScambioDestinatario(anyInt());
        assertThrows(DatabaseException.class, () -> controller.approvaScambio(5));
    }

    // ─── handleApprova (con/senza selezione) ─────────────────────────────────

    @Test
    void handleApprova_nessunaSelezione_nonChiamaServizio() throws Exception {
        controller.handleApprova(new ActionEvent());
        verifyNoInteractions(richiesteServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve mostrare messaggio di selezione richiesta");
    }

    @Test
    void handleApprova_conSelezione_chiama_approvaRichiesta() throws Exception {
        UtenteSessioneDTO utente = new UtenteSessioneDTO(1, "capo", Ruolo.CAPO_REPARTO, 10);
        SessionManager.getInstance().apriSessione(utente);

        RichiestaGestioneDTO dto = buildDto(42, "Romano Elena", "PERMESSO");
        TableView<RichiestaGestioneDTO> table = getField(controller, "richiesteTable");
        table.setItems(FXCollections.observableArrayList(dto));
        table.getSelectionModel().select(0);

        when(richiesteServiceMock.getRichiesteInAttesaReparto(anyInt())).thenReturn(List.of());

        controller.handleApprova(new ActionEvent());

        verify(richiesteServiceMock).approvaRichiesta(42);

        SessionManager.getInstance().chiudiSessione();
    }

    // ─── handleRifiuta (con/senza selezione, con/senza motivazione) ──────────

    @Test
    void handleRifiuta_nessunaSelezione_nonChiamaServizio() throws Exception {
        controller.handleRifiuta(new ActionEvent());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleRifiuta_motivazioneVuota_nonChiamaServizio() throws Exception {
        RichiestaGestioneDTO dto = buildDto(1, "Test", "FERIE");
        TableView<RichiestaGestioneDTO> table = getField(controller, "richiesteTable");
        table.setItems(FXCollections.observableArrayList(dto));
        table.getSelectionModel().select(0);

        TextField mot = getField(controller, "motivazioneField");
        mot.setText("");

        controller.handleRifiuta(new ActionEvent());

        verify(richiesteServiceMock, never()).rifiutaRichiesta(anyInt(), anyString());
    }

    @Test
    void handleRifiuta_conSelezioneEMotivazione_chiama_rifiutaRichiesta() throws Exception {
        UtenteSessioneDTO utente = new UtenteSessioneDTO(1, "capo", Ruolo.CAPO_REPARTO, 10);
        SessionManager.getInstance().apriSessione(utente);

        RichiestaGestioneDTO dto = buildDto(88, "Verdi Marco", "FERIE");
        TableView<RichiestaGestioneDTO> table = getField(controller, "richiesteTable");
        table.setItems(FXCollections.observableArrayList(dto));
        table.getSelectionModel().select(0);

        TextField mot = getField(controller, "motivazioneField");
        mot.setText("Copertura minima non garantita");

        when(richiesteServiceMock.getRichiesteInAttesaReparto(anyInt())).thenReturn(List.of());
        when(repartoServiceMock.getRepartoCapo(anyInt())).thenReturn(null);

        controller.handleRifiuta(new ActionEvent());

        verify(richiesteServiceMock).rifiutaRichiesta(88, "Copertura minima non garantita");

        SessionManager.getInstance().chiudiSessione();
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static RichiestaGestioneDTO buildDto(int id, String richiedente, String tipo) {
        return new RichiestaGestioneDTO(id, richiedente, tipo,
                LocalDate.now(), LocalDate.now().plusDays(3), StatoRichiesta.IN_ATTESA);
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
