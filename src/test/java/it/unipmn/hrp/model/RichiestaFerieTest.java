package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Test della classe {@link RichiestaFerie}.
 * Verifica costruttori, getter/setter e la logica ereditata da {@link Richiesta},
 * inclusi i metodi {@code approva()}, {@code rifiuta()} e {@code getGiorni()}.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("RichiestaFerie – costruttori, getter/setter e isInAttesa()")
class RichiestaFerieTest {

    /**
     * Verifica che il costruttore completo imposti correttamente tutti i campi,
     * inclusi id, idOperatore, stato, note, dataInizio e dataFine.
     */
    @Test
    @DisplayName("costruttore completo → tutti i campi correttamente impostati")
    void costruttoreCompleto_campiCorretti() {
        LocalDate inizio = LocalDate.of(2026, 7, 1);
        LocalDate fine   = LocalDate.of(2026, 7, 15);
        RichiestaFerie rf = new RichiestaFerie(1, 10, LocalDate.of(2026, 6, 1),
                StatoRichiesta.IN_ATTESA, "ferie estive", inizio, fine);

        assertEquals(1, rf.getId());
        assertEquals(10, rf.getIdOperatore());
        assertEquals(StatoRichiesta.IN_ATTESA, rf.getStato());
        assertEquals("ferie estive", rf.getNote());
        assertEquals(inizio, rf.getDataInizio());
        assertEquals(fine, rf.getDataFine());
    }

    /**
     * Verifica che il costruttore senza argomenti produca id pari a zero,
     * stato IN_ATTESA e date nulle.
     */
    @Test
    @DisplayName("costruttore no-arg → campi a valori default")
    void costruttoreNoArg_campiDefault() {
        RichiestaFerie rf = new RichiestaFerie();
        assertEquals(0, rf.getId());
        assertEquals(StatoRichiesta.IN_ATTESA, rf.getStato());
        assertNull(rf.getDataInizio());
        assertNull(rf.getDataFine());
    }

    /**
     * Verifica che i setter di dataInizio e dataFine aggiornino i valori
     * e che i getter li restituiscano correttamente.
     */
    @Test
    @DisplayName("setter e getter dataInizio/dataFine → aggiornati correttamente")
    void setterGetter_dateAggiornate() {
        RichiestaFerie rf = new RichiestaFerie();
        LocalDate inizio = LocalDate.of(2026, 8, 10);
        LocalDate fine   = LocalDate.of(2026, 8, 20);
        rf.setDataInizio(inizio);
        rf.setDataFine(fine);

        assertEquals(inizio, rf.getDataInizio());
        assertEquals(fine, rf.getDataFine());
    }

    /**
     * Verifica che {@code getGiorni()} restituisca 7 per una richiesta che copre
     * esattamente una settimana, includendo il giorno di inizio e quello di fine.
     */
    @Test
    @DisplayName("getGiorni: ferie 7 giorni → ritorna 7")
    void getGiorni_settimana_ritorna7() {
        RichiestaFerie rf = new RichiestaFerie(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7));
        assertEquals(7, rf.getGiorni(),
                "getGiorni usa ChronoUnit.DAYS.between(inizio, fine) + 1 = 7 (incluso il giorno di fine)");
    }

    /**
     * Verifica che {@code isInAttesa()} restituisca {@code true} quando lo stato
     * della richiesta è IN_ATTESA.
     */
    @Test
    @DisplayName("isInAttesa: stato IN_ATTESA → true")
    void isInAttesa_statoInAttesa_true() {
        RichiestaFerie rf = new RichiestaFerie(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", LocalDate.now(), LocalDate.now().plusDays(5));
        assertTrue(rf.isInAttesa());
    }

    /**
     * Verifica che {@code isInAttesa()} restituisca {@code false} quando lo stato
     * della richiesta è APPROVATA.
     */
    @Test
    @DisplayName("isInAttesa: stato APPROVATA → false")
    void isInAttesa_statoApprovata_false() {
        RichiestaFerie rf = new RichiestaFerie(1, 1, LocalDate.now(),
                StatoRichiesta.APPROVATA, "", LocalDate.now(), LocalDate.now().plusDays(5));
        assertFalse(rf.isInAttesa());
    }

    /**
     * Verifica che la chiamata a {@code approva()} cambi lo stato della richiesta in APPROVATA.
     */
    @Test
    @DisplayName("approva() → stato diventa APPROVATA")
    void approva_cambiaStato() {
        RichiestaFerie rf = new RichiestaFerie(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", LocalDate.now(), LocalDate.now().plusDays(3));
        rf.approva();
        assertEquals(StatoRichiesta.APPROVATA, rf.getStato());
    }

    /**
     * Verifica che la chiamata a {@code rifiuta()} cambi lo stato della richiesta in RIFIUTATA.
     */
    @Test
    @DisplayName("rifiuta() → stato diventa RIFIUTATA")
    void rifiuta_cambiaStato() {
        RichiestaFerie rf = new RichiestaFerie(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", LocalDate.now(), LocalDate.now().plusDays(3));
        rf.rifiuta();
        assertEquals(StatoRichiesta.RIFIUTATA, rf.getStato());
    }
}
