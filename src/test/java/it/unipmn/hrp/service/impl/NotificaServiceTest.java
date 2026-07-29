package it.unipmn.hrp.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.NotificaDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import it.unipmn.hrp.model.Utente;

/**
 * Test unitari per {@link NotificaService}.
 *
 * <p>Verifica la logica di invio, recupero e gestione delle notifiche in-app.
 * Tutte le dipendenze ({@link NotificaDAO}, {@link UtenteDAO}) sono sostituite con
 * stub in-memory che garantiscono isolamento totale dalla base dati e dalla rete.
 *
 * <p>Copre: invio notifica a singolo utente, fallback sui valori di default per
 * titolo e messaggio vuoti, rifiuto di destinatari inesistenti, invio massivo per
 * ruolo con filtro su utenti attivi, lettura/conteggio/eliminazione.
 *
 * <p>Comunica con: {@link NotificaService} (sistema under test),
 * {@link StubNotificaDAO} e {@link StubUtenteDAO} (isolamento DB).
 *
 * @author Ossama Boulakhdar
 * @author Pietro Mezzatesta
 */
@DisplayName("NotificaService – invio e gestione notifiche")
class NotificaServiceTest {

    private StubNotificaDAO notificaDAO;
    private StubUtenteDAO   utenteDAO;
    private NotificaService service;

    /**
     * Ricrea gli stub e il servizio prima di ogni test per garantire uno stato pulito.
     * L'utente di default (id=1, HR, attivo) è precaricato nello stub utenti.
     */
    @BeforeEach
    void setUp() throws Exception {
        notificaDAO = new StubNotificaDAO();
        utenteDAO   = new StubUtenteDAO();
        service     = new NotificaService(notificaDAO, utenteDAO);

        Utente u = new Utente(1, "hr_user", "hash", Ruolo.HR, 10);
        u.setAttivo(true);
        utenteDAO.utenti.put(1, u);
    }

    /**
     * Con un utente registrato nel DAO, {@code inviaNotifica} deve persistere
     * esattamente una notifica con titolo e messaggio forniti.
     */
    @Test
    @DisplayName("inviaNotifica: destinatario valido → notifica salvata nel DAO")
    void inviaNotifica_destinatarioValido_salvaNelDAO() throws Exception {
        service.inviaNotifica(1, TipoNotifica.SISTEMA, "Titolo test", "Messaggio test");

        assertEquals(1, notificaDAO.salvate.size(), "Deve essere salvata esattamente una notifica");
        assertEquals("Titolo test", notificaDAO.salvate.get(0).getTitolo());
        assertEquals("Messaggio test", notificaDAO.salvate.get(0).getMessaggio());
    }

    /**
     * Un id utente non presente nel DAO deve causare {@link DatabaseException}
     * prima di qualsiasi tentativo di persistenza, impedendo notifiche orfane.
     */
    @Test
    @DisplayName("inviaNotifica: destinatario inesistente → DatabaseException")
    void inviaNotifica_destinatarioInesistente_lanceEccezione() {
        assertThrows(DatabaseException.class,
                () -> service.inviaNotifica(99, TipoNotifica.SISTEMA, "T", "M"),
                "Utente inesistente deve sollevare DatabaseException");
        assertTrue(notificaDAO.salvate.isEmpty(), "Nessuna notifica deve essere persistita");
    }

    /**
     * Quando il titolo è null il servizio deve sostituirlo con la stringa "Notifica"
     * per evitare valori null nella base dati.
     */
    @Test
    @DisplayName("inviaNotifica: titolo null → usa 'Notifica' come default")
    void inviaNotifica_titoloNull_usaDefault() throws Exception {
        service.inviaNotifica(1, TipoNotifica.SISTEMA, null, "Messaggio");

        assertEquals(1, notificaDAO.salvate.size());
        assertEquals("Notifica", notificaDAO.salvate.get(0).getTitolo(),
                "Titolo null deve essere sostituito con 'Notifica'");
    }

    /**
     * Quando il messaggio è blank il servizio deve sostituirlo con uno spazio
     * per soddisfare il vincolo NOT NULL sulla colonna DB senza mostrare testo vuoto.
     */
    @Test
    @DisplayName("inviaNotifica: messaggio vuoto → usa spazio come placeholder")
    void inviaNotifica_messaggioVuoto_usaSpazio() throws Exception {
        service.inviaNotifica(1, TipoNotifica.SISTEMA, "T", "");

        assertEquals(1, notificaDAO.salvate.size());
        assertEquals(" ", notificaDAO.salvate.get(0).getMessaggio(),
                "Messaggio vuoto deve essere sostituito con uno spazio");
    }

    /**
     * {@code inviaNotificaARuolo} deve inviare notifiche SOLO agli utenti attivi
     * con il ruolo specificato, escludendo quelli disattivati.
     * Setup: 3 utenti HR (2 attivi + 1 disattivato); attesi 2 invii.
     */
    @Test
    @DisplayName("inviaNotificaARuolo: invia solo agli utenti attivi del ruolo")
    void inviaNotificaARuolo_soloUtentiAttiviRicevono() throws Exception {
        Utente u2 = new Utente(2, "hr2", "h", Ruolo.HR, 20);
        u2.setAttivo(true);
        utenteDAO.utenti.put(2, u2);

        Utente u3 = new Utente(3, "hr_disabled", "h", Ruolo.HR, 30);
        u3.setAttivo(false);
        utenteDAO.utenti.put(3, u3);

        service.inviaNotificaARuolo(Ruolo.HR, TipoNotifica.SISTEMA, "Broadcast", "Msg");

        assertEquals(2, notificaDAO.salvate.size(),
                "Solo i 2 utenti HR attivi devono ricevere la notifica; l'utente disattivato va escluso");
    }

    /**
     * {@code inviaNotificaARuolo} con ruolo che non ha utenti attivi corrispondenti
     * non deve persistere alcuna notifica.
     */
    @Test
    @DisplayName("inviaNotificaARuolo: nessun utente con quel ruolo → nessuna notifica")
    void inviaNotificaARuolo_nessunUtenteCorrispondente_nessunInvio() throws Exception {
        service.inviaNotificaARuolo(Ruolo.PERSONALE_SANITARIO, TipoNotifica.SISTEMA, "T", "M");

        assertTrue(notificaDAO.salvate.isEmpty(),
                "Nessun utente con ruolo PERSONALE_SANITARIO → lista notifiche vuota");
    }

    /**
     * {@code getNotificheUtente} deve restituire tutte le notifiche registrate
     * nel DAO per l'utente richiesto, senza filtrare per stato di lettura.
     */
    @Test
    @DisplayName("getNotificheUtente: restituisce tutte le notifiche dell'utente")
    void getNotificheUtente_restituisceTutte() throws Exception {
        notificaDAO.perUtente.put(5, List.of(
                notifica(5, TipoNotifica.SISTEMA),
                notifica(5, TipoNotifica.REMINDER_TURNO)));

        List<Notifica> risultato = service.getNotificheUtente(5);

        assertEquals(2, risultato.size(), "Devono essere restituite le 2 notifiche dello stub");
    }

    /**
     * {@code countNonLette} deve delegare al DAO e restituire il conteggio esatto
     * delle notifiche non ancora lette per l'utente specificato.
     */
    @Test
    @DisplayName("countNonLette: restituisce il conteggio corretto dal DAO")
    void countNonLette_restituisceConteggioCorretto() throws Exception {
        notificaDAO.nonLettePerUtente.put(1, 3);

        int count = service.countNonLette(1);

        assertEquals(3, count, "countNonLette deve restituire il valore dello stub");
    }

