package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.model.Utente;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.GestioneAnagraficaService}.
 * Copre registrazione operatori con validazione codice fiscale ed età, modifica con cambio
 * reparto (turni futuri eliminati, richieste in attesa auto-rifiutate) e disattivazione.
 * Tutte e cinque le dipendenze DAO sono sostituite con stub in-memory per l'isolamento dal DB.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("GestioneAnagraficaService – Anagrafica HR")
class GestioneAnagraficaServiceTest {

    /** Stub dei cinque DAO condivisi tra i test (reinizializzati prima di ogni test). */
    private StubOperatoreDAO operatoreDAO;
    private StubRepartoDAO   repartoDAO;
    private StubUtenteDAO    utenteDAO;
    private StubTurnoDAO     turnoDAO;
    private StubRichiestaDAO richiestaDAO;

    /** Servizio under test, ricreato con stub prima di ogni metodo. */
    private GestioneAnagraficaService service;

    /**
     * Reinizializza tutti gli stub e crea una nuova istanza del servizio prima
     * di ogni test per garantire isolamento completo tra i casi di test.
     */
    @BeforeEach
    void setUp() throws Exception {
        operatoreDAO  = new StubOperatoreDAO();
        repartoDAO    = new StubRepartoDAO();
        utenteDAO     = new StubUtenteDAO();
        turnoDAO      = new StubTurnoDAO();
        richiestaDAO  = new StubRichiestaDAO();
        service = new GestioneAnagraficaService(operatoreDAO, repartoDAO, utenteDAO, turnoDAO, richiestaDAO);
    }

    // ════════════════════════════════════════════════════════════════
    // registraOperatore
    // ════════════════════════════════════════════════════════════════

    /**
     * Un operatore con codice fiscale valido, età ≥16 anni e data di assunzione
     * non futura deve essere salvato senza eccezioni. Verifica che il DAO riceva
     * effettivamente la chiamata save().
     */
    @Test
    @DisplayName("registraOperatore: dati validi → salva correttamente")
    void registraOperatore_conDatiValidi_salvaSenzaEccezioni() {
        Operatore op = operatore(0, "RSSMRA80A01H501U", LocalDate.of(1980, 1, 1), LocalDate.of(2020, 1, 1));
        assertDoesNotThrow(() -> service.registraOperatore(op));
        assertEquals(1, operatoreDAO.salvati.size(), "Il DAO deve ricevere esattamente una chiamata save()");
    }

    /**
     * Un codice fiscale formalmente non valido deve causare {@link IllegalArgumentException}
     * prima ancora di raggiungere il DAO. Nessun record deve essere salvato.
     */
    @Test
    @DisplayName("registraOperatore: CF non valido → IllegalArgumentException")
    void registraOperatore_codiceFiscaleNonValido_lanceIllegalArgument() {
        Operatore op = operatore(0, "INVALIDO", LocalDate.of(1985, 6, 15), LocalDate.of(2021, 3, 1));
        assertThrows(IllegalArgumentException.class, () -> service.registraOperatore(op));
        assertTrue(operatoreDAO.salvati.isEmpty(), "Nessun operatore deve essere salvato se il CF è invalido");
    }

    /**
     * Un codice fiscale già presente nel sistema deve causare {@link DatabaseException}
     * (UC2 seq. 8b). Il DAO segnala il duplicato restituendo una lista non vuota
     * da findByCodiceFiscale().
     */
    @Test
    @DisplayName("registraOperatore: CF duplicato → DatabaseException")
    void registraOperatore_codiceFiscaleDuplicato_lanceDatabaseException() {
        String cf = "RSSMRA80A01H501U";
        operatoreDAO.esistenti.add(cf); // simula CF già registrato nel sistema
        Operatore op = operatore(0, cf, LocalDate.of(1980, 1, 1), LocalDate.of(2020, 1, 1));
        assertThrows(DatabaseException.class, () -> service.registraOperatore(op));
        assertTrue(operatoreDAO.salvati.isEmpty());
    }

