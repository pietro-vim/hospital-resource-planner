package it.unipmn.hrp.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.util.SessionManager;

/**
 * Implementazione del DAO per la gestione degli operatori sanitari del sistema HRP.
 * Fornisco operazioni CRUD sulla tabella {@code operatori}, con supporto per la generazione
 * automatica di codice fiscale e matricola quando non forniti.
 * Il metodo di eliminazione esegue un soft-delete impostando {@code attivo=0} sull'operatore
 * e sul relativo account utente all'interno di una transazione atomica.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class OperatoreDAOImpl extends BaseDAOImpl<Operatore, Integer> implements OperatoreDAO {

    private static final Logger log = LoggerFactory.getLogger(OperatoreDAOImpl.class);

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link Operatore}.
     * Gestisco i campi data e il tipo contratto come valori nullable.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link Operatore} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Operatore mapRow(ResultSet rs) throws SQLException {
        String tc = rs.getString("tipo_contratto");
        String dataNascitaStr = rs.getString("data_nascita");
        return new Operatore(
            rs.getInt("id"),
            rs.getString("nome"),
            rs.getString("cognome"),
            rs.getString("codice_fiscale"),
            dataNascitaStr != null ? LocalDate.parse(dataNascitaStr) : null,
            rs.getString("email"),
            rs.getString("telefono"),
            rs.getString("matricola"),
            rs.getInt("id_reparto"),
            tc != null ? TipoContratto.valueOf(tc) : null,
            rs.getString("data_assunzione") != null ? LocalDate.parse(rs.getString("data_assunzione")) : null
        );
    }

    /**
     * Cerca un operatore attivo per identificativo univoco, registrando nel log l'utente che ha effettuato la richiesta.
     *
     * @param id identificativo dell'operatore da cercare
     * @return {@link Optional} contenente l'operatore se trovato e attivo, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Operatore> findById(Integer id) throws DatabaseException {
        String user = SessionManager.getInstance().getUtenteCorrente() != null
                ? SessionManager.getInstance().getUtenteCorrente().getUsername() : "anonymous";
        log.info("OperatoreDAOImpl.findById invoked by {} for id={}", user, id);
        return queryOne("SELECT * FROM operatori WHERE id=? AND COALESCE(attivo,1)=1", id);
    }
    /**
     * Restituisce tutti gli operatori attivi presenti nel database, registrando nel log l'utente che ha effettuato la richiesta.
     *
     * @return lista di tutti gli operatori con flag {@code attivo=1}
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Operatore> findAll() throws DatabaseException {
        String user = SessionManager.getInstance().getUtenteCorrente() != null
                ? SessionManager.getInstance().getUtenteCorrente().getUsername() : "anonymous";
        log.info("OperatoreDAOImpl.findAll invoked by {}", user);
        return query("SELECT * FROM operatori WHERE COALESCE(attivo,1)=1");
    }
    /**
     * Persiste un nuovo operatore nel database, generando automaticamente codice fiscale e matricola se assenti.
     * Garantisce l'unicità della matricola verificando eventuali duplicati prima dell'inserimento.
     *
     * @param o operatore da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override public void save(Operatore o) throws DatabaseException {
        String cf = o.getCodiceFiscale();
        if (cf == null || cf.isBlank()) {
            cf = "AUTO" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
            o.setCodiceFiscale(cf);
        }
        String matricola = o.getMatricola();
        if (matricola == null || matricola.isBlank()) {
            matricola = "MAT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        while (queryOne("SELECT * FROM operatori WHERE matricola=?", matricola).isPresent()) {
            matricola = matricola + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        }
        o.setMatricola(matricola);
        LocalDate assunzione = o.getDataAssunzione() == null ? LocalDate.now() : o.getDataAssunzione();
        if (o.getDataAssunzione() == null) {
            o.setDataAssunzione(assunzione);
        }
        execute("INSERT INTO operatori(nome,cognome,codice_fiscale,data_nascita,email,telefono,matricola,id_reparto,tipo_contratto,data_assunzione) VALUES(?,?,?,?,?,?,?,?,?,?)",
                o.getNome(), o.getCognome(), o.getCodiceFiscale(), o.getDataNascita(),
                o.getEmail(), o.getTelefono(), o.getMatricola(), o.getIdReparto(),
                o.getTipoContratto() != null ? o.getTipoContratto().name() : null, o.getDataAssunzione());
    }
    /**
     * Aggiorna tutti i campi di un operatore esistente nel database.
     *
     * @param o operatore con i dati aggiornati da persistere
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override public void update(Operatore o) throws DatabaseException {
        execute("UPDATE operatori SET nome=?,cognome=?,codice_fiscale=?,data_nascita=?,email=?,telefono=?,matricola=?,id_reparto=?,tipo_contratto=?,data_assunzione=? WHERE id=?",
                o.getNome(), o.getCognome(), o.getCodiceFiscale(),
                o.getDataNascita() != null ? o.getDataNascita().toString() : null,
                o.getEmail(), o.getTelefono(), o.getMatricola(), o.getIdReparto(),
                o.getTipoContratto() != null ? o.getTipoContratto().name() : null,
                o.getDataAssunzione() != null ? o.getDataAssunzione().toString() : null,
                o.getId());
    }
    /**
     * Esegue il soft-delete dell'operatore e del relativo account utente impostando {@code attivo=0}.
     * Le due operazioni avvengono in una transazione atomica per garantire la consistenza dei dati.
     *
     * @param id identificativo dell'operatore da disattivare
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento o il rollback
     */
    @Override public void delete(Integer id) throws DatabaseException {
        // Soft-delete: mark operator and its user account as inactive (attivo=0)
        Connection conn = getConnection();
        boolean prevAutoCommit = true;
        try {
            prevAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement("UPDATE utenti SET attivo=0 WHERE id_operatore=?")) {
                ps1.setInt(1, id);
                ps1.executeUpdate();
            }
            try (PreparedStatement ps3 = conn.prepareStatement("UPDATE operatori SET attivo=0 WHERE id=?")) {
                ps3.setInt(1, id);
                ps3.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ex) { /* ignore */ }
            throw new DatabaseException("Errore soft-delete operatore: " + e.getMessage(), e);
        } finally {
            try { conn.setAutoCommit(prevAutoCommit); } catch (SQLException ex) { /* ignore */ }
        }
    }
    /**
     * Restituisce tutti gli operatori assegnati a un reparto specifico.
     *
     * @param idReparto identificativo del reparto di cui cercare gli operatori
     * @return lista degli operatori del reparto indicato
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Operatore> findByReparto(int idReparto) throws DatabaseException {
        return query("SELECT * FROM operatori WHERE id_reparto=?", idReparto);
    }
    /**
     * Cerca operatori per codice fiscale esatto.
     *
     * @param cf codice fiscale da ricercare
     * @return lista degli operatori con il codice fiscale indicato
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Operatore> findByCodiceFiscale(String cf) throws DatabaseException {
        return query("SELECT * FROM operatori WHERE codice_fiscale=?", cf);
    }

    /**
     * Cerca un operatore attivo per matricola.
     *
     * @param matricola matricola univoca dell'operatore da cercare
     * @return {@link Optional} contenente l'operatore se trovato e attivo, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public java.util.Optional<Operatore> findByMatricola(String matricola) throws DatabaseException {
        return queryOne("SELECT * FROM operatori WHERE matricola=? AND COALESCE(attivo,1)=1", matricola);
    }
}
