package it.unipmn.hrp.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Strumento di utilità per estrarre il testo leggibile dai file PDF, richiamando
 * lo script Python {@code tools/pdf_decompress_extract.py} tramite un processo esterno.
 * Ho scelto questo approccio per evitare conflitti di classpath con PDFBox e tenere
 * la superficie delle dipendenze Java al minimo; lo script Python si occupa
 * della decompressione degli stream e dell'estrazione del testo grezzo.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public final class PdfTextExtractor {

    /**
     * Avvio l'estrazione del testo da un file PDF passando il percorso come argomento.
     * Il testo estratto viene stampato su standard output; in caso di errore lo script
     * scrive su standard error e termina con codice non zero.
     *
     * @param args percorso del file PDF da processare
     * @throws Exception se il processo Python non può essere avviato
     */
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Uso: java PdfTextExtractor <file-pdf>");
            System.exit(2);
        }
        String pdf = args[0];
        ProcessBuilder pb = new ProcessBuilder("python", "tools/pdf_decompress_extract.py", pdf);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                System.out.println(line);
            }
        }
        int rc = p.waitFor();
        if (rc != 0) System.exit(rc);
    }
}
