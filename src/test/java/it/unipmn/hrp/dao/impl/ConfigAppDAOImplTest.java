package it.unipmn.hrp.dao.impl;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.DatabaseTestBase;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.ConfigApp;
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Test di integrazione per {@link ConfigAppDAOImpl}.
 * Verifica la persistenza delle configurazioni applicative sul database SQLite reale,
 * coprendo lettura, upsert, cancellazione e mappatura del timestamp di ultima modifica.
 * Ogni test ripristina la tabella config_app a uno stato noto prima di eseguire le asserzioni.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("ConfigAppDAOImpl - Configurazione applicativa")
class ConfigAppDAOImplTest extends DatabaseTestBase {

    private final ConfigAppDAOImpl dao = new ConfigAppDAOImpl();

    /** Verifica che getValore restituisca il valore del seed iniziale per la chiave db.path. */
    @Test
    void getValore_shouldReturnSeededValue() throws DatabaseException {
        resetConfigAppTable();
        Optional<String> value = dao.getValore("db.path");

        assertTrue(value.isPresent());
        assertFalse(value.get().isBlank());
    }

    @Test
    void setValore_findByIdAndDelete_shouldPersistUpsertAndRemoveRow() throws Exception {
        resetConfigAppTable();
        String lastTestKey = "unit.test.config." + System.nanoTime();

        dao.setValore(lastTestKey, "v1");
        assertEquals(Optional.of("v1"), dao.getValore(lastTestKey));

        dao.setValore(lastTestKey, "v2");
        assertEquals(Optional.of("v2"), dao.getValore(lastTestKey));

        Optional<ConfigApp> config = dao.findById(lastTestKey);
        assertTrue(config.isPresent());
        assertEquals(lastTestKey, config.get().getChiave());
        assertEquals("v2", config.get().getValore());
        assertNotNull(config.get().getUltimaModifica());

        dao.delete(lastTestKey);
        assertTrue(dao.getValore(lastTestKey).isEmpty());
    }

    @Test
    void saveAndUpdate_shouldDelegateToUpsert() throws Exception {
        resetConfigAppTable();
        String lastTestKey = "unit.test.config.save." + System.nanoTime();

        ConfigApp config = new ConfigApp();
        config.setChiave(lastTestKey);
        config.setValore("first");
        dao.save(config);
        assertEquals(Optional.of("first"), dao.getValore(lastTestKey));

        config.setValore("second");
        dao.update(config);
        assertEquals(Optional.of("second"), dao.getValore(lastTestKey));
        dao.delete(lastTestKey);
    }

    @Test
    void findAll_shouldIncludePersistedRowAndMapTimestamp() throws Exception {
        resetConfigAppTable();
        String lastTestKey = "unit.test.config.all." + System.nanoTime();
        LocalDateTime now = LocalDateTime.now().withNano(0);

        try (Connection connection = DatabaseConnection.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO config_app (chiave, valore, descrizione, ultima_modifica) VALUES ('"
                    + lastTestKey + "', 'present', 'descrizione test', '" + now.toString() + "')");
        }

        List<ConfigApp> all = dao.findAll();
        Optional<ConfigApp> inserted = all.stream().filter(c -> lastTestKey.equals(c.getChiave())).findFirst();

        assertTrue(inserted.isPresent());
        assertEquals("present", inserted.get().getValore());
        assertEquals("descrizione test", inserted.get().getDescrizione());
        assertEquals(now, inserted.get().getUltimaModifica());
        dao.delete(lastTestKey);
    }

    private void resetConfigAppTable() throws DatabaseException {
        try (Connection connection = DatabaseConnection.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM config_app");
            statement.executeUpdate("INSERT INTO config_app (chiave, valore, descrizione) VALUES ('db.path', 'src/main/resources/database/hrp.db', 'Percorso file database')");
        } catch (Exception e) {
            throw new DatabaseException("Impossibile ripristinare la tabella config_app", e);
        }
    }
}