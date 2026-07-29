package it.unipmn.hrp.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link PasswordHasher}, che implementa
 * l'hashing sicuro delle password tramite salt casuale nell'applicazione HRP.
 * I test coprono la generazione del salt, l'hashing con parametri validi e nulli,
 * la verifica della correttezza della password e la gestione di hash malformati.
 * Non viene utilizzato alcun database: tutti i calcoli avvengono in memoria.
 *
 * @author Ossama Boulakhdar
 */
class PasswordHasherTest {

    /**
     * Verifica che l'hashing di una password valida produca un hash diverso
     * dalla password originale e di lunghezza non nulla.
     */
    @Test
    void hash_withValidPassword_shouldReturnHash() {
        String password = "password123";
        String salt = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash(password, salt);
        assertNotEquals(password, hash);
        assertTrue(hash.length() > 0);
    }

    /**
     * Verifica che l'hashing con password {@code null} lanci una {@link NullPointerException}.
     */
    @Test
    void hash_withNullPassword_shouldThrowException() {
        String salt = PasswordHasher.generaSalt();
        NullPointerException ex =
                assertThrows(NullPointerException.class, () -> PasswordHasher.hash(null, salt));
        assertNotNull(ex);
    }

    /**
     * Verifica che l'hashing con salt {@code null} lanci una {@link NullPointerException}.
     */
    @Test
    void hash_withNullSalt_shouldThrowException() {
        NullPointerException ex =
                assertThrows(NullPointerException.class, () -> PasswordHasher.hash("password", null));
        assertNotNull(ex);
    }

    /**
     * Verifica che l'hashing di una password vuota produca un hash non vuoto.
     */
    @Test
    void hash_withEmptyPassword_shouldReturnHash() {
        String salt = PasswordHasher.generaSalt();
        String hash = PasswordHasher.hash("", salt);
        assertNotEquals("", hash);
    }

    /**
     * Verifica che {@code verifica()} restituisca {@code true} quando la password
     * fornita corrisponde all'hash memorizzato.
     */
    @Test
    void verifica_withCorrectPassword_shouldReturnTrue() {
        String password = "password123";
        String salt = PasswordHasher.generaSalt();
        String storedHash = PasswordHasher.hash(password, salt);
        assertTrue(PasswordHasher.verifica(password, storedHash));
    }

    /**
     * Verifica che {@code verifica()} restituisca {@code false} quando la password
     * fornita non corrisponde all'hash memorizzato.
     */
    @Test
    void verifica_withWrongPassword_shouldReturnFalse() {
        String password = "password123";
        String wrongPassword = "wrong";
        String salt = PasswordHasher.generaSalt();
        String storedHash = PasswordHasher.hash(password, salt);
        assertFalse(PasswordHasher.verifica(wrongPassword, storedHash));
    }

    /**
     * Verifica che {@code verifica()} restituisca {@code false} quando la password
     * fornita è {@code null}.
     */
    @Test
    void verifica_withNullPassword_shouldReturnFalse() {
        String salt = PasswordHasher.generaSalt();
        String storedHash = PasswordHasher.hash("password", salt);
        assertFalse(PasswordHasher.verifica(null, storedHash));
    }

    /**
     * Verifica che {@code verifica()} restituisca {@code false} quando l'hash
     * memorizzato è {@code null}.
     */
    @Test
    void verifica_withNullStoredHash_shouldReturnFalse() {
        assertFalse(PasswordHasher.verifica("password", null));
    }

    /**
     * Verifica che chiamate successive a {@code generaSalt()} producano salt diversi.
     */
    @Test
    void generaSalt_shouldReturnDifferentSalts() {
        String salt1 = PasswordHasher.generaSalt();
        String salt2 = PasswordHasher.generaSalt();
        assertNotEquals(salt1, salt2);
    }

    /**
     * Verifica che {@code generaSalt()} restituisca una stringa non vuota.
     */
    @Test
    void generaSalt_shouldReturnNonEmptyString() {
        String salt = PasswordHasher.generaSalt();
        assertTrue(salt.length() > 0);
    }

    /**
     * Verifica che la stessa password hashata con due salt diversi produca
     * due hash distinti.
     */
    @Test
    void hash_withDifferentSalts_shouldProduceDifferentHashes() {
        String password = "password123";
        String salt1 = PasswordHasher.generaSalt();
        String salt2 = PasswordHasher.generaSalt();
        String hash1 = PasswordHasher.hash(password, salt1);
        String hash2 = PasswordHasher.hash(password, salt2);
        assertNotEquals(hash1, hash2);
    }

    /**
     * Verifica che {@code verifica()} restituisca {@code false} quando l'hash
     * memorizzato ha un formato non valido.
     */
    @Test
    void verifica_withMalformedStoredHash_shouldReturnFalse() {
        assertFalse(PasswordHasher.verifica("password", "malformed"));
    }
}
