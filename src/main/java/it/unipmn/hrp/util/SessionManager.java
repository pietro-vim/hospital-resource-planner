package it.unipmn.hrp.util;

import java.time.Duration;
import java.time.LocalDateTime;

import it.unipmn.hrp.dto.UtenteSessioneDTO;

/**
 * Gestisco la sessione dell'utente autenticato tramite il pattern Singleton thread-safe.
 * Tengo traccia dell'identità corrente attraverso {@link it.unipmn.hrp.dto.UtenteSessioneDTO}
 * e monitoro l'ultima attività per invalidare automaticamente le sessioni inattive dopo
 * il timeout configurato in {@link AppConfig} (default 30 minuti). Vengo usato dai controller
 * JavaFX per verificare l'identità corrente e da {@link it.unipmn.hrp.Main} al logout.
 *
 * @author Ossama Boulakhdar
 */
public class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();
    private volatile UtenteSessioneDTO utenteCorrente;
    private volatile LocalDateTime ultimaAttivita;

    /** Costruttore privato: impedisce l'istanziazione diretta, uso getInstance(). */
    private SessionManager() {}

    /**
     * Restituisce l'unica istanza del SessionManager.
     * @return istanza Singleton del gestore di sessione
     */
    public static SessionManager getInstance() { return INSTANCE; }

    /**
     * Restituisce il DTO dell'utente attualmente autenticato, oppure {@code null} se nessuno è loggato.
     * @return dati dell'utente in sessione
     */
    public UtenteSessioneDTO getUtenteCorrente() { return utenteCorrente; }

    /**
     * Apro la sessione per l'utente autenticato, memorizzando il DTO e registrando il timestamp di attività.
     * @param utente dati dell'utente appena autenticato
     */
    public synchronized void apriSessione(UtenteSessioneDTO utente) {
        this.utenteCorrente = utente;
        updateActivity();
    }

    /**
     * Chiudo la sessione corrente azzerando l'utente e il timestamp di attività.
     */
    public synchronized void chiudiSessione() {
        this.utenteCorrente = null;
        this.ultimaAttivita = null;
    }

    /**
     * Verifico se esiste una sessione attiva e non scaduta.
     * @return {@code true} se l'utente è autenticato e la sessione non è scaduta
     */
    public boolean isAutenticato() { return utenteCorrente != null && !isExpired(); }

    /**
     * Aggiorno il timestamp dell'ultima attività per rinnovare la finestra di timeout.
     */
    public synchronized void updateActivity() { this.ultimaAttivita = LocalDateTime.now(); }

    /**
     * Restituisce il timestamp dell'ultima attività registrata in sessione.
     * @return data e ora dell'ultima interazione, oppure {@code null} se nessuna sessione è aperta
     */
    public LocalDateTime getUltimaAttivita() { return ultimaAttivita; }

    /**
     * Leggo il timeout di sessione in minuti dalla configurazione dell'applicazione, default 30.
     * @return numero di minuti di inattività prima della scadenza automatica della sessione
     */
    private long getTimeoutMinutes() {
        try {
            return Integer.parseInt(AppConfig.getInstance().get("session.timeout.minutes", "30"));
        } catch (Exception ex) { return 30L; }
    }

    /**
     * Verifico se la sessione è scaduta per inattività confrontando il timestamp con il timeout configurato.
     * @return {@code true} se l'inattività supera il timeout, {@code false} altrimenti
     */
    public boolean isExpired() {
        if (ultimaAttivita == null) return false;
        Duration d = Duration.between(ultimaAttivita, LocalDateTime.now());
        return d.toMinutes() >= getTimeoutMinutes();
    }

    /**
     * Verifico lo stato della sessione e la chiudo automaticamente se risulta scaduta.
     * @return {@code true} se la sessione è ancora attiva, {@code false} se è stata chiusa per timeout
     */
    public synchronized boolean ensureActive() {
        if (isExpired()) {
            chiudiSessione();
            return false;
        }
        updateActivity();
        return true;
    }
}
