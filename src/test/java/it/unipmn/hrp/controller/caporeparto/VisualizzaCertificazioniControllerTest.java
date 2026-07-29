package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;

/**
 * Test del controller capo reparto per la visualizzazione delle certificazioni.
 * Verifica che il caricamento, il filtraggio per operatore e le operazioni di
 * export siano eseguiti correttamente tramite mock dei service coinvolti.
 *
 * @author Ossama Boulakhdar
 */
class VisualizzaCertificazioniControllerTest extends JavaFxTestBase {

    static class TestableController extends VisualizzaCertificazioniController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneAnagraficaService anagraficaServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        anagraficaServiceMock = mock(IGestioneAnagraficaService.class);
        setField(controller, "anagraficaService", anagraficaServiceMock);

        ComboBox<String> opCombo = new ComboBox<>();
        opCombo.getItems().addAll("Tutti");
        opCombo.setValue("Tutti");
        setField(controller, "operatoreCombo", opCombo);
    }

    // ─── getCertificazioniOperatore ───────────────────────────────────────────

    @Test
    void getCertificazioniOperatore_restituisceListaDallOperatore() {
        Operatore op = new Operatore();
        Certificazione c1 = new Certificazione(1, 2, TipoCertificazione.BLS,
                LocalDate.now().minusYears(1), LocalDate.now().plusDays(30), "Ente");
        Certificazione c2 = new Certificazione(2, 2, TipoCertificazione.ACLS,
                LocalDate.now().minusYears(2), LocalDate.now().minusDays(1), "Ente2");
        op.setCertificazioni(List.of(c1, c2));

        List<Certificazione> list = controller.getCertificazioniOperatore(op);

        assertEquals(2, list.size());
        assertTrue(list.get(0).isValida());
        assertFalse(list.get(1).isValida());
    }

    // ─── getOperatoriReparto ──────────────────────────────────────────────────

    @Test
    void getOperatoriReparto_delegaAlServizio() throws Exception {
        Operatore op1 = new Operatore();
        op1.setId(1); op1.setNome("Mario"); op1.setCognome("Rossi");
        when(anagraficaServiceMock.getOperatoriReparto(3)).thenReturn(List.of(op1));

        List<Operatore> result = controller.getOperatoriReparto(3);

        assertEquals(1, result.size());
        verify(anagraficaServiceMock).getOperatoriReparto(3);
    }

    @Test
    void getOperatoriReparto_erroreDB_propagaEccezione() throws Exception {
        when(anagraficaServiceMock.getOperatoriReparto(anyInt()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class, () -> controller.getOperatoriReparto(1));
    }

    @Test
    void getOperatoriReparto_erroreRemoto_propagaEccezione() throws Exception {
        when(anagraficaServiceMock.getOperatoriReparto(anyInt()))
                .thenThrow(new java.rmi.RemoteException("timeout"));

        assertThrows(java.rmi.RemoteException.class, () -> controller.getOperatoriReparto(1));
    }

    // ─── handleFiltra ─────────────────────────────────────────────────────────

    @Test
    void handleFiltra_selezioneTutti_caricaTutteConListaVuota() {
        // operatori è ArrayList vuoto → caricaTutte() non effettua chiamate al DB
        controller.handleFiltra(new ActionEvent());
        // nessun errore: caricaTutte itera su una lista vuota
        assertTrue(controller.errorMsgs.isEmpty());
    }

    @Test
    void handleFiltra_selezioneNull_caricaTutte() throws Exception {
        ComboBox<String> opCombo = getField(controller, "operatoreCombo");
        opCombo.setValue(null);
        // stessa logica: nessun errore
        assertDoesNotThrow(() -> controller.handleFiltra(new ActionEvent()));
    }

    // ─── handleEsportaCsv / handleEsportaPdf (datiCert vuoti) ────────────────

    @Test
    void handleEsportaCsv_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaCsv(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere dati prima dell'esportazione");
    }

    @Test
    void handleEsportaPdf_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaPdf(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere dati prima dell'esportazione");
    }

    // ─── parseCsvToRows (utility, via reflection) ─────────────────────────────

    @Test
    void parseCsvToRows_csvValido_restituisceRighe() throws Exception {
        java.lang.reflect.Method m = VisualizzaCertificazioniController.class
                .getDeclaredMethod("parseCsvToRows", String.class);
        m.setAccessible(true);

        String csv = "id,tipo,scadenza\n1,BLS,2025-12-01\n2,ACLS,2026-06-01";
        @SuppressWarnings("unchecked")
        List<String[]> rows = (List<String[]>) m.invoke(controller, csv);

        assertNotNull(rows, "La lista righe non deve essere null");
        assertFalse(rows.isEmpty(), "Deve restituire righe");
    }

    @Test
    void parseCsvToRows_csvVuoto_restituisceListaVuota() throws Exception {
        java.lang.reflect.Method m = VisualizzaCertificazioniController.class
                .getDeclaredMethod("parseCsvToRows", String.class);
        m.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<String[]> rows = (List<String[]>) m.invoke(controller, "");

        assertNotNull(rows, "La lista non deve essere null");
        assertTrue(rows.isEmpty(), "CSV vuoto → lista vuota");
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
