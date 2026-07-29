package it.unipmn.hrp.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

/**
 * Test dei costruttori delle eccezioni personalizzate del progetto HRP.
 * Verifica che messaggio e causa vengano conservati correttamente per
 * {@link it.unipmn.hrp.exception.AutenticazioneException} e {@link it.unipmn.hrp.exception.DatabaseException}.
 *
 * @author Ossama Boulakhdar
 */
class ExceptionConstructorTest {

    @Test
    void autenticazioneException_withCause_conservaMessaggioECausa() {
        RuntimeException cause = new RuntimeException("causa test");
        AutenticazioneException ex = new AutenticazioneException("messaggio test", cause);
        assertEquals("messaggio test", ex.getMessage());
        assertEquals(cause, ex.getCause());
    }

    @Test
    void validazioneTurnoException_withCause_conservaMessaggioECausa() {
        RuntimeException cause = new RuntimeException("causa turno");
        ValidazioneTurnoException ex = new ValidazioneTurnoException("validazione fallita", cause);
        assertNotNull(ex.getMessage());
        assertEquals(cause, ex.getCause());
    }
}
