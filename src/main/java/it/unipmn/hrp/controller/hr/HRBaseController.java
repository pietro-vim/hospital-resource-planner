package it.unipmn.hrp.controller.hr;

import it.unipmn.hrp.controller.BaseController;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.exception.AutenticazioneException;

/**
 * Rappresento la classe base astratta da cui ereditano tutti i controller destinati
 * all'Amministratore HR. Estendo {@link BaseController} aggiungendo il metodo di
 * verifica del ruolo specifico, in modo che ogni sottoclasse possa accertarsi che
 * l'utente in sessione possieda i permessi HR prima di eseguire operazioni sensibili.
 * Non gestisco direttamente alcuna schermata grafica: sono un punto di estensione comune
 * per garantire consistenza nel controllo degli accessi.
 *
 * @author Ossama Boulakhdar
 */
public abstract class HRBaseController extends BaseController {

    /**
     * Verifico che l'utente corrente possieda il ruolo di Amministratore HR.
     *
     * @throws AutenticazioneException se il ruolo dell'utente in sessione non è HR
     */
    protected void verificaHR() throws AutenticazioneException {
        verificaRuolo(Ruolo.HR);
    }
}

