package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.service.interfaces.IRepartoService;
// Note: Optional is kept internally but never returned across RMI (not serializable)

/**
 * Implementazione del service per la gestione dei reparti ospedalieri.
 * Offro operazioni CRUD sui reparti tramite {@link it.unipmn.hrp.dao.impl.RepartoDAOImpl}
 * e metodi per recuperare gli operatori associati a un reparto.
 * Vengo registrato nel registry RMI da {@link it.unipmn.hrp.server.HRPServer} ed è usato
 * dai controller HR e dai controller del capo reparto.
 *
 * @author Pietro Mezzatesta
 */
public class RepartoService extends UnicastRemoteObject implements IRepartoService {

    private static final Logger log = LoggerFactory.getLogger(RepartoService.class);
    private final RepartoDAO repartoDAO;
    private final OperatoreDAO operatoreDAO;

    /**
     * Reparto service.
     */
    public RepartoService() throws RemoteException {
        this.repartoDAO = new RepartoDAOImpl();
        this.operatoreDAO = new OperatoreDAOImpl();
    }

    /**
     * Restituisce reparto capo.
     * @param idCapo id capo
     * @return reparto capo
     */
    @Override public List<Reparto> getTuttiReparti()              throws DatabaseException, RemoteException { return repartoDAO.findAll(); }
    @Override public Reparto       getReparto(int id)             throws DatabaseException, RemoteException { return repartoDAO.findById(id).orElse(null); }
    @Override
    public Reparto getRepartoCapo(int idCapo) throws DatabaseException, RemoteException {
        log.debug("getRepartoCapo - cercando reparto per capo id={}", idCapo);
        Optional<Reparto> result = repartoDAO.findByCapoReparto(idCapo);
        if (result.isPresent()) {
            log.debug("getRepartoCapo - trovato reparto id={} nome={}", result.get().getId(), result.get().getNome());
            return result.get();
        }
        // Fallback: find reparto via operatore.id_reparto (handles DB inconsistencies)
        log.debug("getRepartoCapo - fallback via operatore.id_reparto per capo id={}", idCapo);
        Optional<Operatore> opOpt = operatoreDAO.findById(idCapo);
        if (opOpt.isPresent() && opOpt.get().getIdReparto() > 0) {
            Optional<Reparto> fallback = repartoDAO.findById(opOpt.get().getIdReparto());
            if (fallback.isPresent()) {
                log.debug("getRepartoCapo - fallback trovato reparto id={} via operatore", fallback.get().getId());
                return fallback.get();
            }
        }
        log.debug("getRepartoCapo - nessun reparto trovato per capo id={}", idCapo);
        return null;
    }
    /**
     * salva Reparto.
     * @param r r
     */
    @Override public void salvaReparto(Reparto r)                   throws DatabaseException, RemoteException { if (r.getId() == 0) repartoDAO.save(r); else repartoDAO.update(r); }
    /**
     * elimina Reparto.
     * @param id id
     */
    @Override public void eliminaReparto(int id)                    throws DatabaseException, RemoteException { repartoDAO.delete(id); }
}