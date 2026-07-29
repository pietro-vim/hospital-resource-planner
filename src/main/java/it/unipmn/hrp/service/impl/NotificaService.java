package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.NotificaDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dao.impl.NotificaDAOImpl;
import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.enums.CanalNotifica;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.TipoNotifica;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Notifica;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.INotificaService;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.EmailNotifier;

/**
 * Gestisco il ciclo di vita delle notifiche nel sistema HRP, occupandomi della creazione,
 * dell'invio e della marcatura come lette sia per singoli utenti sia per tutti gli utenti
 * di un determinato ruolo.
 * Supporto due canali di consegna: notifiche in-app persistite tramite {@code NotificaDAO}
 * e notifiche via email inviate attraverso {@code EmailNotifier}. Collaboro con
 * {@code UtenteDAO} per la risoluzione dei destinatari ed espongo le operazioni tramite
 * l'interfaccia RMI {@code INotificaService}.
 *
 * @author Pietro Mezzatesta
 */
public class NotificaService extends UnicastRemoteObject implements INotificaService {

    private static final Logger log = LoggerFactory.getLogger(NotificaService.class);

    private final NotificaDAO notificaDAO;
    private final UtenteDAO utenteDAO;

    /**
     * Inizializzo il service creando le istanze concrete di {@code NotificaDAO} e {@code UtenteDAO}.
     *
     * @throws RemoteException se la registrazione RMI fallisce
     */
    public NotificaService() throws RemoteException {
        this.notificaDAO = new NotificaDAOImpl();
        this.utenteDAO   = new UtenteDAOImpl();
    }

    /** Costruttore per i test: inietta le dipendenze senza connessione DB. */
    NotificaService(NotificaDAO notificaDAO, UtenteDAO utenteDAO) throws RemoteException {
        this.notificaDAO = notificaDAO;
        this.utenteDAO   = utenteDAO;
    }

    /**
     * Invio una notifica in-app a un utente usando il canale predefinito {@code IN_APP}.
     *
     * @param idUtente  identificativo dell'utente destinatario
     * @param tipo      tipo della notifica, usato per la categorizzazione
     * @param titolo    titolo breve della notifica
     * @param messaggio corpo del messaggio della notifica
     * @throws DatabaseException se si verifica un errore durante la persistenza
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void inviaNotifica(int idUtente, TipoNotifica tipo, String titolo,
                              String messaggio) throws DatabaseException, RemoteException {
        inviaNotifica(idUtente, tipo, titolo, messaggio, CanalNotifica.IN_APP);
    }

    /**
     * Invio una notifica a un utente sul canale specificato, persistendola nel database e,
     * se il canale è EMAIL, delegando l'invio a {@code EmailNotifier}.
     *
     * @param idUtente  identificativo dell'utente destinatario
     * @param tipo      tipo della notifica, {@code SISTEMA} se {@code null}
     * @param titolo    titolo della notifica, "Notifica" se vuoto o {@code null}
     * @param messaggio corpo del messaggio, spazio se vuoto o {@code null}
     * @param canale    canale di consegna, {@code IN_APP} se {@code null}
     * @throws DatabaseException se il destinatario non esiste o si verifica un errore di persistenza
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void inviaNotifica(int idUtente, TipoNotifica tipo, String titolo,
                              String messaggio, CanalNotifica canale) throws DatabaseException, RemoteException {
        int destinatario = resolveDestinatario(idUtente);
        TipoNotifica tipoEffettivo = tipo == null ? TipoNotifica.SISTEMA : tipo;
        CanalNotifica canaleEffettivo = canale == null ? CanalNotifica.IN_APP : canale;
        String titoloEffettivo = (titolo == null || titolo.isBlank()) ? "Notifica" : titolo;
        String messaggioEffettivo = (messaggio == null || messaggio.isBlank()) ? " " : messaggio;

        Notifica n = new Notifica(destinatario, tipoEffettivo, titoloEffettivo, messaggioEffettivo, canaleEffettivo);
        notificaDAO.save(n);

        if (canaleEffettivo == CanalNotifica.EMAIL) {
            utenteDAO.findById(destinatario).ifPresent(u -> {
                try {
                    inviaEmail(u, titoloEffettivo, messaggioEffettivo);
                } catch (Exception e) {
                    log.warn("Impossibile inviare email a utente {}: {}", destinatario, e.getMessage());
                }
            });
        }
        log.debug("Notifica inviata a utente {} [{}]: {}", destinatario, tipoEffettivo, titoloEffettivo);
    }

    /**
     * Verifico che l'id utente fornito corrisponda a un utente esistente e lo restituisco
     * come identificativo del destinatario.
     *
     * @param idUtente identificativo da verificare
     * @return lo stesso identificativo se l'utente esiste
     * @throws DatabaseException se l'utente non esiste o l'id non è valido
     */
    private int resolveDestinatario(int idUtente) throws DatabaseException {
        if (idUtente > 0 && utenteDAO.findById(idUtente).isPresent()) {
            return idUtente;
        }
        throw new DatabaseException("Destinatario notifica non valido: " + idUtente);
    }

    /**
     * Invio la stessa notifica a tutti gli utenti attivi che hanno il ruolo indicato.
     *
     * @param ruolo    ruolo destinatario della notifica broadcast
     * @param tipo     tipo della notifica
     * @param titolo   titolo della notifica
     * @param messaggio corpo del messaggio
     * @throws DatabaseException se si verifica un errore durante la lettura o la persistenza
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void inviaNotificaARuolo(Ruolo ruolo, TipoNotifica tipo, String titolo,
                                    String messaggio) throws DatabaseException, RemoteException {
        List<Utente> utenti = utenteDAO.findAll();
        for (Utente u : utenti) {
            if (u.getRuolo() == ruolo && u.isAttivo()) {
                inviaNotifica(u.getId(), tipo, titolo, messaggio);
            }
        }
    }

    /**
     * Restituisco tutte le notifiche (lette e non lette) associate all'utente indicato.
     *
     * @param idUtente identificativo dell'utente di cui recuperare le notifiche
     * @return lista di tutte le notifiche dell'utente
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Notifica> getNotificheUtente(int idUtente) throws DatabaseException, RemoteException {
        return notificaDAO.findByUtente(idUtente);
    }

    /**
     * Restituisco solo le notifiche non ancora lette per l'utente indicato.
     *
     * @param idUtente identificativo dell'utente di cui recuperare le notifiche non lette
     * @return lista delle notifiche non lette
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public List<Notifica> getNotificheNonLette(int idUtente) throws DatabaseException, RemoteException {
        return notificaDAO.findNonLetteByUtente(idUtente);
    }

    /**
     * Conto le notifiche non ancora lette per l'utente indicato, utile per il badge
     * visualizzato nella barra di navigazione della UI.
     *
     * @param idUtente identificativo dell'utente di cui contare le notifiche non lette
     * @return numero di notifiche non lette
     * @throws DatabaseException se si verifica un errore durante la lettura
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public int countNonLette(int idUtente) throws DatabaseException, RemoteException {
        return notificaDAO.countNonLette(idUtente);
    }

    /**
     * Marco come letta la singola notifica identificata dall'id fornito.
     *
     * @param idNotifica identificativo della notifica da segnare come letta
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void segnaLetta(int idNotifica) throws DatabaseException, RemoteException {
        notificaDAO.segnaLetta(idNotifica);
    }

    /**
     * Marco come lette tutte le notifiche non lette dell'utente indicato in un'unica operazione.
     *
     * @param idUtente identificativo dell'utente le cui notifiche vanno segnate come lette
     * @throws DatabaseException se si verifica un errore durante l'aggiornamento
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void segnaLetteTutte(int idUtente) throws DatabaseException, RemoteException {
        notificaDAO.segnaLetteTutte(idUtente);
    }

    /**
     * Elimino definitivamente dal database la notifica con l'id indicato.
     *
     * @param idNotifica identificativo della notifica da eliminare
     * @throws DatabaseException se si verifica un errore durante l'eliminazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void eliminaNotifica(int idNotifica) throws DatabaseException, RemoteException {
        notificaDAO.delete(idNotifica);
        log.debug("Notifica {} eliminata", idNotifica);
    }

    /**
     * Genero reminder per i turni imminenti entro il numero di giorni configurato in
     * {@code alert.turno.giorni}. L'implementazione completa richiede l'integrazione
     * con {@code TurnoDAO} e {@code OperatoreDAO}.
     *
     * @throws DatabaseException se si verifica un errore durante la generazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void generaReminderTurni() throws DatabaseException, RemoteException {
        int giorniAnticipo = Integer.parseInt(
                AppConfig.getInstance().get("alert.turno.giorni", "2"));
        LocalDate scadenza = LocalDate.now().plusDays(giorniAnticipo);

        // Delegato a query turni con join utenti
        log.info("Generazione reminder turni per data <= {}", scadenza);
        // L'implementazione completa richiede accesso al TurnoDAO e OperatoreDAO
        // Questo stub è estendibile dalla vista controller
    }

    /**
     * Genero alert per le certificazioni in scadenza entro il numero di giorni configurato in
     * {@code alert.cert.giorni}. L'implementazione completa richiede l'integrazione con
     * {@code CertificazioneDAO}.
     *
     * @throws DatabaseException se si verifica un errore durante la generazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void generaAlertCertificazioni() throws DatabaseException, RemoteException {
        int giorni = Integer.parseInt(
                AppConfig.getInstance().get("alert.cert.giorni", "30"));
        LocalDate soglia = LocalDate.now().plusDays(giorni);
        log.info("Generazione alert certificazioni in scadenza entro {}", soglia);
        // L'implementazione completa richiede accesso a CertificazioneDAO
    }

    /**
     * Genero alert per le richieste rimaste in stato di attesa da più giorni della soglia
     * indicata, utile per sollecitare i responsabili a prendere una decisione.
     *
     * @param giorniSoglia numero minimo di giorni trascorsi per cui generare l'alert
     * @throws DatabaseException se si verifica un errore durante la generazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public void generaAlertRichiesteInAttesa(int giorniSoglia) throws DatabaseException, RemoteException {
        log.info("Generazione alert richieste in attesa da più di {} giorni", giorniSoglia);
    }

    /**
     * Invio un'email all'utente indicato tramite il singleton {@code EmailNotifier}, usando
     * lo username come indirizzo di destinazione.
     *
     * @param utente    utente destinatario dell'email
     * @param titolo    oggetto dell'email
     * @param messaggio corpo dell'email
     * @throws Exception se l'invio dell'email fallisce
     */
    private void inviaEmail(Utente utente, String titolo, String messaggio) throws Exception {
        EmailNotifier.getInstance().invia(titolo, messaggio, utente.getUsername());
    }
}
