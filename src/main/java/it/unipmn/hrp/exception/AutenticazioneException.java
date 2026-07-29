package it.unipmn.hrp.exception;

/**
 * Eccezione lanciata quando un tentativo di autenticazione fallisce, ad esempio
 * per credenziali errate o account disabilitato. Viene generata da
 * {@link it.unipmn.hrp.service.impl.AutenticazioneService} e intercettata dal
 * {@link it.unipmn.hrp.controller.LoginController} per mostrare il messaggio di errore all'utente.
 *
 * @author Ossama Boulakhdar
 */
public class AutenticazioneException extends Exception{
    private static final long serialVersionUID = 1L;

    /**
     * Crea l'eccezione con il messaggio descrittivo del fallimento.
     * @param msg descrizione del motivo per cui l'autenticazione è fallita
     */
    public AutenticazioneException(String msg){
    super(msg);
  }

  /**
   * Crea l'eccezione includendo la causa originale per facilitare il debug.
   * @param msg descrizione del fallimento
   * @param cause l'eccezione sottostante che ha causato il problema
   */
  public AutenticazioneException(String msg, Throwable cause){
    super(msg, cause);
  }
}
