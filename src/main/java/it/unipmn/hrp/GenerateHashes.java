package it.unipmn.hrp;

import it.unipmn.hrp.util.PasswordHasher;

/**
 * Utility di sviluppo per generare coppie salt/hash di password da inserire nel database.
 * La uso per preparare le credenziali iniziali da caricare con {@link SeedDatabase}
 * senza dover salvare le password in chiaro. Non è un componente runtime dell'applicazione.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class GenerateHashes {
    /**
     * Genera e stampa in console le coppie hash/salt per un insieme predefinito di utenti.
     * @param args argomenti della riga di comando (non utilizzati)
     */
    public static void main(String[] args) {
        String[] users = {"hr_test", "capo_ps", "inf01"};
        String password = "1234"; // password usata nel seed
        for (String u : users) {
            String salt = PasswordHasher.generaSalt();
            String hash = PasswordHasher.hash(password, salt);
            System.out.println(u + " " + hash);
        }
    }
}
