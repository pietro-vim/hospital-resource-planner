package it.unipmn.hrp.service.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.dto.RichiestaGestioneDTO;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Richiesta;
import it.unipmn.hrp.model.RichiestaFerie;
import it.unipmn.hrp.model.RichiestaPermesso;
import it.unipmn.hrp.model.RichiestaScambio;

/**
 * Interfaccia del servizio per la gestione del workflow di ferie, permessi e scambi turno nel sistema HRP.
 * Gestisco la creazione delle richieste da parte degli operatori e il processo di approvazione
 * da parte del capo reparto o dell'HR, rispettando il limite CCNL di 26 giorni di ferie annui.
 * Viene esposta via RMI ed è invocata sia dai controller degli operatori sia da quelli dei responsabili;
 * interagisce con RichiestaDAO, TurnoDAO e NotificaService per mantenere la coerenza del flusso.
 *
 * @author Ossama Boulakhdar
 */
public interface IGestioneRichiesteService extends Remote {

    /**
     * Crea e persiste una nuova richiesta di ferie inviando notifica al capo reparto.
     *
     * @param r richiesta di ferie da creare
     */
    void creaRichiestaFerie(RichiestaFerie r) throws DatabaseException, RemoteException;

    /**
     * Crea e persiste una nuova richiesta di permesso inviando notifica al capo reparto.
     *
     * @param r richiesta di permesso da creare
     */
    void creaRichiestaPermesso(RichiestaPermesso r) throws DatabaseException, RemoteException;

    /**
     * Crea e persiste una nuova richiesta di scambio turno notificando il collega destinatario.
     *
     * @param r richiesta di scambio da creare
     */
    void creaRichiestaScambio(RichiestaScambio r) throws DatabaseException, RemoteException;

    /**
     * Approva una richiesta pendente; nel caso di scambio esegue anche lo swap fisico dei turni nel database.
     *
     * @param idRichiesta identificatore della richiesta da approvare
     */
    void approvaRichiesta(int idRichiesta) throws DatabaseException, RemoteException;

    /**
     * Rifiuta una richiesta pendente registrando la motivazione del rifiuto.
     *
     * @param idRichiesta identificatore della richiesta da rifiutare
     * @param motivazione testo della motivazione del rifiuto
     */
    void rifiutaRichiesta(int idRichiesta, String motivazione) throws DatabaseException, RemoteException;

    /**
     * Registra l'accettazione dello scambio da parte del collega destinatario e notifica il capo reparto.
     *
     * @param idRichiesta identificatore della richiesta di scambio
     */
    void accettaScambioDestinatario(int idRichiesta) throws DatabaseException, RemoteException;

    /**
     * Registra il rifiuto dello scambio da parte del collega destinatario.
     *
     * @param idRichiesta identificatore della richiesta di scambio
     */
    void rifiutaScambioDestinatario(int idRichiesta) throws DatabaseException, RemoteException;

    /**
     * Restituisce le richieste in attesa di approvazione per un determinato reparto,
     * escludendo quelle dei capi reparto che devono essere gestite dall'HR.
     *
     * @param idReparto identificatore del reparto
     * @return lista delle richieste in attesa per quel reparto
     */
    List<RichiestaGestioneDTO> getRichiesteInAttesaReparto(int idReparto) throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le richieste attualmente in stato IN_ATTESA nel sistema.
     *
     * @return lista di tutte le richieste in attesa
     */
    List<RichiestaGestioneDTO> getTutteRichiesteInAttesa() throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le richieste presentate da un determinato operatore.
     *
     * @param idOperatore identificatore dell'operatore
     * @return lista delle richieste dell'operatore
     */
    List<Richiesta> getRichiesteOperatore(int idOperatore) throws DatabaseException, RemoteException;

    /**
     * Restituisce gli scambi turno ricevuti in attesa di risposta da un operatore destinatario.
     *
     * @param idOperatoreDestinatario identificatore del destinatario dello scambio
     * @return lista degli scambi ricevuti in attesa
     */
    List<RichiestaScambio> getScambiRicevutiInAttesa(int idOperatoreDestinatario) throws DatabaseException, RemoteException;

    /**
     * Restituisce tutte le richieste presenti nel sistema, indipendentemente dallo stato.
     *
     * @return lista completa di tutte le richieste
     */
    List<RichiestaGestioneDTO> getTutteRichieste() throws DatabaseException, RemoteException;

    /**
     * Restituisce le richieste in attesa presentate dai capi reparto, visibili solo all'HR.
     *
     * @return lista delle richieste dei capi reparto da approvare
     */
    List<RichiestaGestioneDTO> getRichiesteCapiDaApprovare() throws DatabaseException, RemoteException;

    /**
     * Estrae la descrizione pulita di una richiesta rimuovendo i tag interni di formattazione.
     *
     * @param richiesta la richiesta da cui estrarre la descrizione
     * @return testo descrittivo della richiesta
     */
    String getDescrizioneRichiesta(Richiesta richiesta) throws DatabaseException, RemoteException;

    /**
     * Estrae l'esito pulito di una richiesta rimuovendo i tag interni di formattazione.
     *
     * @param richiesta la richiesta da cui estrarre l'esito
     * @return testo dell'esito della richiesta
     */
    String getEsitoRichiesta(Richiesta richiesta) throws DatabaseException, RemoteException;

    /**
     * Restituisce i giorni di ferie rimanenti per l'operatore nell'anno indicato,
     * calcolati come differenza tra il limite CCNL di 26 giorni e quelli già approvati.
     *
     * @param idOperatore identificatore dell'operatore
     * @param anno        anno solare di riferimento
     * @return giorni di ferie rimanenti, mai negativo
     */
    int getGiorniFerieRimanenti(int idOperatore, int anno) throws DatabaseException, RemoteException;

    /**
     * Restituisce true se nel reparto dell'operatore esiste già una richiesta di ferie
     * approvata o in attesa che si sovrappone al periodo indicato.
     *
     * @param idOperatore identificatore dell'operatore richiedente
     * @param inizio      data di inizio del periodo
     * @param fine        data di fine del periodo
     * @return true se esiste una sovrapposizione con le ferie di un collega
     */
    boolean hasFerieCollegaSovrapposte(int idOperatore, LocalDate inizio, LocalDate fine)
            throws DatabaseException, RemoteException;
}
