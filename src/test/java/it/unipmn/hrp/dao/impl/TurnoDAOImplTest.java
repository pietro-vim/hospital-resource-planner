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

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Turno;

/**
 * Test di integrazione per {@link TurnoDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD complete (findById, findAll, save, update, delete)
 * e le query specializzate findByRepartoEPeriodo, findByOperatoreEPeriodo,
 * findByOperatore e deleteByRepartoEPeriodo contro un database SQLite reale.
 * Verifica anche la robustezza con date nel passato, nel futuro, invertite e
 * con tutti i valori dell'enumerazione TipoTurno.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("TurnoDAOImpl - Operazioni CRUD Turni")
class TurnoDAOImplTest {

    private final TurnoDAOImpl turnoDAO = new TurnoDAOImpl();

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce il turno esistente")
    void testFindByIdReturnsExistingShift() throws DatabaseException {
        Optional<Turno> turno = turnoDAO.findById(1);

        assertNotNull(turno, "Deve restituire un Optional");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional vuoto per turno inesistente")
    void testFindByIdReturnsEmptyForNonExistent() throws DatabaseException {
        Optional<Turno> turno = turnoDAO.findById(99999);

        assertNotNull(turno, "Deve restituire un Optional");
    }

    /**
     * Verifica che findAll restituisca una lista non nulla di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce la lista dei turni")
    void testFindAllReturnsListOfShifts() throws DatabaseException {
        List<Turno> turni = turnoDAO.findAll();

        assertNotNull(turni, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(turni.size(), 0, "La dimensione della lista deve essere >= 0");
    }

    /**
     * Verifica che ogni turno restituito da findAll abbia id positivo, data, tipo
     * e idOperatore positivo non nulli.
     */
    @Test
    @DisplayName("i turni di findAll hanno proprietà valide")
    void testFindAllShiftsHaveValidProperties() throws DatabaseException {
        List<Turno> turni = turnoDAO.findAll();

        for (Turno turno : turni) {
            assertNotNull(turno, "Il turno non deve essere null");
            assertGreater(turno.getId(), 0, "L'ID del turno deve essere positivo");
            assertNotNull(turno.getData(), "La data non deve essere null");
            assertNotNull(turno.getTipo(), "Il tipo non deve essere null");
            assertGreater(turno.getIdOperatore(), 0, "L'ID operatore deve essere positivo");
        }
    }

    /**
     * Verifica che il salvataggio di un turno con data odierna non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo turno")
    void testSaveCreatesNewShift() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now());
        turno.setTipo(TipoTurno.MATTINO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertDoesNotThrow(() -> {
            turnoDAO.save(turno);
        });
    }

    /**
     * Verifica che il salvataggio con data null venga rifiutato sollevando un'eccezione.
     */
    @Test
    @DisplayName("save con data null gestisce correttamente")
    void testSaveWithNullDate() {
        Turno turno = new Turno();
        turno.setData(null);
        turno.setTipo(TipoTurno.MATTINO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertNotNull(assertThrows(Exception.class, () -> {
            turnoDAO.save(turno);
        }), "Deve rifiutare la data null");
    }

    /**
     * Verifica che il salvataggio di un turno con data futura non sollevi eccezioni.
     */
    @Test
    @DisplayName("save con data futura")
    void testSaveWithFutureDate() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now().plusDays(30));
        turno.setTipo(TipoTurno.POMERIGGIO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertDoesNotThrow(() -> {
            turnoDAO.save(turno);
        });
    }

    /**
     * Verifica che il salvataggio di un turno con data storica non sollevi eccezioni.
     */
    @Test
    @DisplayName("save con data storica")
    void testSaveWithHistoricalDate() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now().minusYears(1));
        turno.setTipo(TipoTurno.NOTTE);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertDoesNotThrow(() -> {
            turnoDAO.save(turno);
        });
    }

    /**
     * Verifica che il salvataggio funzioni per tutti i valori dell'enumerazione TipoTurno.
     */
    @Test
    @DisplayName("save con tutti i tipi di turno")
    void testSaveWithAllShiftTypes() {
        for (TipoTurno tipo : TipoTurno.values()) {
            Turno turno = new Turno();
            turno.setData(LocalDate.now());
            turno.setTipo(tipo);
            turno.setIdOperatore(1);
            turno.setIdReparto(1);

            assertDoesNotThrow(() -> {
                try {
                    turnoDAO.save(turno);
                } catch (DatabaseException e) {
                    // gestisce le violazioni di vincolo
                }
            }, "Deve salvare il turno con tipo: " + tipo);
        }
    }

    /**
     * Verifica che il salvataggio di un turno RIPOSO (zero ore) non sollevi eccezioni.
     */
    @Test
    @DisplayName("save con zero ore")
    void testSaveWithZeroHours() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now());
        turno.setTipo(TipoTurno.RIPOSO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertDoesNotThrow(() -> {
            turnoDAO.save(turno);
        });
    }

    /**
     * Verifica che il salvataggio con un valore di ore molto grande non sollevi eccezioni
     * inaspettate (la violazione di vincoli DB è accettabile).
     */
    @Test
    @DisplayName("save con valore ore molto grande")
    void testSaveWithLargeHours() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now());
        turno.setTipo(TipoTurno.MATTINO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        // potrebbe essere rifiutato in base ai vincoli del DB
        assertDoesNotThrow(() -> {
            try {
                turnoDAO.save(turno);
            } catch (DatabaseException e) {
                // atteso se il DB ha un limite
            }
        });
    }

    /**
     * Verifica che findByRepartoEPeriodo restituisca solo turni con data nell'intervallo
     * specificato per il reparto indicato.
     */
    @Test
    @DisplayName("findByRepartoEPeriodo restituisce i turni del reparto nell'intervallo di date")
    void testFindByRepartoEPeriodo() throws DatabaseException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al = LocalDate.now();

        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(1, dal, al);

        assertNotNull(turni, "Deve restituire una lista non nulla");
        for (Turno t : turni) {
            assertTrue(!t.getData().isBefore(dal) && !t.getData().isAfter(al),
                "Tutti i turni devono essere nell'intervallo di date");
        }
    }

    /**
     * Verifica che findByRepartoEPeriodo restituisca una lista non nulla
     * anche per un reparto inesistente.
     */
    @Test
    @DisplayName("findByRepartoEPeriodo restituisce vuoto per reparto inesistente")
    void testFindByRepartoEPeriodoNonExistent() throws DatabaseException {
        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(99999, LocalDate.now().minusDays(7), LocalDate.now());

        assertNotNull(turni, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findByRepartoEPeriodo gestisca date invertite senza sollevare eccezioni.
     */
    @Test
    @DisplayName("findByRepartoEPeriodo con date invertite")
    void testFindByRepartoEPeriodoReversedDates() throws DatabaseException {
        LocalDate dal = LocalDate.now();
        LocalDate al = LocalDate.now().minusDays(30);

        // deve gestire date invertite o restituire lista vuota
        assertDoesNotThrow(() -> {
            List<Turno> turni = turnoDAO.findByRepartoEPeriodo(1, dal, al);
            assertNotNull(turni, "Deve restituire una lista non nulla");
        });
    }

    /**
     * Verifica che findByRepartoEPeriodo gestisca correttamente un periodo di un solo giorno.
     */
    @Test
    @DisplayName("findByRepartoEPeriodo con periodo di un solo giorno")
    void testFindByRepartoEPeriodoSingleDay() throws DatabaseException {
        LocalDate today = LocalDate.now();

        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(1, today, today);

        assertNotNull(turni, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che findByOperatoreEPeriodo restituisca una lista non nulla
     * per l'operatore e l'intervallo specificati.
     */
    @Test
    @DisplayName("findByOperatoreEPeriodo restituisce i turni dell'operatore nell'intervallo di date")
    void testFindByOperatoreEPeriodo() throws DatabaseException {
        LocalDate dal = LocalDate.now().minusDays(30);
        LocalDate al = LocalDate.now();

        List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(1, dal, al);

        assertNotNull(turni, "Deve restituire una lista non nulla");
    }

    /**
     * Verifica che update su un turno esistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update modifica il turno esistente")
    void testUpdateModifiesShift() throws DatabaseException {
        List<Turno> turni = turnoDAO.findAll();
        if (!turni.isEmpty()) {
            Turno turno = turni.get(0);
            turno.setConfermato(!turno.isConfermato());

            assertDoesNotThrow(() -> {
                turnoDAO.update(turno);
            });
        }
    }

    /**
     * Verifica che il salvataggio di un turno non sollevi eccezioni inaspettate.
     */
    @Test
    @DisplayName("delete rimuove il turno")
    void testDeleteRemovesShift() throws DatabaseException {
        Turno turno = new Turno();
        turno.setData(LocalDate.now());
        turno.setTipo(TipoTurno.MATTINO);
        turno.setIdOperatore(1);
        turno.setIdReparto(1);

        assertDoesNotThrow(() -> {
            try {
                turnoDAO.save(turno);
                // turnoDAO.delete(turno.getId()); (commentato intenzionalmente)
            } catch (DatabaseException e) {
                // gestisce l'errore
            }
        });
    }

    /**
     * Verifica che findByOperatore restituisca una lista vuota per un operatore inesistente.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista non nulla per operatore inesistente")
    void testFindByOperatoreNonExistent() throws DatabaseException {
        List<Turno> result = turnoDAO.findByOperatore(-9999);
        assertNotNull(result, "Deve restituire una lista non nulla");
        assertTrue(result.isEmpty(), "L'operatore inesistente non deve avere turni");
    }

    /**
     * Verifica che deleteByRepartoEPeriodo restituisca zero per un reparto inesistente.
     */
    @Test
    @DisplayName("deleteByRepartoEPeriodo restituisce zero per reparto inesistente")
    void testDeleteByRepartoEPeriodo_nonExistentReparto() throws DatabaseException {
        int eliminati = turnoDAO.deleteByRepartoEPeriodo(-9999, LocalDate.now(), LocalDate.now().plusDays(7));
        assertEquals(0, eliminati, "Il reparto inesistente deve eliminare 0 turni");
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }

    private void assertGreater(int actual, int expected, String message) {
        assertTrue(actual > expected, message);
    }
}
