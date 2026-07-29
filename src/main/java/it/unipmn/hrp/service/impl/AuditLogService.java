package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.AuditLogDAO;
import it.unipmn.hrp.dao.impl.AuditLogDAOImpl;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.AuditLog;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.util.SessionManager;

/**
 * Gestisco la registrazione delle operazioni significative eseguite dagli utenti nel sistema HRP.
 * Persisto ogni evento tramite {@code AuditLogDAO}, associando automaticamente l'utente corrente
 * recuperato da {@code SessionManager}. Sono utilizzata dagli altri service ogni volta che occorre
 * tracciare un'azione rilevante per la sicurezza o per la conformità operativa.
 * Esposta via RMI come implementazione di {@code IAuditLogService}.
 *
 * @author Ossama Boulakhdar
 */
public class AuditLogService extends UnicastRemoteObject implements IAuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);
    private final AuditLogDAO auditLogDAO;

    /**
     * Inizializzo il service istanziando l'implementazione concreta di {@code AuditLogDAO}.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public AuditLogService() throws RemoteException {
        this.auditLogDAO = new AuditLogDAOImpl();
    }

    /**
     * Restituisco l'username dell'utente attualmente in sessione, oppure la stringa "SISTEMA" se nessuna sessione è attiva.
     *
     * @return username corrente o "SISTEMA"
     */
    private String utenteCorrente() {
        var u = SessionManager.getInstance().getUtenteCorrente();
        return u != null ? u.getUsername() : "SISTEMA";
    }

    /**
     * Registro un evento di audit senza indicare i valori precedente e successivo dell'entità modificata.
     *
     * @param tipo tipo di operazione eseguita
     * @param entita nome dell'entità coinvolta
     * @param idEntita identificativo dell'entità (può essere null)
     * @param descrizione testo descrittivo dell'operazione
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void registra(TipoAuditLog tipo, String entita, Integer idEntita,
                         String descrizione) throws DatabaseException, RemoteException {
        registra(tipo, entita, idEntita, descrizione, null, null);
    }

    /**
     * Registro un evento di audit includendo il valore precedente e quello nuovo dell'entità modificata,
     * utile per tracciare in modo completo le modifiche effettuate.
     *
     * @param tipo tipo di operazione eseguita
     * @param entita nome dell'entità coinvolta
     * @param idEntita identificativo dell'entità (può essere null)
     * @param descrizione testo descrittivo dell'operazione
     * @param vecchioValore valore dell'entità prima della modifica (può essere null)
     * @param nuovoValore valore dell'entità dopo la modifica (può essere null)
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void registra(TipoAuditLog tipo, String entita, Integer idEntita,
                         String descrizione, String vecchioValore,
                         String nuovoValore) throws DatabaseException, RemoteException {
        String entitaSafe = (entita == null || entita.isBlank()) ? "UNKNOWN" : entita.trim();
        String descrizioneSafe = (descrizione == null || descrizione.isBlank())
            ? "N/A"
            : descrizione;
        AuditLog entry = new AuditLog(utenteCorrente(), tipo, entitaSafe, idEntita, descrizioneSafe);
        entry.setVecchioValore(vecchioValore);
        entry.setNuovoValore(nuovoValore);
        auditLogDAO.save(entry);
        log.debug("Audit: {} {} #{} - {}", tipo, entitaSafe, idEntita, descrizioneSafe);
    }

    /**
     * Restituisco le ultime {@code n} voci di audit log ordinate per data decrescente.
     *
     * @param n numero massimo di voci da restituire
     * @return lista delle voci di audit log più recenti
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<AuditLog> getUltime(int n) throws DatabaseException, RemoteException {
        return auditLogDAO.findAll(n);
    }

    /**
     * Restituisco tutte le voci di audit log relative a una specifica entità e al suo identificativo.
     *
     * @param entita nome dell'entità (es. "TURNO", "OPERATORE")
     * @param idEntita identificativo numerico dell'entità
     * @return lista delle voci di audit log corrispondenti
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<AuditLog> getByEntita(String entita, int idEntita) throws DatabaseException, RemoteException {
        return auditLogDAO.findByEntita(entita, idEntita);
    }

    /**
     * Restituisco le voci di audit log comprese nell'intervallo di date specificato (estremi inclusi).
     *
     * @param dal data di inizio del periodo di ricerca
     * @param al data di fine del periodo di ricerca
     * @return lista delle voci di audit log nel periodo
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<AuditLog> getByPeriodo(LocalDate dal, LocalDate al) throws DatabaseException, RemoteException {
        return auditLogDAO.findByPeriodo(dal, al);
    }

    /**
     * Restituisco tutte le voci di audit log generate da un determinato utente.
     *
     * @param username username dell'utente di cui recuperare le voci
     * @return lista delle voci di audit log associate all'utente
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<AuditLog> getByUtente(String username) throws DatabaseException, RemoteException {
        return auditLogDAO.findByUsername(username);
    }
}
