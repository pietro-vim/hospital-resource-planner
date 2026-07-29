package it.unipmn.hrp.controller.caporeparto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

/**
 * Test del controller capo reparto per la gestione delle richieste di scambio turno.
 * Verifica che approvazione e rifiuto degli scambi proposti aggiornino
 * correttamente i dati nel service.
 *
 * @author Ossama Boulakhdar
 */
class RichiesteScambioControllerTest extends JavaFxTestBase {

    static class TestableController extends RichiesteScambioController {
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
        setField(controller, "richiesteService",  richiesteServiceMock);
        setField(controller, "operatore1Combo",   new ComboBox<>());
        setField(controller, "operatore2Combo",   new ComboBox<>());
        setField(controller, "turno1Combo",        new ComboBox<>());
        setField(controller, "turno2Combo",        new ComboBox<>());
        setField(controller, "noteArea",           new TextArea());
        setField(controller, "storicoTable",       new TableView<RichiestaScambio>());
    }

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().chiudiSessione();
    }

    // ─── handleInvia (sessione nulla) ────────────────────────────────────────

    @Test
    void handleInvia_sessioneNull_returnImmediatamente() {
        // Nessuna sessione aperta → getUtenteCorrente() == null → ritorno immediato
        controller.handleInvia(new ActionEvent());
        assertTrue(controller.infoMsgs.isEmpty());
        assertTrue(controller.errorMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    // ─── handleInvia (combos nulli con sessione aperta) ───────────────────────

    @Test
    void handleInvia_combosNull_mostraInfo() {
        apriSessione();
        // le combo sono vuote → getValue() restituisce null → mostraInfo
        controller.handleInvia(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere tutti i campi");
        verifyNoInteractions(richiesteServiceMock);
    }

    // ─── handleInvia (stesso operatore) ──────────────────────────────────────

    @Test
    void handleInvia_stessoOperatore_mostraInfo() throws Exception {
        apriSessione();
        Operatore op = mock(Operatore.class);
        when(op.getId()).thenReturn(1);

        ComboBox<Operatore> op1Combo = new ComboBox<>(); op1Combo.setValue(op);
        ComboBox<Operatore> op2Combo = new ComboBox<>(); op2Combo.setValue(op);
        Turno t = mock(Turno.class); when(t.getId()).thenReturn(10);
        ComboBox<Turno> t1Combo = new ComboBox<>(); t1Combo.setValue(t);
        ComboBox<Turno> t2Combo = new ComboBox<>(); t2Combo.setValue(t);

        setField(controller, "operatore1Combo", op1Combo);
        setField(controller, "operatore2Combo", op2Combo);
        setField(controller, "turno1Combo",      t1Combo);
        setField(controller, "turno2Combo",      t2Combo);

        controller.handleInvia(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve impedire scambio con se stesso");
        verifyNoInteractions(richiesteServiceMock);
    }

    // ─── handleInvia (successo) ───────────────────────────────────────────────

    @Test
    void handleInvia_datiValidi_creaRichiesta() throws Exception {
        apriSessione();
        Operatore op1 = mock(Operatore.class); when(op1.getId()).thenReturn(1);
        Operatore op2 = mock(Operatore.class); when(op2.getId()).thenReturn(2);
        Turno t1 = mock(Turno.class); when(t1.getId()).thenReturn(10);
        Turno t2 = mock(Turno.class); when(t2.getId()).thenReturn(20);

        ComboBox<Operatore> c1 = new ComboBox<>(); c1.setValue(op1);
        ComboBox<Operatore> c2 = new ComboBox<>(); c2.setValue(op2);
        ComboBox<Turno> ct1 = new ComboBox<>(); ct1.setValue(t1);
        ComboBox<Turno> ct2 = new ComboBox<>(); ct2.setValue(t2);

        setField(controller, "operatore1Combo", c1);
        setField(controller, "operatore2Combo", c2);
        setField(controller, "turno1Combo",      ct1);
        setField(controller, "turno2Combo",      ct2);

        controller.handleInvia(new ActionEvent());

        verify(richiesteServiceMock).creaRichiestaScambio(argThat(r ->
                r.getIdOperatore()           == 1 &&
                r.getIdOperatoreDesiderato() == 2 &&
                r.getIdTurnoProponente()     == 10 &&
                r.getIdTurnoDesiderato()     == 20
        ));
        assertFalse(controller.infoMsgs.isEmpty(), "Deve confermare invio");
    }

    @Test
    void handleInvia_erroreServizio_mostraErrore() throws Exception {
        apriSessione();
        Operatore op1 = mock(Operatore.class); when(op1.getId()).thenReturn(1);
        Operatore op2 = mock(Operatore.class); when(op2.getId()).thenReturn(2);
        Turno t1 = mock(Turno.class); when(t1.getId()).thenReturn(10);
        Turno t2 = mock(Turno.class); when(t2.getId()).thenReturn(20);

        ComboBox<Operatore> c1 = new ComboBox<>(); c1.setValue(op1);
        ComboBox<Operatore> c2 = new ComboBox<>(); c2.setValue(op2);
        ComboBox<Turno> ct1 = new ComboBox<>(); ct1.setValue(t1);
        ComboBox<Turno> ct2 = new ComboBox<>(); ct2.setValue(t2);

        setField(controller, "operatore1Combo", c1);
        setField(controller, "operatore2Combo", c2);
        setField(controller, "turno1Combo",      ct1);
        setField(controller, "turno2Combo",      ct2);

        doThrow(new it.unipmn.hrp.exception.DatabaseException("db ko"))
                .when(richiesteServiceMock).creaRichiestaScambio(any());

        assertDoesNotThrow(() -> controller.handleInvia(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private void apriSessione() {
        UtenteSessioneDTO u = new UtenteSessioneDTO(1, "capo1", Ruolo.CAPO_REPARTO, 3);
        SessionManager.getInstance().apriSessione(u);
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
