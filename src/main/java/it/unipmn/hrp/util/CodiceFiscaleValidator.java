package it.unipmn.hrp.util;

import java.util.regex.Pattern;

/**
 * Fornisco la validazione sintattica del codice fiscale italiano tramite un'espressione regolare
 * che verifica il formato standard a 16 caratteri alfanumerici.
 * Esisto per centralizzare il controllo di formato nei form di inserimento anagrafica,
 * evitando duplicazioni sparse nei controller e nei service.
 * Sono una classe di utilità statica pura: non mantengo stato e non accedo al database,
 * quindi posso essere usata liberamente in qualsiasi punto dell'applicazione.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class CodiceFiscaleValidator {

    private static final Pattern PATTERN =
        Pattern.compile("^[A-Z]{6}[0-9]{2}[A-EHLMPRST]{1}[0-9]{2}[A-Z]{1}[0-9]{3}[A-Z]{1}$");

    /**
     * Costruttore privato che impedisce l'istanziazione di questa classe di utilità.
     */
    private CodiceFiscaleValidator() {}

    /**
     * Verifico se la stringa fornita corrisponde al formato standard del codice fiscale italiano
     * tramite l'espressione regolare predefinita.
     *
     * @param cf stringa da validare come codice fiscale
     * @return true se la stringa rispetta il formato del codice fiscale italiano, false altrimenti
     */
    public static boolean isValido(String cf) {
        if (cf == null || cf.isBlank()) return false;
        return PATTERN.matcher(cf.trim()).matches();
    }
}
