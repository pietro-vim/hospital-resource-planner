package it.unipmn.hrp.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.CsvCertificazioneDTO}.
 * Verifica il costruttore senza argomenti, tutti i getter e setter, e i valori predefiniti.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("CsvCertificazioneDTO – costruttore no-arg, getter e setter")
class CsvCertificazioneDTOTest {

    @Test
    @DisplayName("costruttore no-arg → tutti i campi null")
    void costruttoreNoArg_tuttiCampiNull() {
        CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
        assertNull(dto.getMatricola());
        assertNull(dto.getTipo());
        assertNull(dto.getDataRilascio());
        assertNull(dto.getDataScadenza());
        assertNull(dto.getEnte());
        assertNull(dto.getErrore());
    }

    @Test
    @DisplayName("setter e getter → tutti i campi aggiornati correttamente")
    void setterGetter_campiAggiornati() {
        CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
        dto.setMatricola("MAT001");
        dto.setTipo("BLS");
        dto.setDataRilascio("2023-01-15");
        dto.setDataScadenza("2025-01-15");
        dto.setEnte("Croce Rossa");

        assertEquals("MAT001", dto.getMatricola());
        assertEquals("BLS", dto.getTipo());
        assertEquals("2023-01-15", dto.getDataRilascio());
        assertEquals("2025-01-15", dto.getDataScadenza());
        assertEquals("Croce Rossa", dto.getEnte());
        assertNull(dto.getErrore(), "errore deve restare null se non impostato");
    }

    @Test
    @DisplayName("setErrore → errore recuperabile e distinto dagli altri campi")
    void setErrore_erroreImpostato() {
        CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
        dto.setMatricola("MAT002");
        dto.setErrore("Matricola non trovata: MAT002");

        assertEquals("MAT002", dto.getMatricola());
        assertEquals("Matricola non trovata: MAT002", dto.getErrore());
    }

    @Test
    @DisplayName("setErrore OK → convenzione di import riuscito")
    void setErrore_ok_convenzioneImportRiuscito() {
        CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
        dto.setErrore("OK");
        assertEquals("OK", dto.getErrore());
    }

    @Test
    @DisplayName("dataScadenza vuota → stringa vuota, non null")
    void dataScadenza_stringaVuota() {
        CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
        dto.setDataScadenza("");
        assertEquals("", dto.getDataScadenza());
    }
}
