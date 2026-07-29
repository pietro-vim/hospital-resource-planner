package it.unipmn.hrp.dto;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.RichiestaGestioneDTO}.
 * Verifica i valori predefiniti del costruttore, tutti gli accessori e il flag per lo scambio.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("RichiestaGestioneDTO – costruttore, valori predefiniti e accessori")
class RichiestaGestioneDTOTest {

    @Test
    void testConstructorDefaults() {
        RichiestaGestioneDTO r = new RichiestaGestioneDTO(10, "Mario Rossi", "FERIE",
                LocalDate.of(2024,1,1), LocalDate.of(2024,1,5), StatoRichiesta.IN_ATTESA);

        assertEquals(10, r.getIdRichiesta());
        assertEquals("Mario Rossi", r.getRichiedente());
        assertEquals("", r.getDestinatario());
        assertFalse(r.isAccettataDestinatario());
    }

    @Test
    void testSettersAndGetters() {
        RichiestaGestioneDTO r = new RichiestaGestioneDTO(1, "A", "PERMESSO",
                LocalDate.now(), LocalDate.now().plusDays(1), StatoRichiesta.APPROVATA);

        r.setDestinatario("B");
        r.setDescrizioneRichiesta("Desc");
        r.setAccettataDestinatario(true);

        assertEquals("B", r.getDestinatario());
        assertEquals("Desc", r.getDescrizioneRichiesta());
        assertTrue(r.isAccettataDestinatario());
    }

    @Test
    void testAllRemainingSettersAndGetters() {
        LocalDate inizio = LocalDate.of(2025, 3, 1);
        LocalDate fine = LocalDate.of(2025, 3, 5);
        RichiestaGestioneDTO r = new RichiestaGestioneDTO(7, "Luca", "FERIE",
                inizio, fine, StatoRichiesta.IN_ATTESA);

        r.setRichiedente("Giulia");
        assertEquals("Giulia", r.getRichiedente());

        r.setTipo("PERMESSO");
        assertEquals("PERMESSO", r.getTipo());

        r.setDataInizio(inizio);
        assertEquals(inizio, r.getDataInizio());

        r.setDataFine(fine);
        assertEquals(fine, r.getDataFine());

        r.setStato(StatoRichiesta.APPROVATA);
        assertEquals(StatoRichiesta.APPROVATA, r.getStato());

        r.setIdReparto(5);
        assertEquals(5, r.getIdReparto());

        r.setRepartoNome("Cardiologia");
        assertEquals("Cardiologia", r.getRepartoNome());

        r.setMotivazioneEsito("Approvato dal supervisore");
        assertEquals("Approvato dal supervisore", r.getMotivazioneEsito());
    }
}
