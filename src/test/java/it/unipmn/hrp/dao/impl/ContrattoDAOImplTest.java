package it.unipmn.hrp.dao.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Contratto;

/**
 * Test di integrazione per {@link ContrattoDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD fondamentali (findAll, findById, save, update, delete)
 * e le query specializzate findByOperatore e findContattoAttivo contro un database
 * SQLite reale. Ogni metodo accede al DB configurato per l'ambiente di test.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("ContrattoDAOImpl - Operazioni CRUD Contratti")
class ContrattoDAOImplTest {

    private final ContrattoDAOImpl dao = new ContrattoDAOImpl();

    /**
     * Verifica che findAll restituisca una lista non nulla e di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce una lista non nulla")
    void findAll_restituisceListaNonNull() throws DatabaseException {
        List<Contratto> list = dao.findAll();
        assertNotNull(list, "La lista non deve essere null");
        assertTrue(list.size() >= 0, "La dimensione deve essere >= 0");
    }

    /**
     * Verifica che ogni contratto restituito da findAll abbia id positivo e tipo non nullo.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void findAll_elementiHannoProprietaValide() throws DatabaseException {
        List<Contratto> list = dao.findAll();
        for (Contratto c : list) {
            assertNotNull(c, "Ogni contratto deve essere non null");
            assertTrue(c.getId() > 0, "L'ID del contratto deve essere positivo");
            assertNotNull(c.getTipo(), "Il tipo non deve essere null");
        }
    }

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce un Optional per ID esistente o mancante")
    void findById_restituisceOptional() throws DatabaseException {
        Optional<Contratto> c = dao.findById(1);
        assertNotNull(c, "L'Optional non deve essere null");
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findById con ID inesistente restituisce Optional vuoto")
    void findById_idInesistente_restituisceEmpty() throws DatabaseException {
        Optional<Contratto> c = dao.findById(999999);
        assertTrue(c.isEmpty(), "Deve restituire Optional vuoto per ID inesistente");
    }

    /**
     * Verifica che il salvataggio di un nuovo contratto non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo contratto senza eccezioni")
    void save_creaNuovoContrattoSenzaEccezione() {
        Contratto c = new Contratto(0, 1, TipoContratto.TEMPO_DETERMINATO,
                LocalDate.now().minusYears(1), LocalDate.now().plusYears(1), 36);
        assertDoesNotThrow(() -> dao.save(c));
    }

    /**
     * Verifica che findByOperatore restituisca una lista non nulla per qualsiasi id operatore.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista per qualsiasi ID operatore")
    void findByOperatore_restituisceListaPerIdOperatore() throws DatabaseException {
        List<Contratto> list = dao.findByOperatore(1);
        assertNotNull(list, "La lista non deve essere null");
    }

    /**
     * Verifica che findByOperatore restituisca una lista vuota per un operatore inesistente.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista vuota per operatore inesistente")
    void findByOperatore_operatoreInesistente_restituisceListaVuota() throws DatabaseException {
        List<Contratto> list = dao.findByOperatore(999999);
        assertNotNull(list);
        assertTrue(list.isEmpty(), "Deve restituire lista vuota per operatore inesistente");
    }

    /**
     * Verifica che findContattoAttivo restituisca un Optional non nullo per qualsiasi id operatore.
     */
    @Test
    @DisplayName("findContattoAttivo restituisce Optional per qualsiasi ID operatore")
    void findContattoAttivo_restituisceOptionalPerIdOperatore() throws DatabaseException {
        Optional<Contratto> c = dao.findContattoAttivo(1);
        assertNotNull(c, "L'Optional non deve essere null");
    }

    /**
     * Verifica che la cancellazione con id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con ID inesistente non lancia eccezioni")
    void delete_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.delete(Integer.valueOf(999999)));
    }

    /**
     * Verifica che l'aggiornamento di un contratto con id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("update con ID inesistente non lancia eccezioni")
    void update_idInesistente_nonLanciaEccezione() {
        Contratto c = new Contratto(-9999, 1, TipoContratto.TEMPO_DETERMINATO,
                LocalDate.now(), LocalDate.now().plusYears(1), 36);
        assertDoesNotThrow(() -> dao.update(c));
    }
}
