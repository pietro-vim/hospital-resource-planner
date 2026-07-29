package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Reparto;

/**
 * Implementazione del DAO per la gestione dei reparti ospedalieri nel sistema HRP.
 * Fornisco operazioni CRUD sulla tabella {@code reparti} del database SQLite.
 * Supporto la ricerca per codice identificativo del reparto e per capo reparto assegnato.
 *
 * @author Ossama Boulakhdar
 */
public class RepartoDAOImpl extends BaseDAOImpl<Reparto, Integer> implements RepartoDAO {

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link Reparto}.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link Reparto} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Reparto mapRow(ResultSet rs) throws SQLException {
        return new Reparto(
            rs.getInt("id"),
            rs.getString("nome"),
            rs.getString("codice"),
            rs.getString("descrizione"),
            rs.getInt("id_capo_reparto")
        );
    }

    /**
     * Cerca un reparto per identificativo univoco.
     *
     * @param id identificativo del reparto da cercare
     * @return {@link Optional} contenente il reparto se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Reparto> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM reparti WHERE id=?", id);
    }
    /**
     * Restituisce tutti i reparti presenti nel database.
     *
     * @return lista di tutti i reparti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Reparto> findAll() throws DatabaseException {
        return query("SELECT * FROM reparti");
    }
    /**
     * Persiste un nuovo reparto nel database, validando che il nome non sia vuoto.
     *
     * @param r reparto da salvare
     * @throws DatabaseException se il nome del reparto è nullo o vuoto, oppure se si verifica un errore durante l'inserimento
     */
    @Override public void save(Reparto r) throws DatabaseException {
        if (r.getNome() == null || r.getNome().isBlank()) {
            throw new DatabaseException("Nome reparto obbligatorio");
        }
        execute("INSERT OR IGNORE INTO reparti(nome,codice,descrizione,id_capo_reparto) VALUES(?,?,?,?)",
                r.getNome(), r.getCodice(), r.getDescrizione(), r.getIdCapoReparto());
    }
    /**
     * Aggiorna i dati di un reparto esistente nel database.
     *
     * @param r reparto con i dati aggiornati da persistere
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override public void update(Reparto r) throws DatabaseException {
        execute("UPDATE reparti SET nome=?,codice=?,descrizione=?,id_capo_reparto=? WHERE id=?",
                r.getNome(), r.getCodice(), r.getDescrizione(), r.getIdCapoReparto(), r.getId());
    }
    /**
     * Elimina un reparto dal database tramite il suo identificativo.
     *
     * @param id identificativo del reparto da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM reparti WHERE id=?", id);
    }
    /**
     * Cerca un reparto per codice identificativo alfanumerico.
     *
     * @param codice codice del reparto da cercare (es. "PS", "CARD")
     * @return {@link Optional} contenente il reparto se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Reparto> findByCodice(String codice) throws DatabaseException {
        return queryOne("SELECT * FROM reparti WHERE codice=?", codice);
    }
    /**
     * Cerca il reparto gestito da un determinato capo reparto.
     *
     * @param idCR identificativo dell'operatore che ricopre il ruolo di capo reparto
     * @return {@link Optional} contenente il reparto se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Reparto> findByCapoReparto(int idCR) throws DatabaseException {
        return queryOne("SELECT * FROM reparti WHERE id_capo_reparto=?", idCR);
    }
}