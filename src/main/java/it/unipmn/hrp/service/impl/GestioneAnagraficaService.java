package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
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
import it.unipmn.hrp.enums.StatoRichiesta;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.util.CodiceFiscaleValidator;
import it.unipmn.hrp.util.SessionManager;

/**
 * Gestisco le operazioni CRUD sugli operatori sanitari, comprendendo registrazione, modifica ed eliminazione logica.
 * In fase di modifica coordino la sincronizzazione automatica con i reparti coinvolti, la rimozione dei turni futuri
 * nel vecchio reparto e il rifiuto automatico delle richieste in attesa, delegando ai rispettivi DAO.
 * Verifico la validità del codice fiscale tramite {@code CodiceFiscaleValidator} e applico controlli sulle date
 * per garantire la coerenza anagrafica. Sono esposta via RMI come implementazione di {@code IGestioneAnagraficaService}.
 *
 * @author Pietro Mezzatesta
 */
public class GestioneAnagraficaService extends UnicastRemoteObject implements IGestioneAnagraficaService {

    private static final Logger log = LoggerFactory.getLogger(GestioneAnagraficaService.class);

    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO repartoDAO;
    private final UtenteDAO utenteDAO;
    private final TurnoDAO turnoDAO;
    private final RichiestaDAO richiestaDAO;

