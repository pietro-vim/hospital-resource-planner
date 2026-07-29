package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.TurnoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.TurnoDAOImpl;
import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Turno;
import it.unipmn.hrp.service.interfaces.IStatisticheService;

/**
 * Implementazione del service per il calcolo delle statistiche lavorative di operatori e reparti.
 * Aggreggo i dati sui turni per produrre conteggi di ore lavorate, distribuzione per tipo di turno,
 * ore di straordinario e confronti tra periodi. Vengo usato dai controller statistiche del
 * personale e del capo reparto, nonché dalla dashboard KPI dell'HR.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class StatisticheService extends UnicastRemoteObject implements IStatisticheService {

    private final TurnoDAO     turnoDAO;
    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO   repartoDAO;

    /**
     * Statistiche service.
     */
    public StatisticheService() throws RemoteException {
        this.turnoDAO     = new TurnoDAOImpl();
        this.operatoreDAO = new OperatoreDAOImpl();
        this.repartoDAO   = new RepartoDAOImpl();
    }

    @SuppressWarnings("unused")
    StatisticheService(TurnoDAO turnoDAO, OperatoreDAO operatoreDAO, RepartoDAO repartoDAO) throws RemoteException {
        this.turnoDAO = Objects.requireNonNull(turnoDAO, "turnoDAO");
        this.operatoreDAO = Objects.requireNonNull(operatoreDAO, "operatoreDAO");
        this.repartoDAO = Objects.requireNonNull(repartoDAO, "repartoDAO");
    }

    /**
     * Restituisce ore lavorate operatore.
     * @param idOp id op
     * @param inizio inizio
     * @param fine fine
     * @return ore lavorate operatore
     */
    @Override
    public int getOreLavorateOperatore(int idOp, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException {
        return turnoDAO.findByOperatoreEPeriodo(idOp, inizio, fine)
                       .stream().mapToInt(Turno::getOreLavorate).sum();
    }

    /**
     * Restituisce ore lavorate reparto.
     * @param idReparto id reparto
     * @param inizio inizio
     * @param fine fine
     * @return ore lavorate reparto
     */
    @Override
    public Map<String, Integer> getOreLavorateReparto(int idReparto, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        Map<String, Integer> mappa = new HashMap<>();
        // Recupera tutti i turni del reparto nel periodo in una sola query (evita N+1)
        List<Turno> turni = turnoDAO.findByRepartoEPeriodo(idReparto, inizio, fine);
        Map<Integer, Integer> orePerOperatore = new HashMap<>();
        for (Turno t : turni) {
            orePerOperatore.merge(t.getIdOperatore(), t.getOreLavorate(), Integer::sum);
        }
        for (Operatore op : operatoreDAO.findByReparto(idReparto)) {
            int ore = orePerOperatore.getOrDefault(op.getId(), 0);
            mappa.put(op.getNomeCompleto(), ore);
        }
        return mappa;
    }

    /**
     * Restituisce distribuzione per tipo turno.
     * @param idOp id op
     * @param inizio inizio
     * @param fine fine
     * @return dtribuzione per tipo turno
     */
    @Override
    public Map<String, Integer> getDistribuzionePerTipoTurno(int idOp, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        Map<String, Integer> dist = new HashMap<>();
        for (TipoTurno tipo : TipoTurno.values()) dist.put(tipo.name(), 0);
        List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(idOp, inizio, fine);
        for (Turno t : turni) dist.merge(t.getTipo().name(), 1, Integer::sum);
        return dist;
    }

    /**
     * Restituisce distribuzione per tipo turno reparto.
     * @param idReparto id reparto
     * @param inizio inizio
     * @param fine fine
     * @return dtribuzione per tipo turno reparto
     */
    @Override
    public Map<String, Integer> getDistribuzionePerTipoTurnoReparto(int idReparto, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        Map<String, Integer> dist = new LinkedHashMap<>();
        for (TipoTurno tipo : TipoTurno.values()) {
            dist.put(tipo.name(), 0);
        }

        for (Operatore op : operatoreDAO.findByReparto(idReparto)) {
            List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(op.getId(), inizio, fine);
            for (Turno t : turni) {
                dist.merge(t.getTipo().name(), 1, Integer::sum);
            }
        }
        return dist;
    }

    /**
     * Distribuzione turni per tipo per ciascun operatore del reparto.
     * @param idReparto id reparto
     * @param inizio inizio
     * @param fine fine
     * @return mappa nomeOperatore -> (tipoTurno -> conteggio)
     */
    @Override
    public Map<String, Map<String, Integer>> getDistribuzionePerOperatoreETipoTurno(
            int idReparto, LocalDate inizio, LocalDate fine) throws DatabaseException, RemoteException {
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        for (Operatore op : operatoreDAO.findByReparto(idReparto)) {
            Map<String, Integer> dist = new LinkedHashMap<>();
            for (TipoTurno tipo : TipoTurno.values()) dist.put(tipo.name(), 0);
            for (Turno t : turnoDAO.findByOperatoreEPeriodo(op.getId(), inizio, fine)) {
                dist.merge(t.getTipo().name(), 1, Integer::sum);
            }
            result.put(op.getNomeCompleto(), dist);
        }
        return result;
    }

    /**
     * Restituisce ore lavorate per reparto per un operatore nel periodo.
     * @param idOp id operatore
     * @param inizio inizio
     * @param fine fine
     * @return mappa nomeReparto -> ore lavorate
     */
    @Override
    public Map<String, Integer> getOreLavoratePerReparto(int idOp, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException {
        List<Turno> turni = turnoDAO.findByOperatoreEPeriodo(idOp, inizio, fine);
        Map<Integer, Integer> orePerIdReparto = new LinkedHashMap<>();
        for (Turno t : turni) {
            orePerIdReparto.merge(t.getIdReparto(), t.getOreLavorate(), Integer::sum);
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : orePerIdReparto.entrySet()) {
            Optional<it.unipmn.hrp.model.Reparto> rep = repartoDAO.findById(entry.getKey());
            String nome = rep.isPresent() ? rep.get().getNome() : "Reparto " + entry.getKey();
            result.merge(nome, entry.getValue(), Integer::sum);
        }
        return result;
    }
}