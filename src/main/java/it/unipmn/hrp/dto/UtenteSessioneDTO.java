package it.unipmn.hrp.dto;

import java.io.Serializable;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Rappresento i dati essenziali dell'utente attualmente autenticato nel sistema HRP,
 * mantenuti in sessione per tutta la durata della navigazione nell'applicazione.
 * Vengo usato dai controller JavaFX per determinare quali sezioni della dashboard
 * sono accessibili in base al ruolo dell'utente (HR, CAPO_REPARTO, PERSONALE_SANITARIO).
 * Collego l'account di accesso ({@code id}, {@code username}) all'anagrafica operatore
 * tramite {@code idOperatore}, consentendo di risalire rapidamente ai dati del dipendente.
 *
 * @author Pietro Mezzatesta
 */
public class UtenteSessioneDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int id;           // utenti.id (account ID)
    private String username;
    private Ruolo ruolo;
    private final int idOperatore; // Collegamento all'anagrafica
    private String nome;
    private String cognome;

    /**
     * Costruisco il DTO di sessione con i dati dell'utente appena autenticato.
     *
     * @param id l'identificativo dell'account utente nella tabella utenti
     * @param username il nome utente usato per l'accesso
     * @param ruolo il ruolo dell'utente che determina i permessi di accesso
     * @param idOperatore l'identificativo dell'operatore collegato all'account
     */
    public UtenteSessioneDTO(int id, String username, Ruolo ruolo, int idOperatore) {
        this.id = id;
        this.username = username;
        this.ruolo = ruolo;
        this.idOperatore = idOperatore;
    }

    /** @return l'identificativo dell'account utente nel database */
    public int getId() { return id; }

    /** @return lo username usato per l'accesso al sistema */
    public String getUsername() {
        return username;
    }

    /** @param username il nuovo username dell'utente */
    public void setUsername(String username) {
        this.username = username;
    }

    /** @return il ruolo dell'utente che determina i permessi di navigazione */
    public Ruolo getRuolo() {
        return ruolo;
    }

    /** @param ruolo il ruolo da assegnare all'utente in sessione */
    public void setRuolo(Ruolo ruolo) {
        this.ruolo = ruolo;
    }

    /** @return l'ID dell'operatore collegato all'account utente */
    public int getIdOperatore() {
        return idOperatore;
    }

    /** @return il nome dell'operatore collegato all'account */
    public String getNome() { return nome; }
    /** @param nome il nome dell'operatore */
    public void setNome(String nome) { this.nome = nome; }
    /** @return il cognome dell'operatore collegato all'account */
    public String getCognome() { return cognome; }
    /** @param cognome il cognome dell'operatore */
    public void setCognome(String cognome) { this.cognome = cognome; }

    /**
     * Restituisco il nome completo da visualizzare nell'interfaccia.
     * Se il nome è disponibile restituisco "Nome Cognome", altrimenti lo username.
     *
     * @return la stringa di visualizzazione per l'utente in sessione
     */
    public String getNomeVisualizzato() {
        if (nome != null && !nome.isBlank()) {
            return nome + (cognome != null && !cognome.isBlank() ? " " + cognome : "");
        }
        return username;
    }
}