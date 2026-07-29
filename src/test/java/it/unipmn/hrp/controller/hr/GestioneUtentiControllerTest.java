package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IGestioneUtentiAvanzataService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per la gestione degli account utente del sistema.
 * Verifica la creazione, modifica e disabilitazione degli utenti tramite
 * mock di IGestioneUtentiAvanzataService.
 *
 * @author Pietro Mezzatesta
 */
class GestioneUtentiControllerTest extends JavaFxTestBase {

    static class TestableController extends GestioneUtentiController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneUtentiAvanzataService utentiServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        utentiServiceMock = mock(IGestioneUtentiAvanzataService.class);
        setField(controller, "utentiService",     utentiServiceMock);
        setField(controller, "utentiTableLeft",   new TableView<>());
        setField(controller, "newUsernameField",  new TextField());
        setField(controller, "newPasswordField",  new PasswordField());
        ComboBox<Ruolo> ruoloCombo = new ComboBox<>();
        setField(controller, "ruoloCombo",        ruoloCombo);
        setField(controller, "idOperatoreField",  new TextField());
        setField(controller, "operatoriDaAssociareTable", new TableView<>());
    }

    // ─── handleDisabilita ─────────────────────────────────────────────────────

    @Test
    void handleDisabilita_nessunaSelezione_mostraInfo() {
        controller.handleDisabilita(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleDisabilita_conSelezione_disabilitaEricarica() throws Exception {
        Utente u = buildUtente(5);
        TableView<Utente> table = getField(controller, "utentiTableLeft");
        table.setItems(javafx.collections.FXCollections.observableArrayList(u));
        table.getSelectionModel().select(0);
        when(utentiServiceMock.getTuttiGliUtenti()).thenReturn(List.of());

        controller.handleDisabilita(new ActionEvent());

        verify(utentiServiceMock).disabilitaUtente(5);
    }

    @Test
    void handleDisabilita_erroreServizio_nonPropagaEccezione() throws Exception {
        Utente u = buildUtente(3);
        TableView<Utente> table = getField(controller, "utentiTableLeft");
        table.setItems(javafx.collections.FXCollections.observableArrayList(u));
        table.getSelectionModel().select(0);
        doThrow(new DatabaseException("db ko")).when(utentiServiceMock).disabilitaUtente(anyInt());

        assertDoesNotThrow(() -> controller.handleDisabilita(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleRiabilita ──────────────────────────────────────────────────────

    @Test
    void handleRiabilita_nessunaSelezione_mostraInfo() {
        controller.handleRiabilita(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleRiabilita_conSelezione_riabilitaEricarica() throws Exception {
        Utente u = buildUtente(7);
        TableView<Utente> table = getField(controller, "utentiTableLeft");
        table.setItems(javafx.collections.FXCollections.observableArrayList(u));
        table.getSelectionModel().select(0);
        when(utentiServiceMock.getTuttiGliUtenti()).thenReturn(List.of());

        controller.handleRiabilita(new ActionEvent());

        verify(utentiServiceMock).riabilitaUtente(7);
    }

    // ─── handleSblocca ────────────────────────────────────────────────────────

    @Test
    void handleSblocca_nessunaSelezione_mostraInfo() {
        controller.handleSblocca(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleSblocca_conSelezione_sbloccaEmostraSuccesso() throws Exception {
        Utente u = buildUtente(9);
        TableView<Utente> table = getField(controller, "utentiTableLeft");
        table.setItems(javafx.collections.FXCollections.observableArrayList(u));
        table.getSelectionModel().select(0);
        when(utentiServiceMock.getTuttiGliUtenti()).thenReturn(List.of());

        controller.handleSblocca(new ActionEvent());

        verify(utentiServiceMock).sblocca(9);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve confermare lo sblocco");
    }

    // ─── handleResetPassword ──────────────────────────────────────────────────

    @Test
    void handleResetPassword_nessunaSelezione_mostraInfo() {
        controller.handleResetPassword(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleResetPassword_conSelezione_resettaPasswordEmostraInfo() throws Exception {
        Utente u = buildUtente(11);
        TableView<Utente> table = getField(controller, "utentiTableLeft");
        table.setItems(javafx.collections.FXCollections.observableArrayList(u));
        table.getSelectionModel().select(0);

        controller.handleResetPassword(new ActionEvent());

        verify(utentiServiceMock).resetPassword(eq(11), contains("Temp@"));
        assertFalse(controller.infoMsgs.isEmpty(), "Deve mostrare la password temporanea");
    }

    // ─── handleAggiorna ───────────────────────────────────────────────────────

    @Test
    void handleAggiorna_chiamaCaricaUtenti() throws Exception {
        when(utentiServiceMock.getTuttiGliUtenti()).thenReturn(List.of());

        controller.handleAggiorna(new ActionEvent());

        verify(utentiServiceMock, atLeastOnce()).getTuttiGliUtenti();
    }

    @Test
    void handleAggiorna_erroreServizio_nonPropagaEccezione() throws Exception {
        when(utentiServiceMock.getTuttiGliUtenti()).thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleAggiorna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleCreaUtente (validazione) ───────────────────────────────────────

    @Test
    void handleCreaUtente_campiObbligatoriMancanti_mostraInfo() {
        // username, password, ruolo tutti vuoti/null
        controller.handleCreaUtente(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve segnalare campi obbligatori");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleCreaUtente_idOperatoreNonNumerico_mostraInfo() throws Exception {
        setField(controller, "newUsernameField",  new TextField("mario"));
        PasswordField pf = new PasswordField(); pf.setText("Password1!");
        setField(controller, "newPasswordField",  pf);
        ComboBox<Ruolo> combo = new ComboBox<>();
        combo.setValue(Ruolo.PERSONALE_SANITARIO);
        setField(controller, "ruoloCombo", combo);
        setField(controller, "idOperatoreField", new TextField("abc"));

        controller.handleCreaUtente(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve segnalare ID non numerico");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleCreaUtente_ruoloCapoSenzaIdOp_mostraInfo() throws Exception {
        setField(controller, "newUsernameField",  new TextField("capo1"));
        PasswordField pf = new PasswordField(); pf.setText("Password1!");
        setField(controller, "newPasswordField",  pf);
        ComboBox<Ruolo> combo = new ComboBox<>();
        combo.setValue(Ruolo.CAPO_REPARTO);
        setField(controller, "ruoloCombo", combo);
        setField(controller, "idOperatoreField", new TextField("")); // nessun idOp

        controller.handleCreaUtente(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere ID Operatore per CAPO_REPARTO");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleCreaUtente_idOperatoreNegativo_mostraInfo() throws Exception {
        setField(controller, "newUsernameField",  new TextField("utente1"));
        PasswordField pf = new PasswordField(); pf.setText("Password1!");
        setField(controller, "newPasswordField",  pf);
        ComboBox<Ruolo> combo = new ComboBox<>();
        combo.setValue(Ruolo.PERSONALE_SANITARIO);
        setField(controller, "ruoloCombo", combo);
        setField(controller, "idOperatoreField", new TextField("-5"));

        controller.handleCreaUtente(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve segnalare ID negativo");
        verifyNoInteractions(utentiServiceMock);
    }

    @Test
    void handleCreaUtente_utenteHR_senzaIdOp_creaUtente() throws Exception {
        setField(controller, "newUsernameField",  new TextField("hruser"));
        PasswordField pf = new PasswordField(); pf.setText("Password1!");
        setField(controller, "newPasswordField",  pf);
        ComboBox<Ruolo> combo = new ComboBox<>();
        combo.setValue(Ruolo.HR);
        setField(controller, "ruoloCombo", combo);
        setField(controller, "idOperatoreField", new TextField(""));
        when(utentiServiceMock.getTuttiGliUtenti()).thenReturn(List.of());

        controller.handleCreaUtente(new ActionEvent());

        verify(utentiServiceMock).creaUtente(any(Utente.class), eq("Password1!"));
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static Utente buildUtente(int id) {
        Utente u = new Utente();
        u.setId(id);
        u.setUsername("utente" + id);
        u.setRuolo(Ruolo.PERSONALE_SANITARIO);
        return u;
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
