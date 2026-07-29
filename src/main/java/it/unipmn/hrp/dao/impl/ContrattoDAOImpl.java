package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.ContrattoDAO;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Contratto;

/**
 * Implementazione del DAO per la gestione dei contratti di lavoro degli operatori.
 * Fornisco operazioni CRUD sulla tabella {@code contratti} del database SQLite.
 * Supporto la ricerca per operatore e il recupero del contratto attualmente in vigore.
 *
 * @author Ossama Boulakhdar
 */
public class ContrattoDAOImpl extends BaseDAOImpl<Contratto, Integer> implements ContrattoDAO {

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link Contratto}.
     * Gestisco i campi data come stringhe nullable e li converto in {@link java.time.LocalDate}.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link Contratto} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Contratto mapRow(ResultSet rs) throws SQLException {
        String di = rs.getString("data_inizio");
        String df = rs.getString("data_fine");
        return new Contratto(
            rs.getInt("id"),
            rs.getInt("id_operatore"),
            TipoContratto.valueOf(rs.getString("tipo_contratto")),
            di != null ? LocalDate.parse(di) : null,
            df != null ? LocalDate.parse(df) : null,
            rs.getInt("ore_settimanali")
        );
    }

    /**
     * Cerca un contratto per identificativo univoco.
     *
     * @param id identificativo del contratto da cercare
     * @return {@link Optional} contenente il contratto se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Contratto> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM contratti WHERE id=?", id);
    }
    /**
     * Restituisce tutti i contratti presenti nel database.
     *
     * @return lista di tutti i contratti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Contratto> findAll() throws DatabaseException {
        return query("SELECT * FROM contratti");
    }
    /**
     * Persiste un nuovo contratto nel database.
     *
     * @param c contratto da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override public void save(Contratto c) throws DatabaseException {
        execute("INSERT INTO contratti(id_operatore,tipo_contratto,data_inizio,data_fine,ore_settimanali) VALUES(?,?,?,?,?)",
                c.getIdOperatore(), c.getTipo().name(), c.getDataInizio().toString(),
                c.getDataFine() != null ? c.getDataFine().toString() : null, c.getOreSettimanali());
    }
    /**
     * Aggiorna i dati di un contratto esistente nel database.
     *
     * @param c contratto con i dati aggiornati da persistere
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override public void update(Contratto c) throws DatabaseException {
        execute("UPDATE contratti SET tipo_contratto=?,data_inizio=?,data_fine=?,ore_settimanali=? WHERE id=?",
            c.getTipo().name(),
            c.getDataInizio() != null ? c.getDataInizio().toString() : null,
            c.getDataFine() != null ? c.getDataFine().toString() : null,
            c.getOreSettimanali(), c.getId());
    }
    /**
     * Elimina un contratto dal database tramite il suo identificativo.
     *
     * @param id identificativo del contratto da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM contratti WHERE id=?", id);
    }
    /**
     * Restituisce tutti i contratti associati a un operatore specifico.
     *
     * @param idOp identificativo dell'operatore
     * @return lista dei contratti dell'operatore indicato
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Contratto> findByOperatore(int idOp) throws DatabaseException {
        return query("SELECT * FROM contratti WHERE id_operatore=?", idOp);
    }
    /**
     * Restituisce il contratto attualmente attivo per l'operatore indicato.
     * Un contratto è considerato attivo se non ha data di fine oppure se la data di fine è successiva o uguale a oggi.
     *
     * @param idOp identificativo dell'operatore
     * @return {@link Optional} contenente il contratto attivo se presente, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Contratto> findContattoAttivo(int idOp) throws DatabaseException {
        return queryOne("SELECT * FROM contratti WHERE id_operatore=? AND (data_fine IS NULL OR data_fine >= ?) ORDER BY data_inizio DESC LIMIT 1",
                idOp, LocalDate.now().toString());
    }
}
