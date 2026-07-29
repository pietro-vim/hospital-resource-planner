package it.unipmn.hrp.validation;

import java.util.List;

import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.impl.CertificazioneDAOImpl;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Turno;

/**
 * Implemento la regola di validazione che verifica la presenza di almeno una certificazione
 * non scaduta in capo all'operatore prima di assegnargli un turno.
 * Esisto per garantire che nessun operatore privo di abilitazioni valide venga inserito
 * nel piano turni, rispettando i requisiti di sicurezza clinica.
 * Collaboro con {@link it.unipmn.hrp.dao.CertificazioneDAO} per recuperare le certificazioni
 * dal database e con {@link RegolaValidazione} come contratto comune a tutte le regole CCNL.
 * La lista delle certificazioni può essere iniettata esternamente oppure caricata automaticamente
 * dal DAO al momento della validazione.
 *
 * @author Ossama Boulakhdar
 */
public class RegolaCertificazioniValide implements RegolaValidazione {

    private List<Certificazione> certificazioni;
    private final CertificazioneDAO certificazioneDAO;

    /**
     * Costruisco la regola inizializzando il DAO per il caricamento automatico delle certificazioni.
     */
    public RegolaCertificazioniValide() {
        this.certificazioneDAO = new CertificazioneDAOImpl();
    }

    /**
     * Costruisco la regola iniettando direttamente la lista di certificazioni da verificare.
     *
     * @param certificazioni lista di certificazioni dell'operatore da usare nella validazione
     */
    public RegolaCertificazioniValide(List<Certificazione> certificazioni) {
        this();
        this.certificazioni = certificazioni;
    }

    /**
     * Imposta la lista di certificazioni da usare nella prossima invocazione di {@link #valida}.
     *
     * @param certificazioni lista aggiornata di certificazioni dell'operatore
     */
    public void setCertificazioni(List<Certificazione> certificazioni) {
        this.certificazioni = certificazioni;
    }

    /**
     * Verifico che l'operatore del turno proposto possieda almeno una certificazione non scaduta,
     * caricando le certificazioni dal DAO se non sono state iniettate in precedenza.
     *
     * @param turno           turno che si vuole assegnare all'operatore
     * @param turniEsistenti  turni già assegnati all'operatore (non utilizzati da questa regola)
     * @return risultato della validazione con esito e messaggio di errore se la regola è violata
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        List<Certificazione> certificazioniDaVerificare = certificazioni;
        if (certificazioniDaVerificare == null) {
            try {
                certificazioniDaVerificare = certificazioneDAO.findByOperatore(turno.getIdOperatore());
            } catch (DatabaseException e) {
                return ValidationResult.errore("Impossibile verificare le certificazioni: " + e.getMessage());
            }
        }

        if (certificazioniDaVerificare.isEmpty()) {
            return ValidationResult.errore("L'operatore non possiede certificazioni registrate.");
        }
        boolean haValida = certificazioniDaVerificare.stream().anyMatch(Certificazione::isValida);
        if (!haValida) {
            return ValidationResult.errore("Nessuna certificazione valida per l'operatore.");
        }
        return ValidationResult.ok();
    }
}
