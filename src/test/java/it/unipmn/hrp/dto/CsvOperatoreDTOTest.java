package it.unipmn.hrp.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.CsvOperatoreDTO}.
 * Verifica getter, setter e la gestione corretta dei valori null.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("CsvOperatoreDTO – getter, setter e gestione dei null")
class CsvOperatoreDTOTest {

    @Test
    void testGettersAndSetters() {
        CsvOperatoreDTO d = new CsvOperatoreDTO();

        d.setNome("Mario");
        d.setCognome("Rossi");
        d.setCodiceFiscale("MRARSS80A01H501U");
        d.setDataNascita("1980-01-01");
        d.setEmail("mario@example.com");
        d.setTelefono("123456789");
        d.setMatricola("M001");
        d.setCodiceReparto("R01");
        d.setTipoContratto("FULL_TIME");
        d.setDataAssunzione("2020-05-01");
        d.setUsernameUtente("mrossi");
        d.setRuoloUtente("HR");

        assertEquals("Mario", d.getNome());
        assertEquals("Rossi", d.getCognome());
        assertEquals("MRARSS80A01H501U", d.getCodiceFiscale());
        assertEquals("1980-01-01", d.getDataNascita());
        assertEquals("mario@example.com", d.getEmail());
        assertEquals("123456789", d.getTelefono());
        assertEquals("M001", d.getMatricola());
        assertEquals("R01", d.getCodiceReparto());
        assertEquals("FULL_TIME", d.getTipoContratto());
        assertEquals("2020-05-01", d.getDataAssunzione());
        assertEquals("mrossi", d.getUsernameUtente());
        assertEquals("HR", d.getRuoloUtente());
    }

    @Test
    void testNullsAllowed() {
        CsvOperatoreDTO d = new CsvOperatoreDTO();
        d.setNome(null);
        d.setCognome(null);
        d.setEmail(null);

        assertNull(d.getNome());
        assertNull(d.getCognome());
        assertNull(d.getEmail());
    }
}
