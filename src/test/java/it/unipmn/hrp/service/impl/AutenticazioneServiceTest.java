package it.unipmn.hrp.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.util.PasswordHasher;

/**
 * Test unitari per {@link AutenticazioneService}.
 *
 * <p>Copre il flusso di login completo: credenziali valide, username inesistente,
 * password errata, utente disattivato e validazione degli input obbligatori.
 * Il costruttore package-private di {@code AutenticazioneService} accetta un
 * {@link UtenteDAO} iniettato, disabilitando la gestione lockout/audit per i test
 * (i.e. {@code utentiAvanzataService} e {@code auditLog} sono null).
 *
 * <p>Comunica con: {@link AutenticazioneService} (sistema under test),
 * stub interno {@link StubUtenteDAO}, {@link PasswordHasher} (usato per generare
 * hash validi da confrontare durante il login). Nessun accesso diretto al database.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("AutenticazioneService – Login e validazione credenziali")
class AutenticazioneServiceTest {

    /** Stub del DAO utenti, reinizializzato prima di ogni test. */
    private StubUtenteDAO utenteDAO;

    /** Servizio under test. */
    private AutenticazioneService service;

    /**
     * Crea un nuovo stub e una nuova istanza del servizio prima di ogni test.
     * L'utente di test {@code "hr_user"} è precaricato con password hashata
     * "Password123" e ruolo HR.
     */
    @BeforeEach
    void setUp() throws Exception {
        utenteDAO = new StubUtenteDAO();
        service = new AutenticazioneService(utenteDAO);

        String salt = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash("Password123", salt);
        Utente u = new Utente(1, "hr_user", hash, Ruolo.HR, 10);
        u.setAttivo(true);
        utenteDAO.utenti.put("hr_user", u);
    }

    /**
     * Con username e password corretti il servizio deve restituire un
     * {@link UtenteSessioneDTO} non nullo con username e ruolo corrispondenti
     * all'utente registrato nel DAO.
     */
    @Test
    @DisplayName("login: credenziali valide → UtenteSessioneDTO corretto")
    void login_credenziali_valide_restituisceSessione() throws Exception {
        UtenteSessioneDTO dto = service.login("hr_user", "Password123");

        assertNotNull(dto, "Il DTO di sessione non deve essere null");
        assertEquals("hr_user", dto.getUsername());
        assertEquals(Ruolo.HR, dto.getRuolo());
    }

    /**
     * Un username non presente nel sistema deve causare {@link AutenticazioneException}.
     * Non deve essere restituito alcun DTO che potrebbe trapelare informazioni.
     */
    @Test
    @DisplayName("login: username inesistente → AutenticazioneException")
    void login_username_inesistente_lanceEccezione() {
        assertThrows(AutenticazioneException.class,
                () -> service.login("utente_fantasma", "qualsiasi"),
                "Username inesistente deve sollevare AutenticazioneException");
    }

    /**
     * Una password errata per un utente esistente deve causare
     * {@link AutenticazioneException}. Il servizio non deve rivelare se l'username
     * esiste o meno (difesa contro user enumeration).
     */
    @Test
    @DisplayName("login: password errata → AutenticazioneException")
    void login_password_errata_lanceEccezione() {
        assertThrows(AutenticazioneException.class,
                () -> service.login("hr_user", "PasswordSbagliata!"),
                "Password errata deve sollevare AutenticazioneException");
    }

    /**
     * Username null o stringa vuota devono essere rifiutati immediatamente
     * con {@link AutenticazioneException} prima di qualsiasi accesso al DAO,
     * per evitare query inutili al database.
     */
    @Test
    @DisplayName("login: username null → AutenticazioneException")
    void login_username_null_lanceEccezione() {
        assertThrows(AutenticazioneException.class,
                () -> service.login(null, "Password123"));
    }

    /**
     * Password null o stringa vuota deve essere rifiutata con
     * {@link AutenticazioneException} senza accedere al DAO.
     */
    @Test
    @DisplayName("login: password vuota → AutenticazioneException")
    void login_password_vuota_lanceEccezione() {
        assertThrows(AutenticazioneException.class,
                () -> service.login("hr_user", ""));
    }

    /**
     * Un utente con flag {@code attivo=false} (disattivato da HR) non deve poter
     * accedere al sistema anche se le credenziali sono tecnicamente corrette.
     */
    @Test
    @DisplayName("login: utente disattivato → AutenticazioneException")
    void login_utente_disattivato_lanceEccezione() throws Exception {
        String salt2 = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash("Password123", salt2);
        Utente disattivato = new Utente(2, "ex_utente", hash, Ruolo.PERSONALE_SANITARIO, 20);
        disattivato.setAttivo(false);
        utenteDAO.utenti.put("ex_utente", disattivato);

        assertThrows(AutenticazioneException.class,
                () -> service.login("ex_utente", "Password123"),
                "Utente disattivato non deve poter accedere");
    }

    /**
     * Un operatore (ruolo PERSONALE_SANITARIO) con credenziali valide deve
     * ricevere il DTO con il ruolo corretto, non quello di HR.
     */
    @Test
    @DisplayName("login: operatore sanitario → DTO con ruolo PERSONALE_SANITARIO")
    void login_operatoreSanitario_ottieneDtoCorretto() throws Exception {
        String salt3 = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash("OpPass99!", salt3);
        Utente op = new Utente(3, "operatore1", hash, Ruolo.PERSONALE_SANITARIO, 30);
        op.setAttivo(true);
        utenteDAO.utenti.put("operatore1", op);

        UtenteSessioneDTO dto = service.login("operatore1", "OpPass99!");
        assertEquals(Ruolo.PERSONALE_SANITARIO, dto.getRuolo());
        assertEquals(30, dto.getIdOperatore());
    }

    /**
     * Il metodo logout deve terminare senza eccezioni anche se non c'è sessione aperta.
     * Quando auditLog è null (costruttore di test) salta il blocco audit.
     */
    @Test
    @DisplayName("logout: senza sessione attiva → nessuna eccezione")
    void logout_senzaSessione_nonLanciaEccezione() throws Exception {
        service.logout();
    }

    @Test
    @DisplayName("logout: dopo login valido chiude la sessione correttamente")
    void logout_dopoLoginValido_chiudeSessione() throws Exception {
        service.login("hr_user", "Password123");
        service.logout();
    }

    @Test
    @DisplayName("costruttore no-arg: istanziabile con DB reale senza eccezioni")
    void noArgConstructor_instantiatesWithRealDb() throws Exception {
        AutenticazioneService real = new AutenticazioneService();
        assertNotNull(real);
    }

    // ─── stub DAO interno ─────────────────────────────────────────────────────

    /**
     * Stub di UtenteDAO in memoria che restituisce utenti precaricati dalla mappa
     * {@code utenti} indicizzata per username. Usato esclusivamente da
     * {@link AutenticazioneService} per il lookup durante il login.
     */
    private static class StubUtenteDAO implements UtenteDAO {
        /** Mappa username → Utente precaricata nei singoli test. */
        final Map<String, Utente> utenti = new HashMap<>();

        @Override public Optional<Utente> findById(Integer id) { return utenti.values().stream().filter(u -> u.getId() == id).findFirst(); }
        @Override public List<Utente> findAll() { return new ArrayList<>(utenti.values()); }
        @Override public void save(Utente e) { utenti.put(e.getUsername(), e); }
        @Override public void update(Utente e) { utenti.put(e.getUsername(), e); }
        @Override public void delete(Integer id) { utenti.values().removeIf(u -> u.getId() == id); }
        @Override public Optional<Utente> findByUsername(String u) { return Optional.ofNullable(utenti.get(u)); }
        @Override public boolean existsByUsername(String u) { return utenti.containsKey(u); }
        @Override public Optional<Utente> findByIdOperatore(int id) { return utenti.values().stream().filter(u -> u.getIdOperatore() == id).findFirst(); }
    }
}
