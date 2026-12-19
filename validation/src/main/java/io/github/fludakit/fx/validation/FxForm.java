package io.github.fludakit.fx.validation;

import javafx.beans.property.Property;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.Parent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * A model bound to UI nodes.
 *
 * <p>Bind controls from a loaded view with {@link #bind(Parent)}, or assemble the form in code with
 * {@link #bind(String, Node)}. Constraint annotations stay on the model. A bound control shows its
 * error indicator when it loses focus. {@link #validate()} checks the whole model and every remote
 * field check.</p>
 */
public final class FxForm {

    private final Validator validator;
    private final Object model;
    private final Map<String, BoundField> fields = new LinkedHashMap<>();
    private final Map<String, RemoteCheck> remotes = new LinkedHashMap<>();
    private ValidationResult last = new ValidationResult(Set.of(), Map.of(), Set.of());
    private boolean closed;

    FxForm(Validator validator, Object model) {
        this.validator = validator;
        this.model = model;
    }

    /**
     * Binds every descendant whose {@code id} equals a model property path.
     *
     * <p>A node id of {@code name} binds the {@code name} property. A node id of {@code address.city}
     * binds that nested path when the parent value is present. Nodes with no id, or whose id is not a
     * model property, are left alone. A missing node is ignored.</p>
     *
     * @param root loaded view or any parent that contains the controls
     * @return this form
     */
    public FxForm bind(Parent root) {
        requireOpen();
        Objects.requireNonNull(root, "root");
        bindNode(root);
        for (Node node : root.lookupAll("*")) {
            bindNode(node);
        }
        return this;
    }

    /**
     * Walks from {@code node} to the top parent and binds that tree by node id.
     *
     * @param node any node in the form
     * @return this form
     */
    public FxForm bindTree(Node node) {
        requireOpen();
        Objects.requireNonNull(node, "node");
        Node current = node;
        while (current.getParent() != null) {
            current = current.getParent();
        }
        if (current instanceof Parent parent) {
            return bind(parent);
        }
        bindNode(current);
        return this;
    }

    /**
     * Binds one model property to a control. Use this to assemble a form in code.
     *
     * @param property property name or nested path such as {@code address.city}
     * @param node control that edits the property
     * @return this form
     */
    public FxForm bind(String property, Node node) {
        requireOpen();
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(node, "node");
        if (!ModelProperties.known(model, property)) {
            throw new IllegalArgumentException("Unknown property " + property);
        }
        if (!ControlValues.supported(node)) {
            throw new IllegalArgumentException("Unsupported control for " + property);
        }
        BoundField previous = fields.remove(property);
        if (previous != null) {
            previous.unbind();
        }
        BoundField field = new BoundField(property, node);
        fields.put(property, field);
        field.bind();
        return this;
    }

    /**
     * Adds a synchronous check for one field, such as a remote call.
     *
     * <p>The check runs when the bound control loses focus and again during {@link #validate()}.</p>
     *
     * @param property bound property path
     * @param check check that returns an error message, or {@code null} when the value is accepted
     * @return this form
     */
    public FxForm remote(String property, RemoteCheck check) {
        requireOpen();
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(check, "check");
        remotes.put(property, check);
        return this;
    }

    /**
     * Synchronizes every bound control, validates the model, runs remote checks, and shows every indicator.
     *
     * @return the violations and field messages from this pass
     */
    public ValidationResult validate() {
        requireOpen();
        FxValidator.requireFxThread();
        for (BoundField field : fields.values()) {
            field.touched = true;
            field.syncFromControl();
        }
        Set<ConstraintViolation<Object>> violations = validator.validate(model);
        Map<String, List<String>> errors = new LinkedHashMap<>();
        for (BoundField field : fields.values()) {
            List<String> messages = fieldMessages(field, violations, true);
            if (!messages.isEmpty()) {
                errors.put(field.property, List.copyOf(messages));
            }
            NodeDecorations.apply(field.node, messages);
        }
        for (ConstraintViolation<?> violation : violations) {
            String path = violation.getPropertyPath().toString();
            if (path.isEmpty()) {
                errors.computeIfAbsent("", key -> new ArrayList<>()).add(violation.getMessage());
            } else if (!fields.containsKey(path) && !coveredByParent(path)) {
                errors.computeIfAbsent(path, key -> new ArrayList<>()).add(violation.getMessage());
            }
        }
        errors.replaceAll((path, messages) -> {
            List<String> copy = new ArrayList<>(messages);
            copy.sort(String::compareTo);
            return List.copyOf(copy);
        });
        Set<ConstraintViolation<?>> unmapped = new LinkedHashSet<>();
        for (ConstraintViolation<?> violation : violations) {
            String path = violation.getPropertyPath().toString();
            if (path.isEmpty() || (!fields.containsKey(path) && !coveredByParent(path))) {
                unmapped.add(violation);
            }
        }
        last = new ValidationResult(violations, errors, unmapped);
        return last;
    }

    /**
     * Returns the result of the latest {@link #validate()} call.
     *
     * @return the last full validation result
     */
    public ValidationResult result() {
        return last;
    }

    /**
     * Stops focus and value listeners. Decorations already applied stay in place.
     */
    public void close() {
        closed = true;
        for (BoundField field : fields.values()) {
            field.unbind();
        }
        fields.clear();
    }

    private void bindNode(Node node) {
        String id = node.getId();
        if (id == null || id.isBlank() || fields.containsKey(id) || !ControlValues.supported(node)) {
            return;
        }
        if (ModelProperties.known(model, id)) {
            bind(id, node);
        }
    }

    private boolean coveredByParent(String path) {
        int dot = path.indexOf('.');
        while (dot > 0) {
            if (fields.containsKey(path.substring(0, dot))) {
                return true;
            }
            dot = path.indexOf('.', dot + 1);
        }
        return false;
    }

    private List<String> fieldMessages(BoundField field, Set<ConstraintViolation<Object>> violations, boolean wholeForm) {
        List<String> messages = new ArrayList<>();
        if (field.conversionError != null) {
            messages.add(field.conversionError);
        }
        if (wholeForm) {
            for (ConstraintViolation<?> violation : violations) {
                if (field.property.equals(violation.getPropertyPath().toString())) {
                    messages.add(violation.getMessage());
                }
            }
        } else if (field.conversionError == null) {
            messages.addAll(validateProperty(field.property));
        }
        String remote = remoteMessage(field);
        if (remote != null) {
            messages.add(remote);
        }
        messages.sort(String::compareTo);
        return messages;
    }

    private List<String> validateProperty(String path) {
        int dot = path.lastIndexOf('.');
        Object owner = model;
        String leaf = path;
        if (dot >= 0) {
            owner = ModelProperties.read(model, path.substring(0, dot));
            leaf = path.substring(dot + 1);
        }
        if (owner == null) {
            return List.of();
        }
        List<String> messages = new ArrayList<>();
        for (ConstraintViolation<?> violation : validator.validateProperty(owner, leaf)) {
            messages.add(violation.getMessage());
        }
        return messages;
    }

    private String remoteMessage(BoundField field) {
        RemoteCheck check = remotes.get(field.property);
        if (check == null) {
            return null;
        }
        Object value = field.conversionError == null ? ModelProperties.read(model, field.property) : field.rawValue;
        try {
            String message = check.check(value);
            if (message == null || message.isBlank()) {
                return null;
            }
            return message;
        } catch (RuntimeException exception) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "Remote check failed" : message;
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("form is closed");
        }
        FxValidator.requireFxThread();
    }

    private void showField(BoundField field) {
        if (!field.touched) {
            return;
        }
        List<String> messages = fieldMessages(field, Set.of(), false);
        NodeDecorations.apply(field.node, messages);
    }

    private final class BoundField {

        private final String property;
        private final Node node;
        private final List<Runnable> unbinders = new ArrayList<>();
        private boolean touched;
        private boolean syncing;
        private String conversionError;
        private Object rawValue;

        private BoundField(String property, Node node) {
            this.property = property;
            this.node = node;
        }

        private void bind() {
            pullOrSeed();
            Property<?> modelProperty = ModelProperties.writableProperty(model, property);
            ObservableValue<?> controlValue = ControlValues.observable(node).orElse(null);
            boolean bidirectional = modelProperty != null && controlValue instanceof Property<?>
                    && canBind(modelProperty, controlValue);
            if (bidirectional) {
                Property<?> controlProperty = (Property<?>) controlValue;
                bindBidirectional(modelProperty, controlProperty);
                unbinders.add(() -> unbindBidirectional(modelProperty, controlProperty));
            } else if (controlValue != null) {
                ChangeListener<Object> listener = (obs, previous, current) -> {
                    if (!syncing) {
                        syncFromControl();
                    }
                };
                controlValue.addListener(listener);
                unbinders.add(() -> controlValue.removeListener(listener));
            }
            ChangeListener<Boolean> focus = (obs, wasFocused, focused) -> {
                if (!focused) {
                    touched = true;
                    syncFromControl();
                    showField(this);
                }
            };
            node.focusedProperty().addListener(focus);
            unbinders.add(() -> node.focusedProperty().removeListener(focus));
        }

        private void pullOrSeed() {
            ControlValues.Read read = ControlValues.read(node);
            Object modelValue = ModelProperties.read(model, property);
            if (blank(read.value()) && modelValue != null) {
                syncing = true;
                try {
                    ControlValues.write(node, modelValue);
                } finally {
                    syncing = false;
                }
                return;
            }
            syncFromControl();
        }

        private boolean blank(Object value) {
            return value == null || (value instanceof String text && text.isEmpty());
        }

        private void syncFromControl() {
            ControlValues.Read read = ControlValues.read(node);
            if (!read.supported()) {
                return;
            }
            rawValue = read.value();
            if (rawValue == null && primitiveProperty()) {
                conversionError = null;
                return;
            }
            syncing = true;
            try {
                conversionError = ModelProperties.write(model, property, rawValue);
            } finally {
                syncing = false;
            }
        }

        private boolean primitiveProperty() {
            Class<?> type = ModelProperties.type(model, property);
            return type.isPrimitive();
        }

        private void unbind() {
            for (Runnable unbinder : unbinders) {
                unbinder.run();
            }
            unbinders.clear();
        }
    }

    private static boolean canBind(Property<?> modelProperty, ObservableValue<?> controlValue) {
        Object modelValue = modelProperty.getValue();
        Object controlValueNow = controlValue.getValue();
        if (modelProperty instanceof javafx.beans.property.StringProperty && controlValueNow instanceof String) {
            return true;
        }
        if (modelProperty instanceof javafx.beans.property.BooleanProperty && controlValueNow instanceof Boolean) {
            return true;
        }
        if (modelValue != null && controlValueNow != null) {
            return modelValue.getClass().isInstance(controlValueNow) || controlValueNow.getClass().isInstance(modelValue);
        }
        return modelValue == null && (controlValueNow == null || controlValueNow instanceof String
                || controlValueNow instanceof Boolean);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bindBidirectional(Property<?> modelProperty, Property<?> controlProperty) {
        Property rawControl = controlProperty;
        if (modelProperty instanceof javafx.beans.property.StringProperty text) {
            if (text.get() == null) {
                text.set("");
            }
            rawControl.bindBidirectional(text);
            return;
        }
        rawControl.bindBidirectional(modelProperty);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void unbindBidirectional(Property<?> modelProperty, Property<?> controlProperty) {
        Property rawControl = controlProperty;
        if (modelProperty instanceof javafx.beans.property.StringProperty text) {
            rawControl.unbindBidirectional(text);
            return;
        }
        rawControl.unbindBidirectional(modelProperty);
    }
}
