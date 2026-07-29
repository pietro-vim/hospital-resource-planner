package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.enums.TipoPermesso;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.INotificaService;

/**
 * Test unitari per {@link it.unipmn.hrp.service.impl.GestioneRichiesteService}.
 * Copre creazione, approvazione, rifiuto e scambio turni per richieste di ferie, permesso
 * e scambio. Verifica lo scambio fisico dei turni controllando i valori idOperatore.
 * Tutte le dipendenze DAO e il servizio notifiche sono stub in-memory per isolamento totale.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("GestioneRichiesteService – ciclo di vita delle richieste")
class GestioneRichiesteServiceTest {

    private StubRichiestaDAO  richiestaDAO;
    private StubOperatoreDAO  operatoreDAO;
    private StubRepartoDAO    repartoDAO;
    private StubUtenteDAO     utenteDAO;
    private StubTurnoDAO      turnoDAO;
    private StubNotificaService notificaService;
    private GestioneRichiesteService service;

    /**
     * Ricrea tutti gli stub e il servizio prima di ogni test per garantire
     * uno stato iniziale pulito. Precarica un operatore e un reparto di base
     * utilizzati da più test.
     */
    @BeforeEach
    void setUp() throws Exception {
        richiestaDAO    = new StubRichiestaDAO();
        operatoreDAO    = new StubOperatoreDAO();
        repartoDAO      = new StubRepartoDAO();
        utenteDAO       = new StubUtenteDAO();
        turnoDAO        = new StubTurnoDAO();
        notificaService = new StubNotificaService();
        service = new GestioneRichiesteService(
                richiestaDAO, operatoreDAO, repartoDAO, utenteDAO, turnoDAO, notificaService);

        Operatore op = operatore(1, "Mario", "Rossi", 10);
        operatoreDAO.operatori.put(1, op);
        repartoDAO.reparti.put(10, new Reparto(10, "Cardiologia", "CARD", "Reparto", 1));

        // Aggiungi utenti collegati agli operatori: fa scattare i lambda ifPresent
        // in notificaCapoReparto (idOperatore=1) e notificaUtenteDiOperatore (idOperatore=2)
        Utente u1 = new Utente(1, "mario", "hash", Ruolo.PERSONALE_SANITARIO, 1);
        utenteDAO.utenti.put(1, u1);
        Utente u2 = new Utente(2, "luigi", "hash", Ruolo.PERSONALE_SANITARIO, 2);
        utenteDAO.utenti.put(2, u2);
    }

    // ─── creaRichiestaFerie ──────────────────────────────────────────────────

    /**
     * Verifica che {@code creaRichiestaFerie} persista la richiesta nel DAO
     * e imposti correttamente lo stato iniziale {@code IN_ATTESA}.
     */
    @Test
    @DisplayName("creaRichiestaFerie: richiesta valida → salvata con stato IN_ATTESA")
    void creaRichiestaFerie_salvaNelDAO() throws Exception {
        RichiestaFerie r = ferie(0, 1, LocalDate.now().plusDays(7), LocalDate.now().plusDays(14));

        service.creaRichiestaFerie(r);

        assertEquals(1, richiestaDAO.tutte.size(), "Deve essere salvata una richiesta ferie");
        assertEquals(StatoRichiesta.IN_ATTESA, richiestaDAO.tutte.get(0).getStato(),
                "La richiesta deve essere in stato IN_ATTESA");
    }

    /**
     * Verifica che {@code creaRichiestaPermesso} persista la richiesta nel DAO
     * mantenendo il tipo di permesso originale.
     */
    @Test
    @DisplayName("creaRichiestaPermesso: richiesta valida → salvata con tipo permesso corretto")
    void creaRichiestaPermesso_salvaNelDAO() throws Exception {
        RichiestaPermesso r = permesso(0, 1, LocalDate.now().plusDays(3), TipoPermesso.MALATTIA, 4);

        service.creaRichiestaPermesso(r);

        assertEquals(1, richiestaDAO.tutte.size(), "Deve essere salvata una richiesta permesso");
        RichiestaPermesso salvata = (RichiestaPermesso) richiestaDAO.tutte.get(0);
        assertEquals(TipoPermesso.MALATTIA, salvata.getTipoPermesso(),
                "Il tipo permesso deve essere preservato");
    }

    /**
     * Verifica che {@code creaRichiestaScambio} persista la richiesta con
     * i riferimenti corretti ai turni e all'operatore destinatario.
     */
    @Test
    @DisplayName("creaRichiestaScambio: richiesta valida → salvata con turni e destinatario corretti")
    void creaRichiestaScambio_salvaNelDAO() throws Exception {
        RichiestaScambio r = scambio(0, 1, 100, 200, 2);

        service.creaRichiestaScambio(r);

        assertEquals(1, richiestaDAO.tutte.size(), "Deve essere salvata una richiesta scambio");
        RichiestaScambio salvata = (RichiestaScambio) richiestaDAO.tutte.get(0);
        assertEquals(100, salvata.getIdTurnoProponente(), "Id turno proponente deve essere 100");
        assertEquals(200, salvata.getIdTurnoDesiderato(), "Id turno desiderato deve essere 200");
        assertEquals(2, salvata.getIdOperatoreDesiderato(), "Destinatario deve essere l'operatore 2");
    }

    // ─── approvaRichiesta ────────────────────────────────────────────────────

    /**
     * Verifica che {@code approvaRichiesta} cambi lo stato della richiesta
     * da {@code IN_ATTESA} ad {@code APPROVATA} e aggiorni il record nel DAO.
     */
    @Test
    @DisplayName("approvaRichiesta: richiesta ferie in attesa → stato APPROVATA")
    void approvaRichiesta_cambiaStatoAdApprovata() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now().plusDays(5), LocalDate.now().plusDays(10));
        richiestaDAO.tutte.add(r);

        service.approvaRichiesta(1);

        assertEquals(StatoRichiesta.APPROVATA, richiestaDAO.tutte.get(0).getStato(),
                "La richiesta deve essere APPROVATA dopo l'approvazione");
        assertTrue(richiestaDAO.aggiornate.contains(1), "Il DAO deve registrare l'aggiornamento");
    }

    /**
     * Verifica che {@code approvaRichiesta} con id inesistente sollevi
     * {@link DatabaseException} senza modificare alcuno stato.
     */
    @Test
    @DisplayName("approvaRichiesta: id inesistente → DatabaseException")
    void approvaRichiesta_idInesistente_lanceEccezione() {
        var ex = org.junit.jupiter.api.Assertions.assertThrows(DatabaseException.class,
                () -> service.approvaRichiesta(9999));
        assertTrue(ex.getMessage().contains("9999"), "Il messaggio deve citare l'id non trovato");
    }

    /**
     * Verifica che l'approvazione di una {@link RichiestaScambio} esegua lo
     * swap fisico degli operatori sui due turni coinvolti: dopo l'approvazione
     * il turno del proponente deve avere l'operatore del destinatario e viceversa.
     */
    @Test
    @DisplayName("approvaRichiesta: scambio turni → operatori dei turni scambiati")
    void approvaRichiesta_scambioTurni_scambiaOperatoriSuiTurni() throws Exception {
        Turno t1 = new Turno(10, LocalDate.now().plusDays(1), TipoTurno.MATTINO, 1, 10);
        Turno t2 = new Turno(20, LocalDate.now().plusDays(2), TipoTurno.POMERIGGIO, 2, 10);
        turnoDAO.turni.put(10, t1);
        turnoDAO.turni.put(20, t2);

        RichiestaScambio rs = scambio(5, 1, 10, 20, 2);
        richiestaDAO.tutte.add(rs);

        service.approvaRichiesta(5);

        assertEquals(2, turnoDAO.turni.get(10).getIdOperatore(),
                "Dopo lo scambio il turno 10 deve appartenere all'operatore 2");
        assertEquals(1, turnoDAO.turni.get(20).getIdOperatore(),
                "Dopo lo scambio il turno 20 deve appartenere all'operatore 1");
        assertEquals(StatoRichiesta.APPROVATA, richiestaDAO.tutte.get(0).getStato());
    }

    // ─── rifiutaRichiesta ────────────────────────────────────────────────────

    /**
     * Verifica che {@code rifiutaRichiesta} cambi lo stato della richiesta
     * da {@code IN_ATTESA} a {@code RIFIUTATA} e registri la motivazione nelle note.
     */
    @Test
    @DisplayName("rifiutaRichiesta: richiesta in attesa → stato RIFIUTATA con motivazione")
    void rifiutaRichiesta_cambiaStatoARifiutata() throws Exception {
        RichiestaFerie r = ferie(2, 1, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        richiestaDAO.tutte.add(r);

        service.rifiutaRichiesta(2, "Periodo di picco");

        assertEquals(StatoRichiesta.RIFIUTATA, richiestaDAO.tutte.get(0).getStato(),
                "La richiesta deve essere RIFIUTATA");
        assertNotNull(richiestaDAO.tutte.get(0).getNote(), "Le note non devono essere null");
        assertTrue(richiestaDAO.tutte.get(0).getNote().contains("Periodo di picco"),
                "Le note devono contenere la motivazione del rifiuto");
    }

    /**
     * Verifica che {@code rifiutaRichiesta} con id inesistente sollevi
     * {@link DatabaseException}.
     */
    @Test
    @DisplayName("rifiutaRichiesta: id inesistente → DatabaseException")
    void rifiutaRichiesta_idInesistente_lanceEccezione() {
        var ex = org.junit.jupiter.api.Assertions.assertThrows(DatabaseException.class,
                () -> service.rifiutaRichiesta(8888, "motivo"));
        assertTrue(ex.getMessage().contains("8888"));
    }

    // ─── accettaScambioDestinatario ──────────────────────────────────────────

    /**
     * Verifica che {@code accettaScambioDestinatario} imposti il flag
     * {@code accettataDestinatario = true} sulla {@link RichiestaScambio}.
     * Questo è il prerequisito perché il capo reparto possa vedere la proposta.
     */
    @Test
    @DisplayName("accettaScambioDestinatario: scambio esistente → flag impostato a true")
    void accettaScambioDestinatario_impostaFlagTrue() throws Exception {
        RichiestaScambio rs = scambio(3, 1, 10, 20, 2);
        richiestaDAO.tutte.add(rs);

        service.accettaScambioDestinatario(3);

        RichiestaScambio aggiornata = (RichiestaScambio) richiestaDAO.tutte.get(0);
        assertTrue(aggiornata.isAccettataDestinatario(),
                "Il flag accettataDestinatario deve essere true dopo l'accettazione");
        assertTrue(richiestaDAO.aggiornate.contains(3), "Il DAO deve registrare l'aggiornamento");
    }

    // ─── rifiutaScambioDestinatario ──────────────────────────────────────────

    /**
     * Verifica che {@code rifiutaScambioDestinatario} rifiuti la richiesta
     * con la motivazione standard "Rifiutato dal destinatario".
     */
    @Test
    @DisplayName("rifiutaScambioDestinatario: delega a rifiutaRichiesta con motivazione standard")
    void rifiutaScambioDestinatario_cambiaStatoARifiutata() throws Exception {
        RichiestaScambio rs = scambio(4, 1, 10, 20, 2);
        richiestaDAO.tutte.add(rs);

        service.rifiutaScambioDestinatario(4);

        assertEquals(StatoRichiesta.RIFIUTATA, richiestaDAO.tutte.get(0).getStato(),
                "La richiesta deve risultare RIFIUTATA");
        assertTrue(richiestaDAO.tutte.get(0).getNote().contains("destinatario"),
                "Le note devono menzionare 'destinatario'");
    }

    // ─── getRichiesteOperatore ───────────────────────────────────────────────

    /**
     * Verifica che {@code getRichiesteOperatore} restituisca esattamente le
     * richieste dell'operatore specificato, senza includere quelle di altri.
     */
    @Test
    @DisplayName("getRichiesteOperatore: restituisce solo le richieste dell'operatore")
    void getRichiesteOperatore_filtraPerOperatore() throws Exception {
        richiestaDAO.tutte.add(ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3)));
        richiestaDAO.tutte.add(ferie(2, 1, LocalDate.now().plusDays(10), LocalDate.now().plusDays(12)));
        richiestaDAO.tutte.add(ferie(3, 99, LocalDate.now(), LocalDate.now().plusDays(1)));

        List<Richiesta> lista = service.getRichiesteOperatore(1);

        assertEquals(2, lista.size(), "Devono essere restituite le 2 richieste dell'operatore 1");
        assertTrue(lista.stream().allMatch(r -> r.getIdOperatore() == 1),
                "Tutte le richieste restituite devono appartenere all'operatore 1");
    }

    // ─── getScambiRicevutiInAttesa ───────────────────────────────────────────

    /**
     * Verifica che {@code getScambiRicevutiInAttesa} restituisca solo le
     * {@link RichiestaScambio} in attesa indirizzate all'operatore specificato.
     */
    @Test
    @DisplayName("getScambiRicevutiInAttesa: restituisce scambi in attesa per il destinatario")
    void getScambiRicevutiInAttesa_filtraScambiInAttesa() throws Exception {
        RichiestaScambio rs = scambio(7, 1, 10, 20, 2);
        richiestaDAO.scambiRicevutiDestinatario.put(2, List.of(rs));

        List<RichiestaScambio> lista = service.getScambiRicevutiInAttesa(2);

        assertEquals(1, lista.size(), "Deve essere restituito uno scambio per il destinatario 2");
        assertEquals(7, lista.get(0).getId(), "L'id della richiesta scambio deve corrispondere");
    }

    // ─── getTutteRichiesteInAttesa ───────────────────────────────────────────

    /**
     * Verifica che {@code getTutteRichiesteInAttesa} restituisca DTO per ogni
     * tipo di richiesta (ferie, permesso, scambio) presenti nel DAO con stato IN_ATTESA.
     * Controlla che il tipo della richiesta sia correttamente riportato nel DTO.
     */
    @Test
    @DisplayName("getTutteRichiesteInAttesa: restituisce DTO per ferie, permesso e scambio")
    void getTutteRichiesteInAttesa_restituisceDTO() throws Exception {
        richiestaDAO.perStato.put(StatoRichiesta.IN_ATTESA, List.of(
                ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(5)),
                permesso(2, 1, LocalDate.now().plusDays(1), TipoPermesso.STUDIO, 2),
                scambio(3, 1, 10, 20, 2)));

        List<RichiestaGestioneDTO> dtos = service.getTutteRichiesteInAttesa();

        assertEquals(3, dtos.size(), "Devono essere restituiti 3 DTO, uno per tipo di richiesta");
        assertTrue(dtos.stream().anyMatch(d -> "FERIE".equals(d.getTipo())),
                "Deve esserci un DTO di tipo FERIE");
        assertTrue(dtos.stream().anyMatch(d -> "PERMESSO".equals(d.getTipo())),
                "Deve esserci un DTO di tipo PERMESSO");
        assertTrue(dtos.stream().anyMatch(d -> "SCAMBIO".equals(d.getTipo())),
                "Deve esserci un DTO di tipo SCAMBIO");
    }

    // ─── getDescrizioneRichiesta / getEsitoRichiesta ─────────────────────────

    /**
     * Verifica che {@code getDescrizioneRichiesta} estragga correttamente la
     * parte descrittiva dal campo note usando il tag {@code DESC::}.
     */
    @Test
    @DisplayName("getDescrizioneRichiesta: estrae la descrizione dalle note taggate")
    void getDescrizioneRichiesta_estraeDescrizione() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3));
        r.setNote("DESC::Ferie estive\nESITO::Approvata");

        String desc = service.getDescrizioneRichiesta(r);

        assertEquals("Ferie estive", desc, "La descrizione deve essere estratta dal tag DESC::");
    }

    /**
     * Verifica che {@code getEsitoRichiesta} estragga correttamente la
     * parte di esito dal campo note usando il tag {@code ESITO::}.
     */
    @Test
    @DisplayName("getEsitoRichiesta: estrae l'esito dalle note taggate")
    void getEsitoRichiesta_estraeEsito() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3));
        r.setNote("DESC::Ferie estive\nESITO::Periodo di picco");

        String esito = service.getEsitoRichiesta(r);

        assertEquals("Periodo di picco", esito, "L'esito deve essere estratto dal tag ESITO::");
    }

    // ─── getRichiesteInAttesaReparto ─────────────────────────────────────────

    @Test
    @DisplayName("getRichiesteInAttesaReparto: lista vuota → DTO vuoti")
    void getRichiesteInAttesaReparto_listaVuota_restituisceListaVuota() throws Exception {
        assertTrue(service.getRichiesteInAttesaReparto(10).isEmpty());
    }

    @Test
    @DisplayName("getRichiesteInAttesaReparto: richiesta ferie → DTO FERIE")
    void getRichiesteInAttesaReparto_conFerie_restituisceDTOFerie() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        richiestaDAO.perReparto.put(10, List.of(r));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteInAttesaReparto(10);

        assertEquals(1, dtos.size());
        assertEquals("FERIE", dtos.get(0).getTipo());
    }

    @Test
    @DisplayName("getRichiesteInAttesaReparto: richiesta permesso → DTO PERMESSO")
    void getRichiesteInAttesaReparto_conPermesso_restituisceDTOPermesso() throws Exception {
        RichiestaPermesso r = permesso(2, 1, LocalDate.now().plusDays(1), TipoPermesso.MALATTIA, 4);
        richiestaDAO.perReparto.put(10, List.of(r));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteInAttesaReparto(10);

        assertEquals(1, dtos.size());
        assertEquals("PERMESSO", dtos.get(0).getTipo());
    }

    @Test
    @DisplayName("getRichiesteInAttesaReparto: scambio non accettato → escluso da DTO")
    void getRichiesteInAttesaReparto_scambioNonAccettato_escluso() throws Exception {
        RichiestaScambio rs = scambio(3, 1, 10, 20, 2);
        richiestaDAO.perReparto.put(10, List.of(rs));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteInAttesaReparto(10);

        assertTrue(dtos.isEmpty(), "Scambio non accettato dal destinatario deve essere escluso");
    }

    // ─── getTutteRichieste ───────────────────────────────────────────────────

    @Test
    @DisplayName("getTutteRichieste: lista vuota → DTO vuoti")
    void getTutteRichieste_listaVuota_restituisceListaVuota() throws Exception {
        assertTrue(service.getTutteRichieste().isEmpty());
    }

    @Test
    @DisplayName("getTutteRichieste: richieste miste → DTO con tipo corretto")
    void getTutteRichieste_conTipiMisti_restituisceDTOCorretti() throws Exception {
        richiestaDAO.tutte.add(ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3)));
        richiestaDAO.tutte.add(permesso(2, 1, LocalDate.now().plusDays(1), TipoPermesso.STUDIO, 2));
        richiestaDAO.tutte.add(scambio(3, 1, 10, 20, 2));

        List<RichiestaGestioneDTO> dtos = service.getTutteRichieste();

        assertEquals(3, dtos.size());
        assertTrue(dtos.stream().anyMatch(d -> "FERIE".equals(d.getTipo())));
        assertTrue(dtos.stream().anyMatch(d -> "PERMESSO".equals(d.getTipo())));
        assertTrue(dtos.stream().anyMatch(d -> "SCAMBIO".equals(d.getTipo())));
    }

    // ─── getRichiesteCapiDaApprovare ─────────────────────────────────────────

    @Test
    @DisplayName("getRichiesteCapiDaApprovare: lista vuota → DTO vuoti")
    void getRichiesteCapiDaApprovare_listaVuota_restituisceListaVuota() throws Exception {
        assertTrue(service.getRichiesteCapiDaApprovare().isEmpty());
    }

    @Test
    @DisplayName("getRichiesteCapiDaApprovare: capo reparto con ferie → DTO FERIE")
    void getRichiesteCapiDaApprovare_capoRepartoConFerie_restituisceDTO() throws Exception {
        richiestaDAO.tutte.add(ferie(1, 1, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3)));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteCapiDaApprovare();

        assertEquals(1, dtos.size(), "Operatore 1 è capo del reparto 10, la sua ferie deve apparire");
        assertEquals("FERIE", dtos.get(0).getTipo());
    }

    @Test
    @DisplayName("getRichiesteCapiDaApprovare: operatore non-capo → escluso")
    void getRichiesteCapiDaApprovare_operatoreNonCapo_escluso() throws Exception {
        Operatore op99 = operatore(99, "Test", "Test", 10);
        operatoreDAO.operatori.put(99, op99);
        richiestaDAO.tutte.add(ferie(1, 99, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3)));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteCapiDaApprovare();

        assertTrue(dtos.isEmpty(), "Operatore non-capo non deve apparire");
    }

    @Test
    @DisplayName("getRichiesteCapiDaApprovare: capo reparto con permesso → DTO PERMESSO")
    void getRichiesteCapiDaApprovare_capoRepartoConPermesso_restituisceDTO() throws Exception {
        richiestaDAO.tutte.add(permesso(2, 1, LocalDate.now().plusDays(1), TipoPermesso.MALATTIA, 4));

        List<RichiestaGestioneDTO> dtos = service.getRichiesteCapiDaApprovare();

        assertEquals(1, dtos.size());
        assertEquals("PERMESSO", dtos.get(0).getTipo());
    }

    // ─── getGiorniFerieRimanenti ──────────────────────────────────────────────

    @Test
    @DisplayName("getGiorniFerieRimanenti: nessuna ferie usata → 26")
    void getGiorniFerieRimanenti_nessunFerieUsate_restituisce26() throws Exception {
        assertEquals(26, service.getGiorniFerieRimanenti(1, 2025));
    }

    @Test
    @DisplayName("getGiorniFerieRimanenti: 20 ferie usate → 6 rimanenti")
    void getGiorniFerieRimanenti_ferieUsate_restituisceRimanenti() throws Exception {
        richiestaDAO.giorniFerie.put(1, 20);

        assertEquals(6, service.getGiorniFerieRimanenti(1, 2025));
    }

    @Test
    @DisplayName("getGiorniFerieRimanenti: oltre massimo → 0 (non negativo)")
    void getGiorniFerieRimanenti_oltreMassimo_restituisce0() throws Exception {
        richiestaDAO.giorniFerie.put(1, 30);

        assertEquals(0, service.getGiorniFerieRimanenti(1, 2025), "Non può essere negativo");
    }

    // ─── noArgConstructor ────────────────────────────────────────────────────

    @Test
    @DisplayName("costruttore no-arg istanzia il servizio senza eccezioni")
    void noArgConstructor_istanziaServizio() {
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> new GestioneRichiesteService());
    }

    // ─── backward-compat extractDescrizione / extractEsito ──────────────────

    @Test
    @DisplayName("getDescrizioneRichiesta: nota senza tag (backward compat) → restituisce nota intera")
    void getDescrizioneRichiesta_notaSenzaTag_restituisceNota() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3));
        r.setNote("Nota senza prefisso");
        String desc = service.getDescrizioneRichiesta(r);
        assertEquals("Nota senza prefisso", desc);
    }

    @Test
    @DisplayName("getEsitoRichiesta: RIFIUTATA senza tag ESITO → restituisce nota come esito")
    void getEsitoRichiesta_rifiutataBackwardCompat_restituisceNota() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3));
        r.setStato(StatoRichiesta.RIFIUTATA);
        r.setNote("Motivazione vecchio formato");
        String esito = service.getEsitoRichiesta(r);
        assertEquals("Motivazione vecchio formato", esito);
    }

    @Test
    @DisplayName("getEsitoRichiesta: APPROVATA senza tag ESITO → restituisce 'Approvata'")
    void getEsitoRichiesta_approvataBackwardCompat_restituisceApprovata() throws Exception {
        RichiestaFerie r = ferie(1, 1, LocalDate.now(), LocalDate.now().plusDays(3));
        r.setStato(StatoRichiesta.APPROVATA);
        r.setNote("Nota approvazione senza tag");
        String esito = service.getEsitoRichiesta(r);
        assertEquals("Approvata", esito);
    }

    // ─── hasFerieCollegaSovrapposte ───────────────────────────────────────────

    @Test
    @DisplayName("hasFerieCollegaSovrapposte: operatore inesistente → false")
    void hasFerieCollegaSovrapposte_operatoreNonEsiste_returnFalse() throws Exception {
        assertFalse(service.hasFerieCollegaSovrapposte(999, LocalDate.now(), LocalDate.now().plusDays(3)));
    }

    @Test
    @DisplayName("hasFerieCollegaSovrapposte: nessuna sovrapposizione → false")
    void hasFerieCollegaSovrapposte_nessunaSovrapposizione_returnFalse() throws Exception {
        assertFalse(service.hasFerieCollegaSovrapposte(1, LocalDate.now(), LocalDate.now().plusDays(3)));
    }

    @Test
    @DisplayName("hasFerieCollegaSovrapposte: sovrapposizione presente → true")
    void hasFerieCollegaSovrapposte_sovrapposizionePresente_returnTrue() throws Exception {
        richiestaDAO.ferieCollegaSovrapposteResult = true;

        assertTrue(service.hasFerieCollegaSovrapposte(1, LocalDate.now(), LocalDate.now().plusDays(3)));
    }

    // ─── factory helpers ────────────────────────────────────────────────────

    private static RichiestaFerie ferie(int id, int idOp, LocalDate inizio, LocalDate fine) {
        return new RichiestaFerie(id, idOp, LocalDate.now(), StatoRichiesta.IN_ATTESA, "", inizio, fine);
    }

    private static RichiestaPermesso permesso(int id, int idOp, LocalDate data,
                                               TipoPermesso tipo, int ore) {
        return new RichiestaPermesso(id, idOp, LocalDate.now(), StatoRichiesta.IN_ATTESA,
                "", data, tipo, ore);
    }

    private static RichiestaScambio scambio(int id, int idOp,
                                             int idTurnoP, int idTurnoD, int idOpDest) {
        return new RichiestaScambio(id, idOp, LocalDate.now(), StatoRichiesta.IN_ATTESA,
                "", idTurnoP, idTurnoD, idOpDest);
    }

    private static Operatore operatore(int id, String nome, String cognome, int idReparto) {
        return new Operatore(id, nome, cognome, "CF" + id, LocalDate.of(1985, 1, 1),
                nome.toLowerCase() + "@example.com", "0000000000", "MAT" + id,
                idReparto, TipoContratto.TEMPO_INDETERMINATO, LocalDate.of(2020, 1, 1));
    }

    // ─── stub DAO / service interni ──────────────────────────────────────────

    /**
     * Stub di RichiestaDAO in-memory che supporta tutte le query usate da
     * {@link GestioneRichiesteService}. Traccia gli id aggiornati per permettere
     * ai test di verificare che l'operazione di update sia stata invocata.
     */
    private static class StubRichiestaDAO implements RichiestaDAO {
        final List<Richiesta> tutte = new ArrayList<>();
        final java.util.Set<Integer> aggiornate = new java.util.HashSet<>();
        final Map<StatoRichiesta, List<Richiesta>> perStato = new HashMap<>();
        final Map<Integer, List<Richiesta>> scambiRicevutiDestinatario = new HashMap<>();

        @Override public Optional<Richiesta> findById(Integer id) {
            return tutte.stream().filter(r -> r.getId() == id).findFirst();
        }
        @Override public List<Richiesta> findAll() { return new ArrayList<>(tutte); }
        @Override public void save(Richiesta r) { tutte.add(r); }
        @Override public void update(Richiesta r) {
            aggiornate.add(r.getId());
            tutte.removeIf(x -> x.getId() == r.getId());
            tutte.add(r);
        }
        @Override public void delete(Integer id) { tutte.removeIf(r -> r.getId() == id); }
        @Override public List<Richiesta> findByOperatore(int idOp) {
            return tutte.stream().filter(r -> r.getIdOperatore() == idOp).toList();
        }
        @Override public List<Richiesta> findByStato(StatoRichiesta stato) {
            return perStato.getOrDefault(stato, List.of());
        }
        final Map<Integer, List<Richiesta>> perReparto = new HashMap<>();
        boolean ferieCollegaSovrapposteResult = false;
        final Map<Integer, Integer> giorniFerie = new HashMap<>();

        @Override public List<Richiesta> findByRepartoInAttesa(int idReparto) { return perReparto.getOrDefault(idReparto, List.of()); }
        @Override public List<Richiesta> findScambiRicevutiInAttesa(int idOpDest) {
            return scambiRicevutiDestinatario.getOrDefault(idOpDest, List.of());
        }
        @Override public int countGiorniFerieApprovati(int idOperatore, int anno) { return giorniFerie.getOrDefault(idOperatore, 0); }
        @Override public boolean existsFerieCollegaSovrapposte(int idReparto, int idOperatoreEscluso, LocalDate inizio, LocalDate fine) { return ferieCollegaSovrapposteResult; }
    }

    /**
     * Stub di OperatoreDAO in-memory indicizzato per id.
     * Fornisce i dati degli operatori durante la costruzione dei DTO di risposta.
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
     * Stub di RepartoDAO in-memory indicizzato per id.
     * Usato da {@link GestioneRichiesteService} per risolvere il nome del reparto
     * e il capo reparto durante la costruzione dei DTO e l'invio di notifiche.
     */
    private static class StubRepartoDAO implements RepartoDAO {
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
     * Stub di UtenteDAO in-memory indicizzato per id operatore.
     * Usato da {@link GestioneRichiesteService} per trovare l'utente associato
     * a un operatore durante l'invio di notifiche post-azione.
     */
    private static class StubUtenteDAO implements UtenteDAO {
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

    /**
     * Stub di TurnoDAO in-memory indicizzato per id.
     * Supporta {@code findById} e {@code update} usati da {@link GestioneRichiesteService}
     * durante lo swap fisico dei turni all'approvazione di una {@link RichiestaScambio}.
     */
    private static class StubTurnoDAO implements TurnoDAO {
        final Map<Integer, Turno> turni = new HashMap<>();

        @Override public Optional<Turno> findById(Integer id) { return Optional.ofNullable(turni.get(id)); }
        @Override public List<Turno> findAll() { return new ArrayList<>(turni.values()); }
        @Override public void save(Turno e) { turni.put(e.getId(), e); }
        @Override public void update(Turno e) { turni.put(e.getId(), e); }
        @Override public void delete(Integer id) { turni.remove(id); }
        @Override public List<Turno> findByOperatore(int id) { return turni.values().stream().filter(t -> t.getIdOperatore() == id).toList(); }
        @Override public List<Turno> findByRepartoEPeriodo(int idR, LocalDate i, LocalDate f) { return List.of(); }
        @Override public List<Turno> findByOperatoreEPeriodo(int id, LocalDate i, LocalDate f) { return List.of(); }
        @Override public int deleteByRepartoEPeriodo(int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException { return 0; }
    }

    /**
     * Stub di INotificaService che assorbe silenziosamente tutte le notifiche
     * inviate da {@link GestioneRichiesteService} senza connessione RMI né DB.
     * Raccoglie le notifiche inviate per eventuali verifiche future.
     */
    private static class StubNotificaService implements INotificaService {
        final List<String> notificheInviate = new ArrayList<>();

        @Override public void inviaNotifica(int id, TipoNotifica t, String titolo, String msg) { notificheInviate.add(titolo); }
        @Override public void inviaNotifica(int id, TipoNotifica t, String titolo, String msg,
                it.unipmn.hrp.enums.CanalNotifica c) { notificheInviate.add(titolo); }
        @Override public void inviaNotificaARuolo(Ruolo r, TipoNotifica t, String titolo, String msg) { notificheInviate.add(titolo); }
        @Override public List<it.unipmn.hrp.model.Notifica> getNotificheUtente(int id) { return List.of(); }
        @Override public List<it.unipmn.hrp.model.Notifica> getNotificheNonLette(int id) { return List.of(); }
        @Override public int countNonLette(int id) { return 0; }
        @Override public void segnaLetta(int id) { }
        @Override public void segnaLetteTutte(int id) { }
        @Override public void eliminaNotifica(int id) { }
        @Override public void generaReminderTurni() { }
        @Override public void generaAlertCertificazioni() { }
        @Override public void generaAlertRichiesteInAttesa(int giorni) { }
    }
}
