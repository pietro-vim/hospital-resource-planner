package it.unipmn.hrp.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link OperatoreSkill}, che rappresenta l'associazione
 * tra un operatore sanitario e una competenza acquisita, con la relativa data di acquisizione e scadenza.
 * Testa costruttori, getter/setter e la logica di {@code isScaduta()} tramite unit test puri.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("OperatoreSkill – costruttori, getter/setter e isScaduta()")
class OperatoreSkillTest {

    /**
     * Verifica che il costruttore con idOperatore, idSkill e data di acquisizione imposti
     * correttamente i campi e lasci la scadenza a null.
     */
    @Test
    @DisplayName("costruttore (idOp, idSkill, dataAcquisizione) → campi corretti")
    void costruttore_campiCorretti() {
        LocalDate acq = LocalDate.of(2022, 5, 10);
        OperatoreSkill os = new OperatoreSkill(1, 10, acq);

        assertEquals(1, os.getIdOperatore());
        assertEquals(10, os.getIdSkill());
        assertEquals(acq, os.getDataAcquisizione());
        assertNull(os.getScadenza(), "La scadenza non impostata deve essere null");
    }

    /**
     * Verifica che il costruttore no-arg lasci tutti i campi ai valori di default (zero e null).
     */
    @Test
    @DisplayName("costruttore no-arg → valori default a 0/null")
    void costruttoreNoArg_valoriDefault() {
        OperatoreSkill os = new OperatoreSkill();
        assertEquals(0, os.getIdOperatore());
        assertEquals(0, os.getIdSkill());
        assertNull(os.getDataAcquisizione());
        assertNull(os.getScadenza());
        assertNull(os.getNomeSkill());
    }

    /**
     * Verifica che i setter aggiornino correttamente tutti i campi e che i getter restituiscano
     * i valori impostati.
     */
    @Test
    @DisplayName("setter e getter → valori aggiornati correttamente")
    void setterGetter_valoriAggiornati() {
        OperatoreSkill os = new OperatoreSkill();
        os.setIdOperatore(5);
        os.setIdSkill(20);
        os.setNomeSkill("BLS");
        os.setDataAcquisizione(LocalDate.of(2021, 1, 1));
        os.setScadenza(LocalDate.of(2023, 1, 1));

        assertEquals(5, os.getIdOperatore());
        assertEquals(20, os.getIdSkill());
        assertEquals("BLS", os.getNomeSkill());
        assertEquals(LocalDate.of(2021, 1, 1), os.getDataAcquisizione());
        assertEquals(LocalDate.of(2023, 1, 1), os.getScadenza());
    }

    // ─── isScaduta ────────────────────────────────────────────────────────────

    /**
     * Verifica che {@code isScaduta()} restituisca true quando la data di scadenza è già trascorsa.
     */
    @Test
    @DisplayName("isScaduta: scadenza passata → true")
    void isScaduta_scadenzaPassata_true() {
        OperatoreSkill os = new OperatoreSkill(1, 1, LocalDate.now().minusYears(3));
        os.setScadenza(LocalDate.now().minusDays(1));
        assertTrue(os.isScaduta());
    }

    /**
     * Verifica che {@code isScaduta()} restituisca false quando la data di scadenza è nel futuro.
     */
    @Test
    @DisplayName("isScaduta: scadenza futura → false")
    void isScaduta_scadenzaFutura_false() {
        OperatoreSkill os = new OperatoreSkill(1, 1, LocalDate.now().minusYears(1));
        os.setScadenza(LocalDate.now().plusYears(1));
        assertFalse(os.isScaduta());
    }

    /**
     * Verifica che {@code isScaduta()} restituisca false quando la scadenza non è stata impostata (null),
     * ovvero la competenza non ha una data di scadenza.
     */
    @Test
    @DisplayName("isScaduta: scadenza null (senza scadenza) → false")
    void isScaduta_scadenzaNull_false() {
        OperatoreSkill os = new OperatoreSkill(1, 1, LocalDate.now().minusYears(1));
        // scadenza non impostata = null
        assertFalse(os.isScaduta(), "Skill senza scadenza non deve risultare scaduta");
    }
}
