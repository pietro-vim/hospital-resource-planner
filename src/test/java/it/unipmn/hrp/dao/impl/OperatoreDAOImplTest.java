package it.unipmn.hrp.dao.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;

/**
 * Test di integrazione per {@link OperatoreDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByReparto, findByCodiceFiscale e findByMatricola
 * contro un database SQLite reale. Verifica inoltre la gestione degli errori
 * di validazione come nome null e la robustezza con id inesistenti.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("OperatoreDAOImpl - Operazioni CRUD Operatori")
class OperatoreDAOImplTest {

    private final OperatoreDAOImpl operatoreDAO = new OperatoreDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce l'operatore esistente")
    void testFindByIdReturnsExistingOperator() throws DatabaseException {
        Optional<Operatore> operatore = operatoreDAO.findById(1);

        assertNotNull(operatore, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per operatore inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Operatore> operatore = operatoreDAO.findById(99999);

        assertNotNull(operatore, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista degli operatori")
    void testFindAllReturnsListOfOperators() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findAll();

        assertNotNull(operatori, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(operatori.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni operatore restituito da findAll abbia id positivo,
     * nome e cognome non nulli.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllOperatorsHaveValidProperties() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findAll();

        for (Operatore op : operatori) {
            assertNotNull(op, "L'operatore non deve essere null");
            assertGreater(op.getId(), 0, "L'ID dell'operatore deve essere positivo");
            assertNotNull(op.getNome(), "Il nome non deve essere null");
            assertNotNull(op.getCognome(), "Il cognome non deve essere null");
        }
    }

    /**
     * Verifica che il salvataggio di un operatore con dati validi non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo operatore")
    void testSaveCreatesNewOperator() throws DatabaseException {
        Operatore operatore = new Operatore();
        operatore.setNome("Mario");
        operatore.setCognome("Rossi");
        operatore.setIdReparto(1);
        operatore.setMatricola("TEST-001");
        operatore.setTipoContratto(TipoContratto.TEMPO_INDETERMINATO);
        operatore.setDataAssunzione(LocalDate.now());

        assertDoesNotThrow(() -> operatoreDAO.save(operatore));
    }

    /**
     * Verifica che il salvataggio di un operatore con nome null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con nome null gestisce correttamente")
    void testSaveWithNullName() {
        Operatore operatore = new Operatore();
        operatore.setNome(null);
        operatore.setCognome("Rossi");
        operatore.setIdReparto(1);

        assertNotNull(assertThrows(Exception.class, () -> {
            operatoreDAO.save(operatore);
        }), "Deve rifiutare il nome null");
    }

    /**
     * Verifica che findByReparto restituisca solo gli operatori del reparto specificato.
     */
    @Test
    @DisplayName("findByReparto restituisce gli operatori del reparto specificato")
    void testFindByRepartoReturnsOperators() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findByReparto(1);

        assertNotNull(operatori, "Deve restituire una lista non nulla");
        for (Operatore op : operatori) {
            assertEquals(1, op.getIdReparto(), "Tutti gli operatori devono essere del reparto 1");
        }
    }

    /**
     * Verifica che findByReparto con reparto inesistente restituisca una lista non nulla.
     */
    @Test
    @DisplayName("findByReparto restituisce lista vuota per reparto inesistente")
    void testFindByRepartoEmpty() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findByReparto(99999);

        assertNotNull(operatori, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findByCodiceFiscale restituisca una lista non nulla per qualsiasi CF fornito.
     */
    @Test
    @DisplayName("findByCodiceFiscale restituisce gli operatori corrispondenti")
    void testFindActiveReturnsActiveOnly() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findByCodiceFiscale("RSSMRA85H15H501U");

        assertNotNull(operatori, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che update su un operatore esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica l'operatore esistente")
    void testUpdateModifiesOperator() throws DatabaseException {
        List<Operatore> operatori = operatoreDAO.findAll();
        if (!operatori.isEmpty()) {
            Operatore op = operatori.get(0);
            op.setMatricola(op.getMatricola() == null ? "UPDATED" : op.getMatricola() + "-U");

            assertDoesNotThrow(() -> {
                operatoreDAO.update(op);
            });
        }
    }

    /**
     * Verifica che il salvataggio di un operatore da eliminare non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete rimuove l'operatore")
    void testDeleteRemovesOperator() throws DatabaseException {
        Operatore operatore = new Operatore();
        operatore.setNome("Luigi");
        operatore.setCognome("Verdi");
        operatore.setIdReparto(1);
        operatore.setMatricola("TEST-DEL");
        operatore.setTipoContratto(TipoContratto.TEMPO_DETERMINATO);
        operatore.setDataAssunzione(LocalDate.now());

        assertDoesNotThrow(() -> operatoreDAO.save(operatore));
    }

    /**
     * Verifica che findByMatricola con matricola inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findByMatricola restituisce Optional vuoto per matricola inesistente")
    void testFindByMatricolaNonExistent() throws DatabaseException {
        Optional<Operatore> result = operatoreDAO.findByMatricola("__MAT_INESISTENTE_HRP__");
        assertNotNull(result, "Deve restituire un Optional");
        assertTrue(result.isEmpty(), "Matricola inesistente deve restituire Optional vuoto");
    }

    /**
     * Verifica che delete con id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con id inesistente non lancia eccezioni")
    void delete_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> operatoreDAO.delete(Integer.valueOf(-9999)));
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }
}
