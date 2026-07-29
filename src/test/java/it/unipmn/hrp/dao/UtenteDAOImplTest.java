package it.unipmn.hrp.dao;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;

/**
 * Test di integrazione per {@link UtenteDAOImpl} a livello di package {@code dao}.
 *
 * <p>Verifica il ciclo save/findByUsername su un database SQLite reale usando
 * la classe base {@link DatabaseTestBase} che predispone lo schema e la connessione.
 * Conferma che un utente appena salvato sia trovabile per username e che i suoi
 * attributi (username, ruolo) corrispondano a quelli inseriti.
 *
 * @author Ossama Boulakhdar
 */
public class UtenteDAOImplTest extends DatabaseTestBase {

    /**
     * Verifica che un utente salvato con save() sia recuperabile tramite findByUsername()
     * con username e ruolo corrispondenti ai valori originali.
     */
    @Test
    public void testSaveAndFindByUsername() throws DatabaseException {
        UtenteDAOImpl dao = new UtenteDAOImpl();
        Utente u = new Utente();
        u.setUsername("testuser");
        u.setPasswordHash("hash");
        u.setRuolo(Ruolo.HR);
        u.setIdOperatore(0);
        u.setAttivo(true);

        dao.save(u);

        Optional<Utente> found = dao.findByUsername("testuser");
        assertTrue(found.isPresent(), "L'utente inserito deve essere trovabile");
        assertEquals("testuser", found.get().getUsername());
        assertEquals(Ruolo.HR, found.get().getRuolo());
    }
}
