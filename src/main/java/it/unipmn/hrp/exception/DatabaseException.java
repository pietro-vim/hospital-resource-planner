package it.unipmn.hrp.exception;

/**
 * Eccezione generale per qualsiasi errore di accesso al database SQLite.
 * Viene lanciata da tutti i DAO del livello {@code dao.impl} quando una
 * query JDBC fallisce, e propagata ai service che la rilanciano o la
 * trasformano in messaggi comprensibili per l'interfaccia utente.
 *
 * @author Pietro Mezzatesta
 */
public class DatabaseException extends Exception{
    private static final long serialVersionUID = 1L;

    /**
     * Crea l'eccezione con un messaggio che descrive l'operazione fallita.
     * @param msg descrizione dell'errore di database
     */
    public DatabaseException(String msg){
    super(msg);
  }

  /**
   * Crea l'eccezione wrappando la SQLException o altra causa originale.
   * @param msg descrizione dell'errore di database
   * @param cause l'eccezione JDBC sottostante
   */
  public DatabaseException(String msg, Throwable cause){
    super(msg, cause);
  }
}
