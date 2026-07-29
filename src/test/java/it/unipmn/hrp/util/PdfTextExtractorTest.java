package it.unipmn.hrp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * Verifica il comportamento del metodo {@code main} della classe {@link PdfTextExtractor},
 * che funge da entry point per l'estrazione di testo da file PDF nell'applicazione HRP.
 * Il test lancia il processo in un sottoprocesso JVM separato per verificare il codice
 * di uscita restituito quando non vengono forniti argomenti; non viene utilizzato alcun
 * database né file PDF reale.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("PdfTextExtractor - entry point")
class PdfTextExtractorTest {

    /**
     * Verifica che l'esecuzione di {@code PdfTextExtractor.main()} senza argomenti
     * termini con codice di uscita 2, indicando un utilizzo non corretto.
     */
    @Test
    @EnabledOnOs({OS.WINDOWS, OS.LINUX, OS.MAC})
    void main_withoutArgs_exitsWithCode2() throws Exception {
        String javaBin = System.getProperty("java.home") + "/bin/java";
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            javaBin = System.getProperty("java.home") + "\\bin\\java.exe";
        }
        ProcessBuilder pb = new ProcessBuilder(
                javaBin,
                "-cp",
                System.getProperty("java.class.path"),
                PdfTextExtractor.class.getName()
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        int code = p.waitFor();
        assertEquals(2, code);
    }
}
