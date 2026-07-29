package it.unipmn.hrp.controller.caporeparto;

import it.unipmn.hrp.controller.BaseController;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;

/**
 * Rappresento la classe base astratta per tutti i controller riservati al ruolo CAPO_REPARTO.
 * Estendo {@link BaseController} aggiungendo il metodo di verifica del ruolo specifico,
 * così ogni controller figlio può delegare a me il controllo autorizzativo senza duplicare la logica.
 * Tutti i controller del pacchetto {@code caporeparto} devono estendere questa classe per garantire
 * che solo gli utenti con ruolo CAPO_REPARTO possano accedere alle funzionalità del reparto.
 *
 * @author Pietro Mezzatesta
 */
public abstract class CapoRepartoBaseController extends BaseController {

    /**
     * Verifico che l'utente corrente abbia il ruolo CAPO_REPARTO, lanciando un'eccezione
     * in caso contrario per impedire l'accesso non autorizzato alle funzionalità del reparto.
     *
     * @throws AutenticazioneException se il ruolo dell'utente corrente non è CAPO_REPARTO
     */
    protected void verificaCapoReparto() throws AutenticazioneException {
        verificaRuolo(Ruolo.CAPO_REPARTO);
    }
}

