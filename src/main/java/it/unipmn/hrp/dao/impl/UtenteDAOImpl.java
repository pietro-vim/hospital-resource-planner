package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;

/**
 * Implementazione concreta del DAO per la gestione degli account utente del sistema.
 * Accedo alla tabella SQLite {@code utenti} per operazioni CRUD, ricerca per username
 * e verifica credenziali. Vengo usato principalmente da
 * {@link it.unipmn.hrp.service.impl.AutenticazioneService} per il login e da
 * {@link it.unipmn.hrp.service.impl.GestioneUtentiAvanzataService} per l'amministrazione degli account.
 *
 * @author Ossama Boulakhdar
 */
public class UtenteDAOImpl extends BaseDAOImpl<Utente, Integer> implements UtenteDAO {

    /**
     * Map row.
     * @param rs rs
     * @return map row
     */
    @Override
    protected Utente mapRow(ResultSet rs) throws SQLException {
        Utente u = new Utente(
            rs.getInt("id"),
            rs.getString("username"),
            rs.getString("password_hash"),
            Ruolo.valueOf(rs.getString("ruolo")),
            rs.getInt("id_operatore")
        );
        u.setAttivo(rs.getInt("attivo") == 1);
        return u;
    }

    /**
     * Cerca e restituisce by id.
     * @param id id
     * @return by id
     */
    @Override public Optional<Utente> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM utenti WHERE id = ?", id);
    }
    /**
     * Cerca e restituisce all.
     * @return all
     */
    @Override public List<Utente>    findAll()  throws DatabaseException {
        return query("SELECT * FROM utenti");
    }
    /**
     * Salva.
     * @param u u
     */
    @Override public void save(Utente u) throws DatabaseException {
        try (var ps = getConnection().prepareStatement(
                "INSERT INTO utenti(username,password_hash,ruolo,id_operatore,attivo) VALUES(?,?,?,?,?)")) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getRuolo().name());
            if (u.getIdOperatore() > 0) {
                ps.setInt(4, u.getIdOperatore());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setInt(5, u.isAttivo() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore salvataggio utente", e);
        }
    }
    /**
     * Aggiorna.
     * @param u u
     */
    @Override public void update(Utente u) throws DatabaseException {
        try (var ps = getConnection().prepareStatement(
                "UPDATE utenti SET username=?,password_hash=?,ruolo=?,id_operatore=?,attivo=? WHERE id=?")) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getRuolo().name());
            if (u.getIdOperatore() > 0) {
                ps.setInt(4, u.getIdOperatore());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setInt(5, u.isAttivo() ? 1 : 0);
            ps.setInt(6, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore aggiornamento utente", e);
        }
    }
    /**
     * Elimina.
     * @param id id
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM utenti WHERE id=?", id);
    }
    /**
     * Cerca e restituisce by username.
     * @param username username
     * @return by username
     */
    @Override public Optional<Utente> findByUsername(String username) throws DatabaseException {
        return queryOne("SELECT * FROM utenti WHERE username=?", username);
    }
    /**
     * exists By Username.
     * @param username username
     * @return exists by username
     */
    @Override public boolean existsByUsername(String username) throws DatabaseException {
        return findByUsername(username).isPresent();
    }
    /**
     * Cerca e restituisce by id operatore.
     * @param idOperatore id operatore
     * @return by id operatore
     */
    @Override public Optional<Utente> findByIdOperatore(int idOperatore) throws DatabaseException {
        return queryOne("SELECT * FROM utenti WHERE id_operatore=?", idOperatore);
    }
}
