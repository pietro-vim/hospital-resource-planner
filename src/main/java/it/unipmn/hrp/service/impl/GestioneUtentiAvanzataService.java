package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.GruppoDAO;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dao.impl.GruppoDAOImpl;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Gruppo;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.IGestioneUtentiAvanzataService;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.DatabaseConnection;
import it.unipmn.hrp.util.PasswordHasher;

/**
 * Gestisco le operazioni avanzate sul ciclo di vita degli account utente del sistema HRP.
 * Mi occupo della creazione di nuovi utenti con hashing sicuro della password, del cambio e
 * reset della password, dell'abilitazione e disabilitazione degli account, e della gestione
 * del meccanismo di lockout dopo troppi tentativi di accesso falliti.
 * Collaboro con {@code UtenteDAO}, {@code OperatoreDAO} e {@code GruppoDAO} per la persistenza,
 * e con {@code IAuditLogService} per tracciare ogni operazione sensibile sul registro di audit.
 *
 * @author Ossama Boulakhdar
 */
public class GestioneUtentiAvanzataService extends UnicastRemoteObject implements IGestioneUtentiAvanzataService {

    private static final Logger log = LoggerFactory.getLogger(GestioneUtentiAvanzataService.class);

    private final UtenteDAO utenteDAO;
    private final OperatoreDAO operatoreDAO;
    private final GruppoDAO gruppoDAO;
    private final IAuditLogService auditLog;

    /**
     * Inizializzo il service creando le istanze concrete dei DAO e del servizio di audit log.
     *
     * @throws RemoteException se la registrazione RMI fallisce
     */
    public GestioneUtentiAvanzataService() throws RemoteException {
        this.utenteDAO = new UtenteDAOImpl();
        this.operatoreDAO = new OperatoreDAOImpl();
        this.gruppoDAO = new GruppoDAOImpl();
        this.auditLog  = new AuditLogService();
    }

    /** Costruttore per i test: inietta le dipendenze senza connessione DB. */
    GestioneUtentiAvanzataService(UtenteDAO utenteDAO, OperatoreDAO operatoreDAO,
                                   GruppoDAO gruppoDAO, IAuditLogService auditLog) throws RemoteException {
        this.utenteDAO    = utenteDAO;
        this.operatoreDAO = operatoreDAO;
        this.gruppoDAO    = gruppoDAO;
        this.auditLog     = auditLog;
    }

    /**
     * Creo un nuovo account utente verificando che lo username non sia già in uso e che
     * l'operatore associato esista. Genero un salt casuale e memorizzo solo l'hash della password.
     *
     * @param utente          oggetto utente da persistere, con username e ruolo già valorizzati
     * @param passwordChiaro  password in chiaro da hashare prima della memorizzazione
     * @throws DatabaseException       se si verifica un errore durante la scrittura su database
     * @throws RemoteException         se la chiamata RMI fallisce
     * @throws IllegalArgumentException se lo username è già esistente o l'operatore non esiste
     */
    @Override
    public void creaUtente(Utente utente, String passwordChiaro) throws DatabaseException, RemoteException {
        if (utenteDAO.existsByUsername(utente.getUsername())) {
            throw new IllegalArgumentException("Username già esistente: " + utente.getUsername());
        }
        if (utente.getIdOperatore() > 0 && operatoreDAO.findById(utente.getIdOperatore()).isEmpty()) {
            throw new IllegalArgumentException("Operatore associato non trovato: ID " + utente.getIdOperatore());
        }
        String salt = PasswordHasher.generaSalt();
        utente.setPasswordHash(PasswordHasher.hash(passwordChiaro, salt));
        utenteDAO.save(utente);
        auditLog.registra(TipoAuditLog.CREAZIONE, "UTENTE", null,
                "Utente creato: " + utente.getUsername());
    }

