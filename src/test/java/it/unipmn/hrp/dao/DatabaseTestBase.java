package it.unipmn.hrp.dao;

import java.sql.Connection;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Classe base astratta per i test che richiedono accesso al database SQLite.
 * Si occupa di garantire che lo schema sia presente prima di ogni test e di pulire
 * le tabelle più usate tra un test e l'altro per mantenere l'isolamento dei casi di test.
 *
 * @author Ossama Boulakhdar
 */
public abstract class DatabaseTestBase {

    @BeforeEach
    public void beforeEach() throws Exception {
        Connection c = DatabaseConnection.getConnection();
        try (Statement s = c.createStatement()) {
            // pulisce alcune tabelle frequentemente usate per mantenere l'isolamento tra i test
            s.execute("DELETE FROM utenti");
            s.execute("DELETE FROM notifiche");
        }
    }

    @AfterEach
    public void afterEach() throws Exception {
        // assicura che la connessione sia chiusa tra un test e l'altro
        try { DatabaseConnection.chiudiConnessione(); } catch (Exception ignored) {}
    }
}
