package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoCertificazione;

/**
 * Verifica il corretto funzionamento della classe {@link Certificazione}, che rappresenta
 * una certificazione professionale associata a un operatore sanitario.
 * Testa costruttori, getter/setter e la logica di validità e scadenza tramite unit test puri,
 * senza alcuna dipendenza da database o contesto esterno.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("Certificazione Model - Certification Entity")
class CertificazioneTest {

    private final Certificazione certificazione = new Certificazione();

    /**
     * Verifica che il costruttore no-arg crei un oggetto non nullo.
     */
    @Test
    @DisplayName("Certificazione default constructor creates empty object")
    void testDefaultConstructor() {
        Certificazione c = new Certificazione();

        assertNotNull(c, "Certificazione should be created");
    }

    /**
     * Verifica che il tipo di certificazione sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setTipo and getTipo work correctly")
    void testTipoProperty() {
        certificazione.setTipo(TipoCertificazione.BLS);

        assertEquals(TipoCertificazione.BLS, certificazione.getTipo(), "Tipo should be set and retrieved");
    }

    /**
     * Verifica che l'identificativo dell'operatore sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setIdOperatore and getIdOperatore work correctly")
    void testIdOperatoreProperty() {
        certificazione.setIdOperatore(15);

        assertEquals(15, certificazione.getIdOperatore(), "IdOperatore should be set and retrieved");
    }

    /**
     * Verifica che la data di rilascio sia impostata e recuperata correttamente.
     */
    @Test
    @DisplayName("setDataRilascio and getDataRilascio work correctly")
    void testDataRilascioProperty() {
        LocalDate date = LocalDate.now();
        certificazione.setDataRilascio(date);

        assertEquals(date, certificazione.getDataRilascio(), "DataRilascio should be set and retrieved");
    }

    /**
     * Verifica che la data di scadenza sia impostata e recuperata correttamente.
     */
    @Test
    @DisplayName("setDataScadenza and getDataScadenza work correctly")
    void testDataScadenzaProperty() {
        LocalDate date = LocalDate.now().plusYears(2);
        certificazione.setDataScadenza(date);

        assertEquals(date, certificazione.getDataScadenza(), "DataScadenza should be set and retrieved");
    }

    /**
     * Verifica che l'ente emittente sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setEnte and getEnte work correctly")
    void testEnteProperty() {
        certificazione.setEnte("Ospedale Generale");

        assertEquals("Ospedale Generale", certificazione.getEnte(), "Ente should be set and retrieved");
    }

    /**
     * Verifica che {@code isValida()} restituisca true quando la scadenza è nel futuro.
     */
    @Test
    @DisplayName("isValida is true when scadenza is in the future")
    void testIsValidaForFutureDate() {
        certificazione.setDataScadenza(LocalDate.now().plusDays(30));

        assertTrue(certificazione.isValida(), "Certification should be valid before expiry");
    }

    /**
     * Verifica che {@code isInScadenza()} rilevi correttamente una scadenza imminente entro la finestra specificata.
     */
    @Test
    @DisplayName("isInScadenza detects near expiry")
    void testCertificateExpiry() {
        certificazione.setDataScadenza(LocalDate.now().plusDays(5));

        assertTrue(certificazione.isInScadenza(10), "Certification should be in scadenza within 10 days");
    }

    /**
     * Verifica che {@code isValida()} restituisca false quando la scadenza è già trascorsa.
     */
    @Test
    @DisplayName("isValida is false when scadenza is in the past")
    void testIsValidaForExpiredDate() {
        certificazione.setDataScadenza(LocalDate.now().minusDays(1));

        assertFalse(certificazione.isValida(), "Expired certification should not be valid");
    }

    /**
     * Verifica che il costruttore a 6 argomenti imposti correttamente tutti i campi dell'entità.
     */
    @Test
    @DisplayName("6-arg constructor sets all fields")
    void testParametrizedConstructor() {
        LocalDate rilascio  = LocalDate.of(2020, 1, 1);
        LocalDate scadenza  = LocalDate.of(2025, 12, 31);
        Certificazione c = new Certificazione(7, 3, TipoCertificazione.BLS, rilascio, scadenza, "ASL");
        assertEquals(7,                      c.getId());
        assertEquals(3,                      c.getIdOperatore());
        assertEquals(TipoCertificazione.BLS, c.getTipo());
        assertEquals(rilascio,               c.getDataRilascio());
        assertEquals(scadenza,               c.getDataScadenza());
        assertEquals("ASL",                  c.getEnte());
    }

    /**
     * Verifica che l'identificativo univoco sia impostato e recuperato correttamente.
     */
    @Test
    @DisplayName("setId and getId work correctly")
    void testIdProperty() {
        certificazione.setId(99);
        assertEquals(99, certificazione.getId());
    }

    /**
     * Verifica che {@code isInScadenza()} restituisca false quando la data di scadenza è null.
     */
    @Test
    @DisplayName("isInScadenza returns false when dataScadenza is null")
    void testIsInScadenzaNullDate() {
        assertFalse(certificazione.isInScadenza(30), "Null scadenza should not be in scadenza");
    }
}
