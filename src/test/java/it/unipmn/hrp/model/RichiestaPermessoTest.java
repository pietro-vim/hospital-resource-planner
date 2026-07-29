package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;

/**
 * Test della classe {@link RichiestaPermesso}.
 * Verifica costruttori, getter/setter e il comportamento dei metodi di ciclo di vita
 * {@code isInAttesa()}, {@code approva()} e {@code rifiuta()}.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("RichiestaPermesso – costruttori, getter/setter e ciclo di vita")
class RichiestaPermessoTest {

    /**
     * Verifica che il costruttore completo imposti correttamente tutti i campi
     * inclusi id, idOperatore, stato, data, tipoPermesso e orePermesso.
     */
    @Test
    @DisplayName("costruttore completo → tutti i campi correttamente impostati")
    void costruttoreCompleto_campiCorretti() {
        LocalDate data = LocalDate.of(2026, 7, 3);
        RichiestaPermesso rp = new RichiestaPermesso(5, 12, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", data, TipoPermesso.MALATTIA, 4);

        assertEquals(5, rp.getId());
        assertEquals(12, rp.getIdOperatore());
        assertEquals(StatoRichiesta.IN_ATTESA, rp.getStato());
        assertEquals(data, rp.getData());
        assertEquals(TipoPermesso.MALATTIA, rp.getTipoPermesso());
        assertEquals(4, rp.getOrePermesso());
    }

    /**
     * Verifica che il costruttore senza argomenti produca id zero,
     * tipoPermesso nullo e orePermesso pari a zero.
     */
    @Test
    @DisplayName("costruttore no-arg → campi a valori default")
    void costruttoreNoArg_campiDefault() {
        RichiestaPermesso rp = new RichiestaPermesso();
        assertEquals(0, rp.getId());
        assertNull(rp.getTipoPermesso());
        assertEquals(0, rp.getOrePermesso());
    }

    /**
     * Verifica che i setter di tipoPermesso, orePermesso e data aggiornino i valori
     * e che i corrispondenti getter li restituiscano correttamente.
     */
    @Test
    @DisplayName("setter e getter tipoPermesso/orePermesso → aggiornati correttamente")
    void setterGetter_aggiornati() {
        RichiestaPermesso rp = new RichiestaPermesso();
        rp.setTipoPermesso(TipoPermesso.STUDIO);
        rp.setOrePermesso(8);
        rp.setData(LocalDate.of(2026, 9, 15));

        assertEquals(TipoPermesso.STUDIO, rp.getTipoPermesso());
        assertEquals(8, rp.getOrePermesso());
        assertEquals(LocalDate.of(2026, 9, 15), rp.getData());
    }

    /**
     * Verifica che {@code isInAttesa()} restituisca {@code true} quando lo stato è IN_ATTESA.
     */
    @Test
    @DisplayName("isInAttesa: IN_ATTESA → true")
    void isInAttesa_inAttesa_true() {
        RichiestaPermesso rp = new RichiestaPermesso(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", LocalDate.now(), TipoPermesso.PERMESSO_ORE, 2);
        assertTrue(rp.isInAttesa());
    }

    /**
     * Verifica che {@code isInAttesa()} restituisca {@code false} quando lo stato è RIFIUTATA.
     */
    @Test
    @DisplayName("isInAttesa: RIFIUTATA → false")
    void isInAttesa_rifiutata_false() {
        RichiestaPermesso rp = new RichiestaPermesso(1, 1, LocalDate.now(),
                StatoRichiesta.RIFIUTATA, "", LocalDate.now(), TipoPermesso.PERMESSO_ORE, 2);
        assertFalse(rp.isInAttesa());
    }

    /**
     * Verifica che {@code approva()} porti lo stato ad APPROVATA e che
     * la successiva chiamata a {@code rifiuta()} lo porti a RIFIUTATA.
     */
    @Test
    @DisplayName("approva() + rifiuta() → stati corretti")
    void approvaRifiuta_cambiaStato() {
        RichiestaPermesso rp = new RichiestaPermesso(1, 1, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", LocalDate.now(), TipoPermesso.LUTTO, 8);
        rp.approva();
        assertEquals(StatoRichiesta.APPROVATA, rp.getStato());

        rp.rifiuta();
        assertEquals(StatoRichiesta.RIFIUTATA, rp.getStato());
    }

    /**
     * Verifica che tutti i valori dell'enum {@link it.unipmn.hrp.enums.TipoPermesso}
     * vengano memorizzati e restituiti correttamente da {@link RichiestaPermesso}.
     */
    @Test
    @DisplayName("tipi di permesso coprono i valori attesi dell'enum")
    void tipiPermesso_enumCompleto() {
        for (TipoPermesso tipo : TipoPermesso.values()) {
            RichiestaPermesso rp = new RichiestaPermesso(1, 1, LocalDate.now(),
                    StatoRichiesta.IN_ATTESA, "", LocalDate.now(), tipo, 1);
            assertEquals(tipo, rp.getTipoPermesso(),
                    "Tipo permesso " + tipo + " deve essere recuperato correttamente");
        }
    }
}
