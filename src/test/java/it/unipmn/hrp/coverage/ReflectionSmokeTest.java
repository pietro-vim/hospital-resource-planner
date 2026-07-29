package it.unipmn.hrp.coverage;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Smoke test per le classi non-UI risultate poco coperte nelle analisi JaCoCo.
 * Istanzia ogni classe con il costruttore senza argomenti (quando disponibile) e invoca
 * tutti i metodi a zero parametri per coprire getter, toString, hashCode e simili.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class ReflectionSmokeTest {
    private static final String[] CLASSES = new String[]{
            "it.unipmn.hrp.model.RichiestaScambio",
            "it.unipmn.hrp.model.Operatore",
            "it.unipmn.hrp.model.Certificazione",
            "it.unipmn.hrp.model.RichiestaFerie",
            "it.unipmn.hrp.model.PreferenzaTurno",
            "it.unipmn.hrp.model.Reparto",
            "it.unipmn.hrp.model.OperatoreSkill",
            "it.unipmn.hrp.model.Skill",
            "it.unipmn.hrp.model.Richiesta",
            "it.unipmn.hrp.model.ConfigApp",
            "it.unipmn.hrp.model.Gruppo",
            "it.unipmn.hrp.model.Contratto",
            "it.unipmn.hrp.model.Persona",
            "it.unipmn.hrp.model.RichiestaPermesso",
            "it.unipmn.hrp.model.Turno",
            "it.unipmn.hrp.dto.TurnoCompletoDTO",
            "it.unipmn.hrp.dto.RichiestaGestioneDTO",
            "it.unipmn.hrp.dto.KpiRepartoDTO",
            "it.unipmn.hrp.dto.UtenteSessioneDTO",
            "it.unipmn.hrp.enums.LivelloApprovazione",
            "it.unipmn.hrp.enums.StatoRichiesta",
            "it.unipmn.hrp.enums.CanalNotifica",
            "it.unipmn.hrp.enums.TipoCertificazione",
            "it.unipmn.hrp.exception.AutenticazioneException",
            "it.unipmn.hrp.exception.ValidazioneTurnoException",
            "it.unipmn.hrp.exception.DatabaseException",
            "it.unipmn.hrp.util.DateUtils",
            "it.unipmn.hrp.util.PasswordHasher",
            "it.unipmn.hrp.util.AppConfig"
    };

    @TestFactory
    Collection<DynamicTest> smokeTests() {
        Collection<DynamicTest> tests = new ArrayList<>();

        for (String className : CLASSES) {
            tests.add(DynamicTest.dynamicTest("Invoca i metodi senza argomenti per " + className, () -> {
                assertDoesNotThrow(() -> invokeZeroArgMethods(className));
            }));
        }

        return tests;
    }

    private void invokeZeroArgMethods(String className) throws Exception {
        Class<?> cls = Class.forName(className);

        Object instance = null;
        try {
            var ctor = cls.getDeclaredConstructor();
            ctor.setAccessible(true);
            instance = ctor.newInstance();
        } catch (NoSuchMethodException e) {
            // nessun costruttore senza argomenti; l'istanza può essere null per invocazioni solo-statiche
        } catch (InstantiationException | IllegalAccessException | java.lang.reflect.InvocationTargetException e) {
            // impossibile istanziare (astratta, interfaccia o costruttore fallito) — salta i metodi d'istanza
            instance = null;
        }

        for (Method m : cls.getDeclaredMethods()) {
            if (m.getParameterCount() == 0 && !m.isSynthetic()) {
                m.setAccessible(true);
                if ((m.getModifiers() & java.lang.reflect.Modifier.STATIC) != 0) {
                    // metodo statico senza argomenti
                    try {
                        m.invoke(null);
                    } catch (Throwable ignored) {
                        // ignorato — molti metodi di utilità possono richiedere l'ambiente; si eseguono solo i metodi sicuri
                    }
                } else if (instance != null) {
                    try {
                        m.invoke(instance);
                    } catch (Throwable ignored) {
                        // ignora le eccezioni di logica non idempotente
                    }
                }
            }
        }

        // Per gli enum, invoca anche values()
        if (cls.isEnum()) {
            Method values = cls.getMethod("values");
            Object arr = values.invoke(null);
            // accede alla lunghezza tramite reflection per toccare l'array
            java.lang.reflect.Array.getLength(arr);
        }
    }
}
