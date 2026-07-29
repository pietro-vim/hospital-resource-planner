package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.GruppoDAO;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.model.AuditLog;
import it.unipmn.hrp.model.Gruppo;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.util.PasswordHasher;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.GestioneUtentiAvanzataService}.
 * Copre creazione account, cambio password, disabilitazione utenti e gestione gruppi.
 * I metodi che accedono direttamente al DB con JDBC nativo sono esclusi in quanto
 * non iniettabili e richiedono test di integrazione separati.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("GestioneUtentiAvanzataService – gestione utenti e gruppi")
class GestioneUtentiAvanzataServiceTest {

    private StubUtenteDAO    utenteDAO;
    private StubOperatoreDAO operatoreDAO;
    private StubGruppoDAO    gruppoDAO;
    private StubAuditLogService auditLog;
    private GestioneUtentiAvanzataService service;

    /**
     * Ricrea tutti gli stub e il servizio prima di ogni test per garantire
     * uno stato iniziale pulito e test completamente indipendenti tra loro.
     */
    @BeforeEach
    void setUp() throws Exception {
        utenteDAO    = new StubUtenteDAO();
        operatoreDAO = new StubOperatoreDAO();
        gruppoDAO    = new StubGruppoDAO();
        auditLog     = new StubAuditLogService();
        service      = new GestioneUtentiAvanzataService(utenteDAO, operatoreDAO, gruppoDAO, auditLog);
    }

    // ─── creaUtente ──────────────────────────────────────────────────────────

    /**
     * Con username non ancora esistente, {@code creaUtente} deve hashare la password
     * e persistere l'utente nel DAO. La password in chiaro non deve essere conservata.
     */
    @Test
    @DisplayName("creaUtente: username nuovo → utente salvato con password hashata")
    void creaUtente_usernameNuovo_salvaNelDAO() throws Exception {
        Utente u = new Utente(0, "nuovo_user", "", Ruolo.HR, 0);

        service.creaUtente(u, "Password1!");

        assertTrue(utenteDAO.utenti.containsKey("nuovo_user"),
                "L'utente deve essere salvato nel DAO");
        assertNotEquals("Password1!", utenteDAO.utenti.get("nuovo_user").getPasswordHash(),
                "La password in chiaro non deve essere memorizzata direttamente");
        assertTrue(auditLog.registrazioni.stream().anyMatch(r -> r.contains("nuovo_user")),
                "L'audit log deve registrare la creazione dell'utente");
    }

    /**
     * Tentare di creare un utente con un username già presente nel sistema deve
     * sollevare {@link IllegalArgumentException} senza effettuare alcun salvataggio.
     */
    @Test
    @DisplayName("creaUtente: username duplicato → IllegalArgumentException")
    void creaUtente_usernameDuplicato_lanceEccezione() {
        utenteDAO.utenti.put("esistente", new Utente(1, "esistente", "h", Ruolo.HR, 0));

        Utente nuovo = new Utente(0, "esistente", "", Ruolo.HR, 0);

        var ex1 = assertThrows(IllegalArgumentException.class,
                () -> service.creaUtente(nuovo, "Pass123!"),
                "Username duplicato deve sollevare IllegalArgumentException");
        assertTrue(ex1.getMessage().contains("esistente"), "Il messaggio deve citare l'username duplicato");
        assertEquals(1, utenteDAO.utenti.size(), "Nessun utente aggiuntivo deve essere salvato");
    }

