package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.ConfigApp;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione dei parametri di configurazione dell'applicazione.
 * Definisco i metodi di accesso alla tabella {@code config_app}, che memorizza coppie
 * chiave-valore usate per personalizzare il comportamento del sistema a runtime.
 * Questa interfaccia esiste per astrarre la persistenza delle impostazioni applicative
 * dal resto della logica di business. Viene usata dai service e dai controller
 * che necessitano di leggere o modificare la configurazione globale dell'applicazione.
 *
 * @author Pietro Mezzatesta
 */
public interface ConfigAppDAO {
    /**
     * Restituisce il valore stringa associato alla chiave di configurazione indicata.
     *
     * @param chiave nome del parametro di configurazione
     * @return Optional contenente il valore se presente, altrimenti vuoto
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<String> getValore(String chiave) throws DatabaseException;

    /**
     * Scrive o aggiorna il valore di un parametro di configurazione.
     *
     * @param chiave nome del parametro da impostare
     * @param valore valore da associare al parametro
     * @throws DatabaseException se si verifica un errore durante la scrittura
     */
    void setValore(String chiave, String valore) throws DatabaseException;

    /**
     * Restituisce tutti i parametri di configurazione presenti nel database.
     *
     * @return lista di tutti i record ConfigApp
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<ConfigApp> findAll() throws DatabaseException;
}
