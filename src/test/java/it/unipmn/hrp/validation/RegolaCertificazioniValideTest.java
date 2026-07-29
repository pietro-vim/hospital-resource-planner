package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaCertificazioniValide}, che controlla
 * che l'operatore possieda almeno una certificazione ancora valida al momento dell'assegnazione
 * del turno nell'applicazione HRP. I test usano oggetti {@link Certificazione} in-memory
 * con date di scadenza controllate; non viene utilizzato alcun database reale.
 *
 * @author Ossama Boulakhdar
 */
class RegolaCertificazioniValideTest {

    /**
     * Verifica che la validazione restituisca OK quando l'operatore possiede
     * almeno una certificazione non scaduta.
     */
    @Test
    void valida_withValidCertifications_shouldReturnOk() {
        List<Certificazione> certificazioni = List.of(
            new Certificazione(1, 10, TipoCertificazione.BLS, LocalDate.now().minusDays(10), LocalDate.now().plusDays(30), "Ente1")
        );
        RegolaCertificazioniValide regola = new RegolaCertificazioniValide(certificazioni);

        Turno turno = new Turno(); // turno di test
        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
    }

    /**
     * Verifica che la validazione restituisca un errore quando la certificazione
     * dell'operatore risulta scaduta.
     */
    @Test
    void valida_withExpiredCertification_shouldReturnErrore() {
        List<Certificazione> certificazioni = List.of(
            new Certificazione(1, 10, TipoCertificazione.BLS, LocalDate.now().minusDays(10), LocalDate.now().minusDays(1), "Ente1")
        );
        RegolaCertificazioniValide regola = new RegolaCertificazioniValide(certificazioni);

        Turno turno = new Turno();
        ValidationResult result = regola.valida(turno, List.of());
        assertFalse(result.isValido());
        assertEquals("Nessuna certificazione valida per l'operatore.", result.getMessaggi().get(0));
    }

    /**
     * Verifica che la validazione restituisca un errore quando l'operatore
     * non possiede alcuna certificazione registrata (lista vuota).
     */
    @Test
    void valida_withNoCertifications_shouldReturnErrore() {
        RegolaCertificazioniValide regola = new RegolaCertificazioniValide(List.of());

        Turno turno = new Turno();
        ValidationResult result = regola.valida(turno, List.of());
        assertFalse(result.isValido());
        assertEquals("L'operatore non possiede certificazioni registrate.", result.getMessaggi().get(0));
    }

    /**
     * Verifica che la validazione restituisca un errore quando la lista delle
     * certificazioni è {@code null}.
     */
    @Test
    void valida_withNullCertifications_shouldReturnErrore() {
        RegolaCertificazioniValide regola = new RegolaCertificazioniValide(null);

        Turno turno = new Turno();
        ValidationResult result = regola.valida(turno, List.of());
        assertFalse(result.isValido());
        assertEquals("L'operatore non possiede certificazioni registrate.", result.getMessaggi().get(0));
    }

    /**
     * Verifica che il costruttore senza argomenti, seguito dall'impostazione delle
     * certificazioni tramite {@code setCertificazioni()}, produca un risultato valido
     * quando le certificazioni fornite non sono scadute.
     */
    @Test
    void noArgConstructor_thenSetCertificazioni_validaConCertificazioniValide() {
        RegolaCertificazioniValide regola = new RegolaCertificazioniValide();
        List<Certificazione> certs = List.of(
            new Certificazione(1, 1, TipoCertificazione.BLS,
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(60), "Ente")
        );
        regola.setCertificazioni(certs);

        ValidationResult result = regola.valida(new Turno(), List.of());
        assertTrue(result.isValido());
    }
}
