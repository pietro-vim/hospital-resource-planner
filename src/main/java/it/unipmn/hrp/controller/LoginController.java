package it.unipmn.hrp.controller;

import java.io.IOException;
import java.rmi.RemoteException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.interfaces.IAutenticazioneService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller della schermata di login, primo punto di accesso all'applicazione HRP.
 * Gestisco la raccolta delle credenziali inserite dall'utente e invoco
 * {@link IAutenticazioneService} tramite RMI attraverso il {@code ServiceLocator}
 * per validare username e password. In caso di autenticazione riuscita apro la
 * sessione e reindirizzo l'utente verso la dashboard principale gestita da
 * {@link MainDashboardController}; in caso di errore mostro un messaggio descrittivo.
 *
 * @author Pietro Mezzatesta
 */
public class LoginController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private IAutenticazioneService authService;

    /**
     * Recupera il riferimento al servizio di autenticazione remoto tramite {@code ServiceLocator}.
     */
    @FXML
    public void initialize() {
        try {
            this.authService = ServiceLocator.getAutenticazioneService();
        } catch (Exception e) {
            mostraErrore("Impossibile inizializzare il servizio di autenticazione: " + e.getMessage());
        }
    }

    /**
     * Delega l'autenticazione al servizio remoto e restituisce il DTO della sessione aperta.
     *
     * @param username il nome utente fornito dall'utente
     * @param password la password in chiaro fornita dall'utente
     * @return il DTO dell'utente autenticato con i dati di sessione
     * @throws AutenticazioneException se le credenziali non sono valide o l'account è bloccato
     * @throws DatabaseException se si verifica un errore di connessione al servizio remoto
     */
    public UtenteSessioneDTO accedi(String username, String password)
            throws AutenticazioneException, DatabaseException {
        try {
            return authService.login(username, password);
        } catch (RemoteException e) {
            throw new DatabaseException("Errore di connessione al servizio di autenticazione", e);
        }
    }

    /**
     * Invoca il logout remoto per invalidare la sessione lato server.
     */
    public void esci() {
        try {
            authService.logout();
        } catch (RemoteException e) {
            log.warn("Errore durante il logout remoto: {}", e.getMessage());
        }
    }

    /**
     * Gestisce il click sul pulsante "Accedi": tenta il login e, se riesce, naviga
     * verso la dashboard principale; altrimenti mostra il messaggio di errore nell'interfaccia.
     *
     * @param event l'evento generato dal pulsante di login
     */
    @FXML
    public void handleAccedi(ActionEvent event) {
        try {
            UtenteSessioneDTO utente = accedi(usernameField.getText(), passwordField.getText());
            sessionManager.apriSessione(utente);
            cambiaScena(event, "/fxml/main-dashboard.fxml");
        } catch (AutenticazioneException | DatabaseException e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setManaged(true);
            errorLabel.setVisible(true);
        } catch (IOException e) {
            log.error("Errore fatale durante il passaggio alla dashboard: {}", e.getMessage());
            mostraErrore("Impossibile caricare l'interfaccia principale. Contattare l'assistenza.");
        }
    }
}