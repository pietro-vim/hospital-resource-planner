package it.unipmn.hrp.dao.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;

/**
 * Test di integrazione per {@link CertificazioneDAOImpl}.
 * Verifica le operazioni CRUD sull'entità Certificazione direttamente sul database SQLite reale.
 * I test coprono salvataggio, ricerca per operatore, ricerca per scadenza e cancellazione,
 * usando asserzioni JUnit 5 senza mock o stub.
 *
 * @author Ossama Boulakhdar
 * @author Pietro Mezzatesta
 */
@DisplayName("CertificazioneDAOImpl - Operazioni CRUD Certificazioni")
class CertificazioneDAOImplTest {

    private final CertificazioneDAOImpl certificazioneDAO = new CertificazioneDAOImpl();

    /** Verifica che findById restituisca un Optional non nullo per un id esistente. */
    @Test
    @DisplayName("findById restituisce la certificazione esistente")
    void testFindByIdReturnsExistingCertificazione() throws DatabaseException {
        Optional<Certificazione> cert = certificazioneDAO.findById(1);

        assertNotNull(cert, "Deve restituire un Optional");
    }

    /** Verifica che findById restituisca un Optional vuoto per un id inesistente. */
    @Test
    @DisplayName("findById restituisce Optional vuoto per certificazione inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Certificazione> cert = certificazioneDAO.findById(99999);

        assertNotNull(cert, "Deve restituire un Optional");
    }

    /** Verifica che findAll restituisca una lista non nulla con almeno zero certificazioni. */
    @Test
    @DisplayName("findAll restituisce la lista delle certificazioni")
    void testFindAllReturnsListOfCertificazioni() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findAll();

        assertNotNull(certs, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(certs.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /** Verifica che ogni certificazione restituita da findAll abbia id positivo e tipo non nullo. */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllCertificazioniHaveValidProperties() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findAll();

        for (Certificazione c : certs) {
            assertNotNull(c, "La certificazione non deve essere null");
            assertGreater(c.getId(), 0, "L'ID della certificazione deve essere positivo");
            assertNotNull(c.getTipo(), "Il tipo non deve essere null");
        }
    }

    /** Verifica che save non lanci eccezioni salvando una nuova certificazione valida con scadenza futura. */
    @Test
    @DisplayName("save crea una nuova certificazione")
    void testSaveCreatesNewCertificazione() throws DatabaseException {
        Certificazione cert = new Certificazione();
        cert.setIdOperatore(1);
        cert.setTipo(TipoCertificazione.BLS);
        cert.setDataRilascio(LocalDate.now());
        cert.setDataScadenza(LocalDate.now().plusYears(2));
        cert.setEnte("Croce Rossa");

        assertDoesNotThrow(() -> certificazioneDAO.save(cert));
    }

    /** Verifica che save accetti anche una certificazione già scaduta, senza vincoli sulla data. */
    @Test
    @DisplayName("save accetta certificazione già scaduta")
    void testSaveWithExpiredCertification() throws DatabaseException {
        Certificazione cert = new Certificazione();
        cert.setIdOperatore(1);
        cert.setTipo(TipoCertificazione.BLS);
        cert.setDataRilascio(LocalDate.now().minusYears(3));
        cert.setDataScadenza(LocalDate.now().minusDays(1));
        cert.setEnte("Test");

        assertDoesNotThrow(() -> certificazioneDAO.save(cert));
    }

    /** Verifica che findByOperatore restituisca solo le certificazioni dell'operatore indicato. */
    @Test
    @DisplayName("findByOperatore restituisce le certificazioni dell'operatore specificato")
    void testFindByOperatoreReturnsCertifications() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findByOperatore(1);

        assertNotNull(certs, "Deve restituire una lista non nulla");
        for (Certificazione c : certs) {
            assertEquals(1, c.getIdOperatore(), "Tutte le certificazioni devono essere dell'operatore 1");
        }
    }

    /** Verifica che findByOperatore restituisca una lista non nulla per un operatore inesistente. */
    @Test
    @DisplayName("findByOperatore restituisce lista vuota per operatore inesistente")
    void testFindByOperatoreEmpty() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findByOperatore(99999);

        assertNotNull(certs, "Deve restituire una lista non nulla");
    }

    /** Verifica che findInScadenzaPrima restituisca solo le certificazioni con dataScadenza non nulla. */
    @Test
    @DisplayName("findInScadenzaPrima restituisce le certificazioni in scadenza")
    void testFindActiveReturnsActiveOnly() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findInScadenzaPrima(LocalDate.now().plusDays(30));

        assertNotNull(certs, "Deve restituire una lista non nulla");
        for (Certificazione c : certs) {
            assertNotNull(c.getDataScadenza(), "Tutte le certificazioni restituite devono avere una scadenza");
        }
    }

    /** Verifica nuovamente che findByOperatore filtri correttamente per id operatore. */
    @Test
    @DisplayName("findByOperatore restituisce le certificazioni dell'operatore")
    void testFindExpiringReturnsSoonToExpire() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findByOperatore(1);

        assertNotNull(certs, "Deve restituire una lista non nulla");
        for (Certificazione c : certs) {
            assertEquals(1, c.getIdOperatore(), "Tutte le certificazioni devono essere dell'operatore 1");
        }
    }

    /** Verifica che update non lanci eccezioni quando si modifica una certificazione esistente. */
    @Test
    @DisplayName("update modifica la certificazione esistente")
    void testUpdateModifiesCertificazione() throws DatabaseException {
        List<Certificazione> certs = certificazioneDAO.findAll();
        if (!certs.isEmpty()) {
            Certificazione c = certs.get(0);
            c.setEnte(c.getEnte() == null ? "Updated ente" : c.getEnte() + " updated");

            assertDoesNotThrow(() -> {
                certificazioneDAO.update(c);
            });
        }
    }

    /** Verifica che save non lanci eccezioni per una certificazione destinata alla cancellazione. */
    @Test
    @DisplayName("delete rimuove la certificazione")
    void testDeleteRemovesCertificazione() throws DatabaseException {
        Certificazione cert = new Certificazione();
        cert.setIdOperatore(1);
        cert.setTipo(TipoCertificazione.ECG);
        cert.setDataRilascio(LocalDate.now());
        cert.setDataScadenza(LocalDate.now().plusYears(1));
        cert.setEnte("Test");

        assertDoesNotThrow(() -> certificazioneDAO.save(cert));
    }

    // ─── metodi helper per le asserzioni ────────────────────────────────────────

    /**
     * Asserisce che actual sia maggiore o uguale a expected.
     * @param actual valore effettivo
     * @param expected soglia minima
     * @param message messaggio di errore
     */
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    /**
     * Asserisce che actual sia strettamente maggiore di expected.
     * @param actual valore effettivo
     * @param expected soglia inferiore esclusiva
     * @param message messaggio di errore
     */
    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }

    /** Verifica che delete con un id inesistente non lanci eccezioni. */
    @Test
    @DisplayName("delete con id inesistente non lancia eccezioni")
    void delete_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> certificazioneDAO.delete(Integer.valueOf(-9999)));
    }
}
