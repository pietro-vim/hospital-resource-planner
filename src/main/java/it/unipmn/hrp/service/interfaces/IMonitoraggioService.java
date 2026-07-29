package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.model.Contratto;

/**
 * Interfaccia del servizio di monitoraggio delle scadenze di certificazioni e contratti nel sistema HRP.
 * Permetto all'amministratore HR di identificare in anticipo le certificazioni degli operatori
 * che stanno per scadere e i contratti a termine in prossima scadenza, evitando lacune operative.
 * Viene esposta via RMI ed è invocata dai controller della dashboard HR; si appoggia a CertificazioneDAO
 * e ContrattoDAO per interrogare il database con i filtri temporali appropriati.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public interface IMonitoraggioService extends Remote {

    /**
     * Restituisce le certificazioni degli operatori che scadranno entro il numero di giorni indicato.
     *
     * @param giorniPreavviso numero di giorni di preavviso rispetto alla data odierna
     * @return lista delle certificazioni in prossima scadenza
     */
    List<Certificazione> getCertificazioniInScadenza(int giorniPreavviso) throws DatabaseException, RemoteException;

    /**
     * Restituisce i contratti degli operatori che scadranno entro il numero di giorni indicato.
     *
     * @param giorniPreavviso numero di giorni di preavviso rispetto alla data odierna
     * @return lista dei contratti in prossima scadenza
     */
    List<Contratto> getContrattiInScadenza(int giorniPreavviso) throws DatabaseException, RemoteException;
}
