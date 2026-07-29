package it.unipmn.hrp.dto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.AnalisiCoperturaPeriodo}.
 * Verifica costruttore, getter e il comportamento di {@code isConforme()} in diversi scenari.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("AnalisiCoperturaPeriodo – costruttore, getter e isConforme()")
class AnalisiCoperturaPeriodoTest {

    @Test
    @DisplayName("costruttore → lacune e violazioni conservate immutabilmente")
    void costruttore_listeConservate() {
        List<String> lacune     = List.of("2026-06-01: turno MATTINO non coperto");
        List<String> violazioni = List.of("Op.5: riposo insufficiente");
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(lacune, violazioni);

        assertEquals(1, a.getLacuneCopertura().size());
        assertEquals(1, a.getViolazioniCCNL().size());
        assertEquals("2026-06-01: turno MATTINO non coperto", a.getLacuneCopertura().get(0));
        assertEquals("Op.5: riposo insufficiente", a.getViolazioniCCNL().get(0));
    }

    @Test
    @DisplayName("isConforme: nessuna lacuna e nessuna violazione → true")
    void isConforme_nessunaLacunaViolazione_true() {
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(List.of(), List.of());
        assertTrue(a.isConforme());
    }

    @Test
    @DisplayName("isConforme: lacune presenti → false")
    void isConforme_lacunePresenti_false() {
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(
                List.of("giorno scoperto"), List.of());
        assertFalse(a.isConforme());
    }

    @Test
    @DisplayName("isConforme: violazioni CCNL presenti → false")
    void isConforme_violazioniPresenti_false() {
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(
                List.of(), List.of("riposo insufficiente"));
        assertFalse(a.isConforme());
    }

    @Test
    @DisplayName("isConforme: sia lacune sia violazioni → false")
    void isConforme_entrambePresentí_false() {
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(
                List.of("lacuna"), List.of("violazione"));
        assertFalse(a.isConforme());
    }

    @Test
    @DisplayName("liste restituite sono immutabili")
    void liste_immutabili() {
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(
                List.of("lacuna1"), List.of("viol1"));
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> a.getLacuneCopertura().add("extra"),
                "La lista lacune deve essere immutabile");
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> a.getViolazioniCCNL().add("extra"),
                "La lista violazioni deve essere immutabile");
    }

    @Test
    @DisplayName("più lacune → dimensione corretta")
    void piuLacune_dimensioneCorretta() {
        List<String> lacune = List.of("L1", "L2", "L3");
        AnalisiCoperturaPeriodo a = new AnalisiCoperturaPeriodo(lacune, List.of());
        assertEquals(3, a.getLacuneCopertura().size());
        assertFalse(a.isConforme());
    }
}
