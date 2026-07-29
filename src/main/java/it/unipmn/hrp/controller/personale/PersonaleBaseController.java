package it.unipmn.hrp.controller.personale;

import it.unipmn.hrp.controller.BaseController;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;

/**
 * Rappresento la classe base astratta da cui ereditano tutti i controller destinati
 * al Personale Sanitario. Estendo {@link BaseController} aggiungendo il metodo di
 * verifica del ruolo specifico PERSONALE_SANITARIO, garantendo che ogni sottoclasse
 * possa accertarsi che l'utente in sessione disponga dei soli permessi del personale
 * prima di eseguire operazioni riservate. Non gestisco direttamente alcuna schermata
 * grafica: sono un punto di estensione comune per il controllo coerente degli accessi.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public abstract class PersonaleBaseController extends BaseController {

    /**
     * Verifico che l'utente corrente possieda il ruolo di Personale Sanitario.
     *
     * @throws AutenticazioneException se il ruolo dell'utente in sessione non è PERSONALE_SANITARIO
     */
    protected void verificaPersonale() throws AutenticazioneException {
        verificaRuolo(Ruolo.PERSONALE_SANITARIO);
    }
}