    /**
     * Inizializzo il service istanziando le implementazioni concrete di tutti i DAO necessari.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public GestioneAnagraficaService() throws RemoteException {
        this.operatoreDAO = new OperatoreDAOImpl();
        this.repartoDAO = new RepartoDAOImpl();
        this.utenteDAO = new UtenteDAOImpl();
        this.turnoDAO = new TurnoDAOImpl();
        this.richiestaDAO = new RichiestaDAOImpl();
    }

    @SuppressWarnings("unused")
    GestioneAnagraficaService(OperatoreDAO operatoreDAO,
                              RepartoDAO repartoDAO,
                              UtenteDAO utenteDAO,
                              TurnoDAO turnoDAO,
                              RichiestaDAO richiestaDAO) throws RemoteException {
        this.operatoreDAO = Objects.requireNonNull(operatoreDAO, "operatoreDAO");
        this.repartoDAO = Objects.requireNonNull(repartoDAO, "repartoDAO");
        this.utenteDAO = Objects.requireNonNull(utenteDAO, "utenteDAO");
        this.turnoDAO = Objects.requireNonNull(turnoDAO, "turnoDAO");
        this.richiestaDAO = Objects.requireNonNull(richiestaDAO, "richiestaDAO");
    }

    /**
     * Registro un nuovo operatore dopo aver validato il codice fiscale, le date anagrafiche e l'assenza di duplicati.
     *
     * @param operatore l'operatore da registrare con tutti i dati obbligatori valorizzati
     * @throws DatabaseException se esiste già un operatore con lo stesso codice fiscale o in caso di errore DB
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void registraOperatore(Operatore operatore) throws DatabaseException, RemoteException {
        if (!CodiceFiscaleValidator.isValido(operatore.getCodiceFiscale())) {
            throw new IllegalArgumentException("Codice fiscale non valido: " + operatore.getCodiceFiscale());
        }
        validaDateOperatore(operatore);
        // Controllo duplicato CF (UC2 seq. 8b)
        List<Operatore> esistenti = operatoreDAO.findByCodiceFiscale(operatore.getCodiceFiscale());
        if (esistenti != null && !esistenti.isEmpty()) {
            throw new DatabaseException("Operatore già presente con codice fiscale: " + operatore.getCodiceFiscale());
        }
        operatoreDAO.save(operatore);
        log.info("Operatore registrato: matricola={} cf={}", operatore.getMatricola(), operatore.getCodiceFiscale());
    }

    /**
     * Modifico i dati di un operatore esistente, gestendo automaticamente il cambio reparto con
     * rimozione dei turni futuri nel vecchio reparto e rifiuto delle richieste in attesa.
     *
     * @param op l'operatore con i dati aggiornati; l'id deve corrispondere a un operatore esistente
     * @throws DatabaseException se l'operatore non esiste o in caso di errore DB
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void modificaOperatore(Operatore op) throws DatabaseException, RemoteException {
        log.debug("Inizio modificaOperatore: id={}", op.getId());
        validaDateOperatore(op);

        Operatore opVecchio = operatoreDAO.findById(op.getId())
            .orElseThrow(() -> new IllegalArgumentException("Operatore non trovato: " + op.getId()));
        
        int idRepartoVecchio = opVecchio.getIdReparto();
        int idRepartoNuovo = op.getIdReparto();
        Optional<Utente> utenteAssoc = utenteDAO.findByIdOperatore(op.getId());
        boolean eCapoReparto = utenteAssoc.isPresent() && utenteAssoc.get().getRuolo() != null
            && "CAPO_REPARTO".equals(utenteAssoc.get().getRuolo().name());

        log.debug("modificaOperatore id={} idRepartoVecchio={} idRepartoNuovo={} eCapoReparto={}",
                op.getId(), idRepartoVecchio, idRepartoNuovo, eCapoReparto);

        operatoreDAO.update(op);
        log.debug("Operatore aggiornato: id={}", op.getId());

        if (idRepartoVecchio > 0 && idRepartoNuovo > 0 && idRepartoVecchio != idRepartoNuovo) {
            log.debug("Reparto cambiato per operatore {}: {} -> {}", op.getId(), idRepartoVecchio, idRepartoNuovo);
            
            // Rimuovi solo i turni FUTURI dell'operatore nel vecchio reparto (storico mantenuto per HR)
            try {
                List<it.unipmn.hrp.model.Turno> turniVecchioReparto = turnoDAO.findByRepartoEPeriodo(
                    idRepartoVecchio, LocalDate.now(), LocalDate.of(2100, 12, 31));
                for (it.unipmn.hrp.model.Turno t : turniVecchioReparto) {
                    if (t.getIdOperatore() == op.getId()) {
                        turnoDAO.delete(t.getId());
                        log.info("Turno futuro rimosso - operatore={} data={} reparto={}", op.getId(), t.getData(), idRepartoVecchio);
                    }
                }
            } catch (DatabaseException | RuntimeException e) {
                log.warn("Errore rimozione turni futuri dal vecchio reparto {}: {}", idRepartoVecchio, e.getMessage());
            }

            // Auto-rifiuta richieste IN_ATTESA dell'operatore (ferie, permessi, scambi proposti)
            try {
                List<Richiesta> richiesteOp = richiestaDAO.findByOperatore(op.getId());
                for (Richiesta r : richiesteOp) {
                    if (StatoRichiesta.IN_ATTESA.equals(r.getStato())) {
                        r.rifiuta();
                        r.setNote((r.getNote() != null && !r.getNote().isBlank()
                                ? r.getNote() + " | " : "") + "Rifiutata automaticamente per cambio reparto");
                        richiestaDAO.update(r);
                        log.info("Richiesta {} rifiutata automaticamente per cambio reparto - operatore={}", r.getId(), op.getId());
                    }
                }
                // Auto-rifiuta scambi dove l'operatore è destinatario
                List<Richiesta> scambiRicevuti = richiestaDAO.findScambiRicevutiInAttesa(op.getId());
                for (Richiesta r : scambiRicevuti) {
                    r.rifiuta();
                    r.setNote((r.getNote() != null && !r.getNote().isBlank()
                            ? r.getNote() + " | " : "") + "Rifiutata automaticamente per cambio reparto del destinatario");
                    richiestaDAO.update(r);
                    log.info("Scambio {} rifiutato automaticamente per cambio reparto destinatario={}", r.getId(), op.getId());
                }
            } catch (DatabaseException | RuntimeException e) {
                log.warn("Errore rifiuto automatico richieste per cambio reparto: {}", e.getMessage());
            }
            
            try {
                Optional<Reparto> repartoVecchioOpt = repartoDAO.findById(idRepartoVecchio);
                if (repartoVecchioOpt.isPresent()) {
                    Reparto repartoVecchio = repartoVecchioOpt.get();
                    log.debug("Reparto vecchio id={} capo={}", repartoVecchio.getId(), repartoVecchio.getIdCapoReparto());
                    if (repartoVecchio.getIdCapoReparto() == op.getId()) {
                        log.debug("Operatore {} era capo del reparto {}, rimozione in corso", op.getId(), repartoVecchio.getId());
                        repartoVecchio.setIdCapoReparto(0);
                        repartoDAO.update(repartoVecchio);
                    }
                }
            } catch (DatabaseException | RuntimeException e) {
                log.warn("Errore sincronizzazione reparto vecchio {}: {}", idRepartoVecchio, e.getMessage());
            }

            try {
                Optional<Reparto> repartoNuovoOpt = repartoDAO.findById(idRepartoNuovo);
                if (repartoNuovoOpt.isPresent()) {
                    Reparto repartoNuovo = repartoNuovoOpt.get();
                    log.debug("Reparto nuovo id={} capo={}", repartoNuovo.getId(), repartoNuovo.getIdCapoReparto());
                    if (eCapoReparto) {
                        if (repartoNuovo.getIdCapoReparto() > 0 && repartoNuovo.getIdCapoReparto() != op.getId()) {
                            log.debug("Sostituzione capo reparto {} con operatore {}", repartoNuovo.getIdCapoReparto(), op.getId());
                        } else {
                            log.debug("Assegnazione operatore {} come nuovo capo reparto {}", op.getId(), repartoNuovo.getId());
                        }
                        repartoNuovo.setIdCapoReparto(op.getId());
                        repartoDAO.update(repartoNuovo);
                    } else {
                        log.debug("Operatore {} non e capo reparto: nessuna modifica al reparto nuovo {}", op.getId(), repartoNuovo.getId());
                    }
                }
            } catch (DatabaseException | RuntimeException e) {
                log.warn("Errore sincronizzazione reparto nuovo {}: {}", idRepartoNuovo, e.getMessage());
            }
        } else {
            log.debug("Nessun cambio reparto per operatore {}", op.getId());
        }

        log.debug("Fine modificaOperatore: id={}", op.getId());
        // Log dettagliato delle modifiche (chi, cosa, quando)
        String user = SessionManager.getInstance().getUtenteCorrente() != null
                ? SessionManager.getInstance().getUtenteCorrente().getUsername() : "anonymous";
        StringBuilder changes = new StringBuilder();
        if (!equalsNullable(opVecchio.getNome(), op.getNome())) changes.append("nome: ").append(opVecchio.getNome()).append("->").append(op.getNome()).append("; ");
        if (!equalsNullable(opVecchio.getCognome(), op.getCognome())) changes.append("cognome: ").append(opVecchio.getCognome()).append("->").append(op.getCognome()).append("; ");
        if (!equalsNullable(opVecchio.getCodiceFiscale(), op.getCodiceFiscale())) changes.append("codice_fiscale: ").append(opVecchio.getCodiceFiscale()).append("->").append(op.getCodiceFiscale()).append("; ");
        if (!equalsNullable(opVecchio.getEmail(), op.getEmail())) changes.append("email: ").append(opVecchio.getEmail()).append("->").append(op.getEmail()).append("; ");
        if (!equalsNullable(opVecchio.getTelefono(), op.getTelefono())) changes.append("telefono: ").append(opVecchio.getTelefono()).append("->").append(op.getTelefono()).append("; ");
        if (!equalsNullable(opVecchio.getMatricola(), op.getMatricola())) changes.append("matricola: ").append(opVecchio.getMatricola()).append("->").append(op.getMatricola()).append("; ");
        if (opVecchio.getIdReparto() != op.getIdReparto()) changes.append("id_reparto: ").append(opVecchio.getIdReparto()).append("->").append(op.getIdReparto()).append("; ");
        if (opVecchio.getTipoContratto() != op.getTipoContratto()) changes.append("tipo_contratto: ").append(opVecchio.getTipoContratto()).append("->").append(op.getTipoContratto()).append("; ");
        if (!equalsNullable(opVecchio.getDataAssunzione(), op.getDataAssunzione())) changes.append("data_assunzione: ").append(opVecchio.getDataAssunzione()).append("->").append(op.getDataAssunzione()).append("; ");
        log.info("Operatore modificato: id={} by {} changes={}", op.getId(), user, changes.toString());
    }

    /**
     * Confronto due oggetti considerando il caso in cui entrambi siano null come uguali.
     *
     * @param a primo oggetto da confrontare
     * @param b secondo oggetto da confrontare
     * @return true se i due oggetti sono uguali o entrambi null
     */
    private boolean equalsNullable(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }

