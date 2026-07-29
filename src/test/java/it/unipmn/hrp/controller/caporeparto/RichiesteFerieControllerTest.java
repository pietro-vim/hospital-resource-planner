package it.unipmn.hrp.controller.caporeparto;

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
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;

/**
 * Test del controller capo reparto per la gestione delle richieste di ferie.
 * Verifica approvazione, rifiuto e caricamento dello storico usando un controller
 * testabile che sostituisce i dialoghi con raccolta in-memory.
 *
 * @author Ossama Boulakhdar
 */
class RichiesteFerieControllerTest extends JavaFxTestBase {

    static class TestableController extends RichiesteFerieController {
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
        setField(controller, "dataInizioPicker", new DatePicker());
        setField(controller, "dataFinePicker",   new DatePicker());
        setField(controller, "storicoTable",     new TableView<>());
    }

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().chiudiSessione();
    }

    // ─── richiediFerie ────────────────────────────────────────────────────────

    @Test
    void richiediFerie_creaRichiestaFerieConParametriCorretti() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 7, 1);
        LocalDate fine   = LocalDate.of(2025, 7, 14);

        controller.richiediFerie(5, inizio, fine, "Ferie estive");

        verify(richiesteServiceMock).creaRichiestaFerie(argThat(r ->
                r.getIdOperatore() == 5 &&
                r.getDataInizio().equals(inizio) &&
                r.getDataFine().equals(fine) &&
                r.getStato() == StatoRichiesta.IN_ATTESA &&
                "Ferie estive".equals(r.getNote())
        ));
    }

    @Test
    void richiediFerie_noteVuote_creaRichiestaIgualmente() throws Exception {
        controller.richiediFerie(2, LocalDate.now(), LocalDate.now().plusDays(3), "");
        verify(richiesteServiceMock).creaRichiestaFerie(argThat(r -> "".equals(r.getNote())));
    }

    @Test
    void richiediFerie_erroreDB_propagaEccezione() throws Exception {
        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).creaRichiestaFerie(any());
        assertThrows(DatabaseException.class,
                () -> controller.richiediFerie(1, LocalDate.now(), LocalDate.now().plusDays(5), ""));
    }

    @Test
    void richiediFerie_erroreRemoto_propagaEccezione() throws Exception {
        doThrow(new java.rmi.RemoteException("timeout")).when(richiesteServiceMock).creaRichiestaFerie(any());
        assertThrows(java.rmi.RemoteException.class,
                () -> controller.richiediFerie(1, LocalDate.now(), LocalDate.now().plusDays(5), ""));
    }

    // ─── storicoRichieste ─────────────────────────────────────────────────────

    @Test
    void storicoRichieste_delegaAlServizio() throws Exception {
        RichiestaFerie r = buildFerie(1, 5, LocalDate.now().minusDays(10), LocalDate.now().minusDays(5));
        when(richiesteServiceMock.getRichiesteOperatore(5)).thenReturn(List.of(r));

        List<Richiesta> result = controller.storicoRichieste(5);

        assertEquals(1, result.size());
        verify(richiesteServiceMock).getRichiesteOperatore(5);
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
    void handleInvia_dateNull_mostraInfo() {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        controller.handleInvia(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di selezionare le date");
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleInvia_finePrimaDiInizio_mostraInfo() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.of(2025, 7, 20)));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.of(2025, 7, 1)));

        controller.handleInvia(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verifyNoInteractions(richiesteServiceMock);
    }

    @Test
    void handleInvia_giorniRimanentiInsufficenti_mostraInfo() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate inizio = LocalDate.now();
        LocalDate fine   = inizio.plusDays(20);  // 21 giorni richiesti
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        when(richiesteServiceMock.getGiorniFerieRimanenti(4, inizio.getYear())).thenReturn(10);

        controller.handleInvia(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verify(richiesteServiceMock).getGiorniFerieRimanenti(4, inizio.getYear());
        verify(richiesteServiceMock, never()).creaRichiestaFerie(any());
    }

    @Test
    void handleInvia_sovrapposizioneConCollega_mostraInfo() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate inizio = LocalDate.now();
        LocalDate fine   = inizio.plusDays(6);
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        when(richiesteServiceMock.getGiorniFerieRimanenti(4, inizio.getYear())).thenReturn(30);
        when(richiesteServiceMock.hasFerieCollegaSovrapposte(4, inizio, fine)).thenReturn(true);

        controller.handleInvia(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty());
        verify(richiesteServiceMock, never()).creaRichiestaFerie(any());
    }

    @Test
    void handleInvia_tuttiControlliOK_creaRichiestaFerie() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate inizio = LocalDate.of(2025, 8, 4);
        LocalDate fine   = LocalDate.of(2025, 8, 10);
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        when(richiesteServiceMock.getGiorniFerieRimanenti(4, 2025)).thenReturn(30);
        when(richiesteServiceMock.hasFerieCollegaSovrapposte(4, inizio, fine)).thenReturn(false);
        when(richiesteServiceMock.getRichiesteOperatore(4)).thenReturn(List.of());

        controller.handleInvia(new ActionEvent());

        verify(richiesteServiceMock).creaRichiestaFerie(argThat(r ->
                r.getIdOperatore() == 4 &&
                r.getDataInizio().equals(inizio) &&
                r.getDataFine().equals(fine)
        ));
        assertFalse(controller.infoMsgs.isEmpty());
    }

    @Test
    void handleInvia_erroreVerificaFerie_mostraErrore() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate inizio = LocalDate.now();
        LocalDate fine   = inizio.plusDays(5);
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        when(richiesteServiceMock.getGiorniFerieRimanenti(anyInt(), anyInt()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleInvia(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
        verify(richiesteServiceMock, never()).creaRichiestaFerie(any());
    }

    @Test
    void handleInvia_erroreCreaRichiesta_mostraErrore() throws Exception {
        apriSessione(1, "luca", 4, Ruolo.CAPO_REPARTO);
        LocalDate inizio = LocalDate.of(2025, 9, 1);
        LocalDate fine   = LocalDate.of(2025, 9, 7);
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        when(richiesteServiceMock.getGiorniFerieRimanenti(anyInt(), anyInt())).thenReturn(30);
        when(richiesteServiceMock.hasFerieCollegaSovrapposte(anyInt(), any(), any())).thenReturn(false);
        doThrow(new DatabaseException("db ko")).when(richiesteServiceMock).creaRichiestaFerie(any());

        assertDoesNotThrow(() -> controller.handleInvia(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty());
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static void apriSessione(int id, String username, int idOp, Ruolo ruolo) {
        SessionManager.getInstance().apriSessione(new UtenteSessioneDTO(id, username, ruolo, idOp));
    }

    private static RichiestaFerie buildFerie(int id, int idOp, LocalDate inizio, LocalDate fine) {
        return new RichiestaFerie(id, idOp, LocalDate.now(), StatoRichiesta.APPROVATA, "", inizio, fine);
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
