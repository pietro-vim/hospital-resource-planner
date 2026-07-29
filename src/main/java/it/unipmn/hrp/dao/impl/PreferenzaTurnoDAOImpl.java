package it.unipmn.hrp.dao.impl;

import it.unipmn.hrp.dao.PreferenzaTurnoDAO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.PreferenzaTurno;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Implementazione del DAO per la gestione delle preferenze di turno degli operatori.
 * Fornisco operazioni di salvataggio, ricerca ed eliminazione sulla tabella
 * {@code preferenze_turni} del database SQLite.
 * Supporto la cancellazione massiva di tutte le preferenze di un operatore in un'unica operazione.
 *
 * @author Pietro Mezzatesta
 */
public class PreferenzaTurnoDAOImpl extends BaseDAOImpl<PreferenzaTurno, Integer>
        implements PreferenzaTurnoDAO {

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link PreferenzaTurno}.
     * Leggo il tipo turno come valore dell'enum {@code TipoTurno} e il peso della preferenza.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link PreferenzaTurno} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected PreferenzaTurno mapRow(ResultSet rs) throws SQLException {
        PreferenzaTurno p = new PreferenzaTurno();
        p.setId(rs.getInt("id"));
        p.setIdOperatore(rs.getInt("id_operatore"));
        p.setGiornoSettimana(rs.getInt("giorno_settimana"));
        p.setTipoTurno(TipoTurno.valueOf(rs.getString("tipo_turno")));
        p.setPeso(rs.getInt("peso"));
        return p;
    }

    /**
     * Persiste una nuova preferenza di turno nel database.
     *
     * @param pref preferenza di turno da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override
    public void save(PreferenzaTurno pref) throws DatabaseException {
        execute("""
                INSERT INTO preferenze_turni (id_operatore, giorno_settimana, tipo_turno, peso)
                VALUES (?,?,?,?)
                """,
                pref.getIdOperatore(), pref.getGiornoSettimana(),
                pref.getTipoTurno().name(), pref.getPeso());
    }

    /**
     * Restituisce tutte le preferenze di turno registrate per un operatore.
     *
     * @param idOperatore identificativo dell'operatore di cui cercare le preferenze
     * @return lista delle preferenze di turno dell'operatore indicato
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<PreferenzaTurno> findByOperatore(int idOperatore) throws DatabaseException {
        return query("SELECT * FROM preferenze_turni WHERE id_operatore=?", idOperatore);
    }

    /**
     * Elimina una preferenza di turno dal database tramite il suo identificativo.
     *
     * @param id identificativo della preferenza da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override
    public void delete(int id) throws DatabaseException {
        execute("DELETE FROM preferenze_turni WHERE id=?", id);
    }

    /**
     * Elimina tutte le preferenze di turno associate a un operatore.
     * Utilizzato tipicamente prima di reinserire un insieme aggiornato di preferenze.
     *
     * @param idOperatore identificativo dell'operatore di cui eliminare tutte le preferenze
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override
    public void deleteByOperatore(int idOperatore) throws DatabaseException {
        execute("DELETE FROM preferenze_turni WHERE id_operatore=?", idOperatore);
    }

    // GenericDAO stubs
    /**
     * Cerca una preferenza di turno per identificativo univoco.
     *
     * @param id identificativo della preferenza da cercare
     * @return {@link Optional} contenente la preferenza se trovata, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<PreferenzaTurno> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM preferenze_turni WHERE id=?", id);
    }
    /**
     * Restituisce tutte le preferenze di turno presenti nel database.
     *
     * @return lista di tutte le preferenze di turno
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<PreferenzaTurno> findAll() throws DatabaseException {
        return query("SELECT * FROM preferenze_turni");
    }
    /**
     * Operazione non supportata per l'entità PreferenzaTurno.
     *
     * @param e preferenza da aggiornare
     * @throws UnsupportedOperationException sempre, poiché l'aggiornamento non è supportato
     */
    @Override public void update(PreferenzaTurno e) throws DatabaseException { throw new UnsupportedOperationException("update non supportato per PreferenzaTurno"); }
    /**
     * Delega a {@link #delete(int)} dopo il cast del parametro.
     *
     * @param id identificativo della preferenza da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override public void delete(Integer id) throws DatabaseException { delete((int) id); }
}