    /**
     * Permetto all'utente autenticato di cambiare la propria password verificando prima quella corrente.
     *
     * @param idUtente       identificativo dell'utente che richiede il cambio
     * @param vecchiaPassword password attuale in chiaro per la verifica di sicurezza
     * @param nuovaPassword  nuova password in chiaro che verrà hashata e salvata
     * @throws DatabaseException        se si verifica un errore durante la lettura o scrittura
     * @throws RemoteException          se la chiamata RMI fallisce
     * @throws IllegalArgumentException se l'utente non esiste o la password corrente è errata
     */
    @Override
    public void cambiaPassword(int idUtente, String vecchiaPassword,
                                String nuovaPassword) throws DatabaseException, RemoteException {
        Utente u = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new IllegalArgumentException("Utente non trovato: " + idUtente));
        if (!PasswordHasher.verifica(vecchiaPassword, u.getPasswordHash())) {
            throw new IllegalArgumentException("Password corrente non corretta.");
        }
        String salt = PasswordHasher.generaSalt();
        u.setPasswordHash(PasswordHasher.hash(nuovaPassword, salt));
        utenteDAO.update(u);
        auditLog.registra(TipoAuditLog.MODIFICA, "UTENTE", idUtente, "Password cambiata");
    }

    /**
     * Reimposto la password di un utente senza richiedere quella precedente, operazione riservata
     * agli amministratori. Azzero anche il lockout dell'account dopo il reset.
     *
     * @param idUtente      identificativo dell'utente di cui reimpostare la password
     * @param nuovaPassword nuova password in chiaro da hashare e salvare
     * @throws DatabaseException        se si verifica un errore durante l'aggiornamento
     * @throws RemoteException          se la chiamata RMI fallisce
     * @throws IllegalArgumentException se l'utente non esiste
     */
    @Override
    public void resetPassword(int idUtente, String nuovaPassword) throws DatabaseException, RemoteException {
        Utente u = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new IllegalArgumentException("Utente non trovato: " + idUtente));
        String salt = PasswordHasher.generaSalt();
        u.setPasswordHash(PasswordHasher.hash(nuovaPassword, salt));
        utenteDAO.update(u);
        resetLockout(idUtente);
        auditLog.registra(TipoAuditLog.MODIFICA, "UTENTE", idUtente, "Password resettata da admin");
    }

    /**
     * Disabilito un account utente impedendogli l'accesso al sistema senza eliminarlo dal database.
     *
     * @param idUtente identificativo dell'utente da disabilitare
     * @throws DatabaseException        se si verifica un errore durante l'aggiornamento
     * @throws RemoteException          se la chiamata RMI fallisce
     * @throws IllegalArgumentException se l'utente non esiste
     */
    @Override
    public void disabilitaUtente(int idUtente) throws DatabaseException, RemoteException {
        Utente u = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new IllegalArgumentException("Utente non trovato: " + idUtente));
        u.setAttivo(false);
        utenteDAO.update(u);
        auditLog.registra(TipoAuditLog.MODIFICA, "UTENTE", idUtente, "Account disabilitato");
        log.info("Utente {} disabilitato", u.getUsername());
    }

    /**
     * Riabilito un account precedentemente disabilitato e azzero il lockout, ripristinando
     * l'accesso al sistema per l'utente indicato.
     *
     * @param idUtente identificativo dell'utente da riabilitare
     * @throws DatabaseException        se si verifica un errore durante l'aggiornamento
     * @throws RemoteException          se la chiamata RMI fallisce
     * @throws IllegalArgumentException se l'utente non esiste
     */
    @Override
    public void riabilitaUtente(int idUtente) throws DatabaseException, RemoteException {
        Utente u = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new IllegalArgumentException("Utente non trovato: " + idUtente));
        u.setAttivo(true);
        utenteDAO.update(u);
        resetLockout(idUtente);
        auditLog.registra(TipoAuditLog.MODIFICA, "UTENTE", idUtente, "Account riabilitato");
        log.info("Utente {} riabilitato", u.getUsername());
    }

    /**
     * Incremento il contatore dei tentativi di accesso falliti per lo username indicato e,
     * se viene superata la soglia configurata, imposto un periodo di lockout automatico.
     *
     * @param username username dell'utente che ha effettuato un tentativo di accesso fallito
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento del contatore
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void registraTentativoFallito(String username) throws DatabaseException, RemoteException {
        int maxTentativi = Integer.parseInt(
                AppConfig.getInstance().get("login.max.tentativi", "5"));
        int lockoutMinuti = Integer.parseInt(
                AppConfig.getInstance().get("login.lockout.minuti", "15"));
        try (var conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE utenti SET failed_attempts = failed_attempts + 1 WHERE username=?")) {
            ps.setString(1, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore aggiornamento tentativi", e);
        }
        int tentativi = getTentativi(username);
        if (tentativi >= maxTentativi) {
            String lockoutFino = LocalDateTime.now().plusMinutes(lockoutMinuti).toString();
            try (var conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE utenti SET lockout_until=? WHERE username=?")) {
                ps.setString(1, lockoutFino);
                ps.setString(2, username);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new DatabaseException("Errore impostazione lockout", e);
            }
            log.warn("Account {} bloccato fino a {}", username, lockoutFino);
        }
    }

    /**
     * Sblocco manualmente un account in lockout azzerando il contatore dei tentativi falliti
     * e rimuovendo la data di scadenza del blocco.
     *
     * @param idUtente identificativo dell'utente da sbloccare
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void sblocca(int idUtente) throws DatabaseException, RemoteException {
        resetLockout(idUtente);
        auditLog.registra(TipoAuditLog.MODIFICA, "UTENTE", idUtente, "Account sbloccato manualmente");
    }

    /**
     * Verifico se l'account associato allo username è attualmente in lockout controllando
     * la data di scadenza del blocco rispetto all'ora corrente.
     *
     * @param username username dell'utente da verificare
     * @return {@code true} se l'account è bloccato, {@code false} altrimenti
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public boolean isInLockout(String username) throws DatabaseException, RemoteException {
        try (var conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT lockout_until FROM utenti WHERE username=?")) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String lockoutUntil = rs.getString("lockout_until");
                if (lockoutUntil == null) return false;
                return LocalDateTime.parse(lockoutUntil).isAfter(LocalDateTime.now());
            }
        } catch (SQLException e) {
            throw new DatabaseException("Errore verifica lockout", e);
        }
        return false;
    }

    /**
     * Restituisco la lista completa di tutti gli account utente presenti nel sistema.
     *
     * @return lista di tutti gli utenti registrati
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Utente> getTuttiGliUtenti() throws DatabaseException, RemoteException {
        return utenteDAO.findAll();
    }

    /**
     * Creo un nuovo gruppo utenti e registro l'operazione nel log di audit.
     *
     * @param gruppo oggetto gruppo da persistere, con il nome già valorizzato
     * @throws DatabaseException se si verifica un errore durante la scrittura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void creaGruppo(Gruppo gruppo) throws DatabaseException, RemoteException {
        gruppoDAO.save(gruppo);
        auditLog.registra(TipoAuditLog.CREAZIONE, "GRUPPO", null, "Gruppo creato: " + gruppo.getNome());
    }

    /**
     * Elimino un gruppo dal sistema registrando l'operazione nel log di audit.
     *
     * @param idGruppo identificativo del gruppo da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void eliminaGruppo(int idGruppo) throws DatabaseException, RemoteException {
        gruppoDAO.delete(idGruppo);
        auditLog.registra(TipoAuditLog.ELIMINAZIONE, "GRUPPO", idGruppo, "Gruppo eliminato");
    }

    /**
     * Aggiungo un utente a un gruppo esistente tramite il DAO dedicato.
     *
     * @param idUtente identificativo dell'utente da aggiungere
     * @param idGruppo identificativo del gruppo di destinazione
     * @throws DatabaseException se si verifica un errore durante l'operazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void aggiungiUtenteAGruppo(int idUtente, int idGruppo) throws DatabaseException, RemoteException {
        gruppoDAO.aggiungiUtente(idGruppo, idUtente);
    }

    /**
     * Rimuovo un utente da un gruppo tramite il DAO dedicato.
     *
     * @param idUtente identificativo dell'utente da rimuovere
     * @param idGruppo identificativo del gruppo da cui rimuoverlo
     * @throws DatabaseException se si verifica un errore durante l'operazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void rimuoviUtenteDaGruppo(int idUtente, int idGruppo) throws DatabaseException, RemoteException {
        gruppoDAO.rimuoviUtente(idGruppo, idUtente);
    }

    /**
     * Restituisco la lista completa di tutti i gruppi presenti nel sistema.
     *
     * @return lista di tutti i gruppi registrati
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Gruppo> getTuttiGruppi() throws DatabaseException, RemoteException {
        return gruppoDAO.findAll();
    }

    /**
     * Restituisco la lista dei gruppi a cui appartiene un determinato utente.
     *
     * @param idUtente identificativo dell'utente di cui cercare i gruppi
     * @return lista dei gruppi a cui l'utente è associato
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Gruppo> getGruppiUtente(int idUtente) throws DatabaseException, RemoteException {
        return gruppoDAO.findGruppiUtente(idUtente);
    }

    /**
     * Azzero il contatore dei tentativi falliti e rimuovo la data di lockout per l'utente indicato.
     *
     * @param idUtente identificativo dell'utente su cui eseguire il reset
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     */
    private void resetLockout(int idUtente) throws DatabaseException {
        try (var conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE utenti SET failed_attempts=0, lockout_until=NULL WHERE id=?")) {
            ps.setInt(1, idUtente);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore reset lockout", e);
        }
    }

    /**
     * Leggo il numero corrente di tentativi di accesso falliti per lo username indicato.
     *
     * @param username username dell'utente di cui leggere il contatore
     * @return numero di tentativi falliti, 0 se l'utente non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    private int getTentativi(String username) throws DatabaseException {
        try (var conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT failed_attempts FROM utenti WHERE username=?")) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt("failed_attempts") : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Errore lettura tentativi", e);
        }
    }
}
