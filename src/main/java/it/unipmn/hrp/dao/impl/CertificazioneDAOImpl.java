package it.unipmn.hrp.dao.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.util.SessionManager;

/**
 * Implementazione JDBC dell'interfaccia {@link CertificazioneDAO} per la gestione delle certificazioni.
 * Estendo {@link BaseDAOImpl} e accedo alla tabella {@code certificazioni} per le operazioni CRUD
 * e per le query specializzate di ricerca per operatore e per data di scadenza. Registro ogni
 * accesso tramite SLF4J per tracciare le operazioni eseguite dall'utente corrente in sessione.
 * Questa classe esiste per centralizzare la logica di persistenza delle certificazioni professionali
 * e supportare il monitoraggio delle scadenze nel sistema HRP.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class CertificazioneDAOImpl extends BaseDAOImpl<Certificazione, Integer> implements CertificazioneDAO {

    private static final Logger log = LoggerFactory.getLogger(CertificazioneDAOImpl.class);

    /**
     * Converte una riga del ResultSet in un oggetto {@link Certificazione} mappando tipo, date ed ente.
     *
     * @param rs cursore posizionato sulla riga corrente del ResultSet
     * @return oggetto Certificazione costruito dai dati della riga
     * @throws SQLException se si verifica un errore durante la lettura delle colonne
     */
    @Override
    protected Certificazione mapRow(ResultSet rs) throws SQLException {
        String ds = rs.getString("data_scadenza");
        return new Certificazione(
            rs.getInt("id"),
            rs.getInt("id_operatore"),
            TipoCertificazione.valueOf(rs.getString("tipo")),
            LocalDate.parse(rs.getString("data_rilascio")),
            ds != null ? LocalDate.parse(ds) : null,
            rs.getString("ente")
        );
    }

    /**
     * Cerca una certificazione tramite il suo identificativo, registrando l'accesso nel log.
     *
     * @param id identificativo della certificazione da cercare
     * @return Optional con la certificazione trovata, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public Optional<Certificazione> findById(Integer id) throws DatabaseException {
        String user = SessionManager.getInstance().getUtenteCorrente() != null
                ? SessionManager.getInstance().getUtenteCorrente().getUsername() : "anonymous";
        log.info("CertificazioneDAOImpl.findById invoked by {} for id={}", user, id);
        return queryOne("SELECT * FROM certificazioni WHERE id=?", id);
    }
    /**
     * Restituisce tutte le certificazioni presenti nel database, registrando l'accesso nel log.
     *
     * @return lista di tutte le certificazioni
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public List<Certificazione> findAll() throws DatabaseException {
        String user = SessionManager.getInstance().getUtenteCorrente() != null
                ? SessionManager.getInstance().getUtenteCorrente().getUsername() : "anonymous";
        log.info("CertificazioneDAOImpl.findAll invoked by {}", user);
        return query("SELECT * FROM certificazioni");
    }
    /**
     * Inserisce una nuova certificazione nella tabella certificazioni.
     *
     * @param c l'oggetto Certificazione da persistere
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    @Override public void save(Certificazione c) throws DatabaseException {
        execute("INSERT INTO certificazioni(id_operatore,tipo,data_rilascio,data_scadenza,ente) VALUES(?,?,?,?,?)",
                c.getIdOperatore(), c.getTipo().name(),
                c.getDataRilascio().toString(),
                c.getDataScadenza() != null ? c.getDataScadenza().toString() : null,
                c.getEnte());
    }
    /**
     * Aggiorna i dati di una certificazione esistente nel database.
     *
     * @param c l'oggetto Certificazione con i dati aggiornati
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    @Override public void update(Certificazione c) throws DatabaseException {
        execute("UPDATE certificazioni SET tipo=?,data_rilascio=?,data_scadenza=?,ente=? WHERE id=?",
                c.getTipo().name(), c.getDataRilascio().toString(),
                c.getDataScadenza() != null ? c.getDataScadenza().toString() : null,
                c.getEnte(), c.getId());
    }
    /**
     * Elimina una certificazione dal database tramite il suo identificativo.
     *
     * @param id identificativo della certificazione da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    @Override public void delete(Integer id) throws DatabaseException {
        execute("DELETE FROM certificazioni WHERE id=?", id);
    }

    /**
     * Restituisce tutte le certificazioni associate a un operatore specifico.
     *
     * @param idOp identificativo dell'operatore
     * @return lista di certificazioni dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public List<Certificazione> findByOperatore(int idOp) throws DatabaseException {
        return query("SELECT * FROM certificazioni WHERE id_operatore=?", idOp);
    }
    /**
     * Restituisce tutte le certificazioni la cui data di scadenza è antecedente o uguale alla data limite.
     *
     * @param dataLimite data entro cui filtrare le certificazioni in scadenza
     * @return lista di certificazioni in scadenza
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    @Override public List<Certificazione> findInScadenzaPrima(LocalDate dataLimite) throws DatabaseException {
        return query("SELECT * FROM certificazioni WHERE data_scadenza <= ?", dataLimite.toString());
    }
}