    /**
     * Disattivo un operatore tramite soft-delete, verificando preventivamente l'assenza di turni futuri assegnati.
     *
     * @param id identificativo dell'operatore da disattivare
     * @throws DatabaseException se l'operatore ha turni futuri assegnati o in caso di errore DB
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void eliminaOperatore(int id) throws DatabaseException, RemoteException {
        // Verifica turni futuri assegnati (UC15) prima della disattivazione
        List<it.unipmn.hrp.model.Turno> turni = turnoDAO.findByOperatore(id);
        boolean haTurniFuturi = turni.stream().anyMatch(t -> !t.getData().isBefore(LocalDate.now()));
        if (haTurniFuturi) {
            throw new DatabaseException("L'operatore ha turni futuri assegnati. Rimuovere o ripianificare i turni prima della disattivazione.");
        }
        operatoreDAO.delete(id);
        log.info("Operatore disattivato (soft-delete): id={}", id);
    }
    /**
     * Restituisco l'operatore corrispondente all'id indicato, avvolto in un {@code Optional}.
     *
     * @param id identificativo dell'operatore
     * @return Optional contenente l'operatore se trovato, vuoto altrimenti
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public Optional<Operatore> getOperatore(int id) throws DatabaseException, RemoteException { return operatoreDAO.findById(id); }

    /**
     * Restituisco la lista di tutti gli operatori presenti nel sistema, inclusi quelli disattivati.
     *
     * @return lista completa degli operatori
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public List<Operatore> getTuttiOperatori()    throws DatabaseException, RemoteException { return operatoreDAO.findAll(); }

    /**
     * Restituisco la lista degli operatori appartenenti al reparto indicato.
     *
     * @param idReparto identificativo del reparto
     * @return lista degli operatori del reparto
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override public List<Operatore> getOperatoriReparto(int idReparto) throws DatabaseException, RemoteException { return operatoreDAO.findByReparto(idReparto); }

    /**
     * Verifico la coerenza delle date anagrafiche dell'operatore: data di nascita nel passato con almeno 16 anni
     * e data di assunzione non futura.
     *
     * @param operatore l'operatore di cui validare le date
     * @throws IllegalArgumentException se una delle date non supera la validazione
     */
    private void validaDateOperatore(Operatore operatore) {
        LocalDate oggi = LocalDate.now();
        if (operatore.getDataNascita() != null && operatore.getDataNascita().isAfter(oggi)) {
            throw new IllegalArgumentException("La data di nascita non può essere successiva a oggi.");
        }
        if (operatore.getDataNascita() != null && operatore.getDataNascita().isAfter(oggi.minusYears(16))) {
            throw new IllegalArgumentException("L'operatore deve avere almeno 16 anni di età.");
        }
        if (operatore.getDataAssunzione() != null && operatore.getDataAssunzione().isAfter(oggi)) {
            throw new IllegalArgumentException("La data di assunzione non può essere successiva a oggi.");
        }
    }
}