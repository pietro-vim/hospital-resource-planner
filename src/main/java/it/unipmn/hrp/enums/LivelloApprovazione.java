package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco i livelli del workflow di approvazione a due stadi usato per le richieste
 * di ferie, permessi e scambi turno nel sistema HRP.
 * Il livello {@code SUPERVISORE} corrisponde al capo reparto che effettua la prima revisione,
 * mentre il livello {@code HR} corrisponde all'amministratore HR che dà l'approvazione finale.
 * Ogni livello è associato a un numero d'ordine progressivo e a un'etichetta leggibile
 * usata nell'interfaccia per mostrare lo stato di avanzamento della richiesta.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public enum LivelloApprovazione implements Serializable {
    /** Primo livello di approvazione, gestito dal supervisore o capo reparto. */
    SUPERVISORE(1, "Supervisore / Capo Reparto"),
    /** Secondo livello di approvazione, gestito dall'amministratore HR. */
    HR(2, "Amministratore HR");

    private final int ordine;
    private final String etichetta;

    LivelloApprovazione(int ordine, String etichetta) {
        this.ordine = ordine;
        this.etichetta = etichetta;
    }

    /** @return il numero d'ordine progressivo del livello (1 per SUPERVISORE, 2 per HR) */
    public int getOrdine() { return ordine; }

    /** @return l'etichetta leggibile del livello, usata nell'interfaccia utente */
    public String getEtichetta() { return etichetta; }

    /**
     * Ricerco e restituisco il livello di approvazione corrispondente al numero d'ordine dato.
     *
     * @param ordine il numero d'ordine del livello da cercare
     * @return il livello di approvazione corrispondente
     * @throws IllegalArgumentException se nessun livello corrisponde all'ordine fornito
     */
    public static LivelloApprovazione fromOrdine(int ordine) {
        for (LivelloApprovazione l : values()) {
            if (l.ordine == ordine) return l;
        }
        throw new IllegalArgumentException("Livello approvazione sconosciuto: " + ordine);
    }
}
