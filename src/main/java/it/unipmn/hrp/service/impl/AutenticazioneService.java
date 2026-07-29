package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IAutenticazioneService;
import it.unipmn.hrp.util.PasswordHasher;
import it.unipmn.hrp.util.SessionManager;

/**
 * Gestisco il processo di autenticazione degli utenti nel sistema HRP, comprendendo login e logout.
 * Verifico le credenziali tramite hashing SHA-256 con salt delegando a {@code PasswordHasher}, e applico
 * la protezione da forza bruta attraverso {@code GestioneUtentiAvanzataService} per rilevare e gestire i lockout.
 * In caso di accesso riuscito apro la sessione tramite {@code SessionManager} e registro l'evento nell'audit trail.
 * Sono esposta via RMI come implementazione di {@code IAutenticazioneService}.
 *
 * @author Pietro Mezzatesta
 */
public class AutenticazioneService extends UnicastRemoteObject implements IAutenticazioneService {

    private static final Logger log = LoggerFactory.getLogger(AutenticazioneService.class);

    private final UtenteDAO utenteDAO;
    private final GestioneUtentiAvanzataService utentiAvanzataService;
    private final AuditLogService auditLog;

    /**
     * Inizializzo il service con le implementazioni concrete dei DAO necessari e dei collaboratori.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public AutenticazioneService() throws RemoteException {
        this.utenteDAO = new UtenteDAOImpl();
        this.utentiAvanzataService = new GestioneUtentiAvanzataService();
        this.auditLog = new AuditLogService();
    }

    // Constructor for testing (lockout and audit disabled when utenteDAO injected)
    AutenticazioneService(UtenteDAO utenteDAO) throws RemoteException {
        this.utenteDAO = utenteDAO;
        this.utentiAvanzataService = null;
        this.auditLog = null;
    }

    /**
     * Eseguo il login verificando le credenziali, controllando il lockout e, in caso di successo,
     * apro la sessione tramite {@code SessionManager} e registro l'accesso nell'audit trail.
     *
     * @param username nome utente
     * @param password password in chiaro da verificare tramite hashing
     * @return DTO con i dati della sessione appena aperta
     * @throws AutenticazioneException se le credenziali non sono valide, l'account è disabilitato o in lockout
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public UtenteSessioneDTO login(String username, String password)
            throws AutenticazioneException, DatabaseException, RemoteException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new AutenticazioneException("Username e password sono obbligatori.");
        }

        // Verifica lockout prima di qualsiasi controllo password (protezione forza bruta)
        if (utentiAvanzataService != null) {
            try {
                if (utentiAvanzataService.isInLockout(username)) {
                    log.warn("Login bloccato - account in lockout: {}", username);
                    throw new AutenticazioneException(
                            "Account temporaneamente bloccato per troppi tentativi falliti. Riprovare più tardi.");
                }
            } catch (AutenticazioneException e) {
                throw e;
            } catch (Exception e) {
                log.debug("Verifica lockout fallita (tabella assente?): {}", e.getMessage());
            }
        }

        Optional<Utente> opt = utenteDAO.findByUsername(username);
        if (opt.isEmpty()) {
            log.warn("Login fallito - username sconosciuto: {}", username);
            registraTentativoFallito(username);
            throw new AutenticazioneException("Credenziali non valide.");
        }
        Utente utente = opt.get();
        if (!utente.isAttivo()) {
            log.warn("Login fallito - account disabilitato: {}", username);
            throw new AutenticazioneException("Account disabilitato. Contattare l'amministratore.");
        }
        if (!PasswordHasher.verifica(password, utente.getPasswordHash())) {
            log.warn("Login fallito - password errata: {}", username);
            registraTentativoFallito(username);
            throw new AutenticazioneException("Credenziali non valide.");
        }

        // Login riuscito: reset tentativi falliti
        if (utentiAvanzataService != null) {
            try {
                utentiAvanzataService.sblocca(utente.getId());
            } catch (Exception e) {
                log.debug("Reset lockout fallito (tabella assente?): {}", e.getMessage());
            }
        }

        UtenteSessioneDTO sessione = new UtenteSessioneDTO(
                utente.getId(), utente.getUsername(), utente.getRuolo(), utente.getIdOperatore());

        // Carica nome/cognome reale dall'anagrafica operatori
        if (utente.getIdOperatore() > 0) {
            try {
                OperatoreDAO operatoreDAO = new OperatoreDAOImpl();
                operatoreDAO.findById(utente.getIdOperatore()).ifPresent(op -> {
                    sessione.setNome(op.getNome());
                    sessione.setCognome(op.getCognome());
                });
            } catch (Exception e) {
                log.debug("Impossibile caricare nome operatore per utente {}: {}", username, e.getMessage());
            }
        }

        SessionManager.getInstance().apriSessione(sessione);

        // Registra login nell'audit trail
        if (auditLog != null) {
            try {
                auditLog.registra(TipoAuditLog.LOGIN, "UTENTE", utente.getId(),
                        "Login riuscito: " + username);
            } catch (Exception e) {
                log.debug("Audit login fallito: {}", e.getMessage());
            }
        }

        log.info("Login completato: utente={} ruolo={}", username, utente.getRuolo());
        return sessione;
    }

    /**
     * Chiudo la sessione corrente tramite {@code SessionManager} e registro l'evento di logout nell'audit trail.
     *
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void logout() throws RemoteException {
        UtenteSessioneDTO u = SessionManager.getInstance().getUtenteCorrente();
        if (u != null) {
            log.info("Logout: utente={}", u.getUsername());
            if (auditLog != null) {
                try {
                    auditLog.registra(TipoAuditLog.LOGOUT, "UTENTE", null,
                            "Logout: " + u.getUsername());
                } catch (Exception e) {
                    log.debug("Audit logout fallito: {}", e.getMessage());
                }
            }
        }
        SessionManager.getInstance().chiudiSessione();
    }

    /**
     * Incremento il contatore dei tentativi di accesso falliti per l'username indicato,
     * delegando la logica di lockout a {@code GestioneUtentiAvanzataService}.
     *
     * @param username nome utente che ha effettuato il tentativo fallito
     */
    private void registraTentativoFallito(String username) {
        if (utentiAvanzataService != null) {
            try {
                utentiAvanzataService.registraTentativoFallito(username);
            } catch (Exception e) {
                log.debug("Registrazione tentativo fallito non riuscita: {}", e.getMessage());
            }
        }
    }
}