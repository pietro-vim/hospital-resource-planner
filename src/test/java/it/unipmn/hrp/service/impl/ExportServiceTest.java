package it.unipmn.hrp.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.ExportService}.
 * Verifica che ogni metodo di esportazione produca file validi: CSV con intestazioni
 * e dati corretti, PDF non vuoti, dimensione maggiore di zero e timestamp nel contenuto.
 *
 * @author Pietro Mezzatesta
 */
class ExportServiceTest {

    @TempDir
    Path tmp;

    private ExportService svc;

    @BeforeEach
    void setUp() throws Exception {
        svc = new ExportService();
    }

    // ─── exportCSV ───────────────────────────────────────────────────────────

    @Test
    void exportCSV_creaFileSulDisco() throws IOException {
        Path dest = tmp.resolve("out.csv");
        svc.exportCSV(Map.of("Mancini", 160, "Romano", 148), "Titolo", "Operatore", "Ore", dest);
        assertTrue(Files.exists(dest), "Il file CSV deve essere creato");
        assertTrue(Files.size(dest) > 0, "Il file CSV non deve essere vuoto");
    }

    @Test
    void exportCSV_contieneIntestazioneTitolo() throws IOException {
        Path dest = tmp.resolve("out.csv");
        svc.exportCSV(Map.of("Test", 10), "Titolo Speciale", "Col1", "Col2", dest);
        String contenuto = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(contenuto.contains("Titolo Speciale"), "Il CSV deve contenere il titolo");
        assertTrue(contenuto.contains("Col1"), "Il CSV deve contenere la prima intestazione colonna");
        assertTrue(contenuto.contains("Col2"), "Il CSV deve contenere la seconda intestazione colonna");
    }

    @Test
    void exportCSV_contieneRigheDati() throws IOException {
        Map<String, Integer> dati = new LinkedHashMap<>();
        dati.put("Mancini Paolo", 160);
        dati.put("Romano Elena", 148);
        Path dest = tmp.resolve("dati.csv");
        svc.exportCSV(dati, "Test", "Operatore", "Ore", dest);
        String contenuto = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(contenuto.contains("Mancini Paolo"), "CSV deve contenere il nome dell'operatore");
        assertTrue(contenuto.contains("160"), "CSV deve contenere il valore ore");
        assertTrue(contenuto.contains("Romano Elena"), "CSV deve contenere il secondo operatore");
    }

    @Test
    void exportCSV_separatorePuntoVirgola() throws IOException {
        Map<String, Integer> dati = Map.of("Operatore", 100);
        Path dest = tmp.resolve("sep.csv");
        svc.exportCSV(dati, "T", "A", "B", dest);
        String contenuto = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(contenuto.contains(";"), "Il separatore CSV deve essere ';'");
    }

    @Test
    void exportCSV_mappaVuota_produceFileSoloConIntestazioni() throws IOException {
        Path dest = tmp.resolve("empty.csv");
        svc.exportCSV(Map.of(), "Vuoto", "K", "V", dest);
        assertTrue(Files.exists(dest));
        String contenuto = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(contenuto.contains("K") && contenuto.contains("V"),
                "Anche con mappa vuota deve contenere le intestazioni");
    }

    @Test
    void exportCSV_valoreConPuntoVirgola_vieneEscapato() throws IOException {
        Map<String, Integer> dati = Map.of("Nome;Cognome", 50);
        Path dest = tmp.resolve("escape.csv");
        svc.exportCSV(dati, "T", "K", "V", dest);
        String contenuto = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(contenuto.contains("\"Nome;Cognome\""),
                "Un valore con ';' deve essere racchiuso in virgolette");
    }

    // ─── exportCSVRows ───────────────────────────────────────────────────────

    @Test
    void exportCSVRows_creaFileConIntestazioniERighe() throws IOException {
        Path dest = tmp.resolve("rows.csv");
        String[] headers = {"Matricola", "Nome", "Ore"};
        List<String[]> rows = List.of(
                new String[]{"INF-001", "Mancini Paolo", "160"},
                new String[]{"INF-002", "Romano Elena", "148"}
        );
        svc.exportCSVRows("Report Ore", headers, rows, dest);
        assertTrue(Files.exists(dest));
        String testo = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(testo.contains("Matricola"), "Deve contenere la prima intestazione");
        assertTrue(testo.contains("INF-001"), "Deve contenere la prima riga dati");
        assertTrue(testo.contains("Romano Elena"), "Deve contenere la seconda riga dati");
    }

    @Test
    void exportCSVRows_righeVuote_fileValido() throws IOException {
        Path dest = tmp.resolve("norows.csv");
        svc.exportCSVRows("Vuoto", new String[]{"A", "B"}, List.of(), dest);
        assertTrue(Files.exists(dest));
        String testo = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(testo.contains("A;B"), "Intestazioni presenti anche senza righe dati");
    }

