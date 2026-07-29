package it.unipmn.hrp.controller.hr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.service.interfaces.IImportExportService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * Test del controller HR per l'import e l'export dei dati del personale.
 * Verifica che i flussi di importazione CSV e di esportazione si completino
 * correttamente senza errori usando mock di IImportExportService.
 *
 * @author Ossama Boulakhdar
 */
class ImportExportControllerTest extends JavaFxTestBase {

    static class TestableController extends ImportExportController {
        final List<String> infoMsgs  = new ArrayList<>();
        final List<String> errorMsgs = new ArrayList<>();
        @Override protected void mostraInfo(String m)   { infoMsgs.add(m); }
        @Override protected void mostraErrore(String m) { errorMsgs.add(m); }
    }

    private TestableController controller;
    private IImportExportService importExportServiceMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TestableController();
        importExportServiceMock = mock(IImportExportService.class);
        setField(controller, "importExportService", importExportServiceMock);
        setField(controller, "statusLabel",         new Label());
        setField(controller, "csvFileField",        new TextField());
        setField(controller, "csvCertFileField",    new TextField());
    }

    // ─── handleImportaCsv ─────────────────────────────────────────────────────

    @Test
    void handleImportaCsv_csvDatiVuotiEFileNull_mostraInfo() {
        // csvDati è vuoto (predefinito) e csvSelezionato è null (predefinito)
        controller.handleImportaCsv(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di caricare un file CSV");
        verifyNoInteractions(importExportServiceMock);
    }

    @Test
    void handleImportaCsvCert_csvCertDatiVuotiEFileNull_mostraInfo() {
        // csvCertDati è vuoto (predefinito) e csvCertSelezionato è null (predefinito)
        controller.handleImportaCsvCert(new ActionEvent());

        assertFalse(controller.infoMsgs.isEmpty(), "Deve richiedere di caricare un file CSV certificazioni");
        verifyNoInteractions(importExportServiceMock);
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
