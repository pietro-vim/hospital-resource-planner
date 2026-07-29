package it.unipmn.hrp.dao.impl;

import it.unipmn.hrp.dao.GruppoDAO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Gruppo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementazione del DAO per la gestione dei gruppi di utenti del sistema HRP.
 * Fornisco operazioni CRUD sulla tabella {@code gruppi} e gestisco le associazioni
 * nella tabella di join {@code utente_gruppi} per collegare utenti e gruppi.
 * Supporto la ricerca bidirezionale: utenti di un gruppo e gruppi di un utente.
 *
 * @author Pietro Mezzatesta
 */
public class GruppoDAOImpl extends BaseDAOImpl<Gruppo, Integer> implements GruppoDAO {

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link Gruppo}.
     * Imposto tutti i campi del gruppo incluso il ruolo base ottenuto dall'enum {@code Ruolo}.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link Gruppo} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Gruppo mapRow(ResultSet rs) throws SQLException {
        Gruppo g = new Gruppo();
        g.setId(rs.getInt("id"));
        g.setNome(rs.getString("nome"));
        g.setDescrizione(rs.getString("descrizione"));
        g.setRuoloBase(Ruolo.valueOf(rs.getString("ruolo_base")));
        return g;
    }

    /**
     * Persiste un nuovo gruppo nel database.
     *
     * @param gruppo gruppo da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override
    public void save(Gruppo gruppo) throws DatabaseException {
        execute("INSERT INTO gruppi (nome, descrizione, ruolo_base) VALUES (?,?,?)",
                gruppo.getNome(), gruppo.getDescrizione(), gruppo.getRuoloBase().name());
    }

    /**
     * Cerca un gruppo per identificativo univoco.
     *
     * @param id identificativo del gruppo da cercare
     * @return {@link Optional} contenente il gruppo se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public Optional<Gruppo> findById(int id) throws DatabaseException {
        return queryOne("SELECT * FROM gruppi WHERE id=?", id);
    }

    /**
     * Restituisce tutti i gruppi presenti nel database, ordinati per nome.
     *
     * @return lista di tutti i gruppi
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<Gruppo> findAll() throws DatabaseException {
        return query("SELECT * FROM gruppi ORDER BY nome");
    }

    /**
     * Elimina un gruppo dal database tramite il suo identificativo.
     *
     * @param id identificativo del gruppo da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override
    public void delete(int id) throws DatabaseException {
        execute("DELETE FROM gruppi WHERE id=?", id);
    }

    /**
     * Aggiunge un utente a un gruppo creando l'associazione nella tabella di join.
     * L'operazione è idempotente grazie alla clausola {@code INSERT OR IGNORE}.
     *
     * @param idGruppo identificativo del gruppo destinatario
     * @param idUtente identificativo dell'utente da aggiungere
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override
    public void aggiungiUtente(int idGruppo, int idUtente) throws DatabaseException {
        execute("INSERT OR IGNORE INTO utente_gruppi (id_utente, id_gruppo) VALUES (?,?)",
                idUtente, idGruppo);
    }

    /**
     * Rimuove un utente da un gruppo eliminando la riga dalla tabella di join.
     *
     * @param idGruppo identificativo del gruppo da cui rimuovere l'utente
     * @param idUtente identificativo dell'utente da rimuovere
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override
    public void rimuoviUtente(int idGruppo, int idUtente) throws DatabaseException {
        execute("DELETE FROM utente_gruppi WHERE id_gruppo=? AND id_utente=?",
                idGruppo, idUtente);
    }

    /**
     * Restituisce gli identificativi di tutti gli utenti appartenenti al gruppo indicato.
     *
     * @param idGruppo identificativo del gruppo di cui cercare gli utenti
     * @return lista degli id utente associati al gruppo
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<Integer> findUtentiGruppo(int idGruppo) throws DatabaseException {
        List<Integer> ids = new ArrayList<>();
        try (var conn = getConnection();
             var ps = conn.prepareStatement(
                     "SELECT id_utente FROM utente_gruppi WHERE id_gruppo=?")) {
            ps.setInt(1, idGruppo);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("id_utente"));
            }
        } catch (java.sql.SQLException e) {
            throw new DatabaseException("Errore lettura utenti gruppo", e);
        }
        return ids;
    }

    /**
     * Restituisce tutti i gruppi a cui appartiene un determinato utente.
     *
     * @param idUtente identificativo dell'utente di cui cercare i gruppi
     * @return lista dei gruppi a cui l'utente è associato
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<Gruppo> findGruppiUtente(int idUtente) throws DatabaseException {
        return query("""
                SELECT g.* FROM gruppi g
                JOIN utente_gruppi ug ON ug.id_gruppo = g.id
                WHERE ug.id_utente = ?
                """, idUtente);
    }

    // GenericDAO stubs
    /**
     * Delega a {@link #findById(int)} dopo il cast del parametro.
     *
     * @param id identificativo del gruppo da cercare
     * @return {@link Optional} contenente il gruppo se trovato, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Gruppo> findById(Integer id) throws DatabaseException {
        return findById((int) id);
    }
    /**
     * Operazione non supportata per l'entità Gruppo.
     *
     * @param e gruppo da aggiornare
     * @throws UnsupportedOperationException sempre, poiché l'aggiornamento non è supportato
     */
    @Override public void update(Gruppo e) throws DatabaseException { throw new UnsupportedOperationException("update non supportato per Gruppo"); }
    /**
     * Delega a {@link #delete(int)} dopo il cast del parametro.
     *
     * @param id identificativo del gruppo da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override public void delete(Integer id) throws DatabaseException { delete((int) id); }
}
