package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.RichiestaDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.RichiestaDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.model.RichiestaScambio;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.service.interfaces.INotificaService;

/**
 * Gestisco il workflow completo delle richieste di ferie, permessi e scambi turno nel sistema HRP.
 * Implemento le fasi di creazione, approvazione e rifiuto da parte del capo reparto e del personale HR,
 * con notifiche automatiche agli utenti coinvolti tramite {@code INotificaService}.
 * In caso di approvazione di uno scambio eseguo lo swap fisico dei turni nel database tramite {@code TurnoDAO}.
 * Sono esposta via RMI come implementazione di {@code IGestioneRichiesteService}.
 *
 * @author Ossama Boulakhdar
 */
public class GestioneRichiesteService extends UnicastRemoteObject implements IGestioneRichiesteService {

    private static final Logger log = LoggerFactory.getLogger(GestioneRichiesteService.class);
    private static final String NOTE_DESC_PREFIX = "DESC::";
    private static final String NOTE_ESITO_PREFIX = "ESITO::";
    private static final int MAX_GIORNI_FERIE_CCNL = 26;

    private final RichiestaDAO richiestaDAO;
    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO   repartoDAO;
    private final UtenteDAO    utenteDAO;
    private final TurnoDAO     turnoDAO;
    private final INotificaService notificaService;

    /**
     * Inizializzo il service istanziando le implementazioni concrete dei DAO e del servizio di notifica.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    @SuppressWarnings("unused")
    public GestioneRichiesteService() throws RemoteException {
        this.richiestaDAO    = new RichiestaDAOImpl();
        this.operatoreDAO    = new OperatoreDAOImpl();
        this.repartoDAO      = new RepartoDAOImpl();
        this.utenteDAO       = new UtenteDAOImpl();
        this.turnoDAO        = new TurnoDAOImpl();
        this.notificaService = new NotificaService();
    }

    /** Costruttore per i test: inietta le dipendenze senza connessione DB. */
    GestioneRichiesteService(RichiestaDAO richiestaDAO, OperatoreDAO operatoreDAO,
                              RepartoDAO repartoDAO, UtenteDAO utenteDAO,
                              TurnoDAO turnoDAO, INotificaService notificaService) throws RemoteException {
        this.richiestaDAO    = richiestaDAO;
        this.operatoreDAO    = operatoreDAO;
        this.repartoDAO      = repartoDAO;
        this.utenteDAO       = utenteDAO;
        this.turnoDAO        = turnoDAO;
        this.notificaService = notificaService;
    }

