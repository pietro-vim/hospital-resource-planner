package it.unipmn.hrp.controller;

import java.io.IOException;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.stage.Stage;

/**
 * Classe base astratta condivisa da tutti i controller JavaFX del progetto HRP.
 * Fornisco l'accesso al {@link SessionManager} per recuperare l'utente in sessione
 * e offro metodi di utilità per la verifica del ruolo, la visualizzazione di dialoghi
 * di avviso e il cambio di scena. Ogni controller specifico estende questa classe
 * ereditandone i comportamenti comuni senza duplicare codice.
 *
 * @author Ossama Boulakhdar
 */
public abstract class BaseController {

    protected final SessionManager sessionManager = SessionManager.getInstance();

    /**
     * Restituisce il DTO dell'utente attualmente autenticato nella sessione corrente.
     *
     * @return l'utente in sessione, o {@code null} se nessuna sessione è attiva
     */
    protected UtenteSessioneDTO getUtenteCorrente() {
        return sessionManager.getUtenteCorrente();
    }

    /**
     * Verifica che l'utente corrente sia autenticato e possieda il ruolo richiesto.
     *
     * @param ruoloAtteso il ruolo necessario per accedere alla funzionalità
     * @throws AutenticazioneException se la sessione è scaduta o il ruolo non corrisponde
     */
    protected void verificaRuolo(Ruolo ruoloAtteso) throws AutenticazioneException {
        // Assicura che la sessione sia attiva (aggiorna ultimaAttivita o la chiude se scaduta)
        if (!sessionManager.ensureActive()) {
            throw new AutenticazioneException("Sessione scaduta.");
        }
        if (!sessionManager.isAutenticato()) {
            throw new AutenticazioneException("Utente non autenticato.");
        }
        UtenteSessioneDTO utente = getUtenteCorrente();
        if (utente.getRuolo() != ruoloAtteso) {
            throw new AutenticazioneException(
                "Accesso negato: ruolo " + ruoloAtteso + " richiesto, trovato " + utente.getRuolo());
        }
    }

    /**
     * Indica se l'utente possiede una sessione valida e attiva.
     *
     * @return {@code true} se la sessione è attiva e l'utente risulta autenticato
     */
    protected boolean isAutenticato() {
        // ensureActive() chiude la sessione se scaduta e aggiorna l'ultima attività altrimenti
        boolean active = sessionManager.ensureActive();
        return active && sessionManager.isAutenticato();
    }

    /**
     * Mostra un dialogo informativo con il messaggio specificato.
     *
     * @param messaggio il testo da visualizzare all'utente
     */
    protected void mostraInfo(String messaggio) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(messaggio);
        styleAlert(alert);
        alert.showAndWait();
    }

    /**
     * Mostra un dialogo di errore con il messaggio specificato.
     *
     * @param messaggio il testo descrittivo dell'errore da visualizzare
     */
    protected void mostraErrore(String messaggio) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setHeaderText("Operazione non riuscita");
        alert.setContentText(messaggio);
        styleAlert(alert);
        alert.showAndWait();
    }

    /**
     * Applica il foglio di stile CSS personalizzato al dialogo di avviso.
     *
     * @param alert il dialogo a cui applicare lo stile
     */
    protected void styleAlert(Alert alert) {
        if (alert == null) return;
        styleDialogPane(alert.getDialogPane());
    }

    /**
     * Applica il foglio di stile CSS personalizzato a un dialogo generico.
     *
     * @param dialog il dialogo a cui applicare lo stile
     */
    protected void styleDialog(Dialog<?> dialog) {
        if (dialog == null) return;
        styleDialogPane(dialog.getDialogPane());
    }

    /**
     * Applica il CSS e la classe di stile moderna al pannello del dialogo.
     *
     * @param pane il pannello del dialogo da stilizzare
     */
    private void styleDialogPane(DialogPane pane) {
        if (pane == null) return;
        String css = getClass().getResource("/css/style.css") != null
                ? getClass().getResource("/css/style.css").toExternalForm()
                : null;
        if (css != null && !pane.getStylesheets().contains(css)) {
            pane.getStylesheets().add(css);
        }
        if (!pane.getStyleClass().contains("dialog-modern")) {
            pane.getStyleClass().add("dialog-modern");
        }
    }

    /**
     * Sostituisce la scena corrente con quella caricata dal file FXML indicato.
     *
     * @param event l'evento che ha originato la richiesta di navigazione
     * @param resourcePath il percorso della risorsa FXML da caricare
     * @throws IOException se il file FXML non viene trovato o non può essere caricato
     */
    protected void cambiaScena(ActionEvent event, String resourcePath) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource(resourcePath));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.show();
    }
}

