package it.unipmn.hrp.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Implemento le operazioni di hashing e verifica delle password usando SHA-256 con salt
 * casuale per proteggere le credenziali degli utenti memorizzate nel database.
 * Esisto per separare la logica crittografica dalla logica di autenticazione, rendendo
 * semplice eventualmente sostituire l'algoritmo in futuro senza modificare i service.
 * Il formato memorizzato nel database è {@code salt:hash} in Base64, generato da
 * {@link #hash(String, String)} e verificato da {@link #verifica(String, String)}.
 * Nota: SHA-256 con salt è accettabile in contesti didattici, ma per un'applicazione
 * reale si consiglia BCrypt o Argon2 per resistere ad attacchi con GPU.
 *
 * @author Ossama Boulakhdar
 */
public class PasswordHasher {

    private static final String ALGORITHM = "SHA-256";

    /**
     * Costruttore privato che impedisce l'istanziazione di questa classe di utilità.
     */
    private PasswordHasher() {}

    /**
     * Genero un salt casuale a 16 byte codificato in Base64, da usare prima di calcolare l'hash.
     *
     * @return stringa Base64 che rappresenta il salt casuale generato
     */
    public static String generaSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Calcolo l'hash SHA-256 della password concatenata con il salt e restituisco
     * la stringa nel formato {@code salt:hash} pronta per essere salvata nel database.
     *
     * @param password password in chiaro da proteggere con l'hashing
     * @param salt     salt Base64 da combinare con la password prima dell'hashing
     * @return stringa nel formato salt:hash da persistere nel database
     */
    public static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.update(Base64.getDecoder().decode(salt));
            byte[] digest = md.digest(password.getBytes());
            return salt + ":" + Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo hash non disponibile", e);
        }
    }

    /**
     * Verifico che la password in chiaro corrisponda all'hash memorizzato nel database,
     * estraendo il salt dal formato {@code salt:hash} e ricalcolando l'hash.
     *
     * @param password   password in chiaro inserita dall'utente durante il login
     * @param storedHash valore memorizzato nel database nel formato salt:hash
     * @return true se la password corrisponde all'hash, false in caso contrario o se i parametri sono null
     */
    public static boolean verifica(String password, String storedHash) {
        if (password == null || storedHash == null) return false;
        String[] parts = storedHash.split(":", 2);
        if (parts.length != 2) return false;
        String ricalcolato = hash(password, parts[0]);
        return ricalcolato.equals(storedHash);
    }
}
