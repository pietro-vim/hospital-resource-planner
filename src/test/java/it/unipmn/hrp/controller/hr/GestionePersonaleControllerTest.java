package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.ContrattoDAO;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Contratto;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per la gestione anagrafica del personale.
 * Verifica le operazioni di creazione, modifica ed eliminazione operatori
 * usando mock di IGestioneAnagraficaService e stub del ContrattoDAO.
 *
 * @author Ossama Boulakhdar
 */
class GestionePersonaleControllerTest extends JavaFxTestBase {

    // ─── TestableController ───────────────────────────────────────────────────

    static class TestableController extends GestionePersonaleController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneAnagraficaService anagraficaMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        anagraficaMock = mock(IGestioneAnagraficaService.class);
        setField(controller, "anagraficaService", anagraficaMock);
        setField(controller, "operatoriTable", new TableView<>());
        setField(controller, "searchField", new TextField());
    }

    // ─── handleApriAccount ────────────────────────────────────────────────────

    @Test
    void handleApriAccount_nessunaSelezione_mostraInfo() {
        controller.handleApriAccount(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(anagraficaMock);
    }

    // ─── handleModifica ───────────────────────────────────────────────────────

    @Test
    void handleModifica_nessunaSelezione_mostraInfo() {
        controller.handleModifica(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(anagraficaMock);
    }

    // ─── handleElimina ────────────────────────────────────────────────────────

    @Test
    void handleElimina_nessunaSelezione_mostraInfo() {
        controller.handleElimina(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere selezione");
        verifyNoInteractions(anagraficaMock);
    }

    // ─── handleCerca ──────────────────────────────────────────────────────────

    @Test
    void handleCerca_filtroVuoto_caricaTuttiOperatori() throws Exception {
        when(anagraficaMock.getTuttiOperatori()).thenReturn(List.of());

        controller.handleCerca(new ActionEvent());

        verify(anagraficaMock).getTuttiOperatori();
    }

    @Test
    void handleCerca_conFiltro_filtraOperatori() throws Exception {
        Operatore op = new Operatore();
        op.setNome("Mario"); op.setCognome("Rossi"); op.setMatricola("M001");
        when(anagraficaMock.getTuttiOperatori()).thenReturn(List.of(op));

        TextField sf = new TextField("mario");
        setField(controller, "searchField", sf);

        controller.handleCerca(new ActionEvent());

        verify(anagraficaMock).getTuttiOperatori();
    }

    @Test
    void handleCerca_erroreServizio_nonPropagaEccezione() throws Exception {
        TextField sf = new TextField("query");
        setField(controller, "searchField", sf);
        when(anagraficaMock.getTuttiOperatori()).thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleCerca(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── getTuttiOperatori / getOperatore / registra / modifica / elimina ────

    @Test
    void getTuttiOperatori_delegaAlServizio() throws Exception {
        Operatore op = new Operatore(); op.setId(1);
        when(anagraficaMock.getTuttiOperatori()).thenReturn(List.of(op));

        List<Operatore> result = controller.getTuttiOperatori();

        assertEquals(1, result.size());
        verify(anagraficaMock).getTuttiOperatori();
    }

    @Test
    void getOperatore_delegaAlServizio() throws Exception {
        Operatore op = new Operatore(); op.setId(5);
        when(anagraficaMock.getOperatore(5)).thenReturn(Optional.of(op));

        Optional<Operatore> result = controller.getOperatore(5);

        assertTrue(result.isPresent());
        assertEquals(5, result.get().getId());
        verify(anagraficaMock).getOperatore(5);
    }

    @Test
    void registra_delegaAlServizio() throws Exception {
        Operatore op = new Operatore(); op.setId(10);

        controller.registra(op);

        verify(anagraficaMock).registraOperatore(op);
    }

    @Test
    void modifica_delegaAlServizio() throws Exception {
        Operatore op = new Operatore(); op.setId(20);

        controller.modifica(op);

        verify(anagraficaMock).modificaOperatore(op);
    }

    @Test
    void elimina_delegaAlServizio() throws Exception {
        controller.elimina(7);

        verify(anagraficaMock).eliminaOperatore(7);
    }

    @Test
    void registra_erroreRemoto_propagaEccezione() throws Exception {
        Operatore op = new Operatore();
        doThrow(new RemoteException("ko")).when(anagraficaMock).registraOperatore(op);

        assertThrows(RemoteException.class, () -> controller.registra(op));
    }

    @Test
    void elimina_erroreDatabase_propagaEccezione() throws Exception {
        doThrow(new DatabaseException("db ko")).when(anagraficaMock).eliminaOperatore(99);

        assertThrows(DatabaseException.class, () -> controller.elimina(99));
    }

    // ─── legacy tests (no JavaFX needed) ─────────────────────────────────────

    @Test
    void defaultOreAndRichiedeDataFine_behaviour() throws Exception {
        GestionePersonaleController c = new GestionePersonaleController();
        Method richiede = GestionePersonaleController.class.getDeclaredMethod("richiedeDataFine", TipoContratto.class);
        richiede.setAccessible(true);
        assertTrue((Boolean) richiede.invoke(c, TipoContratto.TEMPO_DETERMINATO));
        assertTrue((Boolean) richiede.invoke(c, TipoContratto.PART_TIME));
        assertFalse((Boolean) richiede.invoke(c, TipoContratto.TEMPO_INDETERMINATO));

        Method def = GestionePersonaleController.class.getDeclaredMethod("defaultOre", TipoContratto.class);
        def.setAccessible(true);
        assertEquals(24, def.invoke(c, TipoContratto.PART_TIME));
        assertEquals(36, def.invoke(c, TipoContratto.TEMPO_INDETERMINATO));
    }

    @Test
    void trovaPerMatricola_delegatesToService() throws Exception {
        GestionePersonaleController c = new GestionePersonaleController();
        IGestioneAnagraficaService dummy = new IGestioneAnagraficaService() {
            @Override public void registraOperatore(Operatore operatore) {}
            @Override public void modificaOperatore(Operatore operatore) {}
            @Override public void eliminaOperatore(int idOperatore) {}
            @Override public Optional<Operatore> getOperatore(int idOperatore) { return Optional.empty(); }
            @Override public List<Operatore> getTuttiOperatori() { Operatore o = new Operatore(); o.setMatricola("M123"); o.setId(9); return List.of(o); }
            @Override public List<Operatore> getOperatoriReparto(int idReparto) { return List.of(); }
        };
        Field f = GestionePersonaleController.class.getDeclaredField("anagraficaService");
        f.setAccessible(true);
        f.set(c, dummy);

        Method trova = GestionePersonaleController.class.getDeclaredMethod("trovaPerMatricola", String.class);
        trova.setAccessible(true);
        Object res = trova.invoke(c, "m123");
        assertNotNull(res);
        Operatore found = (Operatore) res;
        assertEquals(9, found.getId());
    }

    @Test
    void salvaContratto_savesNewContract() throws Exception {
        GestionePersonaleController c = new GestionePersonaleController();
        class DummyContrattoDAO implements ContrattoDAO {
            Contratto saved;
            @Override public java.util.Optional<Contratto> findById(Integer id) { return Optional.empty(); }
            @Override public List<Contratto> findAll() { return List.of(); }
            @Override public void save(Contratto entity) { saved = entity; entity.setId(123); }
            @Override public void update(Contratto entity) { saved = entity; }
            @Override public void delete(Integer id) {}
            @Override public List<Contratto> findByOperatore(int idOperatore) throws DatabaseException { return List.of(); }
            @Override public Optional<Contratto> findContattoAttivo(int idOperatore) throws DatabaseException { return Optional.empty(); }
        }
        DummyContrattoDAO dao = new DummyContrattoDAO();
        Field f = GestionePersonaleController.class.getDeclaredField("contrattoDAO");
        f.setAccessible(true);
        f.set(c, dao);

        Class<?>[] inners = GestionePersonaleController.class.getDeclaredClasses();
        Class<?> recordClass = null;
        for (Class<?> cc : inners) if (cc.getSimpleName().contains("OperatoreDialogResult")) recordClass = cc;
        assertNotNull(recordClass);
        Constructor<?> cons = recordClass.getDeclaredConstructors()[0];
        cons.setAccessible(true);

        Operatore op = new Operatore(); op.setId(7); op.setTipoContratto(TipoContratto.TEMPO_DETERMINATO); op.setDataAssunzione(LocalDate.now().minusDays(5));
        LocalDate dataFine = LocalDate.now().plusDays(10);
        Object record = cons.newInstance(op, dataFine, 30);

        Method salva = GestionePersonaleController.class.getDeclaredMethod("salvaContratto", recordClass);
        salva.setAccessible(true);
        salva.invoke(c, record);

        assertNotNull(dao.saved);
        assertEquals(7, dao.saved.getIdOperatore());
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
}
