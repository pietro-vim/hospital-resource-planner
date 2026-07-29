package it.unipmn.hrp.dao.impl;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoPermesso;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.model.RichiestaScambio;

/**
 * Implementazione del DAO per la gestione delle richieste degli operatori nel sistema HRP.
 * Gestisco la tabella polimorfca {@code richieste} che contiene ferie, permessi e scambi turno
 * utilizzando il campo discriminante {@code tipo} per istanziare la sottoclasse corretta.
 * Fornisco anche metodi specializzati per il conteggio dei giorni di ferie approvati e
 * la verifica di sovrapposizioni tra richieste di colleghi dello stesso reparto.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestaDAOImpl extends BaseDAOImpl<Richiesta, Integer> implements RichiestaDAO {

    /**
     * Converte una riga del {@link ResultSet} nell'istanza concreta di {@link Richiesta} appropriata.
     * Distinguo tra {@code FERIE}, {@code PERMESSO} e {@code SCAMBIO} in base al campo {@code tipo}.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza della sottoclasse di {@link Richiesta} corrispondente al tipo
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Richiesta mapRow(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        int id = rs.getInt("id");
        int idOp = rs.getInt("id_operatore");
        LocalDate dataReq = LocalDate.parse(rs.getString("data_richiesta"));
        StatoRichiesta stato = StatoRichiesta.valueOf(rs.getString("stato"));
        String note = rs.getString("note");
        if ("FERIE".equals(tipo)) {
            String inizio = rs.getString("data_inizio");
            String fine = rs.getString("data_fine");
            RichiestaFerie r = new RichiestaFerie(id, idOp, dataReq, stato, note,
                inizio != null ? LocalDate.parse(inizio) : null,
                fine != null ? LocalDate.parse(fine) : null);
            return r;
        } else if ("PERMESSO".equals(tipo)) {
            String rawTipoPermesso = rs.getString("tipo_permesso");
            TipoPermesso tipoPermesso;
            try {
                tipoPermesso = TipoPermesso.valueOf(rawTipoPermesso != null ? rawTipoPermesso : "PERMESSO_ORE");
            } catch (IllegalArgumentException e) {
                tipoPermesso = TipoPermesso.PERMESSO_ORE;
            }
            String dataPerm = rs.getString("data_permesso");
            return new RichiestaPermesso(id, idOp, dataReq, stato, note,
                dataPerm != null ? LocalDate.parse(dataPerm) : null,
                tipoPermesso,
                rs.getInt("ore_permesso"));
        } else {
            RichiestaScambio richiesta = new RichiestaScambio(id, idOp, dataReq, stato, note,
                rs.getInt("id_turno_proponente"), rs.getInt("id_turno_desiderato"),
                rs.getInt("id_op_destinatario"));
            richiesta.setAccettataDestinatario(rs.getBoolean("accettata_destinatario"));
            return richiesta;
        }
    }

    /**
     * Cerca una richiesta per identificativo univoco.
     *
     * @param id identificativo della richiesta da cercare
     * @return {@link Optional} contenente la richiesta se trovata, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Richiesta> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM richieste WHERE id=?", id);
    }
    /**
     * Restituisce tutte le richieste presenti nel database.
     *
     * @return lista di tutte le richieste
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Richiesta> findAll() throws DatabaseException {
        return query("SELECT * FROM richieste");
    }
    /**
     * Persiste una nuova richiesta nel database, selezionando la query SQL corretta in base al tipo concreto.
     * Supporto i tipi RichiestaFerie, RichiestaPermesso e RichiestaScambio.
     *
     * @param r richiesta da salvare
     * @throws DatabaseException se il tipo di richiesta non è supportato o si verifica un errore durante l'inserimento
     */
    @Override public void save(Richiesta r) throws DatabaseException {
        if (r instanceof RichiestaFerie ferie) {
            execute("INSERT INTO richieste(id_operatore,data_richiesta,stato,note,tipo,data_inizio,data_fine) VALUES(?,?,?,?,?,?,?)",
                ferie.getIdOperatore(), ferie.getDataRichiesta().toString(), ferie.getStato().name(),
                ferie.getNote(), "FERIE", ferie.getDataInizio().toString(), ferie.getDataFine().toString());
            return;
        }
        if (r instanceof RichiestaPermesso permesso) {
            execute("INSERT INTO richieste(id_operatore,data_richiesta,stato,note,tipo,data_permesso,tipo_permesso,ore_permesso) VALUES(?,?,?,?,?,?,?,?)",
                permesso.getIdOperatore(), permesso.getDataRichiesta().toString(), permesso.getStato().name(),
                permesso.getNote(), "PERMESSO", permesso.getData().toString(),
                permesso.getTipoPermesso().name(), permesso.getOrePermesso());
            return;
        }
        if (r instanceof RichiestaScambio scambio) {
            execute("INSERT INTO richieste(id_operatore,data_richiesta,stato,note,tipo,id_turno_proponente,id_turno_desiderato,id_op_destinatario,accettata_destinatario) VALUES(?,?,?,?,?,?,?,?,?)",
                scambio.getIdOperatore(), scambio.getDataRichiesta().toString(), scambio.getStato().name(),
                scambio.getNote(), "SCAMBIO", scambio.getIdTurnoProponente(), scambio.getIdTurnoDesiderato(),
                scambio.getIdOperatoreDesiderato(), scambio.isAccettataDestinatario());
            return;
        }
        throw new DatabaseException("Tipo richiesta non supportato: " + r.getClass().getSimpleName());
    }
    /**
     * Aggiorna lo stato e le note di una richiesta esistente nel database.
     * Per le richieste di scambio aggiorna anche il flag {@code accettata_destinatario}.
     *
     * @param r richiesta con i dati aggiornati da persistere
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override public void update(Richiesta r) throws DatabaseException {
        if (r instanceof RichiestaScambio scambio) {
            execute("UPDATE richieste SET stato=?, note=?, accettata_destinatario=? WHERE id=?",
                scambio.getStato().name(), scambio.getNote(), scambio.isAccettataDestinatario(), scambio.getId());
            return;
        }
        execute("UPDATE richieste SET stato=?, note=? WHERE id=?",
            r.getStato().name(), r.getNote(), r.getId());
    }
    /**
     * Elimina.
     * @param id id
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM richieste WHERE id=?", id);
    }
    /**
     * Cerca e restituisce by operatore.
     * @param idOp id op
     * @return by operatore
     */
    @Override public List<Richiesta> findByOperatore(int idOp) throws DatabaseException {
        return query("SELECT * FROM richieste WHERE id_operatore=?", idOp);
    }
    /**
     * Cerca e restituisce by stato.
     * @param stato stato
     * @return by stato
     */
    @Override public List<Richiesta> findByStato(StatoRichiesta stato) throws DatabaseException {
        return query("SELECT * FROM richieste WHERE stato=?", stato.name());
    }
    /**
     * Cerca e restituisce by reparto in attesa.
     * @param idReparto id reparto
     * @return by reparto in attesa
     */
    @Override public List<Richiesta> findByRepartoInAttesa(int idReparto) throws DatabaseException {
        return query("SELECT r.* FROM richieste r JOIN operatori o ON r.id_operatore=o.id WHERE o.id_reparto=? AND r.stato='IN_ATTESA'", idReparto);
    }

    /**
     * Cerca e restituisce scambi ricevuti in attesa.
     * @param idOperatoreDestinatario id operatore destinatario
     * @return scambi ricevuti in attesa
     */
    @Override
    public List<Richiesta> findScambiRicevutiInAttesa(int idOperatoreDestinatario) throws DatabaseException {
        return query("SELECT * FROM richieste WHERE tipo='SCAMBIO' AND stato='IN_ATTESA' AND id_op_destinatario=?",
                idOperatoreDestinatario);
    }

    /**
     * Somma i giorni di ferie approvate per l'operatore nell'anno indicato.
     * @param idOperatore id operatore
     * @param anno anno solare
     * @return totale giorni approvati
     */
    @Override
    public int countGiorniFerieApprovati(int idOperatore, int anno) throws DatabaseException {
        String sql = "SELECT COALESCE(SUM(CAST(julianday(data_fine) - julianday(data_inizio) + 1 AS INTEGER)), 0) "
                   + "FROM richieste WHERE tipo='FERIE' AND stato='APPROVATA' AND id_operatore=? "
                   + "AND strftime('%Y', data_inizio)=?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setInt(1, idOperatore);
            ps.setString(2, String.valueOf(anno));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Errore conteggio giorni ferie: " + e.getMessage(), e);
        }
    }

    /**
     * Verifica se esiste una richiesta ferie sovrapposta di un collega dello stesso reparto.
     * @param idReparto id reparto
     * @param idOperatoreEscluso operatore da non considerare (il richiedente)
     * @param inizio data inizio richiesta
     * @param fine data fine richiesta
     * @return true se esiste almeno una sovrapposizione
     */
    @Override
    public boolean existsFerieCollegaSovrapposte(int idReparto, int idOperatoreEscluso,
                                                  LocalDate inizio, LocalDate fine) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM richieste r JOIN operatori o ON r.id_operatore = o.id "
                   + "WHERE o.id_reparto=? AND r.id_operatore != ? "
                   + "AND r.tipo='FERIE' AND r.stato IN ('APPROVATA', 'IN_ATTESA') "
                   + "AND r.data_inizio <= ? AND r.data_fine >= ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setInt(1, idReparto);
            ps.setInt(2, idOperatoreEscluso);
            ps.setString(3, fine.toString());
            ps.setString(4, inizio.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Errore verifica sovrapposizione ferie: " + e.getMessage(), e);
        }
    }
}