    /**
     * Una data di assunzione futura (domani) deve essere rifiutata con
     * {@link IllegalArgumentException} poiché un operatore non può essere
     * assunto in una data che non è ancora avvenuta.
     */
    @Test
    @DisplayName("registraOperatore: data assunzione futura → IllegalArgumentException")
    void registraOperatore_dataAssunzioneFutura_lanceIllegalArgument() {
        Operatore op = operatore(0, "RSSMRA80A01H501U", LocalDate.of(1980, 1, 1), LocalDate.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.registraOperatore(op));
    }

    /**
     * Un operatore con meno di 16 anni di età deve essere rifiutato con
     * {@link IllegalArgumentException} per rispettare i vincoli normativi
     * sul lavoro minorile. Test con data di nascita 15 anni fa.
     */
    @Test
    @DisplayName("registraOperatore: età < 16 anni → IllegalArgumentException")
    void registraOperatore_etaMinoreDiSediciAnni_lanceIllegalArgument() {
        LocalDate nascita15AnniFA = LocalDate.now().minusYears(15);
        Operatore op = operatore(0, "RSSMRA80A01H501U", nascita15AnniFA, LocalDate.now().minusDays(30));
        assertThrows(IllegalArgumentException.class, () -> service.registraOperatore(op));
    }

    /**
     * Una data di nascita nel futuro è fisicamente impossibile: il sistema deve
     * rifiutarla con {@link IllegalArgumentException} prima di qualsiasi altra
     * validazione.
     */
    @Test
    @DisplayName("registraOperatore: data nascita nel futuro → IllegalArgumentException")
    void registraOperatore_dataNascitaFutura_lanceIllegalArgument() {
        Operatore op = operatore(0, "RSSMRA80A01H501U", LocalDate.now().plusDays(1), LocalDate.now().minusYears(1));
        assertThrows(IllegalArgumentException.class, () -> service.registraOperatore(op));
    }

    // ════════════════════════════════════════════════════════════════
    // modificaOperatore – senza cambio reparto
    // ════════════════════════════════════════════════════════════════

    /**
     * Quando l'operatore rimane nello stesso reparto, nessun turno deve essere
     * eliminato e nessuna richiesta deve essere rifiutata automaticamente.
     * Verifica che la logica di transizione soft non si attivi per errore.
     */
    @Test
    @DisplayName("modificaOperatore: stesso reparto → nessun turno eliminato, nessuna richiesta rifiutata")
    void modificaOperatore_stessoReparto_nonEliminaTurniNonRifiutaRichieste() throws Exception {
        Operatore vecchio = operatoreConReparto(10, 5);
        operatoreDAO.store.put(10, vecchio);

        Operatore aggiornato = operatoreConReparto(10, 5); // stesso reparto
        service.modificaOperatore(aggiornato);

        assertTrue(turnoDAO.eliminati.isEmpty(), "Nessun turno deve essere eliminato se il reparto non cambia");
        assertTrue(richiestaDAO.rifiutate.isEmpty(), "Nessuna richiesta deve essere rifiutata se il reparto non cambia");
    }

    // ════════════════════════════════════════════════════════════════
    // modificaOperatore – cambio reparto (transizione soft)
    // ════════════════════════════════════════════════════════════════

