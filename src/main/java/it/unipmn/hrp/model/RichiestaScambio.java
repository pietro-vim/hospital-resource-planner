package it.unipmn.hrp.model;

import java.io.Serializable;
import java.time.LocalDate;

import it.unipmn.hrp.enums.StatoRichiesta;

/**
 * Rappresento una proposta di scambio turno tra due operatori sanitari, estendendo
 * {@link Richiesta} con i riferimenti ai due turni coinvolti e all'operatore destinatario.
 * Gestisco un processo di approvazione a due fasi unico nel sistema: prima il collega
 * destinatario deve accettare la proposta, poi il Capo Reparto deve validarla. Esisto per
 * dare flessibilità al personale nel gestire imprevisti, garantendo che ogni scambio resti
 * sotto supervisione e non violi le regole di copertura. Il service
 * {@code IGestioneRichiesteService} esegue lo swap fisico dei turni nel database solo
 * dopo che entrambe le approvazioni sono avvenute.
 *
 * @author Pietro Mezzatesta
 */
public class RichiestaScambio extends Richiesta implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idTurnoProponente;
    private int idTurnoDesiderato;
    private int idOperatoreDesiderato;
    private boolean accettataDestinatario;

    /** Costruttore senza argomenti richiesto dai framework di persistenza. */
    public RichiestaScambio() { super(); }

    /**
     * Crea una proposta di scambio turno tra due colleghi con lo stato iniziale impostato
     * e la bandiera {@code accettataDestinatario} a false in attesa della risposta del collega.
     *
     * @param id l'identificativo univoco della richiesta
     * @param idOperatore l'operatore che avvia lo scambio
     * @param dataRichiesta la data di sottomissione della proposta
     * @param stato lo stato iniziale della richiesta
     * @param note le motivazioni del cambio fornite dall'operatore
     * @param idTurnoProponente il turno che il proponente offre in cambio
     * @param idTurnoDesiderato il turno che il proponente vorrebbe acquisire
     * @param idOperatoreDesiderato l'operatore a cui viene chiesto lo scambio
     */
    public RichiestaScambio(int id, int idOperatore, LocalDate dataRichiesta,
                            StatoRichiesta stato, String note,
                            int idTurnoProponente, int idTurnoDesiderato,
                            int idOperatoreDesiderato) {
        super(id, idOperatore, dataRichiesta, stato, note);
        this.idTurnoProponente = idTurnoProponente;
        this.idTurnoDesiderato = idTurnoDesiderato;
        this.idOperatoreDesiderato = idOperatoreDesiderato;
        this.accettataDestinatario = false;
    }

    /** @return l'ID del turno che il proponente offre in cambio al collega. */
    public int getIdTurnoProponente() { return idTurnoProponente; }
    /** @param id l'ID del turno ceduto dal proponente. */
    public void setIdTurnoProponente(int id) { this.idTurnoProponente = id; }

    /** @return l'ID del turno che il proponente vorrebbe acquisire al posto del proprio. */
    public int getIdTurnoDesiderato() { return idTurnoDesiderato; }
    /** @param id l'ID del turno desiderato dal proponente. */
    public void setIdTurnoDesiderato(int id) { this.idTurnoDesiderato = id; }

    /** @return l'ID dell'operatore a cui viene proposto lo scambio. */
    public int getIdOperatoreDesiderato() { return idOperatoreDesiderato; }
    /** @param id l'ID del collega destinatario della proposta. */
    public void setIdOperatoreDesiderato(int id) { this.idOperatoreDesiderato = id; }

    /** @return true se il collega destinatario ha già dato il suo assenso preliminare allo scambio. */
    public boolean isAccettataDestinatario() { return accettataDestinatario; }
    /** @param a lo stato di accettazione del destinatario da impostare. */
    public void setAccettataDestinatario(boolean a) { this.accettataDestinatario = a; }
}