    // ─── leggiCSVRows ────────────────────────────────────────────────────────

    @Test
    void leggiCSVRows_roundtrip_rileggeIlCSVEsportato() throws IOException {
        Path dest = tmp.resolve("roundtrip.csv");
        String[] headers = {"Nome", "Ore"};
        List<String[]> righeOriginali = List.of(
                new String[]{"Mancini Paolo", "160"},
                new String[]{"Romano Elena", "148"}
        );
        svc.exportCSVRows("Titolo", headers, righeOriginali, dest);
        List<String[]> righeRilette = svc.leggiCSVRows(dest);
        assertEquals(2, righeRilette.size(), "Deve rileggere esattamente 2 righe dati");
        assertEquals("Mancini Paolo", righeRilette.get(0)[0]);
        assertEquals("160", righeRilette.get(0)[1]);
        assertEquals("Romano Elena", righeRilette.get(1)[0]);
    }

    @Test
    void leggiCSVRows_saltaCommentieIntestazione() throws IOException {
        Path dest = tmp.resolve("comment.csv");
        // Scrive manualmente un file con commenti
        Files.writeString(dest,
                "# Commento uno\n# Commento due\nIntestA;IntestB\nval1;val2\nval3;val4\n",
                StandardCharsets.UTF_8);
        List<String[]> righe = svc.leggiCSVRows(dest);
        assertEquals(2, righe.size(), "Commenti e intestazione devono essere saltati");
        assertEquals("val1", righe.get(0)[0]);
    }

    @Test
    void leggiCSVRows_fileVuoto_restituisceListaVuota() throws IOException {
        Path dest = tmp.resolve("vuoto.csv");
        Files.writeString(dest, "# solo un commento\n", StandardCharsets.UTF_8);
        List<String[]> righe = svc.leggiCSVRows(dest);
        assertTrue(righe.isEmpty(), "File con solo commenti deve restituire lista vuota");
    }

    // ─── exportPDF ───────────────────────────────────────────────────────────

    @Test
    void exportPDF_creaFilePDF_nonVuoto() throws IOException {
        Path dest = tmp.resolve("out.pdf");
        Map<String, Integer> dati = Map.of("Mancini Paolo", 160, "Romano Elena", 148);
        svc.exportPDF(dati, "Report Ore", "Operatore", "Ore", dest);
        assertTrue(Files.exists(dest), "Il PDF deve essere creato");
        assertTrue(Files.size(dest) > 0, "Il PDF non deve essere vuoto");
        // Verifica magic number PDF (%PDF)
        byte[] header = Files.readAllBytes(dest);
        assertEquals('%', (char) header[0]);
        assertEquals('P', (char) header[1]);
        assertEquals('D', (char) header[2]);
        assertEquals('F', (char) header[3]);
    }

    @Test
    void exportPDF_mappaVuota_producePDFValido() throws IOException {
        Path dest = tmp.resolve("empty.pdf");
        svc.exportPDF(Map.of(), "Vuoto", "A", "B", dest);
        assertTrue(Files.exists(dest));
        assertTrue(Files.size(dest) > 100, "Anche il PDF vuoto ha la struttura minima");
    }

    // ─── exportPDFRows ───────────────────────────────────────────────────────

    @Test
    void exportPDFRows_creaFilePDF_valido() throws IOException {
        Path dest = tmp.resolve("rows.pdf");
        String[] headers = {"Matricola", "Nome", "Reparto", "Ore"};
        List<String[]> rows = List.of(
                new String[]{"INF-001", "Mancini Paolo", "Pronto Soccorso", "160"},
                new String[]{"INF-002", "Romano Elena",  "Pronto Soccorso", "148"}
        );
        svc.exportPDFRows("Report Turni Giugno", headers, rows, dest);
        assertTrue(Files.exists(dest));
        assertTrue(Files.size(dest) > 0);
        byte[] magic = Files.readAllBytes(dest);
        assertEquals('%', (char) magic[0], "PDF deve iniziare con %PDF");
    }

    @Test
    void exportPDFRows_conSottotitolo_producePDFValido() throws IOException {
        Path dest = tmp.resolve("sub.pdf");
        svc.exportPDFRows("Titolo", "Sottotitolo reparto", new String[]{"A", "B"},
                List.<String[]>of(new String[]{"x", "y"}), null, dest);
        assertTrue(Files.exists(dest));
        assertTrue(Files.size(dest) > 0);
    }

