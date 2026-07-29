package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Contratto;
import it.unipmn.hrp.service.interfaces.IMonitoraggioService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

/**
 * Test del controller HR per il monitoraggio delle scadenze di certificazioni e contratti.
 * Verifica che il caricamento degli elementi in scadenza e l'invio delle notifiche
 * avvengano correttamente tramite mock di IMonitoraggioService.
 *
 * @author Ossama Boulakhdar
 */
class MonitoraggioScadenzeControllerTest extends JavaFxTestBase {

    static class TestableController extends MonitoraggioScadenzeController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IMonitoraggioService monitoraggioServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        monitoraggioServiceMock = mock(IMonitoraggioService.class);
        setField(controller, "monitoraggioService", monitoraggioServiceMock);

        Spinner<Integer> spinner = new Spinner<>();
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 60));
        setField(controller, "giorniSpinner", spinner);

        setField(controller, "certRepartoCombo",    new ComboBox<>());
        setField(controller, "certOperatoreCombo",  new ComboBox<>());
        setField(controller, "certTipoCombo",       new ComboBox<>());
        setField(controller, "contrRepartoCombo",   new ComboBox<>());
        setField(controller, "contrOperatoreCombo", new ComboBox<>());
        setField(controller, "contrTipoCombo",      new ComboBox<>());
    }

    // ─── getCertificazioniInScadenza ──────────────────────────────────────────

    @Test
    void getCertificazioniInScadenza_delegaAlServizioConPreavviso60() throws Exception {
        Certificazione c = buildCert(1, TipoCertificazione.BLS, LocalDate.now().plusDays(30));
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of(c));

        List<Certificazione> result = controller.getCertificazioniInScadenza();

        assertEquals(1, result.size());
        assertEquals(TipoCertificazione.BLS, result.get(0).getTipo());
        verify(monitoraggioServiceMock).getCertificazioniInScadenza(60);
    }

    @Test
    void getCertificazioniInScadenza_listaVuota_restituisceListaVuota() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of());
        assertTrue(controller.getCertificazioniInScadenza().isEmpty());
    }

    @Test
    void getCertificazioniInScadenza_erroreDB_propagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60))
                .thenThrow(new DatabaseException("db ko"));
        assertThrows(DatabaseException.class, () -> controller.getCertificazioniInScadenza());
    }

    @Test
    void getCertificazioniInScadenza_erroreRemoto_propagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60))
                .thenThrow(new RemoteException("timeout"));
        assertThrows(RemoteException.class, () -> controller.getCertificazioniInScadenza());
    }

    // ─── getContrattiInScadenza ───────────────────────────────────────────────

    @Test
    void getContrattiInScadenza_delegaAlServizioConPreavviso60() throws Exception {
        Contratto c = buildContratto(1, TipoContratto.TEMPO_DETERMINATO, LocalDate.now().plusMonths(1));
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of(c));

        List<Contratto> result = controller.getContrattiInScadenza();

        assertEquals(1, result.size());
        assertEquals(TipoContratto.TEMPO_DETERMINATO, result.get(0).getTipo());
        verify(monitoraggioServiceMock).getContrattiInScadenza(60);
    }

    @Test
    void getContrattiInScadenza_erroreDB_propagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getContrattiInScadenza(60))
                .thenThrow(new DatabaseException("db ko"));
        assertThrows(DatabaseException.class, () -> controller.getContrattiInScadenza());
    }

    @Test
    void getContrattiInScadenza_erroreRemoto_propagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getContrattiInScadenza(60))
                .thenThrow(new RemoteException("rete giù"));
        assertThrows(RemoteException.class, () -> controller.getContrattiInScadenza());
    }

    // ─── handleAggiorna ───────────────────────────────────────────────────────

    @Test
    void handleAggiorna_chiamaEntrambiIServiziConValoreSpinner() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of());
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of());

        controller.handleAggiorna(new ActionEvent());

        verify(monitoraggioServiceMock).getCertificazioniInScadenza(60);
        verify(monitoraggioServiceMock).getContrattiInScadenza(60);
    }

    @Test
    void handleAggiorna_popolaDatiCert_senzaFiltriAttivi() throws Exception {
        Certificazione c1 = buildCert(1, TipoCertificazione.BLS,  LocalDate.now().plusDays(10));
        Certificazione c2 = buildCert(2, TipoCertificazione.ACLS, LocalDate.now().plusDays(50));
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of(c1, c2));
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of());

        controller.handleAggiorna(new ActionEvent());

        ObservableList<Certificazione> datiCert = getField(controller, "datiCert");
        assertEquals(2, datiCert.size());
    }

    @Test
    void handleAggiorna_filtraCertPerTipo_restituiscesoloBLS() throws Exception {
        Certificazione bls  = buildCert(1, TipoCertificazione.BLS,  LocalDate.now().plusDays(10));
        Certificazione acls = buildCert(2, TipoCertificazione.ACLS, LocalDate.now().plusDays(20));
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of(bls, acls));
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of());

        ComboBox<TipoCertificazione> tipoCombo = getField(controller, "certTipoCombo");
        tipoCombo.setValue(TipoCertificazione.BLS);

        controller.handleAggiorna(new ActionEvent());

        ObservableList<Certificazione> datiCert = getField(controller, "datiCert");
        assertEquals(1, datiCert.size());
        assertEquals(TipoCertificazione.BLS, datiCert.get(0).getTipo());
    }

    @Test
    void handleAggiorna_popolaDatiContr_senzaFiltriAttivi() throws Exception {
        Contratto c = buildContratto(1, TipoContratto.TEMPO_DETERMINATO, LocalDate.now().plusMonths(2));
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of());
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of(c));

        controller.handleAggiorna(new ActionEvent());

        ObservableList<Contratto> datiContr = getField(controller, "datiContr");
        assertEquals(1, datiContr.size());
        assertEquals(TipoContratto.TEMPO_DETERMINATO, datiContr.get(0).getTipo());
    }

    @Test
    void handleAggiorna_filtraContrPerTipo_restituiscesoloTempoDeterminato() throws Exception {
        Contratto td = buildContratto(1, TipoContratto.TEMPO_DETERMINATO,  LocalDate.now().plusMonths(1));
        Contratto ti = buildContratto(2, TipoContratto.TEMPO_INDETERMINATO, LocalDate.now().plusYears(5));
        when(monitoraggioServiceMock.getCertificazioniInScadenza(60)).thenReturn(List.of());
        when(monitoraggioServiceMock.getContrattiInScadenza(60)).thenReturn(List.of(td, ti));

        ComboBox<TipoContratto> contrCombo = getField(controller, "contrTipoCombo");
        contrCombo.setValue(TipoContratto.TEMPO_DETERMINATO);

        controller.handleAggiorna(new ActionEvent());

        ObservableList<Contratto> datiContr = getField(controller, "datiContr");
        assertEquals(1, datiContr.size());
        assertEquals(TipoContratto.TEMPO_DETERMINATO, datiContr.get(0).getTipo());
    }

    @Test
    void handleAggiorna_erroreDB_nonPropagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(anyInt()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleAggiorna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    @Test
    void handleAggiorna_erroreRemoto_nonPropagaEccezione() throws Exception {
        when(monitoraggioServiceMock.getCertificazioniInScadenza(anyInt()))
                .thenThrow(new RemoteException("timeout"));

        assertDoesNotThrow(() -> controller.handleAggiorna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static Certificazione buildCert(int id, TipoCertificazione tipo, LocalDate scadenza) {
        return new Certificazione(id, 1, tipo, LocalDate.now().minusYears(2), scadenza, "Ente Test");
    }

    private static Contratto buildContratto(int id, TipoContratto tipo, LocalDate fine) {
        return new Contratto(id, 1, tipo, LocalDate.now().minusYears(1), fine, 36);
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
