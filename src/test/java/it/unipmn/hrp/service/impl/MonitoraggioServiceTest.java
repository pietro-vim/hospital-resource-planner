package it.unipmn.hrp.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.ContrattoDAO;
import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Contratto;

/**
 * Test unitari per {@link MonitoraggioService}.
 *
 * <p>Verifica il filtraggio per data sulle certificazioni e sui contratti in scadenza.
 * Entrambe le dipendenze ({@link CertificazioneDAO}, {@link ContrattoDAO}) sono sostituite
 * con stub in-memory per garantire deterministicità indipendente dalla data corrente.
 *
 * <p>I test usano date relative a {@code LocalDate.now()} per rimanere validi nel tempo.
 *
 * <p>Comunica con: {@link MonitoraggioService} (sistema under test),
 * {@link StubCertificazioneDAO} e {@link StubContrattoDAO}.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("MonitoraggioService – scadenze certificazioni e contratti")
class MonitoraggioServiceTest {

    /**
     * Verifica che solo le certificazioni con {@code dataScadenza} entro il limite
     * calcolato (oggi + giorniPreavviso) vengano restituite, escludendo quelle
     * che scadono oltre la finestra di allerta.
     * Setup: 1 cert scaduta ieri, 1 scade tra 10gg, 1 scade tra 60gg.
     * Con preavviso 30 giorni → 2 restituite.
     */
    @Test
    @DisplayName("getCertificazioniInScadenza: filtra per data entro il limite")
    void getCertificazioniInScadenza_restituisceEntroLimite() throws Exception {
        StubCertificazioneDAO certDAO = new StubCertificazioneDAO();
        certDAO.tutte.add(cert(1, LocalDate.now().minusDays(1)));   // già scaduta → entro limite
        certDAO.tutte.add(cert(2, LocalDate.now().plusDays(10)));   // scade tra 10gg → entro limite
        certDAO.tutte.add(cert(3, LocalDate.now().plusDays(60)));   // scade tra 60gg → oltre limite

        MonitoraggioService service = new MonitoraggioService(certDAO, new StubContrattoDAO());
        List<Certificazione> risultato = service.getCertificazioniInScadenza(30);

        assertEquals(2, risultato.size(),
                "Con preavviso 30gg devono essere restituite la cert scaduta e quella a 10gg");
    }

    /**
     * Quando tutte le certificazioni scadono ben oltre la finestra di allerta
     * il metodo deve restituire una lista vuota senza errori.
     */
    @Test
    @DisplayName("getCertificazioniInScadenza: nessuna in scadenza → lista vuota")
    void getCertificazioniInScadenza_tutteNelFuturo_listaVuota() throws Exception {
        StubCertificazioneDAO certDAO = new StubCertificazioneDAO();
        certDAO.tutte.add(cert(1, LocalDate.now().plusDays(90)));
        certDAO.tutte.add(cert(2, LocalDate.now().plusDays(120)));

        MonitoraggioService service = new MonitoraggioService(certDAO, new StubContrattoDAO());
        List<Certificazione> risultato = service.getCertificazioniInScadenza(30);

        assertTrue(risultato.isEmpty(),
                "Nessuna certificazione in scadenza entro 30gg → lista vuota attesa");
    }

    /**
     * Verifica che {@code getContrattiInScadenza} filtri i contratti la cui
     * {@code dataFine} è precedente o uguale alla data limite (oggi + giorni).
     * Setup: 1 contratto scaduto ieri, 1 scade tra 10gg, 1 scade tra 60gg.
     * Con preavviso 30 giorni → 2 restituiti.
     */
    @Test
    @DisplayName("getContrattiInScadenza: filtra per dataFine entro il limite")
    void getContrattiInScadenza_filtraPerDataFine() throws Exception {
        StubContrattoDAO contrattoDAO = new StubContrattoDAO();
        contrattoDAO.tutti.add(contratto(1, LocalDate.now().minusDays(1)));   // scaduto ieri
        contrattoDAO.tutti.add(contratto(2, LocalDate.now().plusDays(10)));   // scade presto
        contrattoDAO.tutti.add(contratto(3, LocalDate.now().plusDays(60)));   // scade lontano

        MonitoraggioService service = new MonitoraggioService(new StubCertificazioneDAO(), contrattoDAO);
        List<Contratto> risultato = service.getContrattiInScadenza(30);

        assertEquals(2, risultato.size(),
                "Con preavviso 30gg devono essere restituiti 2 contratti (scaduto + a 10gg)");
    }

    /**
     * I contratti a tempo indeterminato hanno {@code dataFine == null}; questi
     * non devono essere inclusi nell'elenco delle scadenze imminenti.
     */
    @Test
    @DisplayName("getContrattiInScadenza: contratto con dataFine null → escluso")
    void getContrattiInScadenza_dataFineNull_nonConteggiato() throws Exception {
        StubContrattoDAO contrattoDAO = new StubContrattoDAO();
        contrattoDAO.tutti.add(contrattoSenzaFine(1)); // dataFine = null
        contrattoDAO.tutti.add(contratto(2, LocalDate.now().plusDays(5)));

        MonitoraggioService service = new MonitoraggioService(new StubCertificazioneDAO(), contrattoDAO);
        List<Contratto> risultato = service.getContrattiInScadenza(30);

        assertEquals(1, risultato.size(),
                "Il contratto senza dataFine non deve essere incluso nelle scadenze");
    }

    /**
     * Con nessun contratto nel sistema il metodo deve restituire lista vuota.
     */
    @Test
    @DisplayName("getContrattiInScadenza: nessun contratto → lista vuota")
    void getContrattiInScadenza_nessunoPresente_listaVuota() throws Exception {
        MonitoraggioService service = new MonitoraggioService(
                new StubCertificazioneDAO(), new StubContrattoDAO());

        List<Contratto> risultato = service.getContrattiInScadenza(30);

        assertTrue(risultato.isEmpty(), "Nessun contratto presente → lista vuota attesa");
    }

    /** Verifica che il costruttore senza argomenti istanzi il servizio e non lanci eccezioni con il DB reale. */
    @Test
    @DisplayName("costruttore no-arg: istanziabile con DB reale senza eccezioni")
    void noArgConstructor_instantiatesWithRealDb() throws Exception {
        MonitoraggioService service = new MonitoraggioService();
        List<Certificazione> certs = service.getCertificazioniInScadenza(30);
        assertTrue(certs != null);
    }

    // ─── factory helpers ────────────────────────────────────────────────────

    /** Crea una certificazione con la sola dataScadenza rilevante per i test. */
    private static Certificazione cert(int id, LocalDate dataScadenza) {
        return new Certificazione(id, 1, TipoCertificazione.BLS,
                LocalDate.of(2020, 1, 1), dataScadenza, "Ente Test");
    }

    /** Crea un contratto a tempo determinato con la dataFine specificata. */
    private static Contratto contratto(int id, LocalDate dataFine) {
        return new Contratto(id, 1, TipoContratto.TEMPO_DETERMINATO,
                LocalDate.of(2020, 1, 1), dataFine, 36);
    }

    /** Crea un contratto senza dataFine (indeterminato), che non deve comparire in scadenza. */
    private static Contratto contrattoSenzaFine(int id) {
        return new Contratto(id, 1, TipoContratto.TEMPO_INDETERMINATO,
                LocalDate.of(2020, 1, 1), null, 36);
    }

    // ─── stub DAO interni ────────────────────────────────────────────────────

    /**
     * Stub di CertificazioneDAO che filtra le certificazioni dalla lista {@code tutte}
     * restituendo solo quelle con dataScadenza ≤ dataLimite.
     * Comunica con {@link MonitoraggioService} per la verifica delle scadenze imminenti.
     */
    private static class StubCertificazioneDAO implements CertificazioneDAO {
        final List<Certificazione> tutte = new ArrayList<>();

        @Override public Optional<Certificazione> findById(Integer id) { return tutte.stream().filter(c -> c.getId() == id).findFirst(); }
        @Override public List<Certificazione> findAll() { return new ArrayList<>(tutte); }
        @Override public void save(Certificazione e) { tutte.add(e); }
        @Override public void update(Certificazione e) { tutte.removeIf(c -> c.getId() == e.getId()); tutte.add(e); }
        @Override public void delete(Integer id) { tutte.removeIf(c -> c.getId() == id); }
        @Override public List<Certificazione> findByOperatore(int id) { return tutte.stream().filter(c -> c.getIdOperatore() == id).toList(); }
        @Override public List<Certificazione> findInScadenzaPrima(LocalDate limite) {
            return tutte.stream().filter(c -> c.getDataScadenza() != null && !c.getDataScadenza().isAfter(limite)).toList();
        }
    }

    /**
     * Stub di ContrattoDAO che espone tutti i contratti tramite {@code findAll()}.
     * La logica di filtro per scadenza è implementata in {@link MonitoraggioService}
     * a partire dal risultato di findAll, quindi lo stub non ha bisogno di filtrare.
     */
    private static class StubContrattoDAO implements ContrattoDAO {
        final List<Contratto> tutti = new ArrayList<>();

        @Override public Optional<Contratto> findById(Integer id) { return tutti.stream().filter(c -> c.getId() == id).findFirst(); }
        @Override public List<Contratto> findAll() { return new ArrayList<>(tutti); }
        @Override public void save(Contratto e) { tutti.add(e); }
        @Override public void update(Contratto e) { tutti.removeIf(c -> c.getId() == e.getId()); tutti.add(e); }
        @Override public void delete(Integer id) { tutti.removeIf(c -> c.getId() == id); }
        @Override public List<Contratto> findByOperatore(int id) { return tutti.stream().filter(c -> c.getIdOperatore() == id).toList(); }
        @Override public Optional<Contratto> findContattoAttivo(int id) { return tutti.stream().filter(c -> c.getIdOperatore() == id && c.isAttivo()).findFirst(); }
    }

}
