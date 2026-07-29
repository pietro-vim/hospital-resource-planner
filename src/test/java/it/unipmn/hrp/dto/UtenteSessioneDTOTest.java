package it.unipmn.hrp.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.UtenteSessioneDTO}.
 * Verifica costruttore, getter, setter e il metodo {@code getNomeVisualizzato()} con vari casi.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("UtenteSessioneDTO – costruttore, getter/setter e getNomeVisualizzato()")
class UtenteSessioneDTOTest {

    @Test
    @DisplayName("costruttore → id, username, ruolo, idOperatore correttamente impostati")
    void costruttore_campiCorretti() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(1, "m.rossi", Ruolo.PERSONALE_SANITARIO, 42);
        assertEquals(1, dto.getId());
        assertEquals("m.rossi", dto.getUsername());
        assertEquals(Ruolo.PERSONALE_SANITARIO, dto.getRuolo());
        assertEquals(42, dto.getIdOperatore());
        assertNull(dto.getNome(), "nome deve essere null subito dopo la costruzione");
        assertNull(dto.getCognome(), "cognome deve essere null subito dopo la costruzione");
    }

    @Test
    @DisplayName("setNome/setCognome → getNomeVisualizzato ritorna 'Nome Cognome'")
    void getNomeVisualizzato_nomeECognomeImpostati_nomeCompleto() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(2, "a.verdi", Ruolo.CAPO_REPARTO, 7);
        dto.setNome("Anna");
        dto.setCognome("Verdi");
        assertEquals("Anna Verdi", dto.getNomeVisualizzato());
    }

    @Test
    @DisplayName("getNomeVisualizzato: solo nome → restituisce solo il nome")
    void getNomeVisualizzato_soloNome_soloNome() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(3, "hr_admin", Ruolo.HR, 0);
        dto.setNome("Admin");
        assertEquals("Admin", dto.getNomeVisualizzato());
    }

    @Test
    @DisplayName("getNomeVisualizzato: nome e cognome null → restituisce username")
    void getNomeVisualizzato_nomeNull_username() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(4, "fallback_user", Ruolo.HR, 0);
        assertEquals("fallback_user", dto.getNomeVisualizzato());
    }

    @Test
    @DisplayName("getNomeVisualizzato: nome blank → restituisce username")
    void getNomeVisualizzato_nomeBlank_username() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(5, "utente5", Ruolo.PERSONALE_SANITARIO, 5);
        dto.setNome("   ");
        assertEquals("utente5", dto.getNomeVisualizzato());
    }

    @Test
    @DisplayName("setter ruolo e username → aggiornati correttamente")
    void setterRuoloUsername_aggiornati() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(6, "old_user", Ruolo.HR, 0);
        dto.setUsername("new_user");
        dto.setRuolo(Ruolo.CAPO_REPARTO);
        assertEquals("new_user", dto.getUsername());
        assertEquals(Ruolo.CAPO_REPARTO, dto.getRuolo());
    }

    @Test
    @DisplayName("idOperatore 0 → utente senza operatore associato (es. HR puro)")
    void idOperatoreZero_utenteHRSenzaOperatore() {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(7, "hr_pure", Ruolo.HR, 0);
        assertEquals(0, dto.getIdOperatore());
    }
}
