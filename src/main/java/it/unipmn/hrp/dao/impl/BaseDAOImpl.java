package it.unipmn.hrp.dao.impl;

import it.unipmn.hrp.dao.GenericDAO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Classe base astratta che fornisce i metodi helper JDBC comuni a tutte le implementazioni DAO.
 * Implemento {@link GenericDAO} gestendo la connessione SQLite tramite {@link DatabaseConnection}
 * e offrendo i metodi {@code query()}, {@code queryOne()} ed {@code execute()} alle sottoclassi
 * per semplificare l'esecuzione di query parametrizzate senza duplicare il codice di gestione
 * dei PreparedStatement. Questa classe esiste come fondamento architetturale del livello DAO,
 * evitando la ripetizione della logica JDBC in ogni singola implementazione concreta.
 *
 * @param <T> tipo dell'entità gestita dalla sottoclasse
 * @param <ID> tipo della chiave primaria
 *
 * @author Ossama Boulakhdar
 */
public abstract class BaseDAOImpl<T, ID> implements GenericDAO<T, ID> {

    /**
     * Restituisce la connessione attiva al database SQLite tramite il gestore centralizzato.
     *
     * @return connessione JDBC al database
     * @throws DatabaseException se non è possibile ottenere la connessione
     */
    protected Connection getConnection() throws DatabaseException {
        return DatabaseConnection.getConnection();
    }

    /**
     * Metodo astratto che le sottoclassi devono implementare per convertire una riga del ResultSet nel modello.
     *
     * @param rs cursore JDBC posizionato sulla riga corrente
     * @return istanza del modello popolata con i dati della riga
     * @throws SQLException se si verifica un errore durante la lettura delle colonne
     */
    protected abstract T mapRow(ResultSet rs) throws SQLException;

    /**
     * Esegue una query SQL parametrizzata e restituisce la lista di entità mappate.
     *
     * @param sql istruzione SQL con segnaposto {@code ?}
     * @param params valori da legare ai segnaposto nell'ordine in cui compaiono
     * @return lista di entità risultanti dalla query
     * @throws DatabaseException se si verifica un errore durante l'esecuzione o il mapping
     */
    protected List<T> query(String sql, Object... params) throws DatabaseException {
        List<T> lista = new ArrayList<>();
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Errore query: " + sql, e);
        } catch (RuntimeException e) {
            throw new DatabaseException("Errore mapping riga: " + e.getMessage(), e);
        }
        return lista;
    }

    /**
     * Esegue una query SQL parametrizzata e restituisce la prima entità trovata, se presente.
     *
     * @param sql istruzione SQL con segnaposto {@code ?}
     * @param params valori da legare ai segnaposto
     * @return Optional con la prima entità trovata, o vuoto se il ResultSet è vuoto
     * @throws DatabaseException se si verifica un errore durante l'esecuzione
     */
    protected Optional<T> queryOne(String sql, Object... params) throws DatabaseException {
        List<T> lista = query(sql, params);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    /**
     * Esegue un'istruzione SQL di modifica (INSERT, UPDATE, DELETE) con i parametri forniti.
     *
     * @param sql istruzione SQL con segnaposto {@code ?}
     * @param params valori da legare ai segnaposto
     * @throws DatabaseException se si verifica un errore durante l'esecuzione
     */
    protected void execute(String sql, Object... params) throws DatabaseException {
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            setParams(ps, params);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore esecuzione: " + sql, e);
        }
    }

    /**
     * Lega i valori dell'array params ai segnaposto del PreparedStatement nell'ordine posizionale.
     *
     * @param ps PreparedStatement su cui impostare i parametri
     * @param params array di valori da assegnare in ordine
     * @throws SQLException se si verifica un errore durante l'impostazione dei parametri
     */
    private void setParams(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }
}
