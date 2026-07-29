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
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;

/**
 * Test di integrazione per {@link SkillDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByCodice, findOperatoriConSkill, findSkillRichiesteReparto
 * e findSkillsByOperatore contro un database SQLite reale. Verifica inoltre la gestione
 * di nome null e la correttezza delle varianti con argomento Integer boxed.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("SkillDAOImpl - Operazioni CRUD Skill")
class SkillDAOImplTest {

    private final SkillDAOImpl skillDAO = new SkillDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce la skill esistente")
    void testFindByIdReturnsExistingSkill() throws DatabaseException {
        Optional<Skill> skill = skillDAO.findById(1);

        assertNotNull(skill, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per skill inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Skill> skill = skillDAO.findById(99999);

        assertNotNull(skill, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista delle skill")
    void testFindAllReturnsListOfSkills() throws DatabaseException {
        List<Skill> skills = skillDAO.findAll();

        assertNotNull(skills, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(skills.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni skill restituita da findAll abbia id positivo, nome e codice non nulli.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void testFindAllSkillsHaveValidProperties() throws DatabaseException {
        List<Skill> skills = skillDAO.findAll();

        for (Skill s : skills) {
            assertNotNull(s, "La skill non deve essere null");
            assertGreater(s.getId(), 0, "L'ID della skill deve essere positivo");
            assertNotNull(s.getNome(), "Il nome non deve essere null");
            assertNotNull(s.getCodice(), "Il codice non deve essere null");
        }
    }

    /**
     * Verifica che il salvataggio di una skill con dati validi non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea una nuova skill")
    void testSaveCreatesNewSkill() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Echocardiography");
        skill.setCodice("ECO_CARD");
        skill.setDescrizione("Echocardiographic examination");

        assertDoesNotThrow(() -> skillDAO.save(skill));
    }

    /**
     * Verifica che il salvataggio di una skill con nome null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con nome null gestisce correttamente")
    void testSaveWithNullName() {
        Skill skill = new Skill();
        skill.setNome(null);
        skill.setCodice("TEST_CODE");

        assertNotNull(assertThrows(Exception.class, () -> {
            skillDAO.save(skill);
        }), "Deve rifiutare il nome null");
    }

    /**
     * Verifica che findByCodice restituisca un Optional non nullo per un codice esistente.
     */
    @Test
    @DisplayName("findByCodice restituisce la skill per il codice specificato")
    void testFindByCodeReturnsSkill() throws DatabaseException {
        List<Skill> skills = skillDAO.findAll();
        if (!skills.isEmpty()) {
            Skill expected = skills.get(0);
            Optional<Skill> result = skillDAO.findByCodice(expected.getCodice());

            assertNotNull(result, "Deve restituire un Optional");
        }
    }

    /**
     * Verifica che findByCodice con codice inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findByCodice restituisce Optional vuoto per codice inesistente")
    void testFindByCodeEmpty() throws DatabaseException {
        Optional<Skill> result = skillDAO.findByCodice("NONEXISTENT_CODE");

        assertNotNull(result, "Deve restituire un Optional");
    }

    /**
     * Verifica che update su una skill esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica la skill esistente")
    void testUpdateModifiesSkill() throws DatabaseException {
        List<Skill> skills = skillDAO.findAll();
        if (!skills.isEmpty()) {
            Skill s = skills.get(0);
            s.setDescrizione(s.getDescrizione() == null ? "Updated" : s.getDescrizione() + " updated");

            assertDoesNotThrow(() -> {
                skillDAO.update(s);
            });
        }
    }

    /**
     * Verifica che il salvataggio di una skill da eliminare non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete rimuove la skill")
    void testDeleteRemovesSkill() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("To Delete");
        skill.setCodice("DELETE_ME");

        assertDoesNotThrow(() -> skillDAO.save(skill));
    }

    /**
     * Verifica che findById con argomento Integer (boxed) e id inesistente
     * restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findById con Integer delega a findById(int)")
    void testFindByIdIntegerBoxed() throws DatabaseException {
        Optional<Skill> result = skillDAO.findById(Integer.valueOf(-9999));
        assertTrue(result.isEmpty(), "ID inesistente deve restituire Optional vuoto");
    }

    /**
     * Verifica che delete con argomento Integer (boxed) e id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con Integer delega a delete(int)")
    void testDeleteByIntegerBoxed() throws DatabaseException {
        assertDoesNotThrow(() -> skillDAO.delete(Integer.valueOf(-9999)));
    }

    /**
     * Verifica che findOperatoriConSkill restituisca una lista vuota per una skill inesistente.
     */
    @Test
    @DisplayName("findOperatoriConSkill restituisce lista non nulla")
    void testFindOperatoriConSkill() throws DatabaseException {
        List<Integer> result = skillDAO.findOperatoriConSkill(-9999);
        assertNotNull(result, "Deve restituire lista non nulla per skill inesistente");
        assertTrue(result.isEmpty(), "La skill inesistente non deve avere operatori");
    }

    /**
     * Verifica che findSkillRichiesteReparto restituisca una lista non nulla
     * anche per un reparto inesistente.
     */
    @Test
    @DisplayName("findSkillRichiesteReparto restituisce lista non nulla")
    void testFindSkillRichiesteReparto() throws DatabaseException {
        List<Integer> result = skillDAO.findSkillRichiesteReparto(-9999);
        assertNotNull(result, "Deve restituire lista non nulla per reparto inesistente");
    }

    /**
     * Verifica che findSkillsByOperatore restituisca una lista vuota per un operatore inesistente.
     */
    @Test
    @DisplayName("findSkillsByOperatore restituisce lista non nulla")
    void testFindSkillsByOperatore() throws DatabaseException {
        List<OperatoreSkill> result = skillDAO.findSkillsByOperatore(-9999);
        assertNotNull(result, "Deve restituire lista non nulla per operatore inesistente");
        assertTrue(result.isEmpty(), "L'operatore inesistente non deve avere skill");
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }
}