    /**
     * {@code segnaLetta} deve registrare l'id della notifica nell'insieme
     * delle notifiche marcate come lette dallo stub, verificando la delega al DAO.
     */
    @Test
    @DisplayName("segnaLetta: delega la marcatura al DAO")
    void segnaLetta_delegaAlDAO() throws Exception {
        service.segnaLetta(42);

        assertTrue(notificaDAO.lette.contains(42),
                "Lo stub deve registrare l'id 42 come notifica letta");
    }

    /**
     * {@code segnaLetteTutte} deve registrare l'id utente nell'insieme degli
     * utenti le cui notifiche sono state marcate tutte come lette.
     */
    @Test
    @DisplayName("segnaLetteTutte: delega la marcatura massiva al DAO")
    void segnaLetteTutte_delegaAlDAO() throws Exception {
        service.segnaLetteTutte(7);

        assertTrue(notificaDAO.tutteLettePerUtente.contains(7),
                "Lo stub deve registrare l'utente 7 come 'tutte lette'");
    }

    /**
     * {@code eliminaNotifica} deve registrare l'id della notifica nell'insieme
     * degli identificativi eliminati, verificando la delega al DAO.
     */
    @Test
    @DisplayName("eliminaNotifica: delega l'eliminazione al DAO")
    void eliminaNotifica_delegaAlDAO() throws Exception {
        service.eliminaNotifica(15);

        assertTrue(notificaDAO.eliminate.contains(15),
                "Lo stub deve registrare l'id 15 come notifica eliminata");
    }

    // ─── getNotificheNonLette ────────────────────────────────────────────────

    @Test
    @DisplayName("getNotificheNonLette: restituisce solo notifiche non lette")
    void getNotificheNonLette_restituisceNotificheNonLette() throws Exception {
        Notifica letta = notifica(3, TipoNotifica.SISTEMA);
        letta.setLetta(true);
        Notifica nonLetta = notifica(3, TipoNotifica.REMINDER_TURNO);
        notificaDAO.perUtente.put(3, List.of(letta, nonLetta));

        List<Notifica> risultato = service.getNotificheNonLette(3);

        assertEquals(1, risultato.size(), "Solo la notifica non letta deve essere restituita");
        assertFalse(risultato.get(0).isLetta());
    }

    @Test
    @DisplayName("getNotificheNonLette: utente senza notifiche → lista vuota")
    void getNotificheNonLette_utenteNonEsistente_listaVuota() throws Exception {
        assertTrue(service.getNotificheNonLette(999).isEmpty());
    }

    // ─── generaReminderTurni ─────────────────────────────────────────────────

    @Test
    @DisplayName("generaReminderTurni: nessuna eccezione lanciata")
    void generaReminderTurni_nonLanciaEccezioni() throws Exception {
        service.generaReminderTurni();
    }

    // ─── generaAlertCertificazioni ───────────────────────────────────────────

    @Test
    @DisplayName("generaAlertCertificazioni: nessuna eccezione lanciata")
    void generaAlertCertificazioni_nonLanciaEccezioni() throws Exception {
        service.generaAlertCertificazioni();
    }

    // ─── generaAlertRichiesteInAttesa ────────────────────────────────────────

    @Test
    @DisplayName("generaAlertRichiesteInAttesa: nessuna eccezione lanciata")
    void generaAlertRichiesteInAttesa_nonLanciaEccezioni() throws Exception {
        service.generaAlertRichiesteInAttesa(3);
    }

    // ─── costruttore no-arg ──────────────────────────────────────────────────

    @Test
    @DisplayName("noArgConstructor: può essere istanziato con DB reale")
    void noArgConstructor_instantiatesWithRealDb() throws Exception {
        NotificaService s = new NotificaService();
        assertTrue(s != null);
    }

    // ─── EMAIL canale ────────────────────────────────────────────────────────

