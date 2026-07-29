package it.unipmn.hrp.model;

import java.io.Serializable;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Rappresento un account di accesso al sistema HRP. Conservo username, hash della password
 * (mai la password in chiaro), ruolo e il collegamento opzionale a un {@link Operatore}.
 * Il ruolo determina le funzionalità accessibili: HR, CAPO_REPARTO o PERSONALE_SANITARIO.
 * La persistenza è gestita da {@link it.unipmn.hrp.dao.impl.UtenteDAOImpl} e
 * l'autenticazione da {@link it.unipmn.hrp.service.impl.AutenticazioneService}.
 *
 * @author Pietro Mezzatesta
 */
public class Utente implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String username;
    private String passwordHash;
    private Ruolo ruolo;
    private int idOperatore;
    private boolean attivo;

    /**
     * Utente.
     */
    public Utente() { this.attivo = true; }

    /**
     * Utente.
     * @param id id
     * @param username username
     * @param passwordHash password hash
     * @param ruolo ruolo
     * @param idOperatore id operatore
     */
    public Utente(int id, String username, String passwordHash, Ruolo ruolo, int idOperatore) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.ruolo = ruolo;
        this.idOperatore = idOperatore;
        this.attivo = true;
    }

    /**
     * Restituisce id.
     * @return id
     */
    public int getId() { return id; }
    /**
     * Imposta id.
     * @param id id
     */
    public void setId(int id) { this.id = id; }
    /**
     * Restituisce username.
     * @return username
     */
    public String getUsername() { return username; }
    /**
     * Imposta username.
     * @param username username
     */
    public void setUsername(String username) { this.username = username; }
    /**
     * Restituisce password hash.
     * @return password hash
     */
    public String getPasswordHash() { return passwordHash; }
    /**
     * Imposta password hash.
     * @param ph ph
     */
    public void setPasswordHash(String ph) { this.passwordHash = ph; }
    /**
     * Restituisce ruolo.
     * @return ruolo
     */
    public Ruolo getRuolo() { return ruolo; }
    /**
     * Imposta ruolo.
     * @param ruolo ruolo
     */
    public void setRuolo(Ruolo ruolo) { this.ruolo = ruolo; }
    /**
     * Restituisce id operatore.
     * @return id operatore
     */
    public int getIdOperatore() { return idOperatore; }
    /**
     * Imposta id operatore.
     * @param id id
     */
    public void setIdOperatore(int id) { this.idOperatore = id; }
    /**
     * Verifica se attivo.
     * @return attivo
     */
    public boolean isAttivo() { return attivo; }
    /**
     * Imposta attivo.
     * @param attivo attivo
     */
    public void setAttivo(boolean attivo) { this.attivo = attivo; }
}
