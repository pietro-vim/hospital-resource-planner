package it.unipmn.hrp.controller;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.model.Notifica;
import it.unipmn.hrp.service.interfaces.INotificaService;
import it.unipmn.hrp.test.JavaFxTestBase;
import it.unipmn.hrp.util.SessionManager;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/**
 * Test del controller per la visualizzazione delle notifiche dell'utente autenticato.
 * Verifica che il caricamento e l'aggiornamento delle notifiche avvengano correttamente
 * iniettando mock di INotificaService via reflection per evitare la connessione RMI.
 * Crea i controlli JavaFX senza scena per aggirare i vincoli del thread FX.
 *
 * @author Ossama Boulakhdar
 */
public class NotificheControllerTest extends JavaFxTestBase {

    /**
     * Verifica che {@code caricaNotifiche()} carichi le notifiche nella lista
     * interna e aggiorni il badge con il conteggio delle non lette.
     * Il metodo privato viene invocato tramite reflection per aggirare il
     * ServiceLocator che richiede una connessione RMI attiva.
     */
    @Test
    public void testCaricaNotificheLoadsDataAndUpdatesBadge() throws Exception {
        NotificheController controller = new NotificheController();

        // Controli non-attached: setText su Label non richiede il thread FX se non è in scena
        Label badge = new Label();
        TableView<Notifica> table = new TableView<>();

        setField(controller, "badgeNonLette", badge);
        setField(controller, "notificheTable", table);
        setField(controller, "colTipo",      new TableColumn<Notifica, String>());
        setField(controller, "colTitolo",    new TableColumn<Notifica, String>());
        setField(controller, "colMessaggio", new TableColumn<Notifica, String>());
        setField(controller, "colData",      new TableColumn<Notifica, String>());
        setField(controller, "colLetta",     new TableColumn<Notifica, String>());

        INotificaService svc = Mockito.mock(INotificaService.class);
        Notifica n = new Notifica();
        n.setId(5); n.setTitolo("T"); n.setMessaggio("M");
        SessionManager.getInstance().apriSessione(new UtenteSessioneDTO(1, "u", Ruolo.HR, 1));
        when(svc.getNotificheUtente(1)).thenReturn(List.of(n));
        when(svc.countNonLette(1)).thenReturn(1);
        setField(controller, "notificaService", svc);

        // Chiama il metodo privato caricaNotifiche() via reflection
        invokePrivate(controller, "caricaNotifiche");

        // Verifica che il badge sia stato aggiornato
        assertTrue(badge.getText().contains("non lette") || badge.getText().contains("Nessuna"),
                "Il badge deve riflettere il conteggio, testo attuale: " + badge.getText());

        // Verifica che la lista interna dati contenga la notifica caricata
        @SuppressWarnings("unchecked")
        ObservableList<Notifica> dati = (ObservableList<Notifica>) getField(controller, "dati");
        assertEquals(1, dati.size(), "La lista dati interna deve contenere la notifica restituita dal mock");

        verify(svc, times(1)).getNotificheUtente(1);
        verify(svc, times(1)).countNonLette(1);
    }

    /**
     * Verifica che {@code handleSegnaLetta()} invochi {@code segnaLetta(idNotifica)}
     * sul servizio quando una notifica è selezionata nella lista dati interna.
     * L'elemento viene iniettato direttamente nella lista {@code dati} via reflection
     * invece di usare la selezione della TableView (che richiede FX thread).
     */
    @Test
    public void testHandleSegnaLettaInvokesService() throws Exception {
        NotificheController controller = new NotificheController();

        Label badge = new Label();
        TableView<Notifica> table = new TableView<>();
        setField(controller, "badgeNonLette", badge);
        setField(controller, "notificheTable", table);
        setField(controller, "colTipo",      new TableColumn<Notifica, String>());
        setField(controller, "colTitolo",    new TableColumn<Notifica, String>());
        setField(controller, "colMessaggio", new TableColumn<Notifica, String>());
        setField(controller, "colData",      new TableColumn<Notifica, String>());
        setField(controller, "colLetta",     new TableColumn<Notifica, String>());

        INotificaService svc = Mockito.mock(INotificaService.class);
        Notifica n = new Notifica();
        n.setId(7); n.setTitolo("T2"); n.setMessaggio("M2");
        SessionManager.getInstance().apriSessione(new UtenteSessioneDTO(2, "u2", Ruolo.HR, 2));
        when(svc.getNotificheUtente(2)).thenReturn(List.of(n));
        when(svc.countNonLette(2)).thenReturn(0);
        setField(controller, "notificaService", svc);

        // Aggiunge la notifica direttamente alla lista dati interna e la aggiunge alla TableView
        @SuppressWarnings("unchecked")
        ObservableList<Notifica> dati = (ObservableList<Notifica>) getField(controller, "dati");
        dati.add(n);
        table.setItems(dati);
        table.getSelectionModel().select(0);

        controller.handleSegnaLetta(new ActionEvent());

        verify(svc, times(1)).segnaLetta(7);
    }

    // ─── utility di reflection ────────────────────────────────────────────────

    /** Imposta un campo privato tramite reflection. */
    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    /** Legge un campo privato tramite reflection. */
    private static Object getField(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    /** Invoca un metodo privato senza argomenti tramite reflection. */
    private static void invokePrivate(Object target, String methodName) throws Exception {
        Method m = target.getClass().getDeclaredMethod(methodName);
        m.setAccessible(true);
        m.invoke(target);
    }
}
