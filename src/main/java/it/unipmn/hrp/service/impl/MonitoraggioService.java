package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.ContrattoDAO;
import it.unipmn.hrp.dao.impl.CertificazioneDAOImpl;
import it.unipmn.hrp.dao.impl.ContrattoDAOImpl;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Contratto;
import it.unipmn.hrp.service.interfaces.IMonitoraggioService;

/**
 * Monitoro le scadenze delle certificazioni professionali e dei contratti degli operatori
 * ospedalieri, permettendo di generare avvisi preventivi con un certo numero di giorni di
 * preavviso configurabile.
 * Collaboro con {@code CertificazioneDAO} per le certificazioni in scadenza e con
 * {@code ContrattoDAO} per i contratti a termine, ed espongo i risultati tramite
 * l'interfaccia RMI {@code IMonitoraggioService} ai controller della UI.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class MonitoraggioService extends UnicastRemoteObject implements IMonitoraggioService {

    private final CertificazioneDAO certDAO;
    private final ContrattoDAO      contrattoDAO;

    /**
     * Inizializzo il service creando le istanze concrete dei DAO per certificazioni e contratti.
     *
     * @throws RemoteException se la registrazione RMI fallisce
     */
    public MonitoraggioService() throws RemoteException {
        this.certDAO     = new CertificazioneDAOImpl();
        this.contrattoDAO = new ContrattoDAOImpl();
    }

    /** Costruttore per i test: inietta le dipendenze senza connessione DB. */
    MonitoraggioService(CertificazioneDAO certDAO, ContrattoDAO contrattoDAO) throws RemoteException {
        this.certDAO      = certDAO;
        this.contrattoDAO = contrattoDAO;
    }

    /**
     * Restituisco le certificazioni professionali che scadranno entro il numero di giorni
     * di preavviso indicato a partire dalla data corrente.
     *
     * @param giorniPreavviso numero di giorni di preavviso rispetto alla data odierna
     * @return lista delle certificazioni in scadenza entro il termine calcolato
     * @throws DatabaseException se si verifica un errore durante la lettura dal database
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Certificazione> getCertificazioniInScadenza(int giorniPreavviso) throws DatabaseException, RemoteException {
        LocalDate limite = LocalDate.now().plusDays(giorniPreavviso);
        return certDAO.findInScadenzaPrima(limite);
    }

    /**
     * Restituisco i contratti a termine la cui data di fine cade entro il numero di giorni
     * di preavviso indicato a partire dalla data corrente.
     *
     * @param giorniPreavviso numero di giorni di preavviso rispetto alla data odierna
     * @return lista dei contratti in scadenza entro il termine calcolato
     * @throws DatabaseException se si verifica un errore durante la lettura dal database
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Contratto> getContrattiInScadenza(int giorniPreavviso) throws DatabaseException, RemoteException {
        LocalDate limite = LocalDate.now().plusDays(giorniPreavviso);
        return contrattoDAO.findAll().stream()
            .filter(c -> c.getDataFine() != null && !c.getDataFine().isAfter(limite))
            .collect(Collectors.toList());
    }
}