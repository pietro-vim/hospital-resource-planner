package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.dto.TurnoCompletoDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.exception.ValidazioneTurnoException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import it.unipmn.hrp.service.interfaces.IValidazioneTurniService;

/**
 * Gestisco le operazioni CRUD sui turni del personale ospedaliero, garantendo il rispetto dei vincoli CCNL
 * prima di ogni assegnazione attraverso la delega a {@code IValidazioneTurniService}.
 * Espongo la consultazione del piano turni sia per reparto che per singolo operatore, producendo DTO arricchiti
 * con nome, cognome e reparto per evitare query N+1 nel livello di presentazione.
 * Sono esposta via RMI come implementazione di {@code IGestioneTurniService}.
 *
 * @author Pietro Mezzatesta
 */
public class GestioneTurniService extends UnicastRemoteObject implements IGestioneTurniService {

    private static final Logger log = LoggerFactory.getLogger(GestioneTurniService.class);

    private final TurnoDAO turnoDAO;
    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO repartoDAO;
    private final IValidazioneTurniService validazione;

    /**
     * Inizializzo il service con le implementazioni concrete dei DAO e del service di validazione.
     *
     * @throws RemoteException in caso di errore di inizializzazione RMI
     */
    public GestioneTurniService() throws RemoteException {
        this.turnoDAO      = new TurnoDAOImpl();
        this.operatoreDAO  = new OperatoreDAOImpl();
        this.repartoDAO    = new RepartoDAOImpl();
        this.validazione   = new ValidazioneTurniService();
    }

    @SuppressWarnings("unused")
    GestioneTurniService(TurnoDAO turnoDAO,
                         OperatoreDAO operatoreDAO,
                         RepartoDAO repartoDAO,
                         IValidazioneTurniService validazione) throws RemoteException {
        this.turnoDAO = Objects.requireNonNull(turnoDAO, "turnoDAO");
        this.operatoreDAO = Objects.requireNonNull(operatoreDAO, "operatoreDAO");
        this.repartoDAO = Objects.requireNonNull(repartoDAO, "repartoDAO");
        this.validazione = Objects.requireNonNull(validazione, "validazione");
    }

    /**
     * Assegno un turno a un operatore dopo aver superato la validazione dei vincoli CCNL.
     * In caso di violazione lancio {@code ValidazioneTurnoException} senza persistere il turno.
     *
     * @param turno il turno da assegnare con operatore, data e tipo valorizzati
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws ValidazioneTurnoException se il turno viola uno o più vincoli CCNL
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void assegnaTurno(Turno turno) throws DatabaseException, ValidazioneTurnoException, RemoteException {
        try {
            validazione.validaTurnoOThrow(turno);
        } catch (ValidazioneTurnoException e) {
            log.warn("Validazione turno fallita - operatore={}, data={}, tipo={}: {}",
                    turno.getIdOperatore(), turno.getData(), turno.getTipo(), e.getMessage());
            throw e;
        }
        turnoDAO.save(turno);
        log.info("Turno assegnato - operatore={}, data={}, tipo={}",
                turno.getIdOperatore(), turno.getData(), turno.getTipo());
    }

    /**
     * Rimuovo il turno corrispondente all'id indicato dal database.
     *
     * @param idTurno identificativo del turno da eliminare
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public void rimuoviTurno(int idTurno) throws DatabaseException, RemoteException {
        turnoDAO.delete(idTurno);
    }

    /**
     * Cancello tutti i turni del reparto indicato compresi nell'intervallo di date specificato.
     *
     * @param idReparto identificativo del reparto di cui cancellare il piano
     * @param inizio data di inizio del periodo da cancellare (inclusa)
     * @param fine data di fine del periodo da cancellare (inclusa)
     * @return numero di turni eliminati
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public int cancellaPiano(int idReparto, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        int eliminati = turnoDAO.deleteByRepartoEPeriodo(idReparto, inizio, fine);
        log.info("Piano cancellato - reparto={}, da={}, a={}, turni={}", idReparto, inizio, fine, eliminati);
        return eliminati;
    }

    /**
     * Restituisco il piano turni del reparto per il periodo indicato come lista di DTO arricchiti
     * con nome, cognome dell'operatore e nome del reparto.
     *
     * @param idReparto identificativo del reparto
     * @param inizio data di inizio del periodo (inclusa)
     * @param fine data di fine del periodo (inclusa)
     * @return lista dei turni del reparto nel periodo
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<TurnoCompletoDTO> getPianoTurniReparto(int idReparto, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(idReparto, inizio, fine);
        return toDTO(turni);
    }

    /**
     * Restituisco il piano turni di un singolo operatore per il periodo indicato come lista di DTO arricchiti.
     *
     * @param idOperatore identificativo dell'operatore
     * @param inizio data di inizio del periodo (inclusa)
     * @param fine data di fine del periodo (inclusa)
     * @return lista dei turni dell'operatore nel periodo
     * @throws DatabaseException in caso di errore di accesso al database
     * @throws RemoteException in caso di errore di comunicazione RMI
     */
    @Override
    public List<TurnoCompletoDTO> getPianoTurniOperatore(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(idOperatore, inizio, fine);
        return toDTO(turni);
    }

    /**
     * Converto una lista di entità {@code Turno} in DTO arricchiti, pre-caricando operatori e reparti
     * in blocco per evitare query N+1.
     *
     * @param turni lista di turni da convertire
     * @return lista di DTO con dati anagrafici dell'operatore e nome del reparto
     * @throws DatabaseException in caso di errore di accesso al database
     */
    private List<TurnoCompletoDTO> toDTO(List<Turno> turni) throws DatabaseException {
        // Pre-load reparto names to avoid N+1 queries
        Map<Integer, String> repartoNomi = new HashMap<>();
        for (Reparto r : repartoDAO.findAll()) {
            repartoNomi.put(r.getId(), r.getNome());
        }

        // Pre-load operatori to avoid N+1 queries
        Map<Integer, Operatore> operatoriById = operatoreDAO.findAll().stream()
                .collect(Collectors.toMap(Operatore::getId, Function.identity(), (a, b) -> a));

        List<TurnoCompletoDTO> dtos = new ArrayList<>();
        for (Turno t : turni) {
            Operatore op = operatoriById.get(t.getIdOperatore());
            String nome = op != null ? op.getNome() : "";
            String cognome = op != null ? op.getCognome() : "";
            String nomeReparto = repartoNomi.getOrDefault(t.getIdReparto(), "");
            dtos.add(new TurnoCompletoDTO(t.getId(), t.getIdOperatore(), t.getData(), t.getTipo(), nome, cognome, nomeReparto));
        }
        return dtos;
    }
}