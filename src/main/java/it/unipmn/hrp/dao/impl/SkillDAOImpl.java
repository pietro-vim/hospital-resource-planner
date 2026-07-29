package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.SkillDAO;
import it.unipmn.hrp.enums.TipoSkill;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;

/**
 * Implementazione concreta del DAO per la gestione delle skill (competenze professionali).
 * Accedo alle tabelle SQLite {@code skills}, {@code operatore_skills} e
 * {@code turno_skills_richieste} per gestire competenze, assegnazioni agli operatori
 * e requisiti per i reparti. Estendo {@link BaseDAOImpl} per riutilizzare la connessione
 * e i metodi helper query/execute.
 *
 * @author Ossama Boulakhdar
 */
public class SkillDAOImpl extends BaseDAOImpl<Skill, Integer> implements SkillDAO {

    /**
     * Map row.
     * @param rs rs
     * @return map row
     */
    @Override
    protected Skill mapRow(ResultSet rs) throws SQLException {
        Skill s = new Skill();
        s.setId(rs.getInt("id"));
        s.setCodice(rs.getString("codice"));
        s.setNome(rs.getString("nome"));
        s.setDescrizione(rs.getString("descrizione"));
        s.setTipo(TipoSkill.valueOf(rs.getString("tipo")));
        return s;
    }

    /**
     * Salva.
     * @param skill skill
     */
    @Override
    public void save(Skill skill) throws DatabaseException {
        if (skill.getNome() == null || skill.getNome().isBlank()) {
            throw new DatabaseException("Nome skill obbligatorio");
        }
        TipoSkill tipo = skill.getTipo() == null ? TipoSkill.GENERICA : skill.getTipo();
        execute("INSERT OR IGNORE INTO skills (codice, nome, descrizione, tipo) VALUES (?,?,?,?)",
                skill.getCodice(), skill.getNome(), skill.getDescrizione(),
            tipo.name());
    }

    /**
     * Cerca e restituisce by id.
     * @param id id
     * @return by id
     */
    @Override
    public Optional<Skill> findById(int id) throws DatabaseException {
        return queryOne("SELECT * FROM skills WHERE id=?", id);
    }

    /**
     * Cerca e restituisce by codice.
     * @param codice codice
     * @return by codice
     */
    @Override
    public Optional<Skill> findByCodice(String codice) throws DatabaseException {
        return queryOne("SELECT * FROM skills WHERE codice=?", codice);
    }

    /**
     * Cerca e restituisce all.
     * @return all
     */
    @Override
    public List<Skill> findAll() throws DatabaseException {
        return query("SELECT * FROM skills ORDER BY nome");
    }

    /**
     * Elimina.
     * @param id id
     */
    @Override
    public void delete(int id) throws DatabaseException {
        execute("DELETE FROM skills WHERE id=?", id);
    }

    /**
     * Assegna skill operatore.
     * @param os os
     */
    @Override
    public void assegnaSkillOperatore(OperatoreSkill os) throws DatabaseException {
        execute("""
                INSERT OR REPLACE INTO operatore_skills
                  (id_operatore, id_skill, data_acquisizione, scadenza)
                VALUES (?,?,?,?)
                """,
                os.getIdOperatore(), os.getIdSkill(),
                os.getDataAcquisizione() != null ? os.getDataAcquisizione().toString() : null,
                os.getScadenza() != null ? os.getScadenza().toString() : null);
    }

    /**
     * Rimuove skill operatore.
     * @param idOperatore id operatore
     * @param idSkill id skill
     */
    @Override
    public void rimuoviSkillOperatore(int idOperatore, int idSkill) throws DatabaseException {
        execute("DELETE FROM operatore_skills WHERE id_operatore=? AND id_skill=?",
                idOperatore, idSkill);
    }

    /**
     * Cerca e restituisce skills by operatore.
     * @param idOperatore id operatore
     * @return skills by operatore
     */
    @Override
    public List<OperatoreSkill> findSkillsByOperatore(int idOperatore) throws DatabaseException {
        List<OperatoreSkill> list = new ArrayList<>();
        List<Skill> skills = query("""
                SELECT s.*, os.data_acquisizione, os.scadenza
                FROM skills s
                JOIN operatore_skills os ON os.id_skill = s.id
                WHERE os.id_operatore = ?
                ORDER BY s.nome
                """, idOperatore);
        // Re-query with full fields via raw approach
        try (var conn = getConnection();
             var ps = conn.prepareStatement("""
                     SELECT s.id, s.codice, s.nome, s.descrizione, s.tipo,
                            os.data_acquisizione, os.scadenza
                     FROM skills s
                     JOIN operatore_skills os ON os.id_skill = s.id
                     WHERE os.id_operatore = ?
                     ORDER BY s.nome
                     """)) {
            ps.setInt(1, idOperatore);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    OperatoreSkill os = new OperatoreSkill();
                    os.setIdOperatore(idOperatore);
                    os.setIdSkill(rs.getInt("id"));
                    os.setNomeSkill(rs.getString("nome"));
                    String da = rs.getString("data_acquisizione");
                    if (da != null) os.setDataAcquisizione(LocalDate.parse(da));
                    String sc = rs.getString("scadenza");
                    if (sc != null) os.setScadenza(LocalDate.parse(sc));
                    list.add(os);
                }
            }
        } catch (java.sql.SQLException e) {
            throw new DatabaseException("Errore lettura skill operatore", e);
        }
        return list;
    }

    /**
     * Cerca e restituisce operatori con skill.
     * @param idSkill id skill
     * @return operatori con skill
     */
    @Override
    public List<Integer> findOperatoriConSkill(int idSkill) throws DatabaseException {
        List<Integer> ids = new ArrayList<>();
        try (var conn = getConnection();
             var ps = conn.prepareStatement(
                     "SELECT id_operatore FROM operatore_skills WHERE id_skill=?")) {
            ps.setInt(1, idSkill);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("id_operatore"));
            }
        } catch (java.sql.SQLException e) {
            throw new DatabaseException("Errore ricerca operatori con skill", e);
        }
        return ids;
    }

    /**
     * Cerca e restituisce skill richieste reparto.
     * @param idReparto id reparto
     * @return skill richieste reparto
     */
    @Override
    public List<Integer> findSkillRichiesteReparto(int idReparto) throws DatabaseException {
        List<Integer> ids = new ArrayList<>();
        try (var conn = getConnection();
             var ps = conn.prepareStatement(
                     "SELECT id_skill FROM turno_skills_richieste WHERE id_reparto=?")) {
            ps.setInt(1, idReparto);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("id_skill"));
            }
        } catch (java.sql.SQLException e) {
            throw new DatabaseException("Errore ricerca skill richieste reparto", e);
        }
        return ids;
    }

    // GenericDAO stubs
    /**
     * Cerca e restituisce by id.
     * @param id id
     * @return by id
     */
    @Override public Optional<Skill> findById(Integer id) throws DatabaseException {
        return findById((int) id);
    }
    /**
     * Aggiorna.
     * @param e e
     */
    @Override
    public void update(Skill e) throws DatabaseException {
        TipoSkill tipo = e.getTipo() == null ? TipoSkill.GENERICA : e.getTipo();
        execute("UPDATE skills SET codice=?, nome=?, descrizione=?, tipo=? WHERE id=?",
                e.getCodice(), e.getNome(), e.getDescrizione(), tipo.name(), e.getId());
    }
    /**
     * Elimina.
     * @param id id
     */
    @Override public void delete(Integer id) throws DatabaseException { delete((int) id); }
}