    /**
     * Se {@code idOperatore > 0} ma l'operatore non esiste nel DAO, la creazione
     * dell'utente deve fallire con {@link IllegalArgumentException} per evitare
     * associazioni inconsistenti tra utenti e operatori.
     */
    @Test
    @DisplayName("creaUtente: operatore associato inesistente → IllegalArgumentException")
    void creaUtente_operatoreInesistente_lanceEccezione() {
        Utente u = new Utente(0, "user_senza_op", "", Ruolo.PERSONALE_SANITARIO, 999);

        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.creaUtente(u, "Pass123!"),
                "Operatore inesistente deve sollevare IllegalArgumentException");
        assertTrue(ex.getMessage().contains("999"), "Il messaggio deve citare l'id dell'operatore mancante");
        assertTrue(utenteDAO.utenti.isEmpty(), "L'utente non deve essere salvato");
    }

    /**
     * Con {@code idOperatore == 0} il controllo di esistenza dell'operatore viene
     * saltato e l'utente deve essere creato correttamente.
     */
    @Test
    @DisplayName("creaUtente: idOperatore=0 → controllo operatore saltato, utente creato")
    void creaUtente_idOperatoreZero_saltaControlloOperatore() throws Exception {
        Utente u = new Utente(0, "admin_user", "", Ruolo.HR, 0);

        service.creaUtente(u, "AdminPass1!");

        assertTrue(utenteDAO.utenti.containsKey("admin_user"));
    }

    // ─── cambiaPassword ──────────────────────────────────────────────────────

    /**
     * Con vecchia password corretta, {@code cambiaPassword} deve aggiornare l'hash
     * nel DAO; il nuovo hash deve essere diverso dal precedente.
     */
    @Test
    @DisplayName("cambiaPassword: vecchia password corretta → hash aggiornato")
    void cambiaPassword_vecchiaPasswordCorretta_aggiornaHash() throws Exception {
        String salt = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash("OldPass1!", salt);
        Utente u = new Utente(5, "user5", hash, Ruolo.HR, 0);
        utenteDAO.utenti.put("user5", u);

        service.cambiaPassword(5, "OldPass1!", "NewPass2@");

        assertNotEquals(hash, utenteDAO.utenti.get("user5").getPasswordHash(),
                "Il nuovo hash deve essere diverso dal precedente");
        assertTrue(PasswordHasher.verifica("NewPass2@", utenteDAO.utenti.get("user5").getPasswordHash()),
                "La nuova password deve risultare verificata con il nuovo hash");
    }

    /**
     * Con vecchia password errata, {@code cambiaPassword} deve rifiutarsi di aggiornare
     * l'hash e sollevare {@link IllegalArgumentException}.
     */
    @Test
    @DisplayName("cambiaPassword: vecchia password errata → IllegalArgumentException")
    void cambiaPassword_vecchiaPasswordErrata_lanceEccezione() throws Exception {
        String salt = PasswordHasher.generaSalt();
        Utente u = new Utente(6, "user6", PasswordHasher.hash("Correct!", salt), Ruolo.HR, 0);
        utenteDAO.utenti.put("user6", u);

        var ex1 = assertThrows(IllegalArgumentException.class,
                () -> service.cambiaPassword(6, "Sbagliata!", "NuovaPass1!"),
                "Password errata deve sollevare IllegalArgumentException");
        assertTrue(ex1.getMessage() != null, "Il messaggio dell'eccezione non deve essere null");
    }

    /**
     * Tentare di cambiare la password di un utente inesistente deve sollevare
     * {@link IllegalArgumentException}.
     */
    @Test
    @DisplayName("cambiaPassword: utente inesistente → IllegalArgumentException")
    void cambiaPassword_utenteInesistente_lanceEccezione() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiaPassword(999, "Old", "New"),
                "Utente inesistente deve sollevare IllegalArgumentException");
        assertTrue(ex.getMessage().contains("999"), "Il messaggio deve citare l'id utente inesistente");
    }

    // ─── disabilitaUtente ────────────────────────────────────────────────────

    /**
     * {@code disabilitaUtente} deve impostare il flag {@code attivo=false} sull'utente
     * e registrare l'operazione nell'audit log.
     */
    @Test
    @DisplayName("disabilitaUtente: utente attivo → flaggato come non attivo")
    void disabilitaUtente_impostaAttivoFalse() throws Exception {
        Utente u = new Utente(10, "user10", "h", Ruolo.PERSONALE_SANITARIO, 0);
        u.setAttivo(true);
        utenteDAO.utenti.put("user10", u);

        service.disabilitaUtente(10);

        assertFalse(utenteDAO.utenti.get("user10").isAttivo(),
                "L'utente deve risultare non attivo dopo la disabilitazione");
        assertTrue(auditLog.registrazioni.stream().anyMatch(r -> r.contains("disabilitato")),
                "L'audit log deve registrare la disabilitazione");
    }

    /**
     * Tentare di disabilitare un utente inesistente deve sollevare
     * {@link IllegalArgumentException}.
     */
    @Test
    @DisplayName("disabilitaUtente: utente inesistente → IllegalArgumentException")
    void disabilitaUtente_utenteInesistente_lanceEccezione() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.disabilitaUtente(999),
                "Utente inesistente deve sollevare IllegalArgumentException");
        assertTrue(ex.getMessage().contains("999"), "Il messaggio deve citare l'id utente inesistente");
    }

    // ─── getTuttiGliUtenti ───────────────────────────────────────────────────

    /**
     * {@code getTuttiGliUtenti} deve restituire tutti gli utenti presenti nel DAO
     * senza filtrare né trasformare.
     */
    @Test
    @DisplayName("getTuttiGliUtenti: delega a UtenteDAO.findAll()")
    void getTuttiGliUtenti_restituisceListaCompleta() throws Exception {
        utenteDAO.utenti.put("u1", new Utente(1, "u1", "h", Ruolo.HR, 0));
        utenteDAO.utenti.put("u2", new Utente(2, "u2", "h", Ruolo.PERSONALE_SANITARIO, 0));

        List<Utente> lista = service.getTuttiGliUtenti();

        assertEquals(2, lista.size(), "Devono essere restituiti tutti gli utenti dello stub");
    }

    // ─── gestione gruppi ─────────────────────────────────────────────────────

    /**
     * {@code creaGruppo} deve salvare il gruppo nel DAO e registrare la creazione
     * nell'audit log.
     */
    @Test
    @DisplayName("creaGruppo: nuovo gruppo → salvato nel DAO e auditato")
    void creaGruppo_salvaNelDAO() throws Exception {
        Gruppo g = new Gruppo("Team Cardiologia", Ruolo.PERSONALE_SANITARIO);
        g.setId(1);

        service.creaGruppo(g);

        assertTrue(gruppoDAO.gruppi.containsKey(1), "Il gruppo deve essere salvato nello stub");
        assertTrue(auditLog.registrazioni.stream().anyMatch(r -> r.contains("Team Cardiologia")),
                "L'audit log deve registrare il nome del gruppo creato");
    }

    /**
     * {@code eliminaGruppo} deve rimuovere il gruppo dal DAO e registrare
     * l'operazione nell'audit log.
     */
    @Test
    @DisplayName("eliminaGruppo: gruppo esistente → rimosso dal DAO e auditato")
    void eliminaGruppo_rimoveDalDAO() throws Exception {
        Gruppo g = new Gruppo("Team PS", Ruolo.PERSONALE_SANITARIO);
        g.setId(7);
        gruppoDAO.gruppi.put(7, g);

        service.eliminaGruppo(7);

        assertFalse(gruppoDAO.gruppi.containsKey(7), "Il gruppo deve essere rimosso dallo stub");
        assertTrue(auditLog.registrazioni.stream().anyMatch(r -> r.contains("eliminato")),
                "L'audit log deve registrare l'eliminazione");
    }

    /**
     * {@code aggiungiUtenteAGruppo} deve delegare al DAO tracciando la coppia
     * (idGruppo, idUtente) aggiunta.
     */
    @Test
    @DisplayName("aggiungiUtenteAGruppo: delega al GruppoDAO")
    void aggiungiUtenteAGruppo_delegaAlDAO() throws Exception {
        service.aggiungiUtenteAGruppo(3, 9);

        assertTrue(gruppoDAO.aggiunte.stream().anyMatch(p -> p[0] == 9 && p[1] == 3),
                "Lo stub deve registrare l'aggiunta (idGruppo=9, idUtente=3)");
    }

    /**
     * {@code rimuoviUtenteDaGruppo} deve delegare al DAO tracciando la coppia
     * (idGruppo, idUtente) rimossa.
     */
    @Test
    @DisplayName("rimuoviUtenteDaGruppo: delega al GruppoDAO")
    void rimuoviUtenteDaGruppo_delegaAlDAO() throws Exception {
        service.rimuoviUtenteDaGruppo(5, 11);

        assertTrue(gruppoDAO.rimozioni.stream().anyMatch(p -> p[0] == 11 && p[1] == 5),
                "Lo stub deve registrare la rimozione (idGruppo=11, idUtente=5)");
    }

    /**
     * {@code getTuttiGruppi} deve restituire tutti i gruppi presenti nel DAO.
     */
    @Test
    @DisplayName("getTuttiGruppi: delega a GruppoDAO.findAll()")
    void getTuttiGruppi_restituisceListaCompleta() throws Exception {
        gruppoDAO.gruppi.put(1, new Gruppo("G1", Ruolo.HR));
        gruppoDAO.gruppi.put(2, new Gruppo("G2", Ruolo.PERSONALE_SANITARIO));

        List<Gruppo> lista = service.getTuttiGruppi();

        assertEquals(2, lista.size(), "Devono essere restituiti tutti i gruppi dello stub");
    }

    /**
     * {@code getGruppiUtente} deve delegare al DAO restituendo i gruppi
     * a cui l'utente specificato appartiene.
     */
    @Test
    @DisplayName("getGruppiUtente: delega a GruppoDAO.findGruppiUtente()")
    void getGruppiUtente_delegaAlDAO() throws Exception {
        Gruppo g = new Gruppo("GruppoTest", Ruolo.HR);
        g.setId(3);
        gruppoDAO.gruppiPerUtente.put(8, List.of(g));

        List<Gruppo> lista = service.getGruppiUtente(8);

        assertEquals(1, lista.size(), "Deve essere restituito il gruppo preconfigurato per utente 8");
        assertEquals("GruppoTest", lista.get(0).getNome());
    }

    // ─── integrazione DB (registraTentativoFallito / isInLockout / sblocca / resetPassword / riabilitaUtente) ──

    @Test
    @DisplayName("registraTentativoFallito: username inesistente → nessuna eccezione")
    void registraTentativoFallito_usernameInesistente_nonLanciaEccezione() {
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> service.registraTentativoFallito("__utente_test_inesistente_hrp__"));
    }

    @Test
    @DisplayName("isInLockout: username inesistente → false")
    void isInLockout_usernameInesistente_returnFalse() throws Exception {
        assertFalse(service.isInLockout("__utente_test_inesistente_hrp__"));
    }

    @Test
    @DisplayName("sblocca: id inesistente → nessuna eccezione, audit loggato")
    void sblocca_idInesistente_nonLanciaEccezione() {
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> service.sblocca(-9999));
        assertFalse(auditLog.registrazioni.isEmpty(), "Deve essere registrato l'audit log");
    }

    @Test
    @DisplayName("riabilitaUtente: utente presente → attivo=true, audit loggato")
    void riabilitaUtente_utentePresenteNelDAO_impostaAttivoTrue() throws Exception {
        Utente u = new Utente(-9998, "__test_riabilita__", "", Ruolo.HR, 0);
        u.setAttivo(false);
        utenteDAO.utenti.put(u.getUsername(), u);

        service.riabilitaUtente(-9998);

        assertTrue(utenteDAO.utenti.get("__test_riabilita__").isAttivo(), "L'utente deve risultare attivo");
        assertFalse(auditLog.registrazioni.isEmpty(), "Deve essere registrato l'audit log");
    }

    @Test
    @DisplayName("riabilitaUtente: utente assente → IllegalArgumentException")
    void riabilitaUtente_utenteAssente_lanceEccezione() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> service.riabilitaUtente(-9997));
    }

    @Test
    @DisplayName("resetPassword: utente presente → password aggiornata, audit loggato")
    void resetPassword_utentePresenteNelDAO_aggiornaPassword() throws Exception {
        Utente u = new Utente(-9996, "__test_reset__", "vecchio_hash", Ruolo.HR, 0);
        utenteDAO.utenti.put(u.getUsername(), u);

        service.resetPassword(-9996, "NuovaPass1!");

        Utente aggiornato = utenteDAO.utenti.get("__test_reset__");
        assertNotEquals("vecchio_hash", aggiornato.getPasswordHash(), "Il hash deve essere cambiato");
        assertFalse(auditLog.registrazioni.isEmpty(), "Deve essere registrato l'audit log");
    }

    @Test
    @DisplayName("resetPassword: utente assente → IllegalArgumentException")
    void resetPassword_utenteAssente_lanceEccezione() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> service.resetPassword(-9995, "Pass1!"));
    }

    // ─── stub DAO interni ────────────────────────────────────────────────────

    /**
     * Stub di UtenteDAO in-memory indicizzato per username (chiave naturale).
     * Supporta lookup per id e per username. Comunica con
     * {@link GestioneUtentiAvanzataService} per la gestione degli account utente.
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

    /**
     * Stub di OperatoreDAO in-memory indicizzato per id. Usato per validare
     * che l'operatore associato a un nuovo utente esista prima della creazione.
     */
    private static class StubOperatoreDAO implements OperatoreDAO {
        final Map<Integer, Operatore> operatori = new HashMap<>();

        @Override public Optional<Operatore> findById(Integer id) { return Optional.ofNullable(operatori.get(id)); }
        @Override public List<Operatore> findAll() { return new ArrayList<>(operatori.values()); }
        @Override public void save(Operatore e) { operatori.put(e.getId(), e); }
        @Override public void update(Operatore e) { operatori.put(e.getId(), e); }
        @Override public void delete(Integer id) { operatori.remove(id); }
        @Override public List<Operatore> findByReparto(int idR) { return operatori.values().stream().filter(o -> o.getIdReparto() == idR).toList(); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) { return operatori.values().stream().filter(o -> cf.equals(o.getCodiceFiscale())).toList(); }
        @Override public Optional<Operatore> findByMatricola(String matricola) { return operatori.values().stream().filter(o -> matricola.equals(o.getMatricola())).findFirst(); }
    }

    /**
     * Stub di GruppoDAO in-memory che traccia operazioni di aggiunta e rimozione
     * utenti. Comunica con {@link GestioneUtentiAvanzataService} per la gestione
     * dei gruppi di lavoro.
     */
    private static class StubGruppoDAO implements GruppoDAO {
        final Map<Integer, Gruppo> gruppi = new HashMap<>();
        /** Coppie [idUtente, idGruppo] aggiunte tramite aggiungiUtente. */
        final List<int[]> aggiunte  = new ArrayList<>();
        /** Coppie [idUtente, idGruppo] rimosse tramite rimuoviUtente. */
        final List<int[]> rimozioni = new ArrayList<>();
        final Map<Integer, List<Gruppo>> gruppiPerUtente = new HashMap<>();

        @Override public void save(Gruppo g) { gruppi.put(g.getId(), g); }
        @Override public Optional<Gruppo> findById(int id) { return Optional.ofNullable(gruppi.get(id)); }
        @Override public List<Gruppo> findAll() { return new ArrayList<>(gruppi.values()); }
        @Override public void delete(int id) { gruppi.remove(id); }
        @Override public void aggiungiUtente(int idGruppo, int idUtente) { aggiunte.add(new int[]{idGruppo, idUtente}); }
        @Override public void rimuoviUtente(int idGruppo, int idUtente) { rimozioni.add(new int[]{idGruppo, idUtente}); }
        @Override public List<Integer> findUtentiGruppo(int idGruppo) { return List.of(); }
        @Override public List<Gruppo> findGruppiUtente(int idUtente) { return gruppiPerUtente.getOrDefault(idUtente, List.of()); }
    }

    /**
     * Stub di IAuditLogService che raccoglie le descrizioni di tutte le registrazioni
     * eseguite, consentendo ai test di verificare che determinate operazioni siano
     * state correttamente auditate senza connettere al DB.
     */
    private static class StubAuditLogService implements IAuditLogService {
        /** Descrizioni delle registrazioni ricevute. */
        final List<String> registrazioni = new ArrayList<>();

        @Override public void registra(TipoAuditLog t, String e, Integer id, String desc) { registrazioni.add(desc != null ? desc : ""); }
        @Override public void registra(TipoAuditLog t, String e, Integer id, String desc, String v, String n) { registrazioni.add(desc != null ? desc : ""); }
        @Override public List<AuditLog> getUltime(int n) { return List.of(); }
        @Override public List<AuditLog> getByEntita(String e, int id) { return List.of(); }
        @Override public List<AuditLog> getByPeriodo(LocalDate d, LocalDate a) { return List.of(); }
        @Override public List<AuditLog> getByUtente(String u) { return List.of(); }
    }
}
