package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;

/**
 * Test della classe {@link Turno}.
 * Verifica costruzione, getter, setter e la logica di business come il calcolo
 * delle ore lavorate in base al tipo di turno, inclusi i casi limite di date storiche e future.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("Turno - Classe Modello Turno")
class TurnoTest {

    private final Turno turno = new Turno();

    /**
     * Verifica che il costruttore predefinito crei un oggetto {@link Turno} non nullo.
     */
    @Test
    @DisplayName("il costruttore predefinito crea un oggetto vuoto")
    void testDefaultConstructor() {
        Turno t = new Turno();

        assertNotNull(t, "Il turno deve essere creato");
    }

    @Test
    @DisplayName("setData e getData funzionano correttamente")
    void testDataProperty() {
        LocalDate date = LocalDate.now();
        turno.setData(date);

        assertEquals(date, turno.getData(), "La data deve essere impostata e restituita");
    }

    @Test
    @DisplayName("setTipo e getTipo funzionano correttamente")
    void testTipoProperty() {
        turno.setTipo(TipoTurno.MATTINO);

        assertEquals(TipoTurno.MATTINO, turno.getTipo(), "Il tipo deve essere impostato e restituito");
    }

    @Test
    @DisplayName("getOreLavorate restituisce le ore configurate per il turno mattutino")
    void testOreProperty() {
        turno.setTipo(TipoTurno.MATTINO);

        assertEquals(7, turno.getOreLavorate(), "Il turno mattutino deve usare le ore predefinite configurate");
    }

    @Test
    @DisplayName("setIdOperatore e getIdOperatore funzionano correttamente")
    void testIdOperatoreProperty() {
        turno.setIdOperatore(42);

        assertEquals(42, turno.getIdOperatore(), "IdOperatore deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setIdReparto e getIdReparto funzionano correttamente")
    void testIdRepartoProperty() {
        turno.setIdReparto(7);

        assertEquals(7, turno.getIdReparto(), "IdReparto deve essere impostato e restituito");
    }

    @Test
    @DisplayName("setId e getId funzionano correttamente")
    void testIdProperty() {
        turno.setId(123);

        assertEquals(123, turno.getId(), "L'Id deve essere impostato e restituito");
    }

    @Test
    @DisplayName("ID negativo viene gestito")
    void testNegativeId() {
        turno.setId(-1);

        assertEquals(-1, turno.getId(), "L'ID negativo deve essere memorizzato");
    }

    @Test
    @DisplayName("tutti i tipi di turno vengono accettati")
    void testAllShiftTypes() {
        for (TipoTurno tipo : TipoTurno.values()) {
            turno.setTipo(tipo);
            assertEquals(tipo, turno.getTipo(), "Deve accettare " + tipo);
        }
    }

    @Test
    @DisplayName("RIPOSO ha zero ore lavorate")
    void testRiposoHours() {
        turno.setTipo(TipoTurno.RIPOSO);

        assertEquals(0, turno.getOreLavorate(), "Il turno di riposo deve avere zero ore");
    }

    @Test
    @DisplayName("le date storiche vengono accettate")
    void testHistoricalDates() {
        LocalDate historical = LocalDate.now().minusYears(5);
        turno.setData(historical);

        assertEquals(historical, turno.getData(), "Le date storiche devono essere accettate");
    }

    @Test
    @DisplayName("le date future vengono accettate")
    void testFutureDates() {
        LocalDate future = LocalDate.now().plusYears(5);
        turno.setData(future);

        assertEquals(future, turno.getData(), "Le date future devono essere accettate");
    }
}