    @Test
    @DisplayName("inviaNotifica EMAIL: esegue il ramo email (exception interna ignorata)")
    void inviaNotifica_canaleEmail_eseguiRamoEmail() throws Exception {
        // utente 1 già presente nello stub (set up in @BeforeEach)
        // l'inviaEmail fallirà (no SMTP) ma l'eccezione viene catturata internamente
        service.inviaNotifica(1, TipoNotifica.SISTEMA, "Oggetto email", "Corpo email", CanalNotifica.EMAIL);

        assertEquals(1, notificaDAO.salvate.size(), "La notifica deve essere salvata anche con canale EMAIL");
    }

    // ─── factory helpers ────────────────────────────────────────────────────

    /** Crea una notifica di test con i campi minimi popolati. */
    private static Notifica notifica(int idUtente, TipoNotifica tipo) {
        return new Notifica(idUtente, tipo, "Titolo", "Msg", CanalNotifica.IN_APP);
    }

    // ─── stub DAO interni ────────────────────────────────────────────────────

    /**
     * Stub di NotificaDAO in-memory che registra tutte le operazioni di scrittura
     * senza toccare la base dati. Usato esclusivamente da {@link NotificaService}
     * durante i test per verificare quali notifiche vengono create o marcate.
     */
    private static class StubNotificaDAO implements NotificaDAO {
        /** Notifiche salvate tramite {@code save()}. */
        final List<Notifica> salvate = new ArrayList<>();
        /** Notifiche precaricate indicizzate per idUtente (usate da findByUtente). */
        final Map<Integer, List<Notifica>> perUtente = new HashMap<>();
        /** Contatori di non lette per utente (usati da countNonLette). */
        final Map<Integer, Integer> nonLettePerUtente = new HashMap<>();
        /** Ids marcati come letti tramite {@code segnaLetta()}. */
        final java.util.Set<Integer> lette = new java.util.HashSet<>();
        /** Ids utente per cui sono state marcate tutte le notifiche come lette. */
        final java.util.Set<Integer> tutteLettePerUtente = new java.util.HashSet<>();
        /** Ids eliminati tramite {@code delete()}. */
        final java.util.Set<Integer> eliminate = new java.util.HashSet<>();

        @Override public void save(Notifica n) { salvate.add(n); }
        @Override public List<Notifica> findByUtente(int id) { return perUtente.getOrDefault(id, List.of()); }
        @Override public List<Notifica> findNonLetteByUtente(int id) { return perUtente.getOrDefault(id, List.of()).stream().filter(n -> !n.isLetta()).toList(); }
        @Override public void segnaLetta(int id) { lette.add(id); }
        @Override public void segnaLetteTutte(int id) { tutteLettePerUtente.add(id); }
        @Override public int countNonLette(int id) { return nonLettePerUtente.getOrDefault(id, 0); }
        @Override public void delete(int id) { eliminate.add(id); }
    }

    /**
     * Stub di UtenteDAO in-memory indicizzato per id numerico.
     * Supporta sia {@code findById} (usato da resolveDestinatario) sia
     * {@code findAll} (usato da inviaNotificaARuolo) per coprire entrambi
     * i percorsi di invio notifica.
     */
    private static class StubUtenteDAO implements UtenteDAO {
        /** Mappa id → Utente precaricata nei singoli test. */
        final Map<Integer, Utente> utenti = new HashMap<>();

        @Override public Optional<Utente> findById(Integer id) { return Optional.ofNullable(utenti.get(id)); }
        @Override public List<Utente> findAll() { return new ArrayList<>(utenti.values()); }
        @Override public void save(Utente e) { utenti.put(e.getId(), e); }
        @Override public void update(Utente e) { utenti.put(e.getId(), e); }
        @Override public void delete(Integer id) { utenti.remove(id); }
        @Override public Optional<Utente> findByUsername(String u) { return utenti.values().stream().filter(x -> x.getUsername().equals(u)).findFirst(); }
        @Override public boolean existsByUsername(String u) { return utenti.values().stream().anyMatch(x -> x.getUsername().equals(u)); }
        @Override public Optional<Utente> findByIdOperatore(int id) { return utenti.values().stream().filter(u -> u.getIdOperatore() == id).findFirst(); }
    }
}
