package it.unipmn.hrp.service.impl;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gestisco l'esportazione dei dati di HRP in formato CSV e PDF, coprendo operatori, turni e statistiche di reparto.
 * Offro varianti per tabelle a due colonne e tabelle multi-colonna, con supporto a orientamento landscape e
 * larghezze personalizzate per i documenti PDF generati tramite Apache PDFBox.
 * Sono utilizzata dai controller JavaFX ogni volta che l'utente richiede un'esportazione (RF11).
 * Non implemento un'interfaccia RMI dedicata ma estendo {@code UnicastRemoteObject} per consentire l'uso remoto.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class ExportService extends UnicastRemoteObject {

    private static final Logger log = LoggerFactory.getLogger(ExportService.class);

    public ExportService() throws RemoteException {
        super();
    }

    /**
     * Restituisco il font PDType1 corrispondente al nome indicato, usando Helvetica come fallback.
     *
     * @param fontName identificatore del font ("HELVETICA_BOLD" o "HELVETICA")
     * @return istanza del font richiesto
     */
    private static PDType1Font getFont(String fontName) {
    return switch (fontName) {
        case "HELVETICA_BOLD" -> new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        case "HELVETICA" -> new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        default -> new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    };
}

    /**
     * Esporto una mappa nome/valore in formato CSV con separatore ';', aggiungendo titolo e timestamp come righe di commento.
     *
     * @param dati mappa nome/valore numerico da esportare
     * @param titolo testo inserito come prima riga di commento
     * @param col1Header intestazione della prima colonna
     * @param col2Header intestazione della seconda colonna
     * @param dest percorso del file CSV di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportCSV(Map<String, Integer> dati,
                          String titolo,
                          String col1Header,
                          String col2Header,
                          Path dest) throws IOException {
        try (PrintWriter pw = new PrintWriter(dest.toFile(), StandardCharsets.UTF_8)) {
            pw.println("# " + titolo);
            pw.println("# " + exportTimestamp());
            pw.println(col1Header + ";" + col2Header);
            for (Map.Entry<String, Integer> entry : dati.entrySet()) {
                pw.println(escapeCSV(entry.getKey()) + ";" + entry.getValue());
            }
        }
        log.info("CSV esportato: {}", dest);
    }

    /**
     * Esporto una mappa nome/valore in un documento PDF formato A4, con intestazioni e impaginazione automatica.
     *
     * @param dati mappa nome/valore da esportare
     * @param titolo titolo del documento PDF
     * @param col1Header intestazione della prima colonna
     * @param col2Header intestazione della seconda colonna
     * @param dest percorso del file PDF di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportPDF(Map<String, Integer> dati,
                          String titolo,
                          String col1Header,
                          String col2Header,
                          Path dest) throws IOException {
        final float margin = 50f;
        final float pageW  = PDRectangle.A4.getWidth() - 2 * margin;
        final float col2X  = margin + pageW * 0.72f;
        try (PDDocument doc = new PDDocument()) {
            PageContext ctx = new PageContext(doc);
            try {
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 16);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(titolo)); ctx.cs.endText();
                ctx.y -= 16;
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 8);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(exportTimestamp()); ctx.cs.endText();
                ctx.y -= 18;

                pdfDrawColHeaders2(ctx, col1Header, col2Header, margin, col2X, pageW);

                for (Map.Entry<String, Integer> e : dati.entrySet()) {
                    if (ctx.y < 60) {
                        ctx.newPage();
                        pdfDrawColHeaders2(ctx, col1Header, col2Header, margin, col2X, pageW);
                    }
                    ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 11);
                    ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(e.getKey())); ctx.cs.endText();
                    ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 11);
                    ctx.cs.newLineAtOffset(col2X, ctx.y); ctx.cs.showText(String.valueOf(e.getValue())); ctx.cs.endText();
                    ctx.y -= 13;
                }
            } finally {
                ctx.close();
            }
            doc.save(dest.toFile());
        }
        log.info("PDF esportato: {}", dest);
    }

    private void pdfDrawColHeaders2(PageContext ctx, String h1, String h2,
                                    float margin, float col2X, float pageW) throws IOException {
        ctx.cs.setNonStrokingColor(0.92f, 0.92f, 0.92f);
        ctx.cs.addRect(margin, ctx.y - 2, pageW, 14);
        ctx.cs.fill();
        ctx.cs.setNonStrokingColor(0f, 0f, 0f);
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 12);
        ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(h1)); ctx.cs.endText();
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 12);
        ctx.cs.newLineAtOffset(col2X, ctx.y); ctx.cs.showText(safePDF(h2)); ctx.cs.endText();
        ctx.y -= 6;
        ctx.cs.moveTo(margin, ctx.y); ctx.cs.lineTo(margin + pageW, ctx.y); ctx.cs.stroke();
        ctx.y -= 14;
    }

    /**
     * Esporto righe multi-colonna in formato CSV con separatore ';', aggiungendo titolo e timestamp iniziali.
     *
     * @param titolo riga di commento inserita in testa al file
     * @param headers array delle intestazioni di colonna
     * @param rows lista delle righe dati, ciascuna come array di stringhe
     * @param dest percorso del file CSV di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportCSVRows(String titolo, String[] headers, List<String[]> rows, Path dest) throws IOException {
        try (PrintWriter pw = new PrintWriter(dest.toFile(), StandardCharsets.UTF_8)) {
            pw.println("# " + titolo);
            pw.println("# " + exportTimestamp());
            pw.println(Arrays.stream(headers).map(this::escapeCSV).collect(Collectors.joining(";")));
            for (String[] row : rows) {
                pw.println(Arrays.stream(row).map(this::escapeCSV).collect(Collectors.joining(";")));
            }
        }
        log.info("CSV multi-colonna esportato: {}", dest);
    }

    /**
     * Esporto righe multi-colonna in un documento PDF formato A4 con impaginazione automatica.
     *
     * @param titolo titolo del documento
     * @param headers intestazioni delle colonne
     * @param rows lista delle righe dati
     * @param dest percorso del file PDF di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportPDFRows(String titolo, String[] headers, List<String[]> rows, Path dest) throws IOException {
        exportPDFRows(titolo, null, headers, rows, null, dest);
    }

    /**
     * Esporto righe multi-colonna in PDF aggiungendo un sottotitolo e un testo libero in fondo al documento.
     *
     * @param titolo titolo del documento
     * @param sottotitolo riga sotto il titolo, ignorata se null o vuota
     * @param headers intestazioni delle colonne
     * @param rows lista delle righe dati
     * @param extraText testo libero aggiunto in calce, ignorato se null o vuoto
     * @param dest percorso del file PDF di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportPDFRows(String titolo, String sottotitolo, String[] headers,
                              List<String[]> rows, String extraText, Path dest) throws IOException {
        exportPDFRows(titolo, sottotitolo, headers, rows, extraText, false, null, dest);
    }

    /**
     * Esporto righe multi-colonna in PDF con supporto per orientamento landscape e larghezze colonne personalizzate.
     *
     * @param titolo titolo del documento
     * @param sottotitolo riga sotto il titolo, ignorata se null o vuota
     * @param headers intestazioni delle colonne
     * @param rows lista delle righe dati
     * @param extraText testo libero aggiunto in calce (sezione analisi CCNL), ignorato se null o vuoto
     * @param landscape true per orientamento A4 orizzontale, false per verticale
     * @param colWidths larghezze delle colonne in punti tipografici; se null viene usata la distribuzione uniforme
     * @param dest percorso del file PDF di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportPDFRows(String titolo, String sottotitolo, String[] headers,
                              List<String[]> rows, String extraText,
                              boolean landscape, float[] colWidths, Path dest) throws IOException {
        PDRectangle pageSize = landscape
                ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                : PDRectangle.A4;
        final float margin = 40f;
        final float pageW  = pageSize.getWidth() - 2 * margin;
        try (PDDocument doc = new PDDocument()) {
            PageContext ctx = new PageContext(doc, pageSize);
            try {
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 14);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(titolo)); ctx.cs.endText();
                ctx.y -= 13;
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 8);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(exportTimestamp()); ctx.cs.endText();
                ctx.y -= 10;
                if (sottotitolo != null && !sottotitolo.isBlank()) {
                    ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 10);
                    ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(sottotitolo)); ctx.cs.endText();
                    ctx.y -= 14;
                }
                ctx.y -= 8;

                pdfMultiColTable(ctx, headers, rows, margin, pageW, colWidths);

                if (extraText != null && !extraText.isBlank()) {
                    ctx.y -= 8;
                    ctx.ensureSpace(60);
                    pdfSectionHeader(ctx, "Analisi conformita CCNL", margin, pageW);
                    for (String line : extraText.split("\n")) {
                        ctx.ensureSpace(14);
                        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 9);
                        ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(line)); ctx.cs.endText();
                        ctx.y -= 12;
                    }
                }
            } finally {
                ctx.close();
            }
            doc.save(dest.toFile());
        }
        log.info("PDF multi-colonna esportato: {}", dest);
    }

    /**
     * Leggo un file CSV multi-colonna con separatore ';' e restituisco le sole righe dati,
     * saltando le righe di commento che iniziano con '#' e la riga di intestazione.
     *
     * @param src percorso del file CSV sorgente
     * @return lista delle righe dati, ciascuna come array di stringhe
     * @throws IOException in caso di errore di lettura del file
     */
    public List<String[]> leggiCSVRows(Path src) throws IOException {
        List<String[]> result = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(src.toFile(), StandardCharsets.UTF_8))) {
            boolean headerSkipped = false;
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("#") || line.isBlank()) continue;
                if (!headerSkipped) { headerSkipped = true; continue; } // salta intestazione
                result.add(line.split(";", -1));
            }
        }
        return result;
    }

    // ── Statistiche Reparto ──────────────────────────────────────────────────

    /**
     * Esporto le statistiche complete di un reparto in CSV strutturato in quattro sezioni:
     * ore per operatore, copertura del periodo, distribuzione per tipo turno e turni per operatore.
     *
     * @param titolo titolo del report
     * @param sottotitolo sottotitolo descrittivo del periodo o reparto
     * @param orePerOperatore mappa operatore/ore lavorate
     * @param oreTarget ore totali previste nel periodo
     * @param oreCoperte ore effettivamente coperte da turni
     * @param oreScoperte ore prive di copertura
     * @param distribuzionePerTipo mappa tipo turno/conteggio
     * @param distribuzionePerOperatore mappa operatore/tipo turno/conteggio
     * @param dest percorso del file CSV di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportStatisticheCSV(String titolo, String sottotitolo,
            Map<String, Integer> orePerOperatore,
            int oreTarget, int oreCoperte, int oreScoperte,
            Map<String, Integer> distribuzionePerTipo,
            Map<String, Map<String, Integer>> distribuzionePerOperatore,
            Path dest) throws IOException {
        try (PrintWriter pw = new PrintWriter(dest.toFile(), StandardCharsets.UTF_8)) {
            pw.println("# " + titolo);
            pw.println("# " + exportTimestamp());
            if (sottotitolo != null && !sottotitolo.isBlank()) pw.println("# " + sottotitolo);
            pw.println();

            pw.println("## ORE LAVORATE PER OPERATORE");
            pw.println("operatore;ore");
            orePerOperatore.forEach((k, v) -> pw.println(escapeCSV(k) + ";" + v));
            pw.println();

            double copPct = oreTarget > 0 ? Math.min(oreCoperte, oreTarget) * 100.0 / oreTarget : 100.0;
            pw.println("## COPERTURA PERIODO");
            pw.println("ore_target;ore_coperte;ore_scoperte;copertura_%");
            pw.println(oreTarget + ";" + oreCoperte + ";" + oreScoperte + ";" + String.format("%.1f", copPct));
            pw.println();

            pw.println("## DISTRIBUZIONE TURNI PER TIPO");
            pw.println("tipo_turno;conteggio");
            distribuzionePerTipo.forEach((k, v) -> pw.println(escapeCSV(k) + ";" + v));
            pw.println();

            if (!distribuzionePerOperatore.isEmpty()) {
                List<String> tipi = new ArrayList<>(distribuzionePerOperatore.values().iterator().next().keySet());
                pw.println("## TURNI PER OPERATORE");
                pw.println("operatore;" + tipi.stream().collect(Collectors.joining(";")));
                for (Map.Entry<String, Map<String, Integer>> e : distribuzionePerOperatore.entrySet()) {
                    StringBuilder sb = new StringBuilder(escapeCSV(e.getKey()));
                    for (String tipo : tipi) sb.append(";").append(e.getValue().getOrDefault(tipo, 0));
                    pw.println(sb);
                }
            }
        }
        log.info("CSV statistiche esportato: {}", dest);
    }

    /**
     * Esporto le statistiche complete di un reparto in un documento PDF formato A4 con quattro sezioni graficamente distinte.
     *
     * @param titolo titolo del report
     * @param sottotitolo sottotitolo descrittivo del periodo o reparto
     * @param orePerOperatore mappa operatore/ore lavorate
     * @param oreTarget ore totali previste nel periodo
     * @param oreCoperte ore effettivamente coperte da turni
     * @param oreScoperte ore prive di copertura
     * @param distribuzionePerTipo mappa tipo turno/conteggio
     * @param distribuzionePerOperatore mappa operatore/tipo turno/conteggio
     * @param dest percorso del file PDF di destinazione
     * @throws IOException in caso di errore di scrittura del file
     */
    public void exportStatistichePDF(String titolo, String sottotitolo,
            Map<String, Integer> orePerOperatore,
            int oreTarget, int oreCoperte, int oreScoperte,
            Map<String, Integer> distribuzionePerTipo,
            Map<String, Map<String, Integer>> distribuzionePerOperatore,
            Path dest) throws IOException {
        final float margin = 40f;
        final float pageW  = PDRectangle.A4.getWidth() - 2 * margin;
        try (PDDocument doc = new PDDocument()) {
            PageContext ctx = new PageContext(doc);
            try {
                // Titolo + timestamp + sottotitolo
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 14);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(titolo)); ctx.cs.endText();
                ctx.y -= 13;
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 8);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(exportTimestamp()); ctx.cs.endText();
                ctx.y -= 10;
                if (sottotitolo != null && !sottotitolo.isBlank()) {
                    ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 10);
                    ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(sottotitolo)); ctx.cs.endText();
                    ctx.y -= 14;
                }
                ctx.y -= 8;

                // Sezione 1: ore per operatore
                pdfSectionHeader(ctx, "Ore lavorate per operatore", margin, pageW);
                float c2 = margin + pageW * 0.72f;
                pdf2ColHeader(ctx, "Operatore", "Ore", margin, c2);
                for (Map.Entry<String, Integer> e : orePerOperatore.entrySet()) {
                    ctx.ensureSpace(14);
                    pdf2ColRow(ctx, safePDF(e.getKey()), String.valueOf(e.getValue()), margin, c2);
                }
                ctx.y -= 10;

                // Sezione 2: copertura
                ctx.ensureSpace(40);
                pdfSectionHeader(ctx, "Copertura periodo", margin, pageW);
                double copPct = oreTarget > 0 ? Math.min(oreCoperte, oreTarget) * 100.0 / oreTarget : 100.0;
                String copLine = String.format(
                    "Target: %dh   Coperte: %dh   Scoperte: %dh   Copertura: %.1f%%",
                    oreTarget, oreCoperte, oreScoperte, copPct);
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 10);
                ctx.cs.newLineAtOffset(margin, ctx.y); ctx.cs.showText(safePDF(copLine)); ctx.cs.endText();
                ctx.y -= 18;

                // Sezione 3: distribuzione per tipo
                ctx.ensureSpace(60);
                pdfSectionHeader(ctx, "Distribuzione turni per tipo", margin, pageW);
                float c2t = margin + pageW * 0.45f;
                pdf2ColHeader(ctx, "Tipo turno", "Conteggio", margin, c2t);
                for (Map.Entry<String, Integer> e : distribuzionePerTipo.entrySet()) {
                    ctx.ensureSpace(14);
                    pdf2ColRow(ctx, safePDF(e.getKey()), String.valueOf(e.getValue()), margin, c2t);
                }
                ctx.y -= 10;

                // Sezione 4: turni per operatore
                if (!distribuzionePerOperatore.isEmpty()) {
                    ctx.ensureSpace(60);
                    pdfSectionHeader(ctx, "Turni per operatore", margin, pageW);
                    List<String> tipi = new ArrayList<>(distribuzionePerOperatore.values().iterator().next().keySet());
                    String[] headers = new String[tipi.size() + 1];
                    headers[0] = "Operatore";
                    for (int i = 0; i < tipi.size(); i++) headers[i + 1] = tipi.get(i);
                    List<String[]> rows = new ArrayList<>();
                    for (Map.Entry<String, Map<String, Integer>> e : distribuzionePerOperatore.entrySet()) {
                        String[] row = new String[headers.length];
                        row[0] = e.getKey();
                        for (int i = 0; i < tipi.size(); i++)
                            row[i + 1] = String.valueOf(e.getValue().getOrDefault(tipi.get(i), 0));
                        rows.add(row);
                    }
                    pdfMultiColTable(ctx, headers, rows, margin, pageW, null);
                }
            } finally {
                ctx.close();
            }
            doc.save(dest.toFile());
        }
        log.info("PDF statistiche esportato: {}", dest);
    }

    // ── PageContext e helper PDF ─────────────────────────────────────────────

    private static final class PageContext {
        final PDDocument doc;
        final PDRectangle pageSize;
        PDPage page;
        PDPageContentStream cs;
        float y;

        PageContext(PDDocument doc) throws IOException {
            this(doc, PDRectangle.A4);
        }

        PageContext(PDDocument doc, PDRectangle pageSize) throws IOException {
            this.doc      = doc;
            this.pageSize = pageSize;
            this.page     = new PDPage(pageSize);
            doc.addPage(this.page);
            this.cs       = new PDPageContentStream(doc, page);
            this.y        = pageSize.getHeight() - 90f;
        }

        void ensureSpace(float needed) throws IOException {
            if (y < needed) newPage();
        }

        void newPage() throws IOException {
            cs.close();
            page = new PDPage(pageSize);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y  = pageSize.getHeight() - 90f;
        }

        void close() throws IOException { cs.close(); }
    }

    private void pdfSectionHeader(PageContext ctx, String title, float margin, float pageW) throws IOException {
        ctx.cs.setNonStrokingColor(0.92f, 0.92f, 0.92f);
        ctx.cs.addRect(margin, ctx.y - 2, pageW, 14);
        ctx.cs.fill();
        ctx.cs.setNonStrokingColor(0f, 0f, 0f);
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 10);
        ctx.cs.newLineAtOffset(margin + 2, ctx.y + 1); ctx.cs.showText(safePDF(title)); ctx.cs.endText();
        ctx.y -= 18;
    }

    private void pdf2ColHeader(PageContext ctx, String h1, String h2, float x1, float x2) throws IOException {
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 9);
        ctx.cs.newLineAtOffset(x1, ctx.y); ctx.cs.showText(safePDF(h1)); ctx.cs.endText();
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 9);
        ctx.cs.newLineAtOffset(x2, ctx.y); ctx.cs.showText(safePDF(h2)); ctx.cs.endText();
        ctx.y -= 4;
        ctx.cs.moveTo(x1, ctx.y); ctx.cs.lineTo(x2 + 60, ctx.y); ctx.cs.stroke();
        ctx.y -= 12;
    }

    private void pdf2ColRow(PageContext ctx, String v1, String v2, float x1, float x2) throws IOException {
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 9);
        ctx.cs.newLineAtOffset(x1, ctx.y); ctx.cs.showText(v1); ctx.cs.endText();
        ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 9);
        ctx.cs.newLineAtOffset(x2, ctx.y); ctx.cs.showText(v2); ctx.cs.endText();
        ctx.y -= 12;
    }

    private void pdfMultiColTable(PageContext ctx, String[] headers, List<String[]> rows,
                                   float margin, float pageW, float[] colWidths) throws IOException {
        float[] widths;
        if (colWidths != null && colWidths.length >= headers.length) {
            widths = colWidths;
        } else {
            widths = new float[headers.length];
            Arrays.fill(widths, pageW / headers.length);
        }
        float[] xPos = new float[headers.length];
        xPos[0] = margin;
        for (int i = 1; i < headers.length; i++) xPos[i] = xPos[i - 1] + widths[i - 1];

        ctx.cs.setNonStrokingColor(0.92f, 0.92f, 0.92f);
        ctx.cs.addRect(margin, ctx.y - 2, pageW, 14);
        ctx.cs.fill();
        ctx.cs.setNonStrokingColor(0f, 0f, 0f);
        for (int i = 0; i < headers.length; i++) {
            ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA_BOLD"), 9);
            ctx.cs.newLineAtOffset(xPos[i], ctx.y);
            ctx.cs.showText(fitText(safePDF(headers[i]), getFont("HELVETICA_BOLD"), 9, widths[i] - 2));
            ctx.cs.endText();
        }
        ctx.y -= 4;
        ctx.cs.moveTo(margin, ctx.y); ctx.cs.lineTo(margin + pageW, ctx.y); ctx.cs.stroke();
        ctx.y -= 12;
        for (String[] row : rows) {
            ctx.ensureSpace(14);
            for (int i = 0; i < row.length && i < headers.length; i++) {
                ctx.cs.beginText(); ctx.cs.setFont(getFont("HELVETICA"), 9);
                ctx.cs.newLineAtOffset(xPos[i], ctx.y);
                ctx.cs.showText(fitText(safePDF(row[i] != null ? row[i] : ""), getFont("HELVETICA"), 9, widths[i] - 2));
                ctx.cs.endText();
            }
            ctx.y -= 12;
        }
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String exportTimestamp() {
        return "Esportato il: " + LocalDateTime.now().format(TS_FMT);
    }

    /** Escape per CSV con separatore ';'. */
    private String escapeCSV(String value) {
        if (value == null) return "";
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String fitText(String text, PDType1Font font, float fontSize, float maxW) {
        if (text == null || text.isEmpty()) return "";
        try {
            if (font.getStringWidth(text) / 1000f * fontSize <= maxW) return text;
            String suffix = "..";
            float sW = font.getStringWidth(suffix) / 1000f * fontSize;
            while (text.length() > 1 && font.getStringWidth(text) / 1000f * fontSize + sW > maxW) {
                text = text.substring(0, text.length() - 1);
            }
            return text + suffix;
        } catch (IOException e) {
            return text;
        }
    }

    /**
     * Sostituisce simboli Unicode comuni con equivalenti ASCII, poi converte
     * i rimanenti caratteri fuori da U+0000–U+00FF con '?' (limite WinAnsiEncoding).
     */
    private String safePDF(String s) {
        if (s == null) return "";
        s = s.replace("─", "-")   // ─  box drawing horizontal
             .replace("│", "|")   // │  box drawing vertical
             .replace("•", "-")   // bullet
             .replace("✔", "OK")  // check mark
             .replace("✘", "NO")  // cross mark
             .replace("–", "-")   // –  en dash
             .replace("—", "-")   // —  em dash
             .replace("’", "'")   // '  right single quotation mark
             .replace("“", "\"")  // "  left double quotation mark
             .replace("”", "\""); // "  right double quotation mark
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            sb.append(c <= 0xFF ? c : '?');
        }
        return sb.toString();
    }

}