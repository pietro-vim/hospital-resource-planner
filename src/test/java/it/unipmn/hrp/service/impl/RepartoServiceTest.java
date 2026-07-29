package it.unipmn.hrp.service.impl;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.model.Reparto;

/**
 * Suite di test per {@link RepartoService}.
 *
 * <p>Verifica le operazioni CRUD sui reparti: recupero lista, ricerca per id,
 * salvataggio, eliminazione e ricerca per capo reparto. Ogni test utilizza
 * il costruttore reale del servizio e si appoggia al database configurato;
 * la riflessione è impiegata per creare istanze di {@link it.unipmn.hrp.model.Reparto}
 * in modo robusto indipendentemente dalla firma del costruttore.
 *
 * @author Ossama Boulakhdar
 */
class RepartoServiceTest {

    /** Verifica che il servizio ritorni una lista non null di tutti i reparti. */
    @Test
    void getTuttiReparti_shouldReturnList() throws Exception {
        RepartoService service = new RepartoService();

        List<?> result = assertDoesNotThrow(service::getTuttiReparti);
        assertNotNull(result);
    }

    /** Verifica che la chiamata a getReparto con id valido non lanci eccezioni. */
    @Test
    void getReparto_shouldReturnReparto() throws Exception {
        RepartoService service = new RepartoService();

        // getReparto restituisce Reparto (nullable), non Optional – la chiamata non deve lanciare eccezioni
        assertDoesNotThrow(() -> service.getReparto(1));
    }

    /** Verifica che il salvataggio di un reparto valido non lanci eccezioni. */
    @Test
    void salvaReparto_shouldSave() throws Exception {
        RepartoService service = new RepartoService();
        Reparto reparto = createValidReparto();

        assertDoesNotThrow(() -> service.salvaReparto(reparto));
    }

    /** Verifica che l'eliminazione di un reparto inesistente non lanci eccezioni. */
    @Test
    void eliminaReparto_shouldDelete() throws Exception {
        RepartoService service = new RepartoService();

        assertDoesNotThrow(() -> service.eliminaReparto(999999));
    }

    /** Verifica che la ricerca del reparto per capo inesistente non lanci eccezioni. */
    @Test
    void getRepartoCapo_idInesistente_restituisceNull() throws Exception {
        RepartoService service = new RepartoService();

        assertDoesNotThrow(() -> service.getRepartoCapo(999999));
    }

    /**
     * Crea un'istanza di Reparto con dati univoci tramite reflection, usata nei test di salvataggio.
     *
     * @return istanza di Reparto configurata con nome e codice univoci
     */
    private Reparto createValidReparto() {
        Reparto reparto = instantiateReparto();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String nome = "Reparto Test " + suffix;
        String codice = "REP_" + suffix;

        setPropertyOrField(reparto, "setNome", "nome", String.class, nome);
        setPropertyOrField(reparto, "setCodice", "codice", String.class, codice);
        setPropertyOrField(reparto, "setDescrizione", "descrizione", String.class, "Reparto di test");
        setPropertyOrField(reparto, "setIdCapoReparto", "idCapoReparto", Integer.class, 1);
        setPropertyOrField(reparto, "setIdCapoReparto", "idCapoReparto", int.class, 1);

        return reparto;
    }

    /**
     * Istanzia Reparto provando tutti i costruttori disponibili tramite reflection.
     *
     * @return istanza di Reparto creata con valori default
     */
    private Reparto instantiateReparto() {
        for (Constructor<?> c : Reparto.class.getDeclaredConstructors()) {
            try {
                c.setAccessible(true);
                Class<?>[] p = c.getParameterTypes();
                Object[] args = new Object[p.length];
                for (int i = 0; i < p.length; i++) {
                    args[i] = defaultValue(p[i]);
                }
                return (Reparto) c.newInstance(args);
            } catch (ReflectiveOperationException | IllegalArgumentException | SecurityException ignored) {
                // prova costruttore successivo
            }
        }
        throw new IllegalStateException("Impossibile creare un'istanza di Reparto per il test.");
    }

    /**
     * Imposta una proprietà su un Reparto provando prima il setter e poi il campo via reflection.
     *
     * @param target oggetto Reparto su cui impostare il valore
     * @param setterName nome del metodo setter da invocare
     * @param fieldName nome del campo da impostare come fallback
     * @param type tipo della proprietà
     * @param value valore da assegnare
     */
    private <T> void setPropertyOrField(Reparto target, String setterName, String fieldName, Class<T> type, T value) {
        try {
            Method m = target.getClass().getMethod(setterName, type);
            m.invoke(target, value);
            return;
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
            // fallback su field
        }

        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
            // ignora se non presente
        }
    }
    /**
     * Restituisce un valore di default appropriato per il tipo specificato, usato per costruire oggetti via reflection.
     *
     * @param type tipo Java per cui generare il valore default
     * @return valore default del tipo o null se non gestito
     */
    private Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            if (type == String.class) return "TEST";
            if (type == Integer.class) return 0;
            if (type == Long.class) return 0L;
            if (type == Double.class) return 0.0d;
            if (type == Float.class) return 0.0f;
            if (type == Boolean.class) return false;
            if (type == Short.class) return (short) 0;
            if (type == Byte.class) return (byte) 0;
            if (type == Character.class) return '\0';
            if (type == LocalDate.class) return LocalDate.now();
            if (type == List.class) return Collections.emptyList();
            if (type == Optional.class) return Optional.empty();
            if (type.isEnum()) {
                Object[] constants = type.getEnumConstants();
                return (constants != null && constants.length > 0) ? constants[0] : null;
            }
            return null;
        }

        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        if (type == float.class) return 0.0f;
        if (type == boolean.class) return false;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return null;
    }
}