    @Test
    void exportPDFRows_landscapeConLarghezzePersonalizzate_producePDFValido() throws IOException {
        Path dest = tmp.resolve("landscape.pdf");
        String[] headers = {"H1", "H2", "H3"};
        List<String[]> rows = List.<String[]>of(new String[]{"a", "b", "c"});
        float[] widths = {150f, 150f, 150f};
        svc.exportPDFRows("Landscape", "Sub", headers, rows, "Extra\nTesto", true, widths, dest);
        assertTrue(Files.exists(dest));
        assertTrue(Files.size(dest) > 0, "PDF landscape deve essere creato correttamente");
    }

    @Test
    void exportPDFRows_molteRighe_gestiscePaginazioneSenzaEccezioni() throws IOException {
        Path dest = tmp.resolve("pagine.pdf");
        String[] headers = {"Nome", "Valore"};
        // 80 righe per forzare la paginazione
        List<String[]> rows = new java.util.ArrayList<>();
        for (int i = 0; i < 80; i++) rows.add(new String[]{"Riga " + i, String.valueOf(i * 10)});
        assertDoesNotThrow(() -> svc.exportPDFRows("Multi-pagina", null, headers, rows, null, dest));
        assertTrue(Files.exists(dest));
    }

    // ─── exportStatisticheCSV ────────────────────────────────────────────────

    @Test
    void exportStatisticheCSV_produceCsvConTutteLeSezionì() throws IOException {
        Path dest = tmp.resolve("stats.csv");
        Map<String, Integer> oreOp = new LinkedHashMap<>();
        oreOp.put("Mancini Paolo", 160);
        oreOp.put("Romano Elena", 148);
        Map<String, Integer> distTipo = Map.of("MATTINO", 12, "POMERIGGIO", 8, "NOTTE", 4);
        Map<String, Map<String, Integer>> distOp = Map.of(
                "Mancini Paolo", Map.of("MATTINO", 8, "POMERIGGIO", 4),
                "Romano Elena", Map.of("MATTINO", 4, "POMERIGGIO", 4)
        );
        svc.exportStatisticheCSV("Statistiche Maggio", "Pronto Soccorso",
                oreOp, 400, 308, 92, distTipo, distOp, dest);
        assertTrue(Files.exists(dest));
        String testo = Files.readString(dest, StandardCharsets.UTF_8);
        assertTrue(testo.contains("ORE LAVORATE PER OPERATORE"), "Sezione ore mancante");
        assertTrue(testo.contains("COPERTURA PERIODO"), "Sezione copertura mancante");
        assertTrue(testo.contains("DISTRIBUZIONE TURNI PER TIPO"), "Sezione distribuzione mancante");
        assertTrue(testo.contains("TURNI PER OPERATORE"), "Sezione turni per operatore mancante");
        assertTrue(testo.contains("Mancini Paolo"), "Dati operatore mancanti");
        assertTrue(testo.contains("160"), "Valore ore mancante");
    }

    @Test
    void exportStatisticheCSV_calcolaCoperturaPcCorrettamente() throws IOException {
        Path dest = tmp.resolve("cov.csv");
        // oreCoperte=80, oreTarget=100 → copertura 80.0%
        svc.exportStatisticheCSV("T", null, Map.of("Op", 80), 100, 80, 20,
                Map.of(), Map.of(), dest);
        String testo = Files.readString(dest, StandardCharsets.UTF_8);
        // String.format("%.1f") usa la locale JVM: "80.0" (EN) o "80,0" (IT)
        assertTrue(testo.contains("80.0") || testo.contains("80,0"),
                "La percentuale di copertura deve essere 80%");
    }

    // ─── exportStatistichePDF ────────────────────────────────────────────────

    @Test
    void exportStatistichePDF_producePDFValido() throws IOException {
        Path dest = tmp.resolve("stats.pdf");
        Map<String, Integer> oreOp = Map.of("Mancini Paolo", 160);
        Map<String, Integer> distTipo = Map.of("MATTINO", 10, "NOTTE", 4);
        Map<String, Map<String, Integer>> distOp = Map.of(
                "Mancini Paolo", Map.of("MATTINO", 10, "NOTTE", 4));
        assertDoesNotThrow(() ->
            svc.exportStatistichePDF("Statistiche", "Pronto Soccorso",
                    oreOp, 200, 160, 40, distTipo, distOp, dest));
        assertTrue(Files.exists(dest));
        assertTrue(Files.size(dest) > 0);
        byte[] magic = Files.readAllBytes(dest);
        assertEquals('%', (char) magic[0]);
        assertEquals('P', (char) magic[1]);
    }

    @Test
    void exportStatistichePDF_distribuzionOperatoriVuota_nonLanciaEccezione() throws IOException {
        Path dest = tmp.resolve("empty_dist.pdf");
        assertDoesNotThrow(() ->
            svc.exportStatistichePDF("T", null, Map.of("Op", 100),
                    100, 100, 0, Map.of("MATTINO", 5), Map.of(), dest));
        assertTrue(Files.exists(dest));
    }
}
