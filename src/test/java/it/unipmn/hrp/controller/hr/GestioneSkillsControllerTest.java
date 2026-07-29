package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoSkill;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per la gestione delle competenze professionali.
 * Verifica creazione, assegnazione e rimozione di skill tramite mock di ISkillService,
 * controllando che la tabella si aggiorni correttamente dopo ogni operazione.
 *
 * @author Ossama Boulakhdar
 */
class GestioneSkillsControllerTest extends JavaFxTestBase {

    static class TestableController extends GestioneSkillsController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private ISkillService              skillServiceMock;
    private IGestioneAnagraficaService anagServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller      = new TestableController();
        skillServiceMock = mock(ISkillService.class);
        anagServiceMock  = mock(IGestioneAnagraficaService.class);
        setField(controller, "skillService", skillServiceMock);
        setField(controller, "anagService",  anagServiceMock);

        setField(controller, "nomeSkillField", new TextField());
        setField(controller, "descSkillField", new TextField());

        ComboBox<TipoSkill> tipoCombo = new ComboBox<>();
        tipoCombo.getItems().setAll(TipoSkill.values());
        setField(controller, "tipoSkillCombo", tipoCombo);

        setField(controller, "skillsTable",  new TableView<Skill>());
        setField(controller, "operatoreCombo", new ComboBox<Operatore>());
        setField(controller, "dataAcqPicker", new DatePicker());
        setField(controller, "dataScadPicker", new DatePicker());
        setField(controller, "opSkillsTable", new TableView<OperatoreSkill>());
    }

    // ─── handleAggiungiSkill ──────────────────────────────────────────────────

    @Test
    void handleAggiungiSkill_nomeVuoto_mostraInfo() throws Exception {
        TextField nome = getField(controller, "nomeSkillField");
        nome.setText("");
        ComboBox<TipoSkill> tipoCombo = getField(controller, "tipoSkillCombo");
        tipoCombo.setValue(TipoSkill.CLINICA);

        controller.handleAggiungiSkill(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(skillServiceMock);
    }

    @Test
    void handleAggiungiSkill_tipoNull_mostraInfo() throws Exception {
        TextField nome = getField(controller, "nomeSkillField");
        nome.setText("BLS Base");
        // tipoSkillCombo senza valore → null

        controller.handleAggiungiSkill(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(skillServiceMock);
    }

    @Test
    void handleAggiungiSkill_campiValidi_creaSkillEAggiorna() throws Exception {
        TextField nome = getField(controller, "nomeSkillField");
        nome.setText("BLS Avanzato");
        TextField desc = getField(controller, "descSkillField");
        desc.setText("Manovre base");
        ComboBox<TipoSkill> tipoCombo = getField(controller, "tipoSkillCombo");
        tipoCombo.setValue(TipoSkill.SICUREZZA);

        when(skillServiceMock.tutteLeSkill()).thenReturn(List.of());

        controller.handleAggiungiSkill(new ActionEvent());

        verify(skillServiceMock).creaSkill(argThat(s ->
                "BLS Avanzato".equals(s.getNome()) &&
                s.getTipo() == TipoSkill.SICUREZZA &&
                "Manovre base".equals(s.getDescrizione())
        ));
        verify(skillServiceMock).tutteLeSkill();
        assertTrue(nome.getText().isEmpty(), "Nome field deve essere svuotato dopo la creazione");
    }

    @Test
    void handleAggiungiSkill_erroreDB_mostraErrore() throws Exception {
        TextField nome = getField(controller, "nomeSkillField");
        nome.setText("CPR");
        ComboBox<TipoSkill> tipoCombo = getField(controller, "tipoSkillCombo");
        tipoCombo.setValue(TipoSkill.CLINICA);

        doThrow(new DatabaseException("db ko")).when(skillServiceMock).creaSkill(any());

        assertDoesNotThrow(() -> controller.handleAggiungiSkill(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleEliminaSkill ───────────────────────────────────────────────────

    @Test
    void handleEliminaSkill_nessunaSelezione_mostraInfo() {
        // skillsTable senza selezione → getSelectedItem() = null
        controller.handleEliminaSkill(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(skillServiceMock);
    }

    @Test
    void handleEliminaSkill_conSelezione_eliminaSkillEAggiorna() throws Exception {
        Skill skillMock = mock(Skill.class);
        when(skillMock.getId()).thenReturn(7);

        TableView<Skill> table = new TableView<>();
        table.getItems().add(skillMock);
        table.getSelectionModel().select(0);
        setField(controller, "skillsTable", table);

        when(skillServiceMock.tutteLeSkill()).thenReturn(List.of());

        controller.handleEliminaSkill(new ActionEvent());

        verify(skillServiceMock).eliminaSkill(7);
        verify(skillServiceMock).tutteLeSkill();
    }

    @Test
    void handleEliminaSkill_erroreDB_mostraErrore() throws Exception {
        Skill skillMock = mock(Skill.class);
        when(skillMock.getId()).thenReturn(3);

        TableView<Skill> table = new TableView<>();
        table.getItems().add(skillMock);
        table.getSelectionModel().select(0);
        setField(controller, "skillsTable", table);

        doThrow(new DatabaseException("db ko")).when(skillServiceMock).eliminaSkill(anyInt());

        assertDoesNotThrow(() -> controller.handleEliminaSkill(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleAssegna ────────────────────────────────────────────────────────

    @Test
    void handleAssegna_operatoreOSkillNull_mostraInfo() {
        // operatoreCombo senza valore, skillsTable senza selezione
        controller.handleAssegna(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(skillServiceMock);
    }

    @Test
    void handleAssegna_tuttiCampiValidi_assegnaSkillEAggiorna() throws Exception {
        Operatore opMock = mock(Operatore.class);
        when(opMock.getId()).thenReturn(5);

        Skill skillMock = mock(Skill.class);
        when(skillMock.getId()).thenReturn(2);

        ComboBox<Operatore> opCombo = new ComboBox<>();
        opCombo.getItems().add(opMock);
        opCombo.setValue(opMock);
        setField(controller, "operatoreCombo", opCombo);

        TableView<Skill> skillTable = new TableView<>();
        skillTable.getItems().add(skillMock);
        skillTable.getSelectionModel().select(0);
        setField(controller, "skillsTable", skillTable);

        LocalDate acq = LocalDate.of(2025, 1, 15);
        setField(controller, "dataAcqPicker", new DatePicker(acq));

        when(skillServiceMock.getSkillOperatore(5)).thenReturn(List.of());

        controller.handleAssegna(new ActionEvent());

        verify(skillServiceMock).assegnaSkillOperatore(5, 2, acq, null);
        verify(skillServiceMock).getSkillOperatore(5);
    }

    @Test
    void handleAssegna_erroreDB_mostraErrore() throws Exception {
        Operatore opMock = mock(Operatore.class);
        when(opMock.getId()).thenReturn(5);
        Skill skillMock = mock(Skill.class);
        when(skillMock.getId()).thenReturn(2);

        ComboBox<Operatore> opCombo = new ComboBox<>();
        opCombo.getItems().add(opMock);
        opCombo.setValue(opMock);
        setField(controller, "operatoreCombo", opCombo);

        TableView<Skill> skillTable = new TableView<>();
        skillTable.getItems().add(skillMock);
        skillTable.getSelectionModel().select(0);
        setField(controller, "skillsTable", skillTable);

        doThrow(new DatabaseException("db ko")).when(skillServiceMock).assegnaSkillOperatore(anyInt(), anyInt(), any(), any());

        assertDoesNotThrow(() -> controller.handleAssegna(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── handleRimuovi ────────────────────────────────────────────────────────

    @Test
    void handleRimuovi_operatoreOSkillNull_mostraInfo() {
        // operatoreCombo senza valore, opSkillsTable senza selezione
        controller.handleRimuovi(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(skillServiceMock);
    }

    @Test
    void handleRimuovi_tuttiCampiValidi_rimuoveSkillEAggiorna() throws Exception {
        Operatore opMock = mock(Operatore.class);
        when(opMock.getId()).thenReturn(5);

        ComboBox<Operatore> opCombo = new ComboBox<>();
        opCombo.getItems().add(opMock);
        opCombo.setValue(opMock);
        setField(controller, "operatoreCombo", opCombo);

        OperatoreSkill opSkillMock = mock(OperatoreSkill.class);
        when(opSkillMock.getIdSkill()).thenReturn(3);

        TableView<OperatoreSkill> opSkillTable = new TableView<>();
        opSkillTable.getItems().add(opSkillMock);
        opSkillTable.getSelectionModel().select(0);
        setField(controller, "opSkillsTable", opSkillTable);

        when(skillServiceMock.getSkillOperatore(5)).thenReturn(List.of());

        controller.handleRimuovi(new ActionEvent());

        verify(skillServiceMock).rimuoviSkillOperatore(5, 3);
        verify(skillServiceMock).getSkillOperatore(5);
    }

    @Test
    void handleRimuovi_erroreDB_mostraErrore() throws Exception {
        Operatore opMock = mock(Operatore.class);
        when(opMock.getId()).thenReturn(5);
        ComboBox<Operatore> opCombo = new ComboBox<>();
        opCombo.getItems().add(opMock);
        opCombo.setValue(opMock);
        setField(controller, "operatoreCombo", opCombo);

        OperatoreSkill opSkillMock = mock(OperatoreSkill.class);
        when(opSkillMock.getIdSkill()).thenReturn(3);
        TableView<OperatoreSkill> opSkillTable = new TableView<>();
        opSkillTable.getItems().add(opSkillMock);
        opSkillTable.getSelectionModel().select(0);
        setField(controller, "opSkillsTable", opSkillTable);

        doThrow(new DatabaseException("db ko")).when(skillServiceMock).rimuoviSkillOperatore(anyInt(), anyInt());

        assertDoesNotThrow(() -> controller.handleRimuovi(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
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
