package it.unipmn.hrp.dao.impl;

import it.unipmn.hrp.dao.NotificaDAO;
import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementazione del DAO per la gestione delle notifiche inviate agli utenti del sistema.
 * Fornisco operazioni di salvataggio, ricerca e marcatura delle notifiche sulla tabella
 * {@code notifiche} del database SQLite.
 * Gestisco i timestamp in formato flessibile supportando sia la forma ISO con "T" sia quella con spazio.
 *
 * @author Ossama Boulakhdar
 */
public class NotificaDAOImpl extends BaseDAOImpl<Notifica, Integer> implements NotificaDAO {

    /**
     * Converte una riga del {@link ResultSet} in un oggetto {@link Notifica}.
     * Gestisco il campo timestamp in formato variabile e lo normalizzo in {@link java.time.LocalDateTime}.
     *
     * @param rs ResultSet posizionato sulla riga da leggere
     * @return istanza di {@link Notifica} popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura del ResultSet
     */
    @Override
    protected Notifica mapRow(ResultSet rs) throws SQLException {
        Notifica n = new Notifica();
        n.setId(rs.getInt("id"));
        n.setIdUtente(rs.getInt("id_utente"));
        n.setTipo(TipoNotifica.valueOf(rs.getString("tipo")));
        n.setTitolo(rs.getString("titolo"));
        n.setMessaggio(rs.getString("messaggio"));
        n.setLetta(rs.getInt("letta") == 1);
        String tsStr = rs.getString("timestamp");
        if (tsStr != null) {
            if (tsStr.contains("T") || tsStr.contains(" ")) {
                n.setTimestamp(LocalDateTime.parse(tsStr.replace(" ", "T")));
            } else {
                n.setTimestamp(LocalDate.parse(tsStr).atStartOfDay());
            }
        } else {
            n.setTimestamp(LocalDateTime.now());
        }
        n.setLinkEntita(rs.getString("link_entita"));
        n.setCanale(CanalNotifica.valueOf(rs.getString("canale")));
        return n;
    }

    /**
     * Persiste una nuova notifica nel database.
     *
     * @param notifica notifica da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override
    public void save(Notifica notifica) throws DatabaseException {
        execute("""
                INSERT INTO notifiche (id_utente, tipo, titolo, messaggio, letta, timestamp,
                                       link_entita, canale)
                VALUES (?,?,?,?,?,?,?,?)
                """,
                notifica.getIdUtente(),
                notifica.getTipo().name(),
                notifica.getTitolo(),
                notifica.getMessaggio(),
                notifica.isLetta() ? 1 : 0,
                notifica.getTimestamp().toString(),
                notifica.getLinkEntita(),
                notifica.getCanale().name());
    }

    /**
     * Restituisce tutte le notifiche di un utente, ordinate dalla più recente.
     *
     * @param idUtente identificativo dell'utente di cui cercare le notifiche
     * @return lista delle notifiche dell'utente in ordine decrescente di timestamp
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<Notifica> findByUtente(int idUtente) throws DatabaseException {
        return query("SELECT * FROM notifiche WHERE id_utente=? ORDER BY timestamp DESC", idUtente);
    }

    /**
     * Restituisce le notifiche non ancora lette di un utente, ordinate dalla più recente.
     *
     * @param idUtente identificativo dell'utente di cui cercare le notifiche non lette
     * @return lista delle notifiche non lette dell'utente in ordine decrescente di timestamp
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public List<Notifica> findNonLetteByUtente(int idUtente) throws DatabaseException {
        return query("SELECT * FROM notifiche WHERE id_utente=? AND letta=0 ORDER BY timestamp DESC", idUtente);
    }

    /**
     * Marca una singola notifica come letta impostando il flag {@code letta=1}.
     *
     * @param idNotifica identificativo della notifica da marcare come letta
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override
    public void segnaLetta(int idNotifica) throws DatabaseException {
        execute("UPDATE notifiche SET letta=1 WHERE id=?", idNotifica);
    }

    /**
     * Marca come lette tutte le notifiche di un utente con un'unica operazione di aggiornamento.
     *
     * @param idUtente identificativo dell'utente di cui marcare tutte le notifiche come lette
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override
    public void segnaLetteTutte(int idUtente) throws DatabaseException {
        execute("UPDATE notifiche SET letta=1 WHERE id_utente=?", idUtente);
    }

    /**
     * Conta il numero di notifiche non lette per un utente.
     *
     * @param idUtente identificativo dell'utente di cui contare le notifiche non lette
     * @return numero di notifiche non ancora lette dall'utente
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override
    public int countNonLette(int idUtente) throws DatabaseException {
        List<Notifica> list = query(
                "SELECT * FROM notifiche WHERE id_utente=? AND letta=0", idUtente);
        return list.size();
    }

    /**
     * Elimina una notifica dal database tramite il suo identificativo.
     *
     * @param idNotifica identificativo della notifica da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override
    public void delete(int idNotifica) throws DatabaseException {
        execute("DELETE FROM notifiche WHERE id=?", idNotifica);
    }

    // GenericDAO stubs
    /**
     * Cerca una notifica per identificativo univoco.
     *
     * @param id identificativo della notifica da cercare
     * @return {@link Optional} contenente la notifica se trovata, vuoto altrimenti
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public Optional<Notifica> findById(Integer id) throws DatabaseException {
        return queryOne("SELECT * FROM notifiche WHERE id=?", id);
    }
    /**
     * Restituisce tutte le notifiche presenti nel database, ordinate dalla più recente.
     *
     * @return lista di tutte le notifiche in ordine decrescente di timestamp
     * @throws DatabaseException se si verifica un errore di accesso al database
     */
    @Override public List<Notifica> findAll() throws DatabaseException {
        return query("SELECT * FROM notifiche ORDER BY timestamp DESC");
    }
    /**
     * Operazione non supportata per l'entità Notifica.
     *
     * @param e notifica da aggiornare
     * @throws UnsupportedOperationException sempre, poiché l'aggiornamento non è supportato
     */
    @Override public void update(Notifica e) throws DatabaseException { throw new UnsupportedOperationException("update non supportato per Notifica"); }
    /**
     * Delega a {@link #delete(int)} dopo il cast del parametro.
     *
     * @param id identificativo della notifica da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     */
    @Override public void delete(Integer id) throws DatabaseException { delete((int) id); }
}
