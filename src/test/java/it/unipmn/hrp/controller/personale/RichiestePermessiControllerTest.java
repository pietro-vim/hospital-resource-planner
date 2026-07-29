package it.unipmn.hrp.controller.personale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableView;

/**
 * Test del controller personale sanitario per la richiesta di permessi.
 * Verifica che l'invio di una nuova richiesta di permesso e la visualizzazione
 * dello storico funzionino correttamente tramite mock di IGestioneRichiesteService.
 *
 * @author Pietro Mezzatesta
 */
class RichiestePermessiControllerTest extends JavaFxTestBase {

    static class TestableController extends RichiestePermessiController {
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

        Spinner<Integer> oreSpinner = new Spinner<>();
        oreSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 24, 8));
        setField(controller, "oreSpinner",        oreSpinner);

        ComboBox<TipoPermesso> tipoCombo = new ComboBox<>();
        tipoCombo.getItems().setAll(TipoPermesso.values());
        setField(controller, "tipoPermessoCombo", tipoCombo);

        setField(controller, "dataPicker",   new DatePicker());
        setField(controller, "storicoTable", new TableView<>());
    }

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().chiudiSessione();
    }

    // ─── richiediPermesso ─────────────────────────────────────────────────────

    @Test
    void richiediPermesso_creaRichiestaPermessoConParametriCorretti() throws Exception {
        LocalDate data = LocalDate.of(2025, 7, 10);

        controller.richiediPermesso(3, data, TipoPermesso.PERMESSO_ORE, 4, "Visita medica");

        verify(richiesteServiceMock).creaRichiestaPermesso(argThat(r ->
                r.getIdOperatore() == 3 &&
                r.getData().equals(data) &&
                r.getTipoPermesso() == TipoPermesso.PERMESSO_ORE &&
                r.getOrePermesso() == 4 &&
                r.getStato() == StatoRichiesta.IN_ATTESA &&
                "Visita medica".equals(r.getNote())
        ));
    }

    @Test
    void richiediPermesso_tipoCongedoParentale_creaRichiestaCorrettamente() throws Exception {
        controller.richiediPermesso(5, LocalDate.now(), TipoPermesso.CONGEDO_PARENTALE, 8, "");
        verify(richiesteServiceMock).creaRichiestaPermesso(argThat(r ->
                r.getTipoPermesso() == TipoPermesso.CONGEDO_PARENTALE
        ));
    }

    @Test
    void richiediPermesso_erroreDB_propagaEccezione() throws Exception {
        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).creaRichiestaPermesso(any());
        assertThrows(DatabaseException.class,
                () -> controller.richiediPermesso(1, LocalDate.now(), TipoPermesso.STUDIO, 2, ""));
    }

    @Test
    void richiediPermesso_erroreRemoto_propagaEccezione() throws Exception {
        doThrow(new java.rmi.RemoteException("timeout")).when(richiesteServiceMock).creaRichiestaPermesso(any());
        assertThrows(java.rmi.RemoteException.class,
                () -> controller.richiediPermesso(1, LocalDate.now(), TipoPermesso.MALATTIA, 8, ""));
    }

    // ─── storicoRichieste ─────────────────────────────────────────────────────

    @Test
    void storicoRichieste_delegaAlServizio() throws Exception {
        RichiestaPermesso r = buildPermesso(1, 5, LocalDate.now(), TipoPermesso.PERMESSO_ORE, 4);
        when(richiesteServiceMock.getRichiesteOperatore(5)).thenReturn(List.of(r));

        List<Richiesta> result = controller.storicoRichieste(5);

        assertEquals(1, result.size());
        verify(richiesteServiceMock).getRichiesteOperatore(5);
    }

    @Test
    void storicoRichieste_listaVuota_restituisceListaVuota() throws Exception {
        when(richiesteServiceMock.getRichiesteOperatore(anyInt())).thenReturn(List.of());
        assertTrue(controller.storicoRichieste(1).isEmpty());
    }

    @Test
    void storicoRichieste_erroreDB_propagaEccezione() throws Exception {
        when(richiesteServiceMock.getRichiesteOperatore(anyInt()))
                .thenThrow(new DatabaseException("db ko"));
        assertThrows(DatabaseException.class, () -> controller.storicoRichieste(1));
    }

    // ─── handleInvia ──────────────────────────────────────────────────────────

    @Test
    void handleInvia_senzaSessione_nonChiamaServizio() {
        controller.handleInvia(new ActionEvent());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleInvia_dataNull_mostraInfo() {
        apriSessione(1, "mario", 3);
        // dataPicker senza valore → null
        controller.handleInvia(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di compilare tutti i campi");
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleInvia_tipoNull_mostraInfo() throws Exception {
        apriSessione(1, "mario", 3);
        setField(controller, "dataPicker", new DatePicker(LocalDate.now()));
        // tipoPermessoCombo senza valore selezionato → null

        controller.handleInvia(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleInvia_tuttiCampiValidi_creaRichiestaPermesso() throws Exception {
        apriSessione(1, "mario", 3);
        LocalDate data = LocalDate.of(2025, 8, 5);
        setField(controller, "dataPicker", new DatePicker(data));

        ComboBox<TipoPermesso> tipoCombo = getField(controller, "tipoPermessoCombo");
        tipoCombo.setValue(TipoPermesso.PERMESSO_ORE);

        when(richiesteServiceMock.getRichiesteOperatore(3)).thenReturn(List.of());

        controller.handleInvia(new ActionEvent());

        verify(richiesteServiceMock).creaRichiestaPermesso(argThat(r ->
                r.getIdOperatore() == 3 &&
                r.getData().equals(data) &&
                r.getTipoPermesso() == TipoPermesso.PERMESSO_ORE &&
                r.getOrePermesso() == 8
        ));
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleInvia_erroreDB_nonPropagaEccezione() throws Exception {
        apriSessione(1, "mario", 3);
        setField(controller, "dataPicker", new DatePicker(LocalDate.now()));

        ComboBox<TipoPermesso> tipoCombo = getField(controller, "tipoPermessoCombo");
        tipoCombo.setValue(TipoPermesso.LUTTO);

        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).creaRichiestaPermesso(any());

        assertDoesNotThrow(() -> controller.handleInvia(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    @Test
    void handleInvia_erroreRemoto_nonPropagaEccezione() throws Exception {
        apriSessione(1, "mario", 3);
        setField(controller, "dataPicker", new DatePicker(LocalDate.now()));

        ComboBox<TipoPermesso> tipoCombo = getField(controller, "tipoPermessoCombo");
        tipoCombo.setValue(TipoPermesso.DONAZIONE_SANGUE);

        doThrow(new java.rmi.RemoteException("timeout")).when(richiesteServiceMock).creaRichiestaPermesso(any());

        assertDoesNotThrow(() -> controller.handleInvia(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static void apriSessione(int id, String username, int idOp) {
        SessionManager.getInstance().apriSessione(
                new UtenteSessioneDTO(id, username, Ruolo.PERSONALE_SANITARIO, idOp));
    }

    private static RichiestaPermesso buildPermesso(int id, int idOp, LocalDate data,
                                                   TipoPermesso tipo, int ore) {
        return new RichiestaPermesso(id, idOp, LocalDate.now(), StatoRichiesta.IN_ATTESA, "", data, tipo, ore);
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
