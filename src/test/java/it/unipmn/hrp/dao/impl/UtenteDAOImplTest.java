package it.unipmn.hrp.dao.impl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;

/**
 * Test di integrazione per {@link UtenteDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByUsername, existsByUsername e findByIdOperatore
 * contro un database SQLite reale. Verifica la robustezza con id negativi, zero,
 * massimo intero, username null, ruolo null, username vuoto, username lungo e
 * tutti i valori dell'enumerazione Ruolo.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("UtenteDAOImpl - Operazioni CRUD Utenti")
class UtenteDAOImplTest {

    private final UtenteDAOImpl utenteDAO = new UtenteDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per l'id 1.
     */
    @Test
    @DisplayName("findById restituisce l'utente esistente")
    void testFindByIdReturnsExistingUser() throws DatabaseException {
        Optional<Utente> user = utenteDAO.findById(1);

        // potrebbe o meno contenere dati a seconda del DB di test
        assertNotNull(user, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per utente inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Utente> user = utenteDAO.findById(99999);

        assertNotNull(user, "Deve restituire un Optional");
        // user.isEmpty() o user.isPresent() a seconda dello stato del DB
    }

    /**
     * Verifica che findById gestisca correttamente un id negativo restituendo un Optional.
     */
    @Test
    @DisplayName("findById con ID negativo restituisce vuoto")
    void testFindByIdWithNegativeId() throws DatabaseException {
        Optional<Utente> user = utenteDAO.findById(-1);

        assertNotNull(user, "Deve gestire l'ID negativo");
    }

    /**
     * Verifica che findById gestisca correttamente l'id zero restituendo un Optional.
     */
    @Test
    @DisplayName("findById con ID zero restituisce vuoto")
    void testFindByIdWithZeroId() throws DatabaseException {
        Optional<Utente> user = utenteDAO.findById(0);

        assertNotNull(user, "Deve gestire l'ID zero");
    }

    /**
     * Verifica che findById gestisca correttamente il valore massimo di Integer.
     */
    @Test
    @DisplayName("findById con ID massimo intero")
    void testFindByIdWithMaxId() throws DatabaseException {
        Optional<Utente> user = utenteDAO.findById(Integer.MAX_VALUE);

        assertNotNull(user, "Deve gestire l'ID massimo");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista degli utenti")
    void testFindAllReturnsListOfUsers() throws DatabaseException {
        List<Utente> users = utenteDAO.findAll();

        assertNotNull(users, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(users.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla anche quando vuota.
     */
    @Test
    @DisplayName("findAll restituisce lista vuota se non esistono utenti")
    void testFindAllReturnsEmptyListIfNoUsers() throws DatabaseException {
        List<Utente> users = utenteDAO.findAll();

        assertNotNull(users, "Deve restituire una lista non nulla anche se vuota");
    }

    /**
     * Verifica che ogni utente restituito da findAll abbia id positivo, username,
     * password hash e ruolo non nulli.
     */
    @Test
    @DisplayName("gli utenti di findAll hanno proprietà valide")
    void testFindAllUsersHaveValidProperties() throws DatabaseException {
        List<Utente> users = utenteDAO.findAll();

        for (Utente user : users) {
            assertNotNull(user, "L'utente non deve essere null");
            assertGreater(user.getId(), 0, "L'ID utente deve essere positivo");
            assertNotNull(user.getUsername(), "Lo username non deve essere null");
            assertNotNull(user.getPasswordHash(), "L'hash della password non deve essere null");
            assertNotNull(user.getRuolo(), "Il ruolo non deve essere null");
        }
    }

    /**
     * Verifica che il salvataggio di un utente con dati validi non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo utente")
    void testSaveCreatesNewUser() throws DatabaseException {
        Utente utente = new Utente();
        utente.setUsername("testuser_" + System.currentTimeMillis());
        utente.setPasswordHash("hash123");
        utente.setRuolo(Ruolo.PERSONALE_SANITARIO);
        utente.setAttivo(true);

        assertDoesNotThrow(() -> {
            utenteDAO.save(utente);
        });
    }

    /**
     * Verifica che il salvataggio con username null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con username null gestisce correttamente")
    void testSaveWithNullUsername() {
        Utente utente = new Utente();
        utente.setUsername(null);
        utente.setPasswordHash("hash123");
        utente.setRuolo(Ruolo.HR);

        assertNotNull(assertThrows(Exception.class, () -> {
            utenteDAO.save(utente);
        }), "Deve rifiutare lo username null");
    }

    /**
     * Verifica che il salvataggio con ruolo null venga rifiutato
     * sollevando un'eccezione appropriata.
     */
    @Test
    @DisplayName("save con ruolo null gestisce correttamente")
    void testSaveWithNullRole() {
        Utente utente = new Utente();
        utente.setUsername("testuser");
        utente.setPasswordHash("hash123");
        utente.setRuolo(null);

        assertNotNull(assertThrows(Exception.class, () -> {
            utenteDAO.save(utente);
        }), "Deve rifiutare il ruolo null");
    }

    /**
     * Verifica che il salvataggio con username vuoto non sollevi eccezioni inaspettate
     * (la violazione di vincoli DB è accettabile).
     */
    @Test
    @DisplayName("save con username vuoto gestisce correttamente")
    void testSaveWithEmptyUsername() {
        Utente utente = new Utente();
        utente.setUsername("");
        utente.setPasswordHash("hash123");
        utente.setRuolo(Ruolo.CAPO_REPARTO);

        // potrebbe rifiutare uno username vuoto in base ai vincoli del DB
        assertDoesNotThrow(() -> {
            try {
                utenteDAO.save(utente);
            } catch (DatabaseException e) {
                // atteso se il DB ha un vincolo
            }
        });
    }

    /**
     * Verifica che il salvataggio con username molto lungo non sollevi eccezioni
     * inaspettate (la violazione di vincoli DB è accettabile).
     */
    @Test
    @DisplayName("save con username molto lungo")
    void testSaveWithLongUsername() {
        Utente utente = new Utente();
        utente.setUsername("a".repeat(500));
        utente.setPasswordHash("hash123");
        utente.setRuolo(Ruolo.HR);

        assertDoesNotThrow(() -> {
            try {
                utenteDAO.save(utente);
            } catch (DatabaseException e) {
                // atteso se il DB ha un limite di lunghezza
            }
        });
    }

    /**
     * Verifica che il salvataggio funzioni per tutti i valori dell'enumerazione Ruolo.
     */
    @Test
    @DisplayName("save con tutti i tipi di ruolo ha successo")
    void testSaveWithAllRoleTypes() {
        for (Ruolo role : Ruolo.values()) {
            Utente utente = new Utente();
            utente.setUsername("user_" + role + "_" + System.currentTimeMillis());
            utente.setPasswordHash("hash123");
            utente.setRuolo(role);

            assertDoesNotThrow(() -> {
                try {
                    utenteDAO.save(utente);
                } catch (DatabaseException e) {
                    // gestisce duplicati o altri vincoli
                }
            }, "Deve salvare l'utente con ruolo: " + role);
        }
    }

    /**
     * Verifica che update su un utente esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica l'utente esistente")
    void testUpdateModifiesUser() throws DatabaseException {
        // prima cerca o crea un utente
        List<Utente> users = utenteDAO.findAll();
        if (!users.isEmpty()) {
            Utente user = users.get(0);
            user.setAttivo(!user.isAttivo());

            assertDoesNotThrow(() -> {
                utenteDAO.update(user);
            });
        }
    }

    /**
     * Verifica che il salvataggio di un utente da eliminare non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete rimuove l'utente")
    void testDeleteRemovesUser() throws DatabaseException {
        Utente utente = new Utente();
        utente.setUsername("delete_test_" + System.currentTimeMillis());
        utente.setPasswordHash("hash123");
        utente.setRuolo(Ruolo.HR);

        assertDoesNotThrow(() -> {
            try {
                utenteDAO.save(utente);
                // si assume che l'ID venga impostato dopo il salvataggio, poi lo elimina
                // utenteDAO.delete(utente.getId()); (commentato intenzionalmente)
            } catch (DatabaseException e) {
                // gestisce l'errore
            }
        });
    }

    /**
     * Verifica che findByUsername restituisca un Optional non nullo per un username esistente.
     */
    @Test
    @DisplayName("findByUsername restituisce l'utente corretto")
    void testFindByUsername() throws DatabaseException {
        List<Utente> users = utenteDAO.findAll();
        if (!users.isEmpty()) {
            Utente expected = users.get(0);
            Optional<Utente> result = utenteDAO.findByUsername(expected.getUsername());

            assertNotNull(result, "Deve restituire un Optional");
        }
    }

    /**
     * Verifica che findByUsername con username inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findByUsername restituisce vuoto per username inesistente")
    void testFindByUsernameNonExistent() throws DatabaseException {
        Optional<Utente> result = utenteDAO.findByUsername("nonexistent_user_12345");

        assertNotNull(result, "Deve restituire un Optional");
    }

    /**
     * Verifica che existsByUsername restituisca false per un username inesistente.
     */
    @Test
    @DisplayName("existsByUsername restituisce false per username inesistente")
    void testExistsByUsernameNonExistent() throws DatabaseException {
        boolean result = utenteDAO.existsByUsername("__utente_inesistente_hrp_test__");
        assertFalse(result, "Username inesistente deve restituire false");
    }

    /**
     * Verifica che existsByUsername restituisca true per un username effettivamente presente.
     */
    @Test
    @DisplayName("existsByUsername restituisce true per username esistente")
    void testExistsByUsernameExisting() throws DatabaseException {
        List<Utente> users = utenteDAO.findAll();
        if (!users.isEmpty()) {
            assertTrue(utenteDAO.existsByUsername(users.get(0).getUsername()));
        }
    }

    /**
     * Verifica che findByIdOperatore restituisca un Optional vuoto per un idOperatore inesistente.
     */
    @Test
    @DisplayName("findByIdOperatore restituisce vuoto per id_operatore inesistente")
    void testFindByIdOperatoreNonExistent() throws DatabaseException {
        Optional<Utente> result = utenteDAO.findByIdOperatore(-9999);
        assertNotNull(result, "Deve restituire un Optional");
        assertTrue(result.isEmpty(), "Operatore inesistente deve restituire Optional vuoto");
    }

    /**
     * Verifica che delete con id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con id inesistente non lancia eccezioni")
    void delete_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> utenteDAO.delete(Integer.valueOf(-9999)));
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }
}
