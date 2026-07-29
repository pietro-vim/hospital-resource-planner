package it.unipmn.hrp;

import java.sql.Connection;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Utility minimale che verifica l'inizializzazione del database SQLite ottenendo una connessione
 * tramite {@link it.unipmn.hrp.util.DatabaseConnection}. La uso nei test di integrazione per
 * assicurarmi che lo schema sia creato prima di eseguire le suite DAO.
 *
 * @author Pietro Mezzatesta
 */
public class SimpleDbInit {
    /**
     * Tenta di aprire la connessione al database e stampa l'esito in console.
     * @param args argomenti della riga di comando (non utilizzati)
     */
    public static void main(String[] args) throws Exception {
        try (Connection c = DatabaseConnection.getConnection()) {
            System.out.println("DB connection OK: " + (c != null && !c.isClosed()));
        } catch (DatabaseException e) {
            System.err.println("DB init failed: " + e.getMessage());
            throw e;
        }
    }
}
