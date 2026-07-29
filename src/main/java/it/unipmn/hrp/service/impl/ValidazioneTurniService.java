package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.Objects;

import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IValidazioneTurniService;
import it.unipmn.hrp.validation.ValidationResult;
import it.unipmn.hrp.validation.ValidatoreTurni;

/**
 * Gestisco la validazione dei turni applicando in sequenza tutte le {@code RegolaValidazione} configurate,
 * delegando l'orchestrazione al componente {@code ValidatoreTurni}.
 * Recupero dal database i turni dell'operatore nell'intervallo rilevante per le regole CCNL (es. riposo minimo
 * di 11 ore, limite di 48 ore settimanali) e li passo al validatore insieme al turno candidato.
 * Sono esposta via RMI come implementazione di {@code IValidazioneTurniService} e utilizzata da {@code GestioneTurniService}.
 *
 * @author Pietro Mezzatesta
 */
public class ValidazioneTurniService extends UnicastRemoteObject implements IValidazioneTurniService {

    private final TurnoDAO turnoDAO;
    private final ValidatoreTurni validatore;

    /**
     * Inizializzo il service con le implementazioni concrete di {@code TurnoDAO} e {@code ValidatoreTurni}.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public ValidazioneTurniService() throws RemoteException {
        this.turnoDAO   = new TurnoDAOImpl();
        this.validatore = new ValidatoreTurni();
    }

    @SuppressWarnings("unused")
    ValidazioneTurniService(TurnoDAO turnoDAO, ValidatoreTurni validatore) throws RemoteException {
        this.turnoDAO = Objects.requireNonNull(turnoDAO, "turnoDAO");
        this.validatore = Objects.requireNonNull(validatore, "validatore");
    }

    /**
     * Valido il turno candidato recuperando i turni esistenti dell'operatore nell'intervallo rilevante
     * e delegando l'applicazione delle regole a {@code ValidatoreTurni}.
     *
     * @param turno il turno da validare
     * @return oggetto {@code ValidationResult} con l'esito e gli eventuali messaggi di violazione
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public ValidationResult validaTurno(Turno turno) throws DatabaseException, RemoteException {
        // Limita i turni considerati all'intervallo rilevante per le regole (es. ultimi 14 giorni + 7 giorni futuri)
        java.time.LocalDate inizio = turno.getData().minusDays(14);
        java.time.LocalDate fine = turno.getData().plusDays(7);
        List<Turno> esistenti = turnoDAO.findByOperatoreEPeriodo(turno.getIdOperatore(), inizio, fine);
        return validatore.valida(turno, esistenti);
    }

    /**
     * Valido il turno e lancio {@code ValidazioneTurnoException} aggregando tutti i messaggi di errore
     * se almeno una regola risulta violata.
     *
     * @param turno il turno da validare
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws ValidazioneTurnoException se il turno viola uno o più vincoli CCNL
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void validaTurnoOThrow(Turno turno) throws DatabaseException, ValidazioneTurnoException, RemoteException {
        ValidationResult r = validaTurno(turno);
        if (!r.isValido()) {
            throw new ValidazioneTurnoException(String.join("; ", r.getMessaggi()));
        }
    }
}