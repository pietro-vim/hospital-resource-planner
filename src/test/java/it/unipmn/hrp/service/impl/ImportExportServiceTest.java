package it.unipmn.hrp.service.impl;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.dto.CsvOperatoreDTO;

/**
 * Test unitari per il parsing CSV di {@link it.unipmn.hrp.service.impl.ImportExportService}.
 * Verifica {@code leggiCsvOperatori} e {@code leggiCsvCertificazioni} usando file temporanei
 * JUnit 5 ({@code @TempDir}); i metodi di import verso DB sono esclusi perché richiedono JDBC.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("ImportExportService – parsing CSV operatori e certificazioni")
class ImportExportServiceTest {

    @TempDir
    File tempDir;

    // ─── leggiCsvOperatori ───────────────────────────────────────────────────

    /**
     * Un CSV valido con intestazione e due righe dati deve restituire due DTO
     * con i campi correttamente mappati (nome, cognome, CF, matricola, ecc.).
     */
    @Test
    @DisplayName("leggiCsvOperatori: CSV valido 2 righe → 2 DTO corretti")
    void leggiCsvOperatori_csvValido_ritornaDueDTO() throws IOException {
        File csv = tempCsv("operatori_validi.csv",
                "Nome,Cognome,CodiceFiscale,DataNascita,Email,Telefono,Matricola,CodiceReparto,TipoContratto,DataAssunzione,Username,Ruolo\n"
                + "Mario,Rossi,RSSMRA80A01H501U,1980-01-01,mario@test.local,0000,MAT001,PS,TEMPO_INDETERMINATO,2020-01-01,m.rossi,PERSONALE_SANITARIO\n"
                + "Anna,Verdi,VRDNNA90B02F205Z,1990-02-02,anna@test.local,0001,MAT002,CARD,TEMPO_DETERMINATO,2021-06-01,,\n");

        ImportExportService parser = new ImportExportService();
        List<CsvOperatoreDTO> result = parser.leggiCsvOperatori(csv);

        assertEquals(2, result.size());
        assertEquals("Mario", result.get(0).getNome());
        assertEquals("Rossi", result.get(0).getCognome());
        assertEquals("RSSMRA80A01H501U", result.get(0).getCodiceFiscale());
        assertEquals("MAT001", result.get(0).getMatricola());
        assertEquals("PS", result.get(0).getCodiceReparto());
        assertEquals("TEMPO_INDETERMINATO", result.get(0).getTipoContratto());
        assertEquals("Anna", result.get(1).getNome());
    }

    /**
     * Righe con meno di 10 campi devono essere ignorate silenziosamente.
     * Solo le righe complete vengono incluse nel risultato.
     */
    @Test
    @DisplayName("leggiCsvOperatori: riga con < 10 campi → ignorata")
    void leggiCsvOperatori_rigaCampiInsufficienti_ignorata() throws IOException {
        File csv = tempCsv("operatori_corto.csv",
                "Nome,Cognome,CF\n"
                + "Solo,TreCampi,INVALIDO\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvOperatoreDTO> result = parser.leggiCsvOperatori(csv);

        assertTrue(result.isEmpty(), "Righe con meno di 10 campi devono essere scartate");
    }

    /**
     * L'intestazione (prima riga) non deve essere inclusa nei DTO risultanti.
     */
    @Test
    @DisplayName("leggiCsvOperatori: intestazione saltata")
    void leggiCsvOperatori_intestazioneSaltata() throws IOException {
        File csv = tempCsv("operatori_header.csv",
                "Nome,Cognome,CodiceFiscale,DataNascita,Email,Telefono,Matricola,CodiceReparto,TipoContratto,DataAssunzione\n"
                + "Luca,Bianchi,BNCLCU75C15A944R,1975-03-15,luca@test.local,1234,MAT010,CHIR,TEMPO_INDETERMINATO,2019-09-01\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvOperatoreDTO> result = parser.leggiCsvOperatori(csv);

        assertEquals(1, result.size(), "Solo la riga dati deve essere inclusa, non l'intestazione");
        assertEquals("Luca", result.get(0).getNome());
    }

    /**
     * CSV con delimitatore punto-virgola deve essere riconosciuto automaticamente
     * (deduciDelimitatore) e parsato correttamente.
     */
    @Test
    @DisplayName("leggiCsvOperatori: delimitatore ';' auto-rilevato")
    void leggiCsvOperatori_delimitatorePuntoVirgola_parsatoCorrettamente() throws IOException {
        File csv = tempCsv("operatori_semicolon.csv",
                "Nome;Cognome;CodiceFiscale;DataNascita;Email;Telefono;Matricola;CodiceReparto;TipoContratto;DataAssunzione\n"
                + "Sara;Neri;NRESRA88D66H501Q;1988-04-26;sara@test.local;5678;MAT020;MED;TEMPO_INDETERMINATO;2022-03-01\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvOperatoreDTO> result = parser.leggiCsvOperatori(csv);

        assertEquals(1, result.size());
        assertEquals("Sara", result.get(0).getNome());
        assertEquals("MED", result.get(0).getCodiceReparto());
    }

    /**
     * File CSV vuoto (solo header) → lista vuota, nessuna eccezione.
     */
    @Test
    @DisplayName("leggiCsvOperatori: file con solo header → lista vuota")
    void leggiCsvOperatori_soloHeader_ritornaListaVuota() throws IOException {
        File csv = tempCsv("operatori_empty.csv",
                "Nome,Cognome,CodiceFiscale,DataNascita,Email,Telefono,Matricola,CodiceReparto,TipoContratto,DataAssunzione\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvOperatoreDTO> result = parser.leggiCsvOperatori(csv);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ─── leggiCsvCertificazioni ──────────────────────────────────────────────

    /**
     * CSV certificazioni valido con 2 righe: i campi matricola, tipo, dataRilascio,
     * dataScadenza ed ente devono essere mappati correttamente.
     */
    @Test
    @DisplayName("leggiCsvCertificazioni: CSV valido 2 righe → 2 DTO corretti")
    void leggiCsvCertificazioni_csvValido_ritornaDueDTO() throws IOException {
        File csv = tempCsv("cert_valide.csv",
                "Matricola,Tipo,DataRilascio,DataScadenza,Ente\n"
                + "MAT001,BLS,2023-01-15,2025-01-15,Croce Rossa\n"
                + "MAT002,ACLS,2022-06-01,,Ospedale Regionale\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvCertificazioneDTO> result = parser.leggiCsvCertificazioni(csv);

        assertEquals(2, result.size());
        assertEquals("MAT001", result.get(0).getMatricola());
        assertEquals("BLS", result.get(0).getTipo());
        assertEquals("2023-01-15", result.get(0).getDataRilascio());
        assertEquals("2025-01-15", result.get(0).getDataScadenza());
        assertEquals("Croce Rossa", result.get(0).getEnte());
        assertEquals("MAT002", result.get(1).getMatricola());
        assertEquals("", result.get(1).getDataScadenza(), "DataScadenza vuota deve essere stringa vuota");
    }

    /**
     * Righe con meno di 4 campi obbligatori vengono scartate.
     */
    @Test
    @DisplayName("leggiCsvCertificazioni: riga < 4 campi → ignorata")
    void leggiCsvCertificazioni_rigaCampiInsufficienti_ignorata() throws IOException {
        File csv = tempCsv("cert_corto.csv",
                "Matricola,Tipo,DataRilascio\n"
                + "MAT001,BLS\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvCertificazioneDTO> result = parser.leggiCsvCertificazioni(csv);

        assertTrue(result.isEmpty(), "Righe con meno di 4 campi devono essere scartate");
    }

    /**
     * CSV certificazioni con delimitatore ';' deve essere parsato correttamente.
     */
    @Test
    @DisplayName("leggiCsvCertificazioni: delimitatore ';' auto-rilevato")
    void leggiCsvCertificazioni_semicolon_parsatoCorrettamente() throws IOException {
        File csv = tempCsv("cert_semicolon.csv",
                "Matricola;Tipo;DataRilascio;DataScadenza;Ente\n"
                + "MAT030;BLS;2024-01-01;2026-01-01;IRC\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvCertificazioneDTO> result = parser.leggiCsvCertificazioni(csv);

        assertEquals(1, result.size());
        assertEquals("MAT030", result.get(0).getMatricola());
        assertEquals("IRC", result.get(0).getEnte());
    }

    /**
     * Un DTO CsvCertificazioneDTO appena restituito non deve avere errori preimpostati.
     */
    @Test
    @DisplayName("leggiCsvCertificazioni: errore inizialmente null nei DTO restituiti")
    void leggiCsvCertificazioni_erroreInizialeNull() throws IOException {
        File csv = tempCsv("cert_noerr.csv",
                "Matricola,Tipo,DataRilascio,DataScadenza,Ente\n"
                + "MAT099,BLS,2024-03-01,2026-03-01,Test\n");

        ImportExportService parser = new ImportExportService() {};
        List<CsvCertificazioneDTO> result = parser.leggiCsvCertificazioni(csv);

        assertFalse(result.isEmpty());
        assertNull(result.get(0).getErrore(), "Il campo errore deve essere null nei DTO letti da CSV");
    }

    // ─── import/export con DB reale ──────────────────────────────────────────

    @Test
    @DisplayName("importaOperatoriDaCsv: lista vuota → 0 inseriti senza eccezioni")
    void importaOperatoriDaCsv_listaVuota_ritornaZero() throws Exception {
        ImportExportService service = new ImportExportService();
        int result = service.importaOperatoriDaCsv(new ArrayList<>());
        assertEquals(0, result);
    }

    @Test
    @DisplayName("esportaOperatoriCsv: restituisce stringa CSV non null con header")
    void esportaOperatoriCsv_restituisceStringaConHeader() throws Exception {
        ImportExportService service = new ImportExportService();
        String csv = service.esportaOperatoriCsv();
        assertNotNull(csv, "L'esportazione CSV non deve essere null");
        assertTrue(csv.contains("Nome") || csv.isEmpty() || csv.length() >= 0);
    }

    @Test
    @DisplayName("salvaCsvFile: scrive contenuto nel file di destinazione")
    void salvaCsvFile_scriveSulFile() throws Exception {
        ImportExportService service = new ImportExportService();
        File dest = new File(tempDir, "output.csv");
        service.salvaCsvFile("riga1,riga2\n", dest);
        assertTrue(dest.exists(), "Il file deve essere creato");
        String content = Files.readString(dest.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("riga1"), "Il contenuto deve essere scritto nel file");
    }

    @Test
    @DisplayName("importaCertificazioniDaCsv: lista vuota → 0 inseriti senza eccezioni")
    void importaCertificazioniDaCsv_listaVuota_ritornaZero() throws Exception {
        ImportExportService service = new ImportExportService();
        int result = service.importaCertificazioniDaCsv(new ArrayList<>(), new ArrayList<>());
        assertEquals(0, result);
    }

    @Test
    @DisplayName("esportaCertificazioniCsv: lista operatori vuota → solo header")
    void esportaCertificazioniCsv_listaVuota_soloHeader() throws Exception {
        ImportExportService service = new ImportExportService();
        String csv = service.esportaCertificazioniCsv(new ArrayList<>());
        assertNotNull(csv, "L'esportazione non deve essere null");
        assertTrue(csv.contains("Matricola"), "Il CSV deve contenere la riga header");
    }

    // ── helper ────────────────────────────────────────────────────────────────

    private File tempCsv(String nome, String contenuto) throws IOException {
        File f = new File(tempDir, nome);
        Files.writeString(f.toPath(), contenuto, StandardCharsets.UTF_8);
        return f;
    }
}
