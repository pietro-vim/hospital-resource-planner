package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Certificazione;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaccia DAO per la gestione delle certificazioni professionali del personale sanitario.
 * Estendo {@link GenericDAO} aggiungendo metodi specifici per interrogare la tabella
 * {@code certificazioni} in base all'operatore o alla data di scadenza. Questa interfaccia
 * esiste perché le certificazioni hanno un ciclo di vita autonomo rispetto all'operatore
 * e richiedono monitoraggio attivo delle scadenze. Viene usata dal service certificazioni
 * e dai controller che gestiscono i profili del personale.
 *
 * @author Ossama Boulakhdar
 */
public interface CertificazioneDAO extends GenericDAO<Certificazione, Integer> {
    /**
     * Restituisce tutte le certificazioni associate a un operatore specifico.
     *
     * @param idOperatore identificativo dell'operatore di cui recuperare le certificazioni
     * @return lista di certificazioni dell'operatore
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Certificazione> findByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Restituisce tutte le certificazioni la cui scadenza è antecedente o uguale alla data limite indicata.
     *
     * @param dataLimite data entro cui filtrare le certificazioni in scadenza
     * @return lista di certificazioni in scadenza
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Certificazione> findInScadenzaPrima(LocalDate dataLimite) throws DatabaseException;
}