    /**
     * Quando l'operatore cambia reparto, solo i turni con data ≥ oggi devono essere
     * eliminati. I turni passati (storici) devono restare intatti perché l'HR li
     * usa per il conteggio delle ore lavorate nel vecchio reparto.
     */
    @Test
    @DisplayName("modificaOperatore: cambio reparto → elimina solo turni futuri, conserva storici")
    void modificaOperatore_cambiReparto_eliminaSoloTurniFuturi() throws Exception {
        int idOp = 20;
        int repartoVecchio = 1, repartoNuovo = 2;

        Operatore vecchio = operatoreConReparto(idOp, repartoVecchio);
        operatoreDAO.store.put(idOp, vecchio);
        repartoDAO.reparti.put(repartoVecchio, new Reparto(repartoVecchio, "PS", "PS", "", 0));
        repartoDAO.reparti.put(repartoNuovo,   new Reparto(repartoNuovo,  "CARD", "CARD", "", 0));

        // turno passato (ieri) → deve sopravvivere
        Turno passato = new Turno(100, LocalDate.now().minusDays(1), TipoTurno.MATTINO, idOp, repartoVecchio);
        // turno futuro (domani) → deve essere eliminato
        Turno futuro  = new Turno(101, LocalDate.now().plusDays(1),  TipoTurno.NOTTE,   idOp, repartoVecchio);
        turnoDAO.turniPerReparto.put(repartoVecchio, new ArrayList<>(List.of(passato, futuro)));

        Operatore aggiornato = operatoreConReparto(idOp, repartoNuovo);
        service.modificaOperatore(aggiornato);

        assertTrue(turnoDAO.eliminati.contains(101), "Il turno futuro deve essere eliminato");
        assertTrue(!turnoDAO.eliminati.contains(100), "Il turno passato (storico) NON deve essere eliminato");
    }

    /**
     * Quando l'operatore cambia reparto, tutte le sue richieste (ferie, permessi,
     * scambi proposti) ancora IN_ATTESA devono essere automaticamente rifiutate.
     * Richieste già APPROVATE o RIFIUTATE non devono essere toccate.
     */
    @Test
    @DisplayName("modificaOperatore: cambio reparto → auto-rifiuta richieste IN_ATTESA del proponente")
    void modificaOperatore_cambiReparto_autoRifiutaRichiesteInAttesaDelProponente() throws Exception {
        int idOp = 30;
        Operatore vecchio = operatoreConReparto(idOp, 1);
        operatoreDAO.store.put(idOp, vecchio);
        repartoDAO.reparti.put(1, new Reparto(1, "PS", "PS", "", 0));
        repartoDAO.reparti.put(2, new Reparto(2, "CARD", "CARD", "", 0));

        // richiesta ferie IN_ATTESA → deve essere rifiutata
        RichiestaFerie ferie = new RichiestaFerie();
        ferie.setId(200); ferie.setIdOperatore(idOp);
        ferie.setDataRichiesta(LocalDate.now().minusDays(3));
        ferie.setDataInizio(LocalDate.now().plusDays(5));
        ferie.setDataFine(LocalDate.now().plusDays(10));
        richiestaDAO.richiestePerOperatore.put(idOp, new ArrayList<>(List.of(ferie)));

        service.modificaOperatore(operatoreConReparto(idOp, 2));

        assertTrue(richiestaDAO.rifiutate.contains(200),
                "La richiesta ferie IN_ATTESA deve risultare RIFIUTATA dopo cambio reparto");
        assertEquals(StatoRichiesta.RIFIUTATA, ferie.getStato());
    }

    /**
     * Quando l'operatore cambia reparto, anche gli scambi turno IN_ATTESA che ha
     * RICEVUTO da colleghi del vecchio reparto (dove è destinatario) devono essere
     * auto-rifiutati, così da non comparire più nella sua lista "scambi ricevuti".
     */
    @Test
    @DisplayName("modificaOperatore: cambio reparto → auto-rifiuta scambi ricevuti IN_ATTESA")
    void modificaOperatore_cambiReparto_autoRifiutaScambiRicevutiInAttesa() throws Exception {
        int idOp = 40;
        Operatore vecchio = operatoreConReparto(idOp, 1);
        operatoreDAO.store.put(idOp, vecchio);
        repartoDAO.reparti.put(1, new Reparto(1, "PS", "PS", "", 0));
        repartoDAO.reparti.put(3, new Reparto(3, "CHIR", "CHIR", "", 0));

        // scambio IN_ATTESA ricevuto da un collega del vecchio reparto
        RichiestaScambio scambio = new RichiestaScambio(300, 55, LocalDate.now(),
                StatoRichiesta.IN_ATTESA, "", 10, 11, idOp);
        richiestaDAO.scambiRicevutiInAttesa.put(idOp, new ArrayList<>(List.of(scambio)));

        service.modificaOperatore(operatoreConReparto(idOp, 3));

        assertTrue(richiestaDAO.rifiutate.contains(300),
                "Lo scambio ricevuto IN_ATTESA deve essere RIFIUTATO dopo cambio reparto");
        assertEquals(StatoRichiesta.RIFIUTATA, scambio.getStato());
    }

    /**
     * Verifica che, quando l'operatore è anche capo reparto e cambia dipartimento,
     * il reparto vecchio venga disassociato (idCapoReparto = 0) e il nuovo reparto
     * venga associato a lui come capo.
     */
    @Test
    @DisplayName("modificaOperatore: capo reparto cambia reparto → aggiorna entrambi i reparti")
    void modificaOperatore_capoRepartoCambiReparto_aggiornaSincroniReparti() throws Exception {
        int idOp = 50;
        Reparto rVecchio = new Reparto(1, "PS", "PS", "", idOp);    // idOp è attuale capo
        Reparto rNuovo   = new Reparto(2, "CARD", "CARD", "", 0);
        operatoreDAO.store.put(idOp, operatoreConReparto(idOp, 1));
        repartoDAO.reparti.put(1, rVecchio);
        repartoDAO.reparti.put(2, rNuovo);

        // l'utente associato all'operatore ha ruolo CAPO_REPARTO
        Utente utente = new Utente(99, "capo_user", "hash", Ruolo.CAPO_REPARTO, idOp);
        utenteDAO.utentiPerOperatore.put(idOp, utente);

        service.modificaOperatore(operatoreConReparto(idOp, 2));

        assertEquals(0, rVecchio.getIdCapoReparto(),
                "Il reparto vecchio deve perdere il riferimento al capo dopo il trasferimento");
        assertEquals(idOp, rNuovo.getIdCapoReparto(),
                "Il reparto nuovo deve avere l'operatore come capo dopo il trasferimento");
    }

    // ════════════════════════════════════════════════════════════════
    // costruttore no-arg / modificaOperatore operatore inesistente
    // ════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("noArgConstructor: può essere istanziato con DB reale")
    void noArgConstructor_instantiatesWithRealDb() throws Exception {
        GestioneAnagraficaService s = new GestioneAnagraficaService();
        assertTrue(s != null);
    }

    @Test
    @DisplayName("modificaOperatore: operatore inesistente → IllegalArgumentException")
    void modificaOperatore_operatoreInesistente_lanceIllegalArgumentException() {
        Operatore op = operatoreConReparto(9999, 1);
        assertThrows(IllegalArgumentException.class, () -> service.modificaOperatore(op));
    }

    // ════════════════════════════════════════════════════════════════
    // eliminaOperatore
    // ════════════════════════════════════════════════════════════════

    /**
     * Un operatore con almeno un turno futuro assegnato non può essere disattivato:
     * il sistema deve lanciare {@link DatabaseException} con un messaggio esplicativo.
     * Questo protegge dalla perdita di turni già pianificati.
     */
    @Test
    @DisplayName("eliminaOperatore: turni futuri presenti → DatabaseException")
    void eliminaOperatore_conTurniFuturi_lanceDatabaseException() {
        int idOp = 60;
        Turno futuro = new Turno(501, LocalDate.now().plusDays(3), TipoTurno.MATTINO, idOp, 1);
        turnoDAO.turniPerOperatore.put(idOp, List.of(futuro));

        DatabaseException ex = assertThrows(DatabaseException.class,
                () -> service.eliminaOperatore(idOp));
        assertTrue(ex.getMessage().contains("turni futuri"),
                "Il messaggio deve menzionare i turni futuri: " + ex.getMessage());
    }

    /**
     * Un operatore senza turni futuri può essere disattivato (soft-delete).
     * Turni passati non devono bloccare la disattivazione.
     */
    @Test
    @DisplayName("eliminaOperatore: solo turni passati → disattivazione consentita")
    void eliminaOperatore_soloTurniPassati_disattivaCorrettamente() {
        int idOp = 70;
        Turno passato = new Turno(502, LocalDate.now().minusDays(5), TipoTurno.NOTTE, idOp, 1);
        turnoDAO.turniPerOperatore.put(idOp, List.of(passato));

        assertDoesNotThrow(() -> service.eliminaOperatore(idOp));
        assertTrue(operatoreDAO.eliminati.contains(idOp),
                "Il DAO deve ricevere la chiamata delete() per l'operatore");
    }

    /**
     * Un operatore senza alcun turno può sempre essere disattivato senza restrizioni.
     */
    @Test
    @DisplayName("eliminaOperatore: nessun turno → disattivazione consentita")
    void eliminaOperatore_nessunTurno_disattivaCorrettamente() {
        int idOp = 80;
        // nessun turno in turniDAO per idOp=80

        assertDoesNotThrow(() -> service.eliminaOperatore(idOp));
        assertTrue(operatoreDAO.eliminati.contains(idOp));
    }

    // ════════════════════════════════════════════════════════════════
    // getOperatore / getTuttiOperatori / getOperatoriReparto
    // ════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("getOperatore: operatore esistente → Optional con operatore")
    void getOperatore_operatoreEsistente_restituisceOptional() throws Exception {
        Operatore op = operatoreConReparto(5, 1);
        operatoreDAO.store.put(5, op);

        java.util.Optional<Operatore> result = service.getOperatore(5);

        assertTrue(result.isPresent(), "Deve restituire un Optional non vuoto");
        assertEquals(5, result.get().getId());
    }

    @Test
    @DisplayName("getOperatore: operatore inesistente → Optional vuoto")
    void getOperatore_operatoreInesistente_restituisceOptionalVuoto() throws Exception {
        java.util.Optional<Operatore> result = service.getOperatore(9999);

        assertTrue(result.isEmpty(), "Deve restituire Optional vuoto per id inesistente");
    }

    @Test
    @DisplayName("getTuttiOperatori: lista completa dal DAO")
    void getTuttiOperatori_delegaAlDAO_restituisceListaCompleta() throws Exception {
        operatoreDAO.store.put(1, operatoreConReparto(1, 1));
        operatoreDAO.store.put(2, operatoreConReparto(2, 1));

        java.util.List<Operatore> lista = service.getTuttiOperatori();

        assertEquals(2, lista.size());
    }

    @Test
    @DisplayName("getOperatoriReparto: filtra per reparto")
    void getOperatoriReparto_filtraPerReparto() throws Exception {
        operatoreDAO.store.put(1, operatoreConReparto(1, 10));
        operatoreDAO.store.put(2, operatoreConReparto(2, 20));

        java.util.List<Operatore> lista = service.getOperatoriReparto(10);

        assertEquals(1, lista.size());
        assertEquals(1, lista.get(0).getId());
    }

    // ════════════════════════════════════════════════════════════════
    // helper costruzione entità di test
    // ════════════════════════════════════════════════════════════════

    /** Costruisce un Operatore minimo per i test di registrazione. */
    private static Operatore operatore(int id, String cf, LocalDate nascita, LocalDate assunzione) {
        return new Operatore(id, "Mario", "Rossi", cf, nascita,
                "mario@test.local", "0000000", "MAT" + id,
                1, TipoContratto.TEMPO_INDETERMINATO, assunzione);
    }

    /** Costruisce un Operatore con id e reparto specificati, dati anagrafici fissi validi. */
    private static Operatore operatoreConReparto(int id, int idReparto) {
        return new Operatore(id, "Gianni", "Bianchi", "BNCGNN70A01F205Z",
                LocalDate.of(1970, 1, 1), "g@test.local", "0000000", "MAT" + id,
                idReparto, TipoContratto.TEMPO_INDETERMINATO, LocalDate.of(2015, 1, 1));
    }

    // ════════════════════════════════════════════════════════════════
    // stub DAO interni
    // ════════════════════════════════════════════════════════════════

    /**
     * Stub di OperatoreDAO che registra le operazioni di salvataggio, aggiornamento
     * ed eliminazione in liste ispezionabili dai test. Permette anche di simulare
     * CF già esistenti e di precaricare operatori per findById.
     */
    private static class StubOperatoreDAO implements OperatoreDAO {
        /** Operatori precaricati, trovati da findById. */
        final Map<Integer, Operatore> store = new HashMap<>();
        /** CF per i quali findByCodiceFiscale restituisce una lista non vuota (duplicato). */
        final Set<String> esistenti = new HashSet<>();
        /** Id degli operatori salvati via save(). */
        final List<Integer> salvati = new ArrayList<>();
        /** Id degli operatori eliminati via delete(). */
        final Set<Integer> eliminati = new HashSet<>();

        @Override public Optional<Operatore> findById(Integer id) { return Optional.ofNullable(store.get(id)); }
        @Override public List<Operatore> findAll() { return new ArrayList<>(store.values()); }
        @Override public void save(Operatore e) { salvati.add(e.getId()); store.put(e.getId(), e); }
        @Override public void update(Operatore e) { store.put(e.getId(), e); }
        @Override public void delete(Integer id) { eliminati.add(id); store.remove(id); }
        @Override public List<Operatore> findByReparto(int r) { return store.values().stream().filter(o -> o.getIdReparto() == r).toList(); }
        @Override public List<Operatore> findByCodiceFiscale(String cf) {
            if (esistenti.contains(cf)) return List.of(new Operatore());
            return List.of();
        }
        @Override public Optional<Operatore> findByMatricola(String matricola) { return store.values().stream().filter(o -> matricola.equals(o.getMatricola())).findFirst(); }
    }

    /**
     * Stub di RepartoDAO che mantiene i reparti in memoria e traccia gli aggiornamenti.
     * Il metodo update() modifica direttamente l'oggetto in mappa, così i test possono
     * verificare le proprietà dell'entità dopo la chiamata al servizio.
     */
    private static class StubRepartoDAO implements RepartoDAO {
        /** Reparti precaricati, restituiti da findById. */
        final Map<Integer, Reparto> reparti = new HashMap<>();

        @Override public Optional<Reparto> findById(Integer id) { return Optional.ofNullable(reparti.get(id)); }
        @Override public List<Reparto> findAll() { return new ArrayList<>(reparti.values()); }
        @Override public void save(Reparto e) { reparti.put(e.getId(), e); }
        @Override public void update(Reparto e) { reparti.put(e.getId(), e); }
        @Override public void delete(Integer id) { reparti.remove(id); }
        @Override public Optional<Reparto> findByCodice(String c) { return reparti.values().stream().filter(r -> c.equals(r.getCodice())).findFirst(); }
        @Override public Optional<Reparto> findByCapoReparto(int id) { return reparti.values().stream().filter(r -> r.getIdCapoReparto() == id).findFirst(); }
    }

    /**
     * Stub di UtenteDAO che permette di associare un utente a un operatore tramite
     * idOperatore, simulando il caso capo reparto vs. operatore semplice.
     */
    private static class StubUtenteDAO implements UtenteDAO {
        /** Mappa idOperatore → Utente, per simulare diversi ruoli. */
        final Map<Integer, Utente> utentiPerOperatore = new HashMap<>();

        @Override public Optional<Utente> findById(Integer id) { return utentiPerOperatore.values().stream().filter(u -> u.getId() == id).findFirst(); }
        @Override public List<Utente> findAll() { return new ArrayList<>(utentiPerOperatore.values()); }
        @Override public void save(Utente e) { utentiPerOperatore.put(e.getIdOperatore(), e); }
        @Override public void update(Utente e) { utentiPerOperatore.put(e.getIdOperatore(), e); }
        @Override public void delete(Integer id) { }
        @Override public Optional<Utente> findByUsername(String u) { return utentiPerOperatore.values().stream().filter(x -> u.equals(x.getUsername())).findFirst(); }
        @Override public boolean existsByUsername(String u) { return utentiPerOperatore.values().stream().anyMatch(x -> u.equals(x.getUsername())); }
        @Override public Optional<Utente> findByIdOperatore(int id) { return Optional.ofNullable(utentiPerOperatore.get(id)); }
    }

    /**
     * Stub di TurnoDAO che fornisce turni precaricati per operatore e per reparto,
     * e tiene traccia degli id eliminati. Permette di verificare quali turni vengono
     * effettivamente cancellati durante la transizione soft di cambio reparto.
     */
    private static class StubTurnoDAO implements TurnoDAO {
        /** Turni per idOperatore, restituiti da findByOperatore. */
        final Map<Integer, List<Turno>> turniPerOperatore = new HashMap<>();
        /** Turni per idReparto, restituiti da findByRepartoEPeriodo. */
        final Map<Integer, List<Turno>> turniPerReparto = new HashMap<>();
        /** Id dei turni eliminati tramite delete(). */
        final Set<Integer> eliminati = new HashSet<>();

        @Override public Optional<Turno> findById(Integer id) { return turniPerOperatore.values().stream().flatMap(List::stream).filter(t -> t.getId() == id).findFirst(); }
        @Override public List<Turno> findAll() { return turniPerOperatore.values().stream().flatMap(List::stream).toList(); }
        @Override public void save(Turno e) { }
        @Override public void update(Turno e) { }
        @Override public void delete(Integer id) { eliminati.add(id); }
        @Override public List<Turno> findByOperatore(int id) { return new ArrayList<>(turniPerOperatore.getOrDefault(id, List.of())); }

        /**
         * Filtra i turni del reparto restituendo solo quelli con data >= inizio.
         * Questo è essenziale per verificare che il servizio passi LocalDate.now()
         * come data di inizio (solo turni futuri) anziché 1900-01-01 (tutti i turni).
         */
        @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate inizio, LocalDate fine) {
            return turniPerReparto.getOrDefault(idR, List.of()).stream()
                    .filter(t -> !t.getData().isBefore(inizio) && !t.getData().isAfter(fine))
                    .toList();
        }

        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) {
            return turniPerOperatore.getOrDefault(id, List.of()).stream()
                    .filter(t -> !t.getData().isBefore(i) && !t.getData().isAfter(f))
                    .toList();
        }
        @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException { return 0; }
    }

    /**
     * Stub di RichiestaDAO che traccia le richieste rifiutate e permette di simulare
     * richieste pendenti sia come proponente sia come destinatario scambio turno.
     * Il metodo update() aggiorna lo stato dell'oggetto passato direttamente, così
     * i test possono verificare il nuovo stato della richiesta dopo il rifiuto automatico.
     */
    private static class StubRichiestaDAO implements RichiestaDAO {
        /** Richieste per idOperatore-proponente. */
        final Map<Integer, List<Richiesta>> richiestePerOperatore = new HashMap<>();
        /** Scambi ricevuti IN_ATTESA per idOperatore-destinatario. */
        final Map<Integer, List<Richiesta>> scambiRicevutiInAttesa = new HashMap<>();
        /** Id delle richieste che hanno ricevuto update() con stato RIFIUTATA. */
        final Set<Integer> rifiutate = new HashSet<>();

        @Override public Optional<Richiesta> findById(Integer id) { return Optional.empty(); }
        @Override public List<Richiesta> findAll() { return List.of(); }
        @Override public void save(Richiesta e) { }
        @Override public void update(Richiesta r) {
            if (StatoRichiesta.RIFIUTATA.equals(r.getStato())) rifiutate.add(r.getId());
        }
        @Override public void delete(Integer id) { }
        @Override public List<Richiesta> findByOperatore(int id) { return new ArrayList<>(richiestePerOperatore.getOrDefault(id, List.of())); }
        @Override public List<Richiesta> findByStato(StatoRichiesta s) { return List.of(); }
        @Override public List<Richiesta> findByRepartoInAttesa(int r) { return List.of(); }
        @Override public List<Richiesta> findScambiRicevutiInAttesa(int id) { return new ArrayList<>(scambiRicevutiInAttesa.getOrDefault(id, List.of())); }
        @Override public int countGiorniFerieApprovati(int idOperatore, int anno) { return 0; }
        @Override public boolean existsFerieCollegaSovrapposte(int idReparto, int idOperatoreEscluso, java.time.LocalDate inizio, java.time.LocalDate fine) { return false; }
    }
}
