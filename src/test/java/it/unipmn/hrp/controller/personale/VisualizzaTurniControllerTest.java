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

import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;

/**
 * Test del controller personale sanitario per la consultazione del piano turni.
 * Verifica che il caricamento e la visualizzazione dei turni assegnati nel periodo
 * selezionato avvengano correttamente tramite mock di IGestioneTurniService.
 *
 * @author Pietro Mezzatesta
 */
class VisualizzaTurniControllerTest extends JavaFxTestBase {

    static class TestableController extends VisualizzaTurniController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IGestioneTurniService turniServiceMock;
    private ObservableList<TurnoCompletoDTO> datiTurni;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        turniServiceMock = mock(IGestioneTurniService.class);

        setField(controller, "turniService", turniServiceMock);

        datiTurni = FXCollections.observableArrayList();
        setField(controller, "datiTurni",        datiTurni);
        setField(controller, "turniTable",        new TableView<>());
        setField(controller, "dataInizioPicker",  new DatePicker());
        setField(controller, "dataFinePicker",    new DatePicker());
    }

    // ─── getMieiTurni ─────────────────────────────────────────────────────────

    @Test
    void getMieiTurni_delegaAlServizio() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        TurnoCompletoDTO t = buildTurno(1, TipoTurno.MATTINO, "Pronto Soccorso");
        when(turniServiceMock.getPianoTurniOperatore(5, inizio, fine)).thenReturn(List.of(t));

        List<TurnoCompletoDTO> result = controller.getMieiTurni(5, inizio, fine);

        assertEquals(1, result.size());
        assertEquals(TipoTurno.MATTINO, result.get(0).getTipoTurno());
        verify(turniServiceMock).getPianoTurniOperatore(5, inizio, fine);
    }

    @Test
    void getMieiTurni_periodoSenzaTurni_restituisceListaVuota() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 1, 1);
        LocalDate fine   = LocalDate.of(2025, 1, 31);
        when(turniServiceMock.getPianoTurniOperatore(7, inizio, fine)).thenReturn(List.of());

        assertTrue(controller.getMieiTurni(7, inizio, fine).isEmpty());
    }

    @Test
    void getMieiTurni_erroreRemoto_propagaRemoteException() throws Exception {
        when(turniServiceMock.getPianoTurniOperatore(anyInt(), any(), any()))
                .thenThrow(new RemoteException("rete giù"));

        assertThrows(RemoteException.class,
                () -> controller.getMieiTurni(1, LocalDate.now(), LocalDate.now()));
    }

    @Test
    void getMieiTurni_erroreDatabase_propagaDatabaseException() throws Exception {
        when(turniServiceMock.getPianoTurniOperatore(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertThrows(DatabaseException.class,
                () -> controller.getMieiTurni(1, LocalDate.now(), LocalDate.now()));
    }

    @Test
    void getMieiTurni_moltiTipiTurno_restituisceTutti() throws Exception {
        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        List<TurnoCompletoDTO> turni = List.of(
                buildTurno(1, TipoTurno.MATTINO,    "PS"),
                buildTurno(2, TipoTurno.POMERIGGIO, "PS"),
                buildTurno(3, TipoTurno.NOTTE,      "PS")
        );
        when(turniServiceMock.getPianoTurniOperatore(2, inizio, fine)).thenReturn(turni);

        assertEquals(3, controller.getMieiTurni(2, inizio, fine).size());
    }

    // ─── handleCarica ─────────────────────────────────────────────────────────

    @Test
    void handleCarica_dateNull_conSessione_avvisaUtente() throws Exception {
        UtenteSessioneDTO utente = new UtenteSessioneDTO(1, "mario", Ruolo.PERSONALE_SANITARIO, 3);
        SessionManager.getInstance().apriSessione(utente);

        // picker senza valore → null → il controller deve avvisare
        controller.handleCarica(new ActionEvent());

        verifyNoInteractions(turniServiceMock);
        assertFalse(controller.infoMsgs.isEmpty(), "Deve avvisare di specificare il periodo");

        SessionManager.getInstance().chiudiSessione();
    }

    @Test
    void handleCarica_utenteNull_nonChiamaServizio() throws Exception {
        SessionManager.getInstance().chiudiSessione();
        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.now().withDayOfMonth(1)));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.now()));

        controller.handleCarica(new ActionEvent());

        verifyNoInteractions(turniServiceMock);
    }

    @Test
    void handleCarica_conUtenteEDate_popola_datiTurni() throws Exception {
        UtenteSessioneDTO utente = new UtenteSessioneDTO(1, "mario", Ruolo.PERSONALE_SANITARIO, 3);
        SessionManager.getInstance().apriSessione(utente);

        LocalDate inizio = LocalDate.of(2025, 6, 1);
        LocalDate fine   = LocalDate.of(2025, 6, 30);
        setField(controller, "dataInizioPicker", new DatePicker(inizio));
        setField(controller, "dataFinePicker",   new DatePicker(fine));

        TurnoCompletoDTO t = buildTurno(10, TipoTurno.MATTINO, "Ortopedia");
        when(turniServiceMock.getPianoTurniOperatore(3, inizio, fine)).thenReturn(List.of(t));

        controller.handleCarica(new ActionEvent());

        assertEquals(1, datiTurni.size());
        assertEquals(TipoTurno.MATTINO, datiTurni.get(0).getTipoTurno());

        SessionManager.getInstance().chiudiSessione();
    }

    @Test
    void handleCarica_erroreServizio_nonPropagaEccezione() throws Exception {
        UtenteSessioneDTO utente = new UtenteSessioneDTO(1, "mario", Ruolo.PERSONALE_SANITARIO, 3);
        SessionManager.getInstance().apriSessione(utente);

        setField(controller, "dataInizioPicker", new DatePicker(LocalDate.now()));
        setField(controller, "dataFinePicker",   new DatePicker(LocalDate.now()));

        when(turniServiceMock.getPianoTurniOperatore(anyInt(), any(), any()))
                .thenThrow(new DatabaseException("db ko"));

        assertDoesNotThrow(() -> controller.handleCarica(new ActionEvent()));
        assertFalse(controller.errorMsgs.isEmpty(), "Deve registrare l'errore");

        SessionManager.getInstance().chiudiSessione();
    }

    // ─── calcolaOre (utility, via reflection) ────────────────────────────────

    @Test
    void calcolaOre_tipiTurno_restituisceOreCorrette() throws Exception {
        java.lang.reflect.Method m = VisualizzaTurniController.class
                .getDeclaredMethod("calcolaOre", TipoTurno.class);
        m.setAccessible(true);

        assertEquals(7,  m.invoke(controller, TipoTurno.MATTINO));
        assertEquals(7,  m.invoke(controller, TipoTurno.POMERIGGIO));
        assertEquals(10, m.invoke(controller, TipoTurno.NOTTE));
        assertEquals(0,  m.invoke(controller, TipoTurno.RIPOSO));
        assertEquals(0,  m.invoke(controller, (Object) null));
    }

    // ─── handleEsportaCSV / handleStampaPDF (datiTurni vuoti) ─────────────────

    @Test
    void handleEsportaCSV_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleEsportaCSV(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di caricare prima il periodo");
        verifyNoInteractions(turniServiceMock);
    }

    @Test
    void handleStampaPDF_datiVuoti_mostraInfoSenzaAprireDialog() {
        controller.handleStampaPDF(new ActionEvent());
        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di caricare prima il periodo");
        verifyNoInteractions(turniServiceMock);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private static TurnoCompletoDTO buildTurno(int id, TipoTurno tipo, String reparto) {
        return new TurnoCompletoDTO(id, 1, LocalDate.now(), tipo, "Mario", "Rossi", reparto);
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
