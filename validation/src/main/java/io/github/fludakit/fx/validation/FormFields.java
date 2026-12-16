package io.github.fludakit.fx.validation;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code @FXML} nodes on a controller, paired with the bean property each one validates.
 */
final class FormFields {

    private final List<BoundControl> controls;
    private final List<Label> errors;

    private FormFields(List<BoundControl> controls, List<Label> errors) {
        this.controls = controls;
        this.errors = errors;
    }

    static FormFields scan(Object controller) {
        List<BoundControl> controls = new ArrayList<>();
        List<Label> errors = new ArrayList<>();
        Class<?> type = controller.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                readField(controller, field, controls, errors);
            }
            type = type.getSuperclass();
        }
        return new FormFields(List.copyOf(controls), List.copyOf(errors));
    }

    List<BoundControl> controls() {
        return controls;
    }

    List<Label> errors() {
        return errors;
    }

    private static void readField(Object controller, Field field, List<BoundControl> controls, List<Label> errors) {
        FormErrors formErrors = field.getAnnotation(FormErrors.class);
        Validates validates = field.getAnnotation(Validates.class);
        FXML fxml = field.getAnnotation(FXML.class);
        if (formErrors != null) {
            if (!Label.class.isAssignableFrom(field.getType())) {
                throw new IllegalArgumentException("@FormErrors field " + field.getName() + " must be a Label");
            }
            errors.add((Label) requiredNode(field, controller));
            return;
        }
        if (!Node.class.isAssignableFrom(field.getType())) {
            return;
        }
        if (fxml == null && validates == null) {
            return;
        }
        Node node = (Node) requiredNode(field, controller);
        controls.add(new BoundControl(propertyName(field, validates), node));
    }

    private static Object requiredNode(Field field, Object controller) {
        field.setAccessible(true);
        Object value;
        try {
            value = field.get(controller);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read " + field.getName(), exception);
        }
        if (value == null) {
            throw new IllegalStateException(
                    field.getName() + " is null. Call FxValidator after FXML injection.");
        }
        return value;
    }

    private static String propertyName(Field field, Validates validates) {
        if (validates != null && !validates.value().isBlank()) {
            return validates.value();
        }
        return field.getName();
    }

    record BoundControl(String property, Node node) {
    }
}
