package it.unipmn.hrp.exception;

/**
 * Eccezione lanciata quando un turno non supera la validazione delle regole CCNL o gestionali.
 * Viene generata da {@link it.unipmn.hrp.service.impl.ValidazioneTurniService}
 * e dai metodi di assegnazione turno in {@link it.unipmn.hrp.service.impl.GestioneTurniService}
 * quando si tenta di salvare un turno che viola vincoli contrattuali (es. riposo minimo, ore massime).
 *
 * @author Ossama Boulakhdar
 */
public class ValidazioneTurnoException extends Exception{

  private static final long serialVersionUID = 1L;

  /**
   * Crea l'eccezione con il messaggio che descrive quale regola è stata violata.
   * @param msg descrizione della violazione del vincolo CCNL
   */
  public ValidazioneTurnoException(String msg){
    super(msg);
  }

  /**
   * Crea l'eccezione includendo la causa originale.
   * @param msg descrizione della violazione
   * @param cause l'eccezione che ha scatenato la validazione
   */
  public ValidazioneTurnoException(String msg, Throwable cause){
    super(msg, cause);
  }
}