    /**
     * Creo una nuova richiesta di ferie, la persisto nel database e notifico il capo reparto e il personale HR.
     *
     * @param r la richiesta di ferie da creare con operatore e periodo valorizzati
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public void creaRichiestaFerie(RichiestaFerie r) throws DatabaseException, RemoteException {
        r.setNote(composeNote(extractDescrizione(r), ""));
        richiestaDAO.save(r);
        log.info("Richiesta FERIE creata: operatore={}", r.getIdOperatore());
        notificaCapoReparto(r.getIdOperatore(),
                TipoNotifica.RICHIESTA_IN_ATTESA,
                "Nuova richiesta ferie",
                "Un operatore ha richiesto ferie dal " + r.getDataInizio() + " al " + r.getDataFine());
    }

    /**
     * Creo una nuova richiesta di permesso, la persisto nel database e notifico il capo reparto e il personale HR.
     *
     * @param r la richiesta di permesso da creare con operatore e data valorizzati
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public void creaRichiestaPermesso(RichiestaPermesso r) throws DatabaseException, RemoteException {
        r.setNote(composeNote(extractDescrizione(r), ""));
        richiestaDAO.save(r);
        log.info("Richiesta PERMESSO creata: operatore={}", r.getIdOperatore());
        notificaCapoReparto(r.getIdOperatore(),
                TipoNotifica.RICHIESTA_IN_ATTESA,
                "Nuova richiesta permesso",
                "Un operatore ha richiesto un permesso per il " + r.getData());
    }

    /**
     * Creo una nuova richiesta di scambio turno, la persisto nel database e notifico il collega destinatario.
     *
     * @param r la richiesta di scambio con proponente, destinatario e turni da scambiare valorizzati
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public void creaRichiestaScambio(RichiestaScambio r) throws DatabaseException, RemoteException {
        r.setNote(composeNote(extractDescrizione(r), ""));
        richiestaDAO.save(r);
        log.info("Richiesta SCAMBIO creata: operatore={}", r.getIdOperatore());
        // Notifica il destinatario dello scambio
        notificaUtenteDiOperatore(r.getIdOperatoreDesiderato(),
                TipoNotifica.SCAMBIO_TURNO_RICEVUTO,
                "Proposta scambio turno",
                "Hai ricevuto una proposta di scambio turno da un collega.");
    }

    /**
     * Approvo la richiesta indicata, aggiorno lo stato nel database e, nel caso di uno scambio, eseguo
     * fisicamente lo swap dei turni tra i due operatori coinvolti, notificando tutti gli interessati.
     *
     * @param idRichiesta identificativo della richiesta da approvare
     * @throws DatabaseException se la richiesta non esiste o in caso di errore DB
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void approvaRichiesta(int idRichiesta) throws DatabaseException, RemoteException {
        Optional<Richiesta> opt = richiestaDAO.findById(idRichiesta);
        if (opt.isEmpty()) throw new DatabaseException("Richiesta non trovata: " + idRichiesta);
        Richiesta r = opt.get();
        String descrizione = extractDescrizione(r);
        r.approva();
        r.setNote(composeNote(descrizione, "Approvata dal responsabile"));
        richiestaDAO.update(r);
        // Se è uno scambio, esegui lo swap fisico dei turni nel DB
        if (r instanceof RichiestaScambio rs) {
            Optional<Turno> t1Opt = turnoDAO.findById(rs.getIdTurnoProponente());
            Optional<Turno> t2Opt = turnoDAO.findById(rs.getIdTurnoDesiderato());
            if (t1Opt.isPresent() && t2Opt.isPresent()) {
                Turno t1 = t1Opt.get();
                Turno t2 = t2Opt.get();
                int op1 = t1.getIdOperatore();
                int op2 = t2.getIdOperatore();
                t1.setIdOperatore(op2);
                t2.setIdOperatore(op1);
                turnoDAO.update(t1);
                turnoDAO.update(t2);
                log.info("Turni scambiati: turno{}(op{}) <-> turno{}(op{})", t1.getId(), op2, t2.getId(), op1);
            }
            notificaUtenteDiOperatore(rs.getIdOperatoreDesiderato(),
                    TipoNotifica.APPROVAZIONE_RICHIESTA,
                    "Scambio turno approvato",
                    "Lo scambio di turno è stato approvato dal responsabile.");
        }
        notificaUtenteDiOperatore(r.getIdOperatore(),
                TipoNotifica.APPROVAZIONE_RICHIESTA,
                "Richiesta approvata",
                "La tua richiesta è stata approvata dal responsabile.");
    }

    /**
     * Rifiuto la richiesta indicata, registro la motivazione nel campo note e notifico l'operatore richiedente.
     *
     * @param idRichiesta identificativo della richiesta da rifiutare
     * @param motivazione testo che spiega il motivo del rifiuto
     * @throws DatabaseException se la richiesta non esiste o in caso di errore DB
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void rifiutaRichiesta(int idRichiesta, String motivazione) throws DatabaseException, RemoteException {
        Optional<Richiesta> opt = richiestaDAO.findById(idRichiesta);
        if (opt.isEmpty()) throw new DatabaseException("Richiesta non trovata: " + idRichiesta);
        Richiesta r = opt.get();
        String descrizione = extractDescrizione(r);
        r.rifiuta();
        r.setNote(composeNote(descrizione, motivazione));
        richiestaDAO.update(r);
        notificaUtenteDiOperatore(r.getIdOperatore(),
                TipoNotifica.RIFIUTO_RICHIESTA,
                "Richiesta rifiutata",
                "La tua richiesta è stata rifiutata: " + motivazione);
    }

    /**
     * Registro l'assenso del collega destinatario allo scambio e notifico il capo reparto per l'approvazione finale.
     *
     * @param idRichiesta identificativo della richiesta di scambio accettata dal destinatario
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void accettaScambioDestinatario(int idRichiesta) throws DatabaseException, RemoteException {
        Optional<Richiesta> opt = richiestaDAO.findById(idRichiesta);
        if (opt.isPresent() && opt.get() instanceof RichiestaScambio rs) {
            rs.setAccettataDestinatario(true);
            richiestaDAO.update(rs);
            // Notifica il capo reparto del proponente per l'approvazione finale
            notificaCapoReparto(rs.getIdOperatore(),
                    TipoNotifica.RICHIESTA_IN_ATTESA,
                    "Scambio turno in attesa di approvazione",
                    "Un operatore del tuo reparto ha ricevuto l'assenso per uno scambio turno. Approva o rifiuta.");
        }
    }

    /**
     * Arricchisco il DTO con l'identificativo e il nome del reparto a cui appartiene l'operatore indicato.
     *
     * @param dto il DTO da completare con i dati del reparto
     * @param idOperatore identificativo dell'operatore di cui recuperare il reparto
     * @throws DatabaseException in caso di errore di accesso al database
     */
    private void arricchisciReparto(RichiestaGestioneDTO dto, int idOperatore) throws DatabaseException {
        Optional<Operatore> op = operatoreDAO.findById(idOperatore);
        if (op.isPresent()) {
            Operatore operatore = op.get();
            dto.setIdReparto(operatore.getIdReparto());
            repartoDAO.findById(operatore.getIdReparto())
                    .ifPresent(rep -> dto.setRepartoNome(rep.getNome()));
        }
    }

