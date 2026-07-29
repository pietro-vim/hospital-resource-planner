package it.unipmn.hrp.controller.personale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.FXCollections;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller personale sanitario per la proposta e accettazione di scambi di turno.
 * Verifica che la selezione del turno da scambiare, la proposta al collega e la risposta
 * alle proposte ricevute siano gestite correttamente con mock dei service e DAO coinvolti.
 *
 * @author Ossama Boulakhdar
 */
class ScambioTurniControllerTest extends JavaFxTestBase {

    static class TestableController extends ScambioTurniController {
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
        setField(controller, "scambiRicevutiTable", new TableView<>());
        setField(controller, "noteField", new TextField());
    }

    // ─── proponiScambio ───────────────────────────────────────────────────────

    @Test
    void proponiScambio_creaRichiestaScambioCorrettamente() throws Exception {
        controller.proponiScambio(1, 10, 2, 20, "Cambio urgente");

        verify(richiesteServiceMock).creaRichiestaScambio(argThat(r ->
                r.getIdOperatore()           == 1 &&
                r.getIdTurnoProponente()     == 10 &&
                r.getIdOperatoreDesiderato() == 2 &&
                r.getIdTurnoDesiderato()     == 20 &&
                "Cambio urgente".equals(r.getNote())
        ));
    }

    @Test
    void proponiScambio_noteVuote_creaRichiestaIgualmente() throws Exception {
        controller.proponiScambio(3, 11, 4, 22, "");

        verify(richiesteServiceMock).creaRichiestaScambio(argThat(r ->
                r.getIdOperatore() == 3 &&
                "".equals(r.getNote())
        ));
    }

    @Test
    void proponiScambio_statoIniziale_IN_ATTESA() throws Exception {
        controller.proponiScambio(1, 10, 2, 20, "note");

        verify(richiesteServiceMock).creaRichiestaScambio(argThat(r ->
                r.getStato() == StatoRichiesta.IN_ATTESA
        ));
    }

    @Test
    void proponiScambio_erroreRemoto_propagaRemoteException() throws Exception {
        doThrow(new RemoteException("timeout"))
                .when(richiesteServiceMock).creaRichiestaScambio(any());

        assertThrows(RemoteException.class,
                () -> controller.proponiScambio(1, 10, 2, 20, "note"));
    }

    @Test
    void proponiScambio_erroreDatabase_propagaDatabaseException() throws Exception {
        doThrow(new DatabaseException("db ko"))
                .when(richiesteServiceMock).creaRichiestaScambio(any());

        assertThrows(DatabaseException.class,
                () -> controller.proponiScambio(1, 10, 2, 20, "note"));
    }

    // ─── accettaScambio ───────────────────────────────────────────────────────

    @Test
    void accettaScambio_delegaAlServizio() throws Exception {
        controller.accettaScambio(55);
        verify(richiesteServiceMock).accettaScambioDestinatario(55);
    }

    @Test
    void accettaScambio_erroreRemoto_propagaRemoteException() throws Exception {
        doThrow(new RemoteException("ko"))
                .when(richiesteServiceMock).accettaScambioDestinatario(anyInt());

        assertThrows(RemoteException.class, () -> controller.accettaScambio(1));
    }

    // ─── rifiutaScambio ───────────────────────────────────────────────────────

    @Test
    void rifiutaScambio_delegaAlServizio() throws Exception {
        controller.rifiutaScambio(77);
        verify(richiesteServiceMock).rifiutaScambioDestinatario(77);
    }

    @Test
    void rifiutaScambio_erroreRemoto_propagaRemoteException() throws Exception {
        doThrow(new RemoteException("ko"))
                .when(richiesteServiceMock).rifiutaScambioDestinatario(anyInt());

        assertThrows(RemoteException.class, () -> controller.rifiutaScambio(1));
    }

    // ─── handleAccetta / handleRifiuta (con/senza selezione) ─────────────────

    @Test
    void handleAccetta_nessunaSelezione_nonChiamaServizio() throws Exception {
        controller.handleAccetta(new javafx.event.ActionEvent());
        verifyNoInteractions(richiesteServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare uno scambio");
    }

    @Test
    void handleAccetta_conSelezione_chiama_accettaScambioDestinatario() throws Exception {
        RichiestaScambio scambio = buildScambio(33);
        TableView<RichiestaScambio> table = getField(controller, "scambiRicevutiTable");
        table.setItems(FXCollections.observableArrayList(scambio));
        table.getSelectionModel().select(0);

        when(richiesteServiceMock.getScambiRicevutiInAttesa(anyInt())).thenReturn(List.of());

        controller.handleAccetta(new javafx.event.ActionEvent());

        verify(richiesteServiceMock).accettaScambioDestinatario(33);
    }

    @Test
    void handleRifiuta_nessunaSelezione_nonChiamaServizio() throws Exception {
        controller.handleRifiuta(new javafx.event.ActionEvent());
        verifyNoInteractions(richiesteServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare uno scambio");
    }

    @Test
    void handleRifiuta_conSelezione_chiama_rifiutaScambioDestinatario() throws Exception {
        RichiestaScambio scambio = buildScambio(44);
        TableView<RichiestaScambio> table = getField(controller, "scambiRicevutiTable");
        table.setItems(FXCollections.observableArrayList(scambio));
        table.getSelectionModel().select(0);

        when(richiesteServiceMock.getScambiRicevutiInAttesa(anyInt())).thenReturn(List.of());

        controller.handleRifiuta(new javafx.event.ActionEvent());

        verify(richiesteServiceMock).rifiutaScambioDestinatario(44);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static RichiestaScambio buildScambio(int id) {
        return new RichiestaScambio(id, 1, LocalDate.now(), StatoRichiesta.IN_ATTESA, "note", 10, 20, 2);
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
