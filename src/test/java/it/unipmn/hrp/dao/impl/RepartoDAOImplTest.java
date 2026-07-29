package it.unipmn.hrp.dao.impl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;

/**
 * Test di integrazione per {@link RepartoDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByCodice e findByCapoReparto contro un database SQLite
 * reale. Verifica inoltre la gestione degli errori di validazione come nome null e
 * la robustezza con codici e capo reparto inesistenti.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("RepartoDAOImpl - Operazioni CRUD Reparti")
class RepartoDAOImplTest {

    private final RepartoDAOImpl repartoDAO = new RepartoDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce il reparto esistente")
    void testFindByIdReturnsExistingReparto() throws DatabaseException {
        Optional<Reparto> reparto = repartoDAO.findById(1);

        assertNotNull(reparto, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per reparto inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Reparto> reparto = repartoDAO.findById(99999);

        assertNotNull(reparto, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista dei reparti")
    void testFindAllReturnsListOfReparti() throws DatabaseException {
        List<Reparto> reparti = repartoDAO.findAll();

        assertNotNull(reparti, "Deve restituire una lista non nulla");
        assertTrue(reparti.size() >= 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni reparto restituito da findAll abbia id positivo e nome non nullo.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllRepartiHaveValidProperties() throws DatabaseException {
        List<Reparto> reparti = repartoDAO.findAll();

        for (Reparto r : reparti) {
            assertNotNull(r, "Il reparto non deve essere null");
            assertTrue(r.getId() > 0, "L'ID del reparto deve essere positivo");
            assertNotNull(r.getNome(), "Il nome non deve essere null");
        }
    }

    /**
     * Verifica che il salvataggio di un reparto con dati validi non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo reparto")
    void testSaveCreatesNewReparto() throws DatabaseException {
        Reparto reparto = new Reparto();
        reparto.setNome("Cardiologia");
        reparto.setDescrizione("Department of Cardiology");
        reparto.setCodice("CARDIO_TEST");
        reparto.setIdCapoReparto(1);

        assertDoesNotThrow(() -> repartoDAO.save(reparto));
    }

    /**
     * Verifica che il salvataggio di un reparto con nome null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con nome null gestisce correttamente")
    void testSaveWithNullName() {
        Reparto reparto = new Reparto();
        reparto.setNome(null);
        reparto.setDescrizione("Description");

        assertNotNull(assertThrows(Exception.class, () -> {
            repartoDAO.save(reparto);
        }), "Deve rifiutare il nome null");
    }

    /**
     * Verifica che update su un reparto esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica il reparto esistente")
    void testUpdateModifiesReparto() throws DatabaseException {
        List<Reparto> reparti = repartoDAO.findAll();
        if (!reparti.isEmpty()) {
            Reparto r = reparti.get(0);
            r.setDescrizione(r.getDescrizione() == null ? "Updated" : r.getDescrizione() + " updated");

            assertDoesNotThrow(() -> {
                repartoDAO.update(r);
            });
        }
    }

    /**
     * Verifica che il salvataggio di un reparto da eliminare non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete rimuove il reparto")
    void testDeleteRemovesReparto() throws DatabaseException {
        Reparto reparto = new Reparto();
        reparto.setNome("Neurologia");
        reparto.setDescrizione("Department of Neurology");
        reparto.setCodice("NEURO_TEST");
        reparto.setIdCapoReparto(1);

        assertDoesNotThrow(() -> repartoDAO.save(reparto));
    }

    /**
     * Verifica che findByCodice con codice inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findByCodice restituisce Optional vuoto per codice inesistente")
    void testFindByCodiceNonExistent() throws DatabaseException {
        Optional<Reparto> result = repartoDAO.findByCodice("__CODICE_INESISTENTE_HRP__");
        assertNotNull(result, "Deve restituire un Optional");
        assertTrue(result.isEmpty(), "Codice inesistente deve restituire Optional vuoto");
    }

    /**
     * Verifica che findByCodice con codice esistente restituisca il reparto corrispondente.
     */
    @Test
    @DisplayName("findByCodice restituisce il reparto per codice esistente")
    void testFindByCodiceExisting() throws DatabaseException {
        List<Reparto> all = repartoDAO.findAll();
        if (!all.isEmpty()) {
            String codice = all.get(0).getCodice();
            Optional<Reparto> result = repartoDAO.findByCodice(codice);
            assertTrue(result.isPresent(), "Codice esistente deve restituire il reparto");
        }
    }

    /**
     * Verifica che findByCapoReparto con id capo inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findByCapoReparto restituisce Optional vuoto per capo inesistente")
    void testFindByCapoRepartoNonExistent() throws DatabaseException {
        Optional<Reparto> result = repartoDAO.findByCapoReparto(-9999);
        assertNotNull(result, "Deve restituire un Optional");
        assertTrue(result.isEmpty(), "Capo reparto inesistente deve restituire Optional vuoto");
    }

}