    /**
     * Arricchisco il DTO con la descrizione inserita dall'operatore e la motivazione dell'esito estratte dal campo note.
     *
     * @param dto il DTO da completare
     * @param richiesta la richiesta da cui estrarre i dettagli
     */
    private void arricchisciDettagliRichiesta(RichiestaGestioneDTO dto, Richiesta richiesta) {
        dto.setDescrizioneRichiesta(extractDescrizione(richiesta));
        dto.setMotivazioneEsito(extractEsito(richiesta));
    }

    /**
     * Compongo il testo del campo note combinando la descrizione della richiesta e la motivazione dell'esito
     * con prefissi strutturati per consentire l'estrazione successiva.
     *
     * @param descrizione testo inserito dall'operatore alla creazione della richiesta
     * @param esito motivazione dell'approvazione o del rifiuto, vuota se ancora in attesa
     * @return stringa formattata da salvare nel campo note
     */
    private String composeNote(String descrizione, String esito) {
        String d = descrizione == null ? "" : descrizione.trim();
        String e = esito == null ? "" : esito.trim();
        if (e.isEmpty()) {
            return NOTE_DESC_PREFIX + d;
        }
        return NOTE_DESC_PREFIX + d + "\n" + NOTE_ESITO_PREFIX + e;
    }

