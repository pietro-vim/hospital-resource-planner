package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoContratto;

/**
 * Verifica il comportamento della classe {@link Contratto}, che rappresenta il contratto
 * lavorativo di un operatore sanitario con date di inizio e fine e ore settimanali.
 * Testa costruttori, getter/setter e la logica di {@code isAttivo()} nelle diverse combinazioni
 * di dataInizio e dataFine rispetto alla data odierna tramite unit test puri.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("Contratto – costruttori, getter/setter e isAttivo()")
class ContrattoTest {

    /**
     * Verifica che il costruttore completo imposti correttamente tutti i campi del contratto.
     */
    @Test
    @DisplayName("costruttore completo → tutti i campi correttamente impostati")
    void costruttoreCompleto_campiCorretti() {
        LocalDate inizio = LocalDate.of(2020, 1, 1);
        LocalDate fine   = LocalDate.of(2025, 12, 31);
        Contratto c = new Contratto(1, 42, TipoContratto.TEMPO_DETERMINATO, inizio, fine, 36);

        assertEquals(1, c.getId());
        assertEquals(42, c.getIdOperatore());
        assertEquals(TipoContratto.TEMPO_DETERMINATO, c.getTipo());
        assertEquals(inizio, c.getDataInizio());
        assertEquals(fine, c.getDataFine());
        assertEquals(36, c.getOreSettimanali());
    }

    /**
     * Verifica che il costruttore no-arg lasci i campi ai valori di default attesi (zero e null).
     */
    @Test
    @DisplayName("costruttore no-arg → campi a valori default")
    void costruttoreNoArg_campiDefault() {
        Contratto c = new Contratto();
        assertEquals(0, c.getId());
        assertNull(c.getTipo());
        assertNull(c.getDataInizio());
        assertNull(c.getDataFine());
    }

    /**
     * Verifica che i setter aggiornino correttamente i campi e che i getter restituiscano i valori impostati.
     */
    @Test
    @DisplayName("setter e getter → valori aggiornati correttamente")
    void setterGetter_valoriAggiornati() {
        Contratto c = new Contratto();
        c.setId(99);
        c.setIdOperatore(5);
        c.setTipo(TipoContratto.TEMPO_INDETERMINATO);
        c.setDataInizio(LocalDate.of(2019, 3, 1));
        c.setDataFine(null);
        c.setOreSettimanali(48);

        assertEquals(99, c.getId());
        assertEquals(5, c.getIdOperatore());
        assertEquals(TipoContratto.TEMPO_INDETERMINATO, c.getTipo());
        assertNull(c.getDataFine());
        assertEquals(48, c.getOreSettimanali());
    }

    // ─── isAttivo ─────────────────────────────────────────────────────────────

    /**
     * Verifica che un contratto con data inizio nel passato e senza data fine risulti attivo.
     */
    @Test
    @DisplayName("isAttivo: dataInizio passata, nessuna dataFine → attivo")
    void isAttivo_inizioPassatoSenzaFine_attivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_INDETERMINATO,
                LocalDate.now().minusYears(2), null, 36);
        assertTrue(c.isAttivo());
    }

    /**
     * Verifica che un contratto con data inizio nel futuro risulti non ancora attivo.
     */
    @Test
    @DisplayName("isAttivo: dataInizio futura → non attivo")
    void isAttivo_inizioFuturo_nonAttivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_DETERMINATO,
                LocalDate.now().plusDays(10), LocalDate.now().plusYears(1), 36);
        assertFalse(c.isAttivo());
    }

    /**
     * Verifica che un contratto con data fine già trascorsa risulti non attivo.
     */
    @Test
    @DisplayName("isAttivo: dataFine già trascorsa → non attivo")
    void isAttivo_finePassata_nonAttivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_DETERMINATO,
                LocalDate.now().minusYears(3), LocalDate.now().minusDays(1), 36);
        assertFalse(c.isAttivo());
    }

    /**
     * Verifica che un contratto con data inizio null e data fine futura risulti attivo.
     */
    @Test
    @DisplayName("isAttivo: dataInizio null, dataFine futura → attivo")
    void isAttivo_inizioNull_fineFutura_attivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_DETERMINATO,
                null, LocalDate.now().plusYears(1), 36);
        assertTrue(c.isAttivo());
    }

    /**
     * Verifica che un contratto con data inizio null e data fine già trascorsa risulti non attivo.
     */
    @Test
    @DisplayName("isAttivo: dataInizio null, dataFine passata → non attivo")
    void isAttivo_inizioNull_finePassata_nonAttivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_DETERMINATO,
                null, LocalDate.now().minusDays(1), 36);
        assertFalse(c.isAttivo());
    }

    /**
     * Verifica che un contratto con entrambe le date null risulti attivo (nessun vincolo temporale).
     */
    @Test
    @DisplayName("isAttivo: dataInizio null, dataFine null → attivo")
    void isAttivo_entrambiNull_attivo() {
        Contratto c = new Contratto(1, 1, TipoContratto.TEMPO_INDETERMINATO,
                null, null, 36);
        assertTrue(c.isAttivo());
    }
}
