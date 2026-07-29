package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.model.AuditLog;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per la visualizzazione dell'audit trail.
 * Verifica che il caricamento dei log, il filtraggio per periodo e per tipo di azione
 * producano i risultati corretti usando mock di IAuditLogService.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
class AuditLogControllerTest extends JavaFxTestBase {

    static class TestableController extends AuditLogController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IAuditLogService auditServiceMock;

    private ObservableList<AuditLog> dati;
    private FilteredList<AuditLog>  datiFiltrati;
    private TextField cercaUtenteField;
    private ComboBox<String> tipoCombo;
    private Label countLabel;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        auditServiceMock = mock(IAuditLogService.class);

        setField(controller, "auditLogService", auditServiceMock);

        dati         = FXCollections.observableArrayList();
        datiFiltrati = new FilteredList<>(dati, p -> true);
        cercaUtenteField = new TextField();
        tipoCombo    = new ComboBox<>();
        tipoCombo.getItems().addAll("Tutti", "LOGIN", "LOGOUT", "MODIFICA");
        tipoCombo.setValue("Tutti");
        countLabel   = new Label();

        setField(controller, "dati",             dati);
        setField(controller, "datiFiltrati",     datiFiltrati);
        setField(controller, "cercaUtenteField", cercaUtenteField);
        setField(controller, "tipoCombo",        tipoCombo);
        setField(controller, "countLabel",       countLabel);
        setField(controller, "dalPicker",        new DatePicker());
        setField(controller, "alPicker",         new DatePicker());
        setField(controller, "auditTable",       new TableView<>());
    }

    // ─── handleCerca ──────────────────────────────────────────────────────────

    @Test
    void handleCerca_dalEAlValorizzati_caricaRisultati() throws Exception {
        DatePicker dal = new DatePicker(LocalDate.of(2025, 1, 1));
        DatePicker al  = new DatePicker(LocalDate.of(2025, 1, 31));
        setField(controller, "dalPicker", dal);
        setField(controller, "alPicker",  al);

        AuditLog log1 = buildLog("admin",   TipoAuditLog.LOGIN);
        AuditLog log2 = buildLog("hr_user", TipoAuditLog.MODIFICA);
        when(auditServiceMock.getByPeriodo(LocalDate.of(2025,1,1), LocalDate.of(2025,1,31)))
                .thenReturn(List.of(log1, log2));

        controller.handleCerca(new ActionEvent());

        verify(auditServiceMock).getByPeriodo(LocalDate.of(2025,1,1), LocalDate.of(2025,1,31));
        assertEquals(2, dati.size());
    }

    @Test
    void handleCerca_dateNull_nonChiamaServizio() throws Exception {
        setField(controller, "dalPicker", new DatePicker());
        setField(controller, "alPicker",  new DatePicker());

        controller.handleCerca(new ActionEvent());

        verifyNoInteractions(auditServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare le date");
    }

    @Test
    void handleCerca_erroreServizio_nonPropagaEccezione() throws Exception {
        DatePicker dal = new DatePicker(LocalDate.now().minusDays(7));
        DatePicker al  = new DatePicker(LocalDate.now());
        setField(controller, "dalPicker", dal);
        setField(controller, "alPicker",  al);

        when(auditServiceMock.getByPeriodo(any(), any()))
                .thenThrow(new it.unipmn.hrp.exception.DatabaseException("db giù"));

        assertDoesNotThrow(() -> controller.handleCerca(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty(), "Deve registrare l'errore");
    }

    // ─── handleReset ──────────────────────────────────────────────────────────

    @Test
    void handleReset_azzeraCercaECombo() throws Exception {
        cercaUtenteField.setText("admin");
        tipoCombo.setValue("LOGIN");

        when(auditServiceMock.getUltime(100)).thenReturn(List.of());

        controller.handleReset(new ActionEvent());

        assertEquals("", cercaUtenteField.getText());
        assertEquals("Tutti", tipoCombo.getValue());
    }

    @Test
    void handleReset_ricaricaUltime100() throws Exception {
        AuditLog log = buildLog("sys", TipoAuditLog.LOGIN);
        when(auditServiceMock.getUltime(100)).thenReturn(List.of(log));

        controller.handleReset(new ActionEvent());

        verify(auditServiceMock).getUltime(100);
        assertEquals(1, dati.size());
    }

    // ─── handleUltime ─────────────────────────────────────────────────────────

    @Test
    void handleUltime_caricaUltime100Voci() throws Exception {
        List<AuditLog> lista = List.of(buildLog("a", TipoAuditLog.LOGIN),
                                       buildLog("b", TipoAuditLog.LOGOUT));
        when(auditServiceMock.getUltime(100)).thenReturn(lista);

        controller.handleUltime(new ActionEvent());

        assertEquals(2, dati.size());
        verify(auditServiceMock).getUltime(100);
    }

    @Test
    void handleUltime_erroreServizio_nonPropagaEccezione() throws Exception {
        when(auditServiceMock.getUltime(100))
                .thenThrow(new it.unipmn.hrp.exception.DatabaseException("timeout"));

        assertDoesNotThrow(() -> controller.handleUltime(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty(), "Deve registrare l'errore");
    }

    // ─── aggiornaFiltro ───────────────────────────────────────────────────────

    @Test
    void aggiornaFiltro_filtraPerUsername() throws Exception {
        AuditLog logAdmin = buildLog("admin",   TipoAuditLog.LOGIN);
        AuditLog logHR    = buildLog("hr_user", TipoAuditLog.MODIFICA);
        dati.setAll(logAdmin, logHR);
        cercaUtenteField.setText("admin");

        invokePrivate(controller, "aggiornaFiltro");

        assertEquals(1, datiFiltrati.size());
        assertEquals("admin", datiFiltrati.get(0).getUsername());
    }

    @Test
    void aggiornaFiltro_filtraPerTipo() throws Exception {
        AuditLog logLogin   = buildLog("u1", TipoAuditLog.LOGIN);
        AuditLog logModifica = buildLog("u2", TipoAuditLog.MODIFICA);
        dati.setAll(logLogin, logModifica);
        tipoCombo.setValue("LOGIN");

        invokePrivate(controller, "aggiornaFiltro");

        assertEquals(1, datiFiltrati.size());
        assertEquals(TipoAuditLog.LOGIN, datiFiltrati.get(0).getTipoAzione());
    }

    @Test
    void aggiornaFiltro_filtroTutti_mostraTutti() throws Exception {
        dati.setAll(buildLog("a", TipoAuditLog.LOGIN),
                    buildLog("b", TipoAuditLog.LOGOUT),
                    buildLog("c", TipoAuditLog.MODIFICA));
        tipoCombo.setValue("Tutti");

        invokePrivate(controller, "aggiornaFiltro");

        assertEquals(3, datiFiltrati.size());
    }

    @Test
    void aggiornaFiltro_aggiorna_countLabel() throws Exception {
        dati.setAll(buildLog("a", TipoAuditLog.LOGIN),
                    buildLog("b", TipoAuditLog.LOGIN));
        cercaUtenteField.setText("a");

        invokePrivate(controller, "aggiornaFiltro");

        String testo = countLabel.getText();
        assertTrue(testo.contains("1"), "countLabel deve mostrare 1 risultato su 2: " + testo);
    }

    @Test
    void aggiornaFiltro_ricercaCaseInsensitive() throws Exception {
        AuditLog log = buildLog("AdminUser", TipoAuditLog.LOGIN);
        dati.setAll(log);
        cercaUtenteField.setText("adminuser");

        invokePrivate(controller, "aggiornaFiltro");

        assertEquals(1, datiFiltrati.size());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static AuditLog buildLog(String username, TipoAuditLog tipo) {
        AuditLog l = new AuditLog();
        l.setUsername(username);
        l.setTipoAzione(tipo);
        l.setEntita("Turno");
        l.setDescrizione("test");
        l.setTimestamp(LocalDateTime.now());
        return l;
    }

    private static void setField(Object obj, String name, Object value) throws Exception {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try { Field f = cls.getDeclaredField(name); f.setAccessible(true); f.set(obj, value); return; }
            catch (NoSuchFieldException e) { cls = cls.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }

    private static void invokePrivate(Object obj, String methodName) throws Exception {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try {
                java.lang.reflect.Method m = cls.getDeclaredMethod(methodName);
                m.setAccessible(true);
                m.invoke(obj);
                return;
            } catch (NoSuchMethodException e) { cls = cls.getSuperclass(); }
        }
        throw new NoSuchMethodException(methodName);
    }
}
