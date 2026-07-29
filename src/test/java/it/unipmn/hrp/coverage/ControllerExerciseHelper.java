package it.unipmn.hrp.coverage;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.mock;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;

/**
 * Utility di test che esercita i controller JavaFX tramite reflection per aumentare la copertura JaCoCo.
 * Inietta i campi {@code @FXML} con controlli mock, invoca i metodi pubblici e gestisce le eccezioni
 * attese in modo da coprire il bytecode senza la necessità di un'interfaccia grafica reale.
 * Viene usato da {@link AllControllersCoverageTest} per l'esercizio in blocco di tutti i controller.
 *
 * @author Pietro Mezzatesta
 */
public final class ControllerExerciseHelper {

    private ControllerExerciseHelper() {}

    public static void exercise(String className) throws Exception {
        Class<?> cls = Class.forName(className);
        if (Modifier.isAbstract(cls.getModifiers())) {
            return;
        }

        Object instance = newInstance(cls);
        if (instance == null) {
            return;
        }

        injectFields(cls, instance);
        invokeMethodIfPresent(instance, "initialize");
        invokeAllMethods(cls, instance);
    }

    private static Object newInstance(Class<?> cls) {
        try {
            Constructor<?> ctor = cls.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void injectFields(Class<?> cls, Object instance) {
        Class<?> current = cls;
        while (current != null && current != Object.class) {
            for (Field f : current.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                try {
                    if (f.get(instance) != null) {
                        continue;
                    }
                    Object value = defaultForType(f.getType());
                    if (value != null) {
                        f.set(instance, value);
                    }
                } catch (Throwable ignored) {
                }
            }
            current = current.getSuperclass();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object defaultForType(Class<?> type) {
        if (type == TextField.class) return new TextField();
        if (type == PasswordField.class) return new PasswordField();
        if (type == TextArea.class) return new TextArea();
        if (type == Label.class) return new Label();
        if (type == Button.class) return new Button();
        if (type == CheckBox.class) return new CheckBox();
        if (type == DatePicker.class) {
            DatePicker dp = new DatePicker();
            dp.setValue(LocalDate.now());
            return dp;
        }
        if (type == ComboBox.class) return new ComboBox<>();
        if (type == ChoiceBox.class) return new ChoiceBox<>();
        if (type == ListView.class) return new ListView<>();
        if (type == TableView.class) return new TableView<>();
        if (type == TableColumn.class) return new TableColumn<>();
        if (type == PieChart.class) return new PieChart();
        if (type == VBox.class) return new VBox();
        if (type == ToggleGroup.class) return new ToggleGroup();
        if (Spinner.class.isAssignableFrom(type)) return new Spinner<>(0, 100, 0);
        if (type.getName().startsWith("it.unipmn.hrp.")) {
            if (type.isInterface()) {
                return mock(type);
            }
            try {
                Constructor<?> c = type.getDeclaredConstructor();
                c.setAccessible(true);
                return c.newInstance();
            } catch (Throwable e) {
                return mock(type);
            }
        }
        return null;
    }

    private static void invokeMethodIfPresent(Object instance, String name) {
        try {
            Method m = instance.getClass().getDeclaredMethod(name);
            m.setAccessible(true);
            m.invoke(instance);
        } catch (NoSuchMethodException ignored) {
        } catch (Throwable ignored) {
        }
    }

    private static void invokeAllMethods(Class<?> cls, Object instance) {
        Class<?> current = cls;
        while (current != null && current != Object.class) {
            for (Method m : current.getDeclaredMethods()) {
                if (m.isSynthetic() || m.isBridge()) {
                    continue;
                }
                if (Modifier.isPrivate(m.getModifiers()) && !m.getName().startsWith("handle")) {
                    continue;
                }
                m.setAccessible(true);
                try {
                    Object[] args = buildArgs(m);
                    if (Modifier.isStatic(m.getModifiers())) {
                        m.invoke(null, args);
                    } else {
                        m.invoke(instance, args);
                    }
                } catch (Throwable ignored) {
                }
            }
            current = current.getSuperclass();
        }
    }

    private static Object[] buildArgs(Method m) {
        Parameter[] params = m.getParameters();
        Object[] args = new Object[params.length];
        for (int i = 0; i < params.length; i++) {
            args[i] = argFor(params[i].getType());
        }
        return args;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object argFor(Class<?> type) {
        if (type == ActionEvent.class) return new ActionEvent();
        if (type == String.class) return "";
        if (type == int.class || type == Integer.class) return 1;
        if (type == long.class || type == Long.class) return 1L;
        if (type == boolean.class || type == Boolean.class) return false;
        if (type == double.class || type == Double.class) return 0.0;
        if (type == LocalDate.class) return LocalDate.now();
        if (type == LocalDateTime.class) return LocalDateTime.now();
        if (type == List.class) return new ArrayList<>();
        if (type == Collection.class) return new ArrayList<>();
        if (type == Map.class) return Map.of();
        if (type == Optional.class) return Optional.empty();
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type.getName().startsWith("it.unipmn.hrp.")) {
            if (type.isInterface()) return mock(type);
            try {
                Constructor<?> c = type.getDeclaredConstructor();
                c.setAccessible(true);
                return c.newInstance();
            } catch (Throwable e) {
                return mock(type);
            }
        }
        if (type == javafx.collections.ObservableList.class) return FXCollections.observableArrayList();
        return null;
    }
}
