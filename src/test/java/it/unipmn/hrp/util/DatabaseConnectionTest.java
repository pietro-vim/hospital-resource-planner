package it.unipmn.hrp.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link DatabaseConnection}, che gestisce la connessione
 * al database SQLite dell'applicazione HRP. I test utilizzano il database reale su file per
 * accertarsi che la connessione venga aperta correttamente e che lo schema contenga almeno
 * una tabella. Viene verificata anche la possibilità di chiudere la connessione più volte
 * senza che vengano sollevate eccezioni.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("DatabaseConnection - connessione SQLite")
class DatabaseConnectionTest {

    /**
     * Verifica che {@code getConnection()} restituisca una connessione non nulla e valida,
     * e che lo schema SQLite contenga almeno una tabella.
     */
    @Test
    void getConnection_returnsOpenConnection() throws Exception {
        Connection conn = DatabaseConnection.getConnection();
        assertNotNull(conn);
        assertTrue(conn.isValid(2));
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type='table'")) {
            assertTrue(rs.next(), "Schema should contain at least one table");
        } finally {
            DatabaseConnection.chiudiConnessione();
        }
    }

    /**
     * Verifica che {@code chiudiConnessione()} possa essere invocata più volte consecutive
     * senza lanciare eccezioni, anche dopo che la connessione è già stata chiusa.
     */
    @Test
    void chiudiConnessione_canBeCalledMultipleTimes() throws Exception {
        DatabaseConnection.getConnection();
        DatabaseConnection.chiudiConnessione();
        DatabaseConnection.chiudiConnessione();
    }
}
