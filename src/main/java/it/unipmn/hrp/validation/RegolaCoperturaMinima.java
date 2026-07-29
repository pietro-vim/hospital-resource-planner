package it.unipmn.hrp.validation;

import java.util.List;

import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.util.AppConfig;

/**
 * Implemento la regola che impedisce di assegnare un turno RIPOSO quando farlo
 * porterebbe la copertura attiva del reparto al di sotto del minimo configurato.
 * Esisto per garantire che ogni reparto abbia sempre il numero sufficiente di operatori
 * presenti in ogni fascia oraria, come previsto dalle politiche gestionali dell'ospedale.
 * Utilizzo {@link it.unipmn.hrp.dao.TurnoDAO} per recuperare i turni del giorno e
 * leggo la soglia minima dalla chiave {@code pianif.copertura.min} di {@link it.unipmn.hrp.util.AppConfig}.
 *
 * @author Pietro Mezzatesta
 */
public class RegolaCoperturaMinima implements RegolaValidazione {

    private final TurnoDAO turnoDAO;

    /**
     * Costruisco la regola inizializzando il DAO per la lettura dei turni esistenti nel reparto.
     */
    public RegolaCoperturaMinima() {
        this.turnoDAO = new TurnoDAOImpl();
    }

    RegolaCoperturaMinima(TurnoDAO turnoDAO) {
        this.turnoDAO = turnoDAO;
    }

    /**
     * Verifico che l'assegnazione del turno RIPOSO non riduca la copertura attiva sotto la soglia minima.
     *
     * @param turno           turno proposto da assegnare all'operatore
     * @param turniEsistenti  turni già presenti nel reparto per il giorno considerato
     * @return risultato della validazione con messaggio di errore se la copertura minima verrebbe violata
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        try {
            int min = Integer.parseInt(AppConfig.getInstance().get("pianif.copertura.min", "1"));
            List<Turno> turni = (turniEsistenti != null && !turniEsistenti.isEmpty())
                    ? turniEsistenti
                    : turnoDAO.findByRepartoEPeriodo(turno.getIdReparto(), turno.getData(), turno.getData());
            long nonRiposo = turni.stream().filter(t -> t.getTipo() != TipoTurno.RIPOSO).count();
            // Se stiamo assegnando RIPOSO e ciò riduce sotto la soglia minima, rifiuta.
            if (turno.getTipo() == TipoTurno.RIPOSO && (nonRiposo - 1) < min) {
                return ValidationResult.errore("Assegnazione RIPOSO non consentita: copertura minima " + min + " non rispettata.");
            }
            return ValidationResult.ok();
        } catch (DatabaseException e) {
            return ValidationResult.errore("Impossibile verificare copertura minima: " + e.getMessage());
        } catch (Exception e) {
            return ValidationResult.errore("Errore nella verifica copertura minima: " + e.getMessage());
        }
    }
}
