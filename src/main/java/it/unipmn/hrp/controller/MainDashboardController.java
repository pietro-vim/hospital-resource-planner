package it.unipmn.hrp.controller;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.service.interfaces.INotificaService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;


/**
 * Controller principale che funge da contenitore dell'intera applicazione HRP dopo il login.
 * Gestisco il menu laterale dinamico e l'area centrale di contenuto, costruendo le voci
 * di navigazione in base al ruolo dell'utente autenticato (HR, CAPO_REPARTO o PERSONALE_SANITARIO).
 * Carico la vista home corretta per ciascun ruolo e gestisco il logout e il badge
 * delle notifiche non lette tramite {@link INotificaService} via RMI.
 * Ogni cambio di vista avviene sostituendo il contenuto dell'area centrale con il file FXML richiesto.
 *
 * @author Ossama Boulakhdar
 */
public class MainDashboardController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(MainDashboardController.class);

    @FXML private Label ruoloLabel;
    @FXML private Label utenteLabel;
    @FXML private Label welcomeLabel;
    @FXML private VBox menuLaterale;
    @FXML private VBox contentArea;

    private Button           notificheButton;
    private INotificaService notificaService;

    /**
     * Restituisce il percorso FXML della vista home appropriata per il ruolo dell'utente corrente.
     *
     * @return il percorso relativo della vista home, ad esempio "hr/home-dashboard"
     */
    public String getVistaHomePerRuolo() {
        UtenteSessioneDTO utente = getUtenteCorrente();
        if (utente == null) {
            return "login";
        }
        return switch (utente.getRuolo()) {
            case HR              -> "hr/home-dashboard";
            case CAPO_REPARTO    -> "caporeparto/home-dashboard";
            case PERSONALE_SANITARIO -> "personale/home-dashboard";
        };
    }

    /**
     * Restituisce l'etichetta leggibile del ruolo da mostrare nell'intestazione della dashboard.
     *
     * @return la stringa descrittiva del ruolo, ad esempio "Amministratore HR"
     */
    public String getLabelRuolo() {
        UtenteSessioneDTO utente = getUtenteCorrente();
        if (utente == null) return "";
        return switch (utente.getRuolo()) {
            case HR              -> "Amministratore HR";
            case CAPO_REPARTO    -> "Capo Reparto";
            case PERSONALE_SANITARIO -> "Personale Sanitario";
        };
    }

    /**
     * Restituisce lo username dell'utente attualmente autenticato.
     *
     * @return lo username della sessione corrente, o una stringa vuota se nessuna sessione è attiva
     */
    public String getUsernameCorrente() {
        UtenteSessioneDTO u = getUtenteCorrente();
        return u != null ? u.getUsername() : "";
    }

    /**
     * Restituisce il nome visualizzato dell'utente (nome e cognome) oppure lo username come fallback.
     *
     * @return il nome da mostrare nel messaggio di benvenuto
     */
    public String getNomeVisualizzatoCorrente() {
        UtenteSessioneDTO u = getUtenteCorrente();
        return u != null ? u.getNomeVisualizzato() : "";
    }

    /** Invalida la sessione e pulisce le cache di memoria. */
    public void logout() {
        sessionManager.chiudiSessione();
    }

    /** 
     * Inizializzatore JavaFX. 
     * Configura le intestazioni, costruisce il menu personalizzato e carica la dashboard iniziale.
     */
    @FXML
    public void initialize() {
        ruoloLabel.setText(getLabelRuolo());
        utenteLabel.setText(getNomeVisualizzatoCorrente());
        welcomeLabel.setText("Benvenuto, " + getNomeVisualizzatoCorrente());
        try {
            notificaService = ServiceLocator.getNotificaService();
        } catch (Exception e) {
            log.warn("Servizio notifiche non disponibile: {}", e.getMessage());
        }
        popolaMenu();
        aggiornaStatoBadgeNotifiche();

        String vistaHome = getVistaHomePerRuolo();
        if (!vistaHome.equals("login")) {
            caricaContenuto("/fxml/" + vistaHome + ".fxml");
        }
    }

    /** 
     * Gestore del comando di uscita. 
     * Esegue il cleanup e reindirizza alla schermata di login.
     */
    @FXML
    public void handleLogout(ActionEvent event) {
        try {
            logout();
            cambiaScena(event, "/fxml/login.fxml");
        } catch (IOException e) {
            mostraErrore("Impossibile terminare la sessione: " + e.getMessage());
        }
    }

    /**
     * Costruisce dinamicamente il menu laterale applicando filtri di sicurezza.
     * Aggiunge solo i bottoni di navigazione per i quali l'utente ha effettivamente i permessi.
     */
    private void popolaMenu() {
        menuLaterale.getChildren().clear();
        UtenteSessioneDTO utente = getUtenteCorrente();
        if (utente == null) return;

        switch (utente.getRuolo()) {
            case HR -> {
                menuLaterale.getChildren().add(creaVoceNav("Dashboard",             "/fxml/hr/home-dashboard.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Gestione Personale",   "/fxml/hr/gestione-personale.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Gestione Richieste",    "/fxml/hr/gestione-richieste.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Monitoraggio Scadenze","/fxml/hr/monitoraggio-scadenze.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Report Ore",            "/fxml/hr/generazione-report.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("KPI Dashboard",         "/fxml/hr/kpi-dashboard.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Audit Log",             "/fxml/hr/audit-log.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Gestione Skill",        "/fxml/hr/gestione-skills.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Gestione Utenti",       "/fxml/hr/gestione-utenti.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Import / Export",       "/fxml/hr/import-export.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Configurazione",        "/fxml/hr/configurazione.fxml"));
                notificheButton = creaVoceNav("Notifiche", "/fxml/notifiche.fxml");
                menuLaterale.getChildren().add(notificheButton);
            }
            case CAPO_REPARTO -> {
                menuLaterale.getChildren().add(creaVoceNav("Dashboard",                 "/fxml/caporeparto/home-dashboard.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Pianificazione Turni",     "/fxml/caporeparto/piano-turni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Pianif. Ottimizzata",      "/fxml/caporeparto/pianificazione-ottimizzata.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Richiesta Ferie",          "/fxml/caporeparto/richieste-ferie.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Richiesta Permesso",       "/fxml/caporeparto/richieste-permessi.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Richiesta Scambio",        "/fxml/caporeparto/richieste-scambio.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Gestione Richieste",       "/fxml/caporeparto/gestione-richieste.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Certificazioni",           "/fxml/caporeparto/visualizza-certificazioni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Statistiche Reparto",      "/fxml/caporeparto/statistiche-reparto.fxml"));
                notificheButton = creaVoceNav("Notifiche", "/fxml/notifiche.fxml");
                menuLaterale.getChildren().add(notificheButton);
            }
            case PERSONALE_SANITARIO -> {
                menuLaterale.getChildren().add(creaVoceNav("Dashboard",      "/fxml/personale/home-dashboard.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("I Miei Turni",     "/fxml/personale/visualizza-turni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Preferenze Turni", "/fxml/personale/preferenze-turni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Richiesta Ferie",  "/fxml/personale/richieste-ferie.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Richiesta Permesso", "/fxml/personale/richieste-permessi.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Scambio Turni",    "/fxml/personale/scambio-turni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Certificazioni",   "/fxml/personale/certificazioni.fxml"));
                menuLaterale.getChildren().add(creaVoceNav("Statistiche",      "/fxml/personale/statistiche.fxml"));
                notificheButton = creaVoceNav("Notifiche", "/fxml/notifiche.fxml");
                menuLaterale.getChildren().add(notificheButton);
            }
        }
    }

    /** Aggiorna il colore del pulsante Notifiche: rosso se ci sono non lette, altrimenti normale. */
    private void aggiornaStatoBadgeNotifiche() {
        if (notificheButton == null || notificaService == null) return;
        try {
            UtenteSessioneDTO u = getUtenteCorrente();
            if (u == null) return;
            int nonLette = notificaService.countNonLette(u.getId());
            if (nonLette > 0) {
                if (!notificheButton.getStyleClass().contains("notification-unread")) {
                    notificheButton.getStyleClass().add("notification-unread");
                }
            } else {
                notificheButton.getStyleClass().remove("notification-unread");
            }
        } catch (Exception e) {
            log.debug("Impossibile aggiornare badge notifiche: {}", e.getMessage());
        }
    }

    /** Crea un bottone di navigazione pronto per essere inserito nel menu laterale. */
    private Button creaVoceNav(String testo, String fxmlPath) {
        Button button = new Button(testo);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("menu-button");
        button.setOnAction(event -> caricaContenuto(fxmlPath));
        return button;
    }

    /**
     * Carica dinamicamente un file FXML nell'area centrale di lavoro.
     * Gestisce eventuali errori di caricamento mostrando un avviso all'utente.
     *
     * @param fxmlPath Il percorso della risorsa visuale.
     */
    private void caricaContenuto(String fxmlPath) {
        aggiornaStatoBadgeNotifiche();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node contenuto = loader.load();
            Object ctrl = loader.getController();
            if (ctrl instanceof NotificheController nc) {
                nc.setOnAggiornamento(this::aggiornaStatoBadgeNotifiche);
            }
            VBox.setVgrow(contenuto, Priority.ALWAYS);
            contentArea.getChildren().setAll(contenuto);
        } catch (Exception e) {
            log.error("Fallimento caricamento vista {}", fxmlPath, e);
            mostraErrore("Impossibile visualizzare il modulo richiesto.\n" + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}

