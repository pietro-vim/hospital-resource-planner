package it.unipmn.hrp.dao;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Skill;
import it.unipmn.hrp.model.OperatoreSkill;
import java.util.List;
import java.util.Optional;

/**
 * Interfaccia DAO per la gestione delle competenze (skill) del personale sanitario.
 * Definisco i metodi di accesso alle tabelle {@code skills}, {@code operatore_skills}
 * e {@code turno_skills_richieste}, che modellano l'anagrafica delle competenze,
 * le associazioni operatore-competenza e i requisiti di competenza per reparto.
 * Questa interfaccia esiste per separare la gestione delle skills dalla logica anagrafica
 * e permettere all'algoritmo di pianificazione di verificare la copertura delle competenze.
 * Viene usata dal service skills e dal service di pianificazione turni.
 *
 * @author Ossama Boulakhdar
 */
public interface SkillDAO {
    /**
     * Persiste una nuova skill nel catalogo del sistema.
     *
     * @param skill l'oggetto Skill da salvare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void save(Skill skill) throws DatabaseException;

    /**
     * Cerca una skill tramite il suo identificativo numerico.
     *
     * @param id identificativo della skill da cercare
     * @return Optional con la skill trovata, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Skill> findById(int id) throws DatabaseException;

    /**
     * Cerca una skill tramite il suo codice univoco.
     *
     * @param codice codice identificativo della skill
     * @return Optional con la skill trovata, o vuoto se non esiste
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    Optional<Skill> findByCodice(String codice) throws DatabaseException;

    /**
     * Restituisce tutte le skill disponibili nel catalogo, ordinate per nome.
     *
     * @return lista di tutte le skill
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Skill> findAll() throws DatabaseException;

    /**
     * Elimina una skill dal catalogo tramite il suo identificativo.
     *
     * @param id identificativo della skill da eliminare
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void delete(int id) throws DatabaseException;

    /**
     * Associa una skill a un operatore inserendo o aggiornando il record nella tabella di join.
     *
     * @param os oggetto OperatoreSkill con i dati dell'associazione da creare
     * @throws DatabaseException se si verifica un errore durante l'inserimento
     */
    void assegnaSkillOperatore(OperatoreSkill os) throws DatabaseException;

    /**
     * Rimuove l'associazione tra un operatore e una skill specifica.
     *
     * @param idOperatore identificativo dell'operatore
     * @param idSkill identificativo della skill da rimuovere
     * @throws DatabaseException se si verifica un errore durante la cancellazione
     */
    void rimuoviSkillOperatore(int idOperatore, int idSkill) throws DatabaseException;

    /**
     * Restituisce tutte le skill possedute da un operatore con le relative date di acquisizione.
     *
     * @param idOperatore identificativo dell'operatore
     * @return lista di OperatoreSkill con i dettagli delle competenze
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<OperatoreSkill> findSkillsByOperatore(int idOperatore) throws DatabaseException;

    /**
     * Restituisce gli identificativi di tutti gli operatori che possiedono una determinata skill.
     *
     * @param idSkill identificativo della skill
     * @return lista degli id degli operatori con quella skill
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Integer> findOperatoriConSkill(int idSkill) throws DatabaseException;

    /**
     * Restituisce gli identificativi delle skill richieste per i turni di un reparto.
     *
     * @param idReparto identificativo del reparto
     * @return lista degli id delle skill richieste nel reparto
     * @throws DatabaseException se si verifica un errore durante la lettura
     */
    List<Integer> findSkillRichiesteReparto(int idReparto) throws DatabaseException;
}
