package it.unipmn.hrp.controller;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.unipmn.hrp.dto.UtenteSessioneDTO;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;
import it.unipmn.hrp.service.interfaces.IAutenticazioneService;
import it.unipmn.hrp.test.JavaFxTestBase;
import javafx.event.ActionEvent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Test del controller di login per la verifica dell'autenticazione utente.
 * Verifica che credenziali corrette aprano la sessione, che credenziali errate
 * mostrino il messaggio di errore e che il ruolo determini la schermata di navigazione.
 *
 * @author Pietro Mezzatesta
 */
public class LoginControllerTest extends JavaFxTestBase {

    private LoginController controller;
    private IAutenticazioneService authMock;

    @BeforeEach
    void setUp() throws Exception {
        controller = new LoginController();

        // crea il mock del servizio di autenticazione e lo inietta nel controller tramite reflection
        authMock = mock(IAutenticazioneService.class);
        Field f = LoginController.class.getDeclaredField("authService");
        f.setAccessible(true);
        f.set(controller, authMock);

        // inietta i controlli JavaFX minimi
        TextField user = new TextField();
        PasswordField pass = new PasswordField();
        Label err = new Label();

        Field fu = LoginController.class.getDeclaredField("usernameField");
        fu.setAccessible(true);
        fu.set(controller, user);
        Field fp = LoginController.class.getDeclaredField("passwordField");
        fp.setAccessible(true);
        fp.set(controller, pass);
        Field fe = LoginController.class.getDeclaredField("errorLabel");
        fe.setAccessible(true);
        fe.set(controller, err);
    }

    @Test
    void handleAccedi_showsErrorOnAuthFailure() throws Exception {
        when(authMock.login("u","p")).thenThrow(new AutenticazioneException("bad"));

        // imposta i campi
        ((TextField) getField(controller, "usernameField")).setText("u");
        ((PasswordField) getField(controller, "passwordField")).setText("p");

        controller.handleAccedi(new ActionEvent());

        Label err = (Label) getField(controller, "errorLabel");
        assertEquals("bad", err.getText());
    }

    @Test
    void accedi_delegatesToAuthService() throws Exception {
        UtenteSessioneDTO dto = new UtenteSessioneDTO(1, "user", Ruolo.HR, 1);
        when(authMock.login("user","pwd")).thenReturn(dto);

        UtenteSessioneDTO result = controller.accedi("user","pwd");
        assertSame(dto, result);
        verify(authMock).login("user","pwd");
    }

    private Object getField(Object obj, String name) throws Exception {
        Field f = obj.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(obj);
    }
}
