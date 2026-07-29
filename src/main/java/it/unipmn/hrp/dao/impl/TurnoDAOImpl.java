package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Turno;

/**
 * Implementazione concreta del DAO per la persistenza dei turni di lavoro.
 * Gestisco la tabella SQLite {@code turni} e offro operazioni CRUD standard più
 * ricerche specializzate per periodo, operatore e reparto usate dai service di
 * pianificazione e di validazione. Estendo {@link BaseDAOImpl} per riutilizzare
 * la gestione della connessione e i metodi helper.
 *
 * @author Pietro Mezzatesta
 */
public class TurnoDAOImpl extends BaseDAOImpl<Turno, Integer> implements TurnoDAO {

    /**
     * Map row.
     * @param rs rs
     * @return map row
     */
    @Override
    protected Turno mapRow(ResultSet rs) throws SQLException {
        Turno t = new Turno(
            rs.getInt("id"),
            LocalDate.parse(rs.getString("data")),
            TipoTurno.valueOf(rs.getString("tipo_turno")),
            rs.getInt("id_operatore"),
            rs.getInt("id_reparto")
        );
        t.setConfermato(rs.getBoolean("confermato"));
        return t;
    }

    /**
     * Cerca e restituisce by id.
     * @param id id
     * @return by id
     */
    @Override public Optional<Turno> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM turni WHERE id=?", id);
    }
    /**
     * Cerca e restituisce all.
     * @return all
     */
    @Override public List<Turno> findAll() throws DatabaseException {
        return query("SELECT * FROM turni");
    }
    /**
     * Salva.
     * @param t t
     */
    @Override public void save(Turno t) throws DatabaseException {
        execute("INSERT INTO turni(data,tipo_turno,id_operatore,id_reparto,confermato) VALUES(?,?,?,?,?)",
                t.getData().toString(), t.getTipo().name(), t.getIdOperatore(), t.getIdReparto(), t.isConfermato());
    }
    /**
     * Aggiorna.
     * @param t t
     */
    @Override public void update(Turno t) throws DatabaseException {
        execute("UPDATE turni SET data=?,tipo_turno=?,id_operatore=?,id_reparto=?,confermato=? WHERE id=?",
                t.getData().toString(), t.getTipo().name(), t.getIdOperatore(), t.getIdReparto(), t.isConfermato(), t.getId());
    }
    /**
     * Elimina.
     * @param id id
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM turni WHERE id=?", id);
    }
    /**
     * Cerca e restituisce by operatore.
     * @param idOp id op
     * @return by operatore
     */
    @Override public List<Turno> findByOperatore(int idOp) throws DatabaseException {
        return query("SELECT * FROM turni WHERE id_operatore=?", idOp);
    }
    /**
     * Cerca e restituisce by reparto e periodo.
     * @param idR id r
     * @param inizio inizio
     * @param fine fine
     * @return by reparto e periodo
     */
    @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate inizio, LocalDate fine) throws DatabaseException {
        return query("SELECT * FROM turni WHERE id_reparto=? AND data BETWEEN ? AND ?",
                idR, inizio.toString(), fine.toString());
    }
    /**
     * Cerca e restituisce by operatore e periodo.
     * @param idOp id op
     * @param inizio inizio
     * @param fine fine
     * @return by operatore e periodo
     */
    @Override public List<Turno> findByOperatoreEPeriodo(int idOp, LocalDate inizio, LocalDate fine) throws DatabaseException {
        return query("SELECT * FROM turni WHERE id_operatore=? AND data BETWEEN ? AND ?",
                idOp, inizio.toString(), fine.toString());
    }

    /**
     * Elimina tutti i turni del reparto nel periodo e restituisce il conteggio eliminato.
     * @param idReparto id reparto
     * @param inizio inizio
     * @param fine fine
     * @return numero turni eliminati
     */
    @Override
    public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException {
        int count = findByRepartoEPeriodo(idReparto, inizio, fine).size();
        // Elimina prima le richieste di scambio che referenziano i turni da cancellare
        // (FK constraint: richieste.id_turno_proponente/desiderato REFERENCES turni.id)
        String subq = "SELECT id FROM turni WHERE id_reparto=? AND data BETWEEN ? AND ?";
        execute("DELETE FROM richieste WHERE id_turno_proponente IN (" + subq + ")",
                idReparto, inizio.toString(), fine.toString());
        execute("DELETE FROM richieste WHERE id_turno_desiderato IN (" + subq + ")",
                idReparto, inizio.toString(), fine.toString());
        execute("DELETE FROM turni WHERE id_reparto=? AND data BETWEEN ? AND ?",
                idReparto, inizio.toString(), fine.toString());
        return count;
    }
}
