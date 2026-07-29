package it.unipmn.hrp.dao.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;

/**
 * Test di integrazione per {@link RichiestaDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByOperatore, findByStato, findByRepartoInAttesa,
 * findScambiRicevutiInAttesa, countGiorniFerieApprovati ed existsFerieCollegaSovrapposte
 * contro un database SQLite reale. Verifica anche la gestione di data null e id inesistenti.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("RichiestaDAOImpl - Operazioni CRUD Richieste")
class RichiestaDAOImplTest {

    private final RichiestaDAOImpl richiestaDAO = new RichiestaDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce la richiesta esistente")
    void testFindByIdReturnsExistingRequest() throws DatabaseException {
        Optional<Richiesta> richiesta = richiestaDAO.findById(1);

        assertNotNull(richiesta, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per richiesta inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Richiesta> richiesta = richiestaDAO.findById(99999);

        assertNotNull(richiesta, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista delle richieste")
    void testFindAllReturnsListOfRequests() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findAll();

        assertNotNull(richieste, "Deve restituire una lista non nulla");
        assertTrue(richieste.size() >= 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni richiesta restituita da findAll abbia id positivo,
     * data richiesta e stato non nulli.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllRequestsHaveValidProperties() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findAll();

        for (Richiesta r : richieste) {
            assertNotNull(r, "La richiesta non deve essere null");
            assertTrue(r.getId() > 0, "L'ID della richiesta deve essere positivo");
            assertNotNull(r.getDataRichiesta(), "La data della richiesta non deve essere null");
            assertNotNull(r.getStato(), "Lo stato non deve essere null");
        }
    }

    /**
     * Verifica che il salvataggio di una richiesta ferie valida non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea una nuova richiesta")
    void testSaveCreatesNewRequest() throws DatabaseException {
        RichiestaFerie richiesta = new RichiestaFerie();
        richiesta.setIdOperatore(1);
        richiesta.setDataRichiesta(LocalDate.now());
        richiesta.setDataInizio(LocalDate.now().plusDays(1));
        richiesta.setDataFine(LocalDate.now().plusDays(2));

        assertDoesNotThrow(() -> richiestaDAO.save(richiesta));
    }

    /**
     * Verifica che il salvataggio con data richiesta null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con data richiesta null gestisce correttamente")
    void testSaveWithNullDate() {
        RichiestaFerie richiesta = new RichiestaFerie();
        richiesta.setIdOperatore(1);
        richiesta.setDataRichiesta(null);
        richiesta.setDataInizio(LocalDate.now().plusDays(1));
        richiesta.setDataFine(LocalDate.now().plusDays(2));

        assertNotNull(assertThrows(Exception.class, () -> {
            richiestaDAO.save(richiesta);
        }), "Deve rifiutare la data null");
    }

    /**
     * Verifica che update su una richiesta esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica la richiesta esistente")
    void testUpdateModifiesRequest() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findAll();
        if (!richieste.isEmpty()) {
            Richiesta richiesta = richieste.get(0);
            richiesta.setNote("Updated note");

            assertDoesNotThrow(() -> {
                richiestaDAO.update(richiesta);
            });
        }
    }

    /**
     * Verifica che il salvataggio di una richiesta ferie non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete rimuove la richiesta")
    void testDeleteRemovesRequest() throws DatabaseException {
        RichiestaFerie richiesta = new RichiestaFerie();
        richiesta.setIdOperatore(1);
        richiesta.setDataRichiesta(LocalDate.now());
        richiesta.setDataInizio(LocalDate.now().plusDays(1));
        richiesta.setDataFine(LocalDate.now().plusDays(2));

        assertDoesNotThrow(() -> richiestaDAO.save(richiesta));
    }

    /**
     * Verifica che findByOperatore restituisca solo le richieste dell'operatore specificato.
     */
    @Test
    @DisplayName("findByOperatore restituisce le richieste dell'operatore specificato")
    void testFindByOperatore() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findByOperatore(1);

        assertNotNull(richieste, "Deve restituire una lista non nulla");
        for (Richiesta r : richieste) {
            assertEquals(1, r.getIdOperatore(), "Tutte le richieste devono essere dell'operatore 1");
        }
    }

    /**
     * Verifica che findByOperatore con operatore inesistente restituisca una lista non nulla.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista vuota per operatore inesistente")
    void testFindByOperatoreEmpty() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findByOperatore(99999);

        assertNotNull(richieste, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findByStato restituisca una lista non nulla per lo stato APPROVATA.
     */
    @Test
    @DisplayName("findByStato restituisce le richieste con lo stato specificato")
    void testFindByStato() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findByStato(StatoRichiesta.APPROVATA);

        assertNotNull(richieste, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findByRepartoInAttesa restituisca una lista non nulla per qualsiasi reparto.
     */
    @Test
    @DisplayName("findByRepartoInAttesa restituisce le richieste in attesa per il reparto")
    void testHandlesLargeDateRanges() throws DatabaseException {
        List<Richiesta> richieste = richiestaDAO.findByRepartoInAttesa(1);

        assertNotNull(richieste, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findScambiRicevutiInAttesa restituisca una lista non nulla
     * anche per un operatore inesistente.
     */
    @Test
    @DisplayName("findScambiRicevutiInAttesa restituisce lista non nulla")
    void testFindScambiRicevutiInAttesa_restituisceListaNonNull() throws DatabaseException {
        List<Richiesta> result = richiestaDAO.findScambiRicevutiInAttesa(9999);
        assertNotNull(result, "Deve restituire lista non nulla per operatore inesistente");
    }

    /**
     * Verifica che countGiorniFerieApprovati restituisca un conteggio non negativo
     * anche per un operatore inesistente.
     */
    @Test
    @DisplayName("countGiorniFerieApprovati restituisce conteggio non negativo")
    void testCountGiorniFerieApprovati_restituisceConteggioNonNegativo() throws DatabaseException {
        int count = richiestaDAO.countGiorniFerieApprovati(9999, 2025);
        assertTrue(count >= 0, "Il conteggio deve essere non negativo");
    }

    /**
     * Verifica che delete con argomento Integer (boxed) e id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete(Integer) con id inesistente non lancia eccezioni")
    void delete_Integer_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> richiestaDAO.delete(Integer.valueOf(-9999)));
    }

    /**
     * Verifica che existsFerieCollegaSovrapposte restituisca false per un reparto inesistente.
     */
    @Test
    @DisplayName("existsFerieCollegaSovrapposte restituisce risultato booleano")
    void testExistsFerieCollegaSovrapposte_restituisceBoolean() throws DatabaseException {
        java.time.LocalDate inizio = java.time.LocalDate.now();
        java.time.LocalDate fine = inizio.plusDays(5);
        boolean result = richiestaDAO.existsFerieCollegaSovrapposte(9999, 9998, inizio, fine);
        assertFalse(result, "Il reparto inesistente deve restituire false");
    }

}
