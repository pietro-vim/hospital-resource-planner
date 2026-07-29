package it.unipmn.hrp.dao.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.PreferenzaTurno;

/**
 * Test di integrazione per {@link PreferenzaTurnoDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD (findAll, findById, save, delete) e le query
 * specializzate findByOperatore e deleteByOperatore contro un database SQLite reale.
 * Verifica anche che update lanci {@link UnsupportedOperationException} poiché
 * le preferenze turno vengono ricreate anziché modificate.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("PreferenzaTurnoDAOImpl - Operazioni CRUD Preferenze Turno")
class PreferenzaTurnoDAOImplTest {

    private final PreferenzaTurnoDAOImpl dao = new PreferenzaTurnoDAOImpl();

    /**
     * Verifica che findAll restituisca una lista non nulla.
     */
    @Test
    @DisplayName("findAll restituisce una lista non nulla")
    void findAll_restituisceListaNonNull() throws DatabaseException {
        List<PreferenzaTurno> list = dao.findAll();
        assertNotNull(list, "La lista non deve essere null");
        assertTrue(list.size() >= 0);
    }

    /**
     * Verifica che ogni preferenza restituita da findAll abbia id positivo e tipo turno non nullo.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void findAll_elementiHannoProprietaValide() throws DatabaseException {
        List<PreferenzaTurno> list = dao.findAll();
        for (PreferenzaTurno p : list) {
            assertNotNull(p);
            assertTrue(p.getId() > 0);
            assertNotNull(p.getTipoTurno());
        }
    }

    /**
     * Verifica che findById restituisca un Optional non nullo per qualsiasi id fornito.
     */
    @Test
    @DisplayName("findById restituisce un Optional")
    void findById_restituisceOptional() throws DatabaseException {
        Optional<PreferenzaTurno> p = dao.findById(1);
        assertNotNull(p);
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findById con ID inesistente restituisce Optional vuoto")
    void findById_idInesistente_restituisceEmpty() throws DatabaseException {
        Optional<PreferenzaTurno> p = dao.findById(999999);
        assertTrue(p.isEmpty());
    }

    /**
     * Verifica che findByOperatore restituisca una lista non nulla per qualsiasi id operatore.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista per qualsiasi ID operatore")
    void findByOperatore_restituisceListaPerIdOperatore() throws DatabaseException {
        List<PreferenzaTurno> list = dao.findByOperatore(1);
        assertNotNull(list);
    }

    /**
     * Verifica che findByOperatore con operatore inesistente restituisca una lista vuota.
     */
    @Test
    @DisplayName("findByOperatore restituisce lista vuota per operatore inesistente")
    void findByOperatore_operatoreInesistente_restituisceListaVuota() throws DatabaseException {
        List<PreferenzaTurno> list = dao.findByOperatore(999999);
        assertNotNull(list);
        assertTrue(list.isEmpty());
    }

    /**
     * Verifica che il salvataggio di una nuova preferenza non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea una nuova preferenza senza eccezioni")
    void save_creaNuovaPreferenzaSenzaEccezione() {
        PreferenzaTurno p = new PreferenzaTurno(1, 1, TipoTurno.MATTINO);
        assertDoesNotThrow(() -> dao.save(p));
    }

    /**
     * Verifica che delete con id int inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con ID inesistente non lancia eccezioni")
    void delete_int_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.delete(999999));
    }

    /**
     * Verifica che deleteByOperatore con id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("deleteByOperatore con ID inesistente non lancia eccezioni")
    void deleteByOperatore_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.deleteByOperatore(999999));
    }

    /**
     * Verifica che update lanci UnsupportedOperationException poiché le preferenze
     * non supportano aggiornamenti parziali.
     */
    @Test
    @DisplayName("update lancia UnsupportedOperationException")
    void update_lanciaUnsupportedOperationException() {
        PreferenzaTurno p = new PreferenzaTurno();
        assertThrows(UnsupportedOperationException.class, () -> dao.update(p));
    }

    /**
     * Verifica che delete con argomento Integer (boxed) e id inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete(Integer) con id inesistente non lancia eccezioni")
    void delete_Integer_idInesistente_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.delete(Integer.valueOf(-9999)));
    }
}
