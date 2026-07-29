package it.unipmn.hrp;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.util.AppConfig;
import it.unipmn.hrp.util.DatabaseConnection;
import it.unipmn.hrp.util.RestApiServer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Punto di ingresso dell'applicazione HRP. Estendo {@link javafx.application.Application}
 * per avviare il ciclo di vita JavaFX: prima mi connetto al server RMI tramite
 * {@link it.unipmn.hrp.client.ServiceLocator}, poi inizializzo il database SQLite,
 * carico la configurazione e mostro la schermata di login. Alla chiusura fermo
 * il server REST opzionale e rilascio la connessione al database.
 *
 * @author Pietro Mezzatesta
 */
public class Main extends Application {

    private RestApiServer restApiServer;

    /**
     * Avvia il ciclo di vita JavaFX.
     * @param args argomenti della riga di comando
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Inizializza l'applicazione: connette al server RMI, prepara il DB,
     * carica la configurazione e mostra la schermata di login.
     * @param primaryStage lo stage principale fornito da JavaFX
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        try {
            ServiceLocator.connect();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Errore di connessione");
            alert.setHeaderText("Impossibile connettersi al server HRP.");
            alert.setContentText("Verificare che il server sia avviato sulla porta 1099.");
            alert.showAndWait();
            Platform.exit();
            return;
        }
        // 1. Inizializza DB (crea le tabelle se non esistono)
        DatabaseConnection.getConnection();
        // 2. Carica configurazione dal DB (sovrascrive i default in-memoria)
        AppConfig.getInstance().caricaDaDatabase();
        // 3. Avvia REST API server se abilitato
        if ("true".equalsIgnoreCase(AppConfig.getInstance().get("rest.api.enabled", "false"))) {
            int porta = Integer.parseInt(AppConfig.getInstance().get("rest.api.port", "8080"));
            restApiServer = new RestApiServer(porta);
            restApiServer.start();
        }
        // 4. Mostra schermata di login
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
        Scene scene = new Scene(root);
        primaryStage.setTitle("HRP - Hospital Resource Planner");
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);
        // Try to set application icon if present in resources (/images/icon.png)
        try {
            var is = Main.class.getResourceAsStream("/images/icon.png");
            if (is != null) primaryStage.getIcons().add(new Image(is));
        } catch (Exception ignored) {}
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /**
     * Rilascia le risorse alla chiusura: ferma il server REST opzionale e chiude la connessione al database.
     */
    @Override
    public void stop() throws Exception {
        if (restApiServer != null) {
            restApiServer.stop();
        }
        DatabaseConnection.chiudiTutteLeConnessioni();
    }
}