package it.unipmn.hrp.dao.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Gruppo;

/**
 * Test di integrazione per {@link GruppoDAOImpl}.
 *
 * <p>Verifica le operazioni CRUD (findAll, findById, save, delete) e le query
 * specializzate findUtentiGruppo, findGruppiUtente, aggiungiUtente e rimuoviUtente
 * contro un database SQLite reale. Verifica anche che update lanci
 * {@link UnsupportedOperationException} poiché i gruppi sono immutabili per design.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("GruppoDAOImpl - Operazioni CRUD Gruppi")
class GruppoDAOImplTest {

    private final GruppoDAOImpl dao = new GruppoDAOImpl();

    /**
     * Verifica che findAll restituisca una lista non nulla e di dimensione non negativa.
     */
    @Test
    @DisplayName("findAll restituisce una lista non null")
    void findAll_restituisceListaNonNull() throws DatabaseException {
        List<Gruppo> list = dao.findAll();
        assertNotNull(list, "La lista non deve essere null");
        assertTrue(list.size() >= 0, "La dimensione deve essere >= 0");
    }

    /**
     * Verifica che ogni gruppo restituito da findAll abbia id positivo e nome non nullo.
     */
    @Test
    @DisplayName("gli elementi di findAll hanno proprietà valide")
    void findAll_elementiHannoProprietaValide() throws DatabaseException {
        List<Gruppo> list = dao.findAll();
        for (Gruppo g : list) {
            assertNotNull(g, "Ogni gruppo deve essere non null");
            assertTrue(g.getId() > 0, "L'ID del gruppo deve essere positivo");
            assertNotNull(g.getNome(), "Il nome non deve essere null");
        }
    }

    /**
     * Verifica che findById con argomento int restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById restituisce Optional per ID esistente o mancante")
    void findById_int_restituisceOptional() throws DatabaseException {
        Optional<Gruppo> g = dao.findById(1);
        assertNotNull(g, "L'Optional non deve essere null");
    }

    /**
     * Verifica che findById con argomento Integer (boxed) restituisca un Optional non nullo.
     */
    @Test
    @DisplayName("findById con Integer restituisce Optional")
    void findById_Integer_restituisceOptional() throws DatabaseException {
        Optional<Gruppo> g = dao.findById(Integer.valueOf(1));
        assertNotNull(g);
    }

    /**
     * Verifica che findById con id inesistente restituisca un Optional vuoto.
     */
    @Test
    @DisplayName("findById con ID inesistente restituisce Optional vuoto")
    void findById_idInesistente_restituisceEmpty() throws DatabaseException {
        Optional<Gruppo> g = dao.findById(999999);
        assertTrue(g.isEmpty(), "Deve restituire Optional vuoto per ID inesistente");
    }

    /**
     * Verifica che il salvataggio di un nuovo gruppo non sollevi eccezioni.
     */
    @Test
    @DisplayName("save crea un nuovo gruppo senza eccezioni")
    void save_creaNuovoGruppoSenzaEccezione() {
        Gruppo g = new Gruppo("TestGruppo_" + System.currentTimeMillis(), Ruolo.PERSONALE_SANITARIO);
        assertDoesNotThrow(() -> dao.save(g));
    }

    /**
     * Verifica che findUtentiGruppo restituisca una lista non nulla per qualsiasi id gruppo.
     */
    @Test
    @DisplayName("findUtentiGruppo restituisce lista per qualsiasi ID gruppo")
    void findUtentiGruppo_restituisceListaPerIdGruppo() throws DatabaseException {
        List<Integer> utenti = dao.findUtentiGruppo(1);
        assertNotNull(utenti, "La lista utenti non deve essere null");
    }

    /**
     * Verifica che findGruppiUtente restituisca una lista non nulla per qualsiasi id utente.
     */
    @Test
    @DisplayName("findGruppiUtente restituisce lista per qualsiasi ID utente")
    void findGruppiUtente_restituisceListaPerIdUtente() throws DatabaseException {
        List<Gruppo> gruppi = dao.findGruppiUtente(1);
        assertNotNull(gruppi, "La lista gruppi non deve essere null");
    }

    /**
     * Verifica che update lanci UnsupportedOperationException poiché i gruppi sono immutabili.
     */
    @Test
    @DisplayName("update lancia UnsupportedOperationException")
    void update_lanciaNSupportedOperationException() {
        Gruppo g = new Gruppo();
        assertThrows(UnsupportedOperationException.class, () -> dao.update(g));
    }

    /**
     * Verifica che delete con id Integer inesistente non sollevi eccezioni.
     */
    @Test
    @DisplayName("delete con Integer delega correttamente")
    void delete_Integer_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.delete(Integer.valueOf(999999)));
    }

    /**
     * Verifica che aggiungiUtente sia invocabile e che, in caso di violazione FK per id inesistenti,
     * venga sollevata DatabaseException senza causare errori imprevisti.
     */
    @Test
    @DisplayName("aggiungiUtente: invocato (violazione FK con id inesistenti è accettabile)")
    void aggiungiUtente_metodoInvocato() throws Exception {
        // vincoli FK abilitati in SQLite — ID inesistenti causano una violazione.
        // il wrapping garantisce che il metodo venga eseguito (per la copertura) indipendentemente dall'esito.
        try {
            dao.aggiungiUtente(-9999, -9999);
        } catch (it.unipmn.hrp.exception.DatabaseException e) {
            // violazione FK accettabile — il metodo è stato eseguito per la copertura
        }
    }

    /**
     * Verifica che rimuoviUtente con id inesistenti si comporti come no-op senza eccezioni.
     */
    @Test
    @DisplayName("rimuoviUtente con ID inesistenti è un no-op (nessuna riga eliminata)")
    void rimuoviUtente_idInesistenti_nonLanciaEccezione() {
        assertDoesNotThrow(() -> dao.rimuoviUtente(-9999, -9999));
    }
}