    /**
     * Estraggo il valore associato al prefisso indicato dal testo strutturato del campo note.
     *
     * @param note contenuto del campo note della richiesta
     * @param prefix prefisso da cercare (es. "DESC::" o "ESITO::")
     * @return il testo che segue il prefisso, oppure stringa vuota se non trovato
     */
    private String extractFromTagged(String note, String prefix) {
        if (note == null || note.isBlank()) return "";
        for (String line : note.split("\\R")) {
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length()).trim();
            }
        }
        return "";
    }

    /**
     * Estraggo la descrizione inserita dall'operatore dal campo note della richiesta, con supporto
     * alla compatibilità con il formato precedente privo di prefissi strutturati.
     *
     * @param richiesta la richiesta da cui estrarre la descrizione
     * @return testo della descrizione, oppure stringa vuota se assente
     */
    private String extractDescrizione(Richiesta richiesta) {
        String note = richiesta.getNote();
        if (note == null || note.isBlank()) return "";

        String tagged = extractFromTagged(note, NOTE_DESC_PREFIX);
        if (!tagged.isBlank()) return tagged;

        // Backward compatibility: storico vecchio senza tag.
        if (richiesta.getStato() == StatoRichiesta.RIFIUTATA) {
            return "";
        }
        return note.trim();
    }

    /**
     * Estraggo la motivazione dell'esito dal campo note della richiesta, con supporto alla compatibilità
     * con il formato precedente in cui le note contenevano direttamente la motivazione del rifiuto.
     *
     * @param richiesta la richiesta da cui estrarre la motivazione dell'esito
     * @return testo dell'esito, oppure stringa vuota se assente
     */
    private String extractEsito(Richiesta richiesta) {
        String note = richiesta.getNote();
        if (note == null || note.isBlank()) return "";

        String tagged = extractFromTagged(note, NOTE_ESITO_PREFIX);
        if (!tagged.isBlank()) return tagged;

        // Backward compatibility: nei rifiuti storici il campo note conteneva la motivazione.
        if (richiesta.getStato() == StatoRichiesta.RIFIUTATA) {
            return note.trim();
        }
        if (richiesta.getStato() == StatoRichiesta.APPROVATA) {
            return "Approvata";
        }
        return "";
    }

    /**
     * Registro il rifiuto del collega destinatario allo scambio, impostando la motivazione predefinita.
     *
     * @param idRichiesta identificativo della richiesta di scambio rifiutata dal destinatario
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void rifiutaScambioDestinatario(int idRichiesta) throws DatabaseException, RemoteException {
        rifiutaRichiesta(idRichiesta, "Rifiutato dal destinatario");
    }

    /**
     * Restituisco la lista di tutte le richieste con stato IN_ATTESA, arricchite con nome operatore e reparto.
     *
     * @return lista dei DTO delle richieste in attesa di approvazione
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<RichiestaGestioneDTO> getTutteRichiesteInAttesa() throws DatabaseException, RemoteException {
        List<Richiesta> lista = richiestaDAO.findByStato(it.unipmn.hrp.enums.StatoRichiesta.IN_ATTESA);
        List<RichiestaGestioneDTO> dtos = new ArrayList<>();
        for (Richiesta r : lista) {
            Optional<Operatore> op = operatoreDAO.findById(r.getIdOperatore());
            String nome = op.map(o -> o.getNome() + " " + o.getCognome()).orElse("N/D");
            if (r instanceof RichiestaFerie rf) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "FERIE", rf.getDataInizio(), rf.getDataFine(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaPermesso rp) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "PERMESSO", rp.getData(), rp.getData(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaScambio) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "SCAMBIO", r.getDataRichiesta(), r.getDataRichiesta(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            }
        }
        return dtos;
    }

    /**
     * Restituisco le richieste in attesa degli operatori del reparto indicato, escludendo quelle dei capi reparto
     * (di competenza HR) e gli scambi non ancora accettati dal destinatario.
     *
     * @param idReparto identificativo del reparto di cui visualizzare le richieste
     * @return lista dei DTO delle richieste visibili al capo reparto
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<RichiestaGestioneDTO> getRichiesteInAttesaReparto(int idReparto) throws DatabaseException, RemoteException {
        List<Richiesta> lista = richiestaDAO.findByRepartoInAttesa(idReparto);
        List<RichiestaGestioneDTO> dtos = new ArrayList<>();
        for (Richiesta r : lista) {
            Optional<Utente> utenteRichiedente = utenteDAO.findByIdOperatore(r.getIdOperatore());
            if (utenteRichiedente.isPresent() && utenteRichiedente.get().getRuolo() == Ruolo.CAPO_REPARTO) {
                // Le richieste dei capi reparto sono approvate da HR, non dal capo reparto.
                continue;
            }
            Optional<Operatore> op = operatoreDAO.findById(r.getIdOperatore());
            String nome = op.map(o -> o.getNome() + " " + o.getCognome()).orElse("N/D");
            if (r instanceof RichiestaFerie rf) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "FERIE", rf.getDataInizio(), rf.getDataFine(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaPermesso rp) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "PERMESSO", rp.getData(), rp.getData(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaScambio rs) {
                // Il capo reparto vede lo scambio solo dopo che il destinatario ha accettato
                if (!rs.isAccettataDestinatario()) continue;
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "SCAMBIO", r.getDataRichiesta(), r.getDataRichiesta(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            }
        }
        return dtos;
    }

    /**
     * Restituisco tutte le richieste presentate da un operatore, indipendentemente dallo stato.
     *
     * @param idOperatore identificativo dell'operatore
     * @return lista delle richieste dell'operatore
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<Richiesta> getRichiesteOperatore(int idOperatore) throws DatabaseException, RemoteException {
        return richiestaDAO.findByOperatore(idOperatore);
    }

    /**
     * Restituisco le proposte di scambio turno ricevute dall'operatore indicato che sono ancora in attesa di risposta.
     *
     * @param idOperatoreDestinatario identificativo dell'operatore destinatario dello scambio
     * @return lista delle richieste di scambio in attesa di accettazione
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<RichiestaScambio> getScambiRicevutiInAttesa(int idOperatoreDestinatario) throws DatabaseException, RemoteException {
        List<RichiestaScambio> result = new ArrayList<>();
        for (Richiesta r : richiestaDAO.findScambiRicevutiInAttesa(idOperatoreDestinatario)) {
            if (r instanceof RichiestaScambio rs) {
                result.add(rs);
            }
        }
        return result;
    }

    /**
     * Restituisco tutte le richieste presenti nel sistema in tutti gli stati, arricchite con nome operatore e reparto.
     * Questa vista è destinata al personale HR per il monitoraggio complessivo.
     *
     * @return lista completa dei DTO delle richieste
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
        public List<RichiestaGestioneDTO> getTutteRichieste() throws DatabaseException, RemoteException {
        List<Richiesta> lista = richiestaDAO.findAll();
        List<RichiestaGestioneDTO> dtos = new ArrayList<>();
        for (Richiesta r : lista) {
            Optional<Operatore> op = operatoreDAO.findById(r.getIdOperatore());
            String nome = op.map(o -> o.getNome() + " " + o.getCognome()).orElse("N/D");
            if (r instanceof RichiestaFerie rf) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "FERIE", rf.getDataInizio(), rf.getDataFine(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaPermesso rp) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "PERMESSO", rp.getData(), rp.getData(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            } else if (r instanceof RichiestaScambio) {
                RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                    r.getId(), nome, "SCAMBIO", r.getDataRichiesta(), r.getDataRichiesta(), r.getStato());
                arricchisciDettagliRichiesta(dto, r);
                arricchisciReparto(dto, r.getIdOperatore());
                dtos.add(dto);
            }
        }
        return dtos;
    }

    /**
     * Restituisco le richieste in attesa presentate dai capi reparto, di esclusiva competenza del personale HR.
     * Gli scambi turno dei capi reparto sono esclusi da questa lista.
     *
     * @return lista dei DTO delle richieste dei capi reparto in attesa di approvazione HR
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
        public List<RichiestaGestioneDTO> getRichiesteCapiDaApprovare() throws DatabaseException, RemoteException {
        List<Richiesta> lista = richiestaDAO.findAll();
        List<RichiestaGestioneDTO> dtos = new ArrayList<>();
        for (Richiesta r : lista) {
            if (r.getStato() != null && r.getStato().name().equals("IN_ATTESA")) {
                Optional<Operatore> op = operatoreDAO.findById(r.getIdOperatore());
                if (op.isPresent()) {
                    Operatore oper = op.get();
                    // controlla se l'operatore è capo reparto
                    Optional<Reparto> repOpt = repartoDAO.findByCapoReparto(oper.getId());
                    if (repOpt.isPresent()) {
                        // Gli scambi dei capi reparto sono gestiti tra il capo e il collega, non da HR
                        if (r instanceof RichiestaScambio) continue;
                        String nome = oper.getNome() + " " + oper.getCognome();
                        if (r instanceof RichiestaFerie rf) {
                            RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                                r.getId(), nome, "FERIE", rf.getDataInizio(), rf.getDataFine(), r.getStato());
                            arricchisciDettagliRichiesta(dto, r);
                            dto.setIdReparto(oper.getIdReparto());
                            repartoDAO.findById(oper.getIdReparto()).ifPresent(rep -> dto.setRepartoNome(rep.getNome()));
                            dtos.add(dto);
                        } else if (r instanceof RichiestaPermesso rp) {
                            RichiestaGestioneDTO dto = new RichiestaGestioneDTO(
                                r.getId(), nome, "PERMESSO", rp.getData(), rp.getData(), r.getStato());
                            arricchisciDettagliRichiesta(dto, r);
                            dto.setIdReparto(oper.getIdReparto());
                            repartoDAO.findById(oper.getIdReparto()).ifPresent(rep -> dto.setRepartoNome(rep.getNome()));
                            dtos.add(dto);
                        }
                    }
                }
            }
        }
        return dtos;
    }

    /**
     * Restituisco il numero di giorni di ferie ancora disponibili per l'operatore nell'anno indicato,
     * calcolato sottraendo i giorni già approvati dal massimo CCNL di 26 giorni annui.
     *
     * @param idOperatore identificativo dell'operatore
     * @param anno anno solare di riferimento
     * @return giorni di ferie rimanenti, mai negativo
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public int getGiorniFerieRimanenti(int idOperatore, int anno) throws DatabaseException, RemoteException {
        int usati = richiestaDAO.countGiorniFerieApprovati(idOperatore, anno);
        return Math.max(0, MAX_GIORNI_FERIE_CCNL - usati);
    }

    /**
     * Verifico se nel reparto dell'operatore esiste già almeno una richiesta di ferie approvata o in attesa
     * che si sovrappone al periodo indicato, per segnalare potenziali carenze di personale.
     *
     * @param idOperatore identificativo dell'operatore richiedente
     * @param inizio data di inizio del periodo da verificare
     * @param fine data di fine del periodo da verificare
     * @return true se almeno un collega dello stesso reparto ha ferie sovrapposte
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public boolean hasFerieCollegaSovrapposte(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        Optional<Operatore> opOpt = operatoreDAO.findById(idOperatore);
        if (opOpt.isEmpty()) return false;
        int idReparto = opOpt.get().getIdReparto();
        return richiestaDAO.existsFerieCollegaSovrapposte(idReparto, idOperatore, inizio, fine);
    }

    /**
     * Restituisco la descrizione testuale inserita dall'operatore al momento della creazione della richiesta.
     *
     * @param richiesta la richiesta di cui estrarre la descrizione
     * @return testo della descrizione, oppure stringa vuota se assente
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public String getDescrizioneRichiesta(Richiesta richiesta) throws DatabaseException, RemoteException {
        return extractDescrizione(richiesta);
    }

    /**
     * Restituisco la motivazione dell'approvazione o del rifiuto della richiesta.
     *
     * @param richiesta la richiesta di cui estrarre la motivazione dell'esito
     * @return testo della motivazione, oppure stringa vuota se la richiesta è ancora in attesa
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public String getEsitoRichiesta(Richiesta richiesta) throws DatabaseException, RemoteException {
        return extractEsito(richiesta);
    }

    // ─── Helpers notifiche ────────────────────────────────────────────────────

    /** Invia notifica all'utente che gestisce l'operatore (dal suo account). */
    private void notificaUtenteDiOperatore(int idOperatore, TipoNotifica tipo,
                                            String titolo, String messaggio) {
        try {
            Optional<Utente> u = utenteDAO.findByIdOperatore(idOperatore);
            u.ifPresent(utente -> {
                try { notificaService.inviaNotifica(utente.getId(), tipo, titolo, messaggio); }
                catch (DatabaseException | RuntimeException | java.rmi.RemoteException e) { log.warn("Notifica non inviata a operatore {}: {}", idOperatore, e.getMessage()); }
            });
        } catch (DatabaseException | RuntimeException e) {
            log.warn("Errore ricerca utente per operatore {}: {}", idOperatore, e.getMessage());
        }
    }

    /**
     * Notifica il capo del reparto dell'operatore + tutti gli utenti HR.
     * Cerca: operatore → idReparto → reparto.idCapoReparto → utente del capo.
     */
    private void notificaCapoReparto(int idOperatoreMittente, TipoNotifica tipo,
                                      String titolo, String messaggio) {
        try {
            Optional<Utente> mittenteUtente = utenteDAO.findByIdOperatore(idOperatoreMittente);
            boolean mittenteCapoReparto = mittenteUtente.isPresent()
                    && mittenteUtente.get().getRuolo() == Ruolo.CAPO_REPARTO;

            // 1. Trova il reparto dell'operatore
            Optional<Operatore> opOpt = operatoreDAO.findById(idOperatoreMittente);
            if (opOpt.isPresent() && !mittenteCapoReparto) {
                int idReparto = opOpt.get().getIdReparto();
                Optional<Reparto> repOpt = repartoDAO.findById(idReparto);
                if (repOpt.isPresent()) {
                    int idCapoOperatore = repOpt.get().getIdCapoReparto();
                    // 2. Notifica il capo del reparto specifico
                    Optional<Utente> capoUtente = utenteDAO.findByIdOperatore(idCapoOperatore);
                    capoUtente.ifPresent(u -> {
                        try { notificaService.inviaNotifica(u.getId(), tipo, titolo, messaggio); }
                        catch (DatabaseException | RuntimeException | java.rmi.RemoteException e) { log.warn("Notifica capo non inviata: {}", e.getMessage()); }
                    });
                }
            }
            // 3. Notifica sempre tutti gli utenti HR
            try { notificaService.inviaNotificaARuolo(Ruolo.HR, tipo, titolo, messaggio); }
            catch (DatabaseException | RuntimeException | java.rmi.RemoteException e) { log.warn("Notifica CAPO_REPARTO/HR non inviata: {}", e.getMessage()); }
        } catch (DatabaseException | RuntimeException e) {
            log.warn("Notifica CAPO_REPARTO/HR non inviata: {}", e.getMessage());
        }
    }
}