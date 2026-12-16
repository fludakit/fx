package io.github.fludakit.fx.validation;

import io.github.fludakit.fx.validation.FormFields.BoundControl;
import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.Label;
import javafx.util.Subscription;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Validates a model and paints each violation on the matching FXML node.
 *
 * <p>Call {@link #validate(Object, Object)} or {@link #watch(Object, Object)} from the controller's
 * {@code initialize} method, after FXML has set the node fields, and on the JavaFX application thread.
 * {@code @PostConstruct} is too early: the controller is created before those fields are injected.</p>
 *
 * <p>An {@code @FXML} field name matches a bean property of the same name. {@link Validates} names a
 * different property. {@link FormErrors} marks a label that receives violations with an empty path.
 * Text inputs, combo boxes, date pickers, choice boxes, check boxes, radio buttons, sliders, and
 * spinners are copied into plain properties through the public setter and are observed by
 * {@link #watch(Object, Object)}. JavaFX properties are not written; bind them before calling this
 * class. Any other matched node is still decorated when {@link #validate(Object, Object)} runs.</p>
 *
 * <p>An invalid node receives the {@code invalid} pseudo-class and a tooltip containing the messages.
 * The tooltip that was already on the node is restored when the property becomes valid.
 * {@code fluda-validation.css} is added to the scene the first time a node is decorated.</p>
 */
@ApplicationScoped
public class FxValidator {

    private final Validator validator;

    /**
     * No-arg constructor required for CDI client proxies. A validator created this way throws
     * {@link IllegalStateException}. The container uses {@link #FxValidator(Validator)}.
     */
    public FxValidator() {
        this.validator = null;
    }

    /**
     * Creates a validator that delegates to the CDI {@code Validator}.
     *
     * @param validator Jakarta Validation validator, usually produced by Hibernate Validator's CDI extension
     */
    @Inject
    public FxValidator(Validator validator) {
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    /**
     * Copies supported controls into plain bean properties, validates {@code bean}, and decorates
     * {@code controller}.
     *
     * @param bean constrained model
     * @param controller object whose {@code @FXML} nodes receive decorations
     * @return the violations from this pass
     * @throws IllegalStateException when called off the JavaFX application thread, or on a validator
     *                               created with the no-arg constructor
     * @throws NullPointerException when {@code bean} or {@code controller} is null
     */
    public ValidationResult validate(Object bean, Object controller) {
        requireReady();
        requireFxThread();
        Objects.requireNonNull(bean, "bean");
        Objects.requireNonNull(controller, "controller");
        return decorate(bean, controller);
    }

    /**
     * Validates once, then again whenever a supported control on {@code controller} changes.
     *
     * @param bean constrained model
     * @param controller object whose {@code @FXML} nodes receive decorations
     * @return a subscription that stops further updates; decorations already applied stay in place
     * @throws IllegalStateException when called off the JavaFX application thread, or on a validator
     *                               created with the no-arg constructor
     * @throws NullPointerException when {@code bean} or {@code controller} is null
     */
    public Subscription watch(Object bean, Object controller) {
        validate(bean, controller);
        Subscription subscription = Subscription.EMPTY;
        for (BoundControl control : FormFields.scan(controller).controls()) {
            Optional<ObservableValue<?>> observable = ControlValues.observable(control.node());
            if (observable.isPresent()) {
                subscription = subscription.and(observable.get().subscribe(() -> validate(bean, controller)));
            }
        }
        return subscription;
    }

    private ValidationResult decorate(Object bean, Object controller) {
        FormFields form = FormFields.scan(controller);
        copyPlainProperties(bean, form);
        Set<ConstraintViolation<Object>> violations = validator.validate(bean);
        Map<String, List<String>> messages = messagesByProperty(violations);
        List<String> beanMessages = beanMessages(violations);

        Set<String> mapped = new HashSet<>();
        for (BoundControl control : form.controls()) {
            mapped.add(control.property());
            NodeDecorations.apply(control.node(), messages.getOrDefault(control.property(), List.of()));
        }
        String beanText = String.join("\n", beanMessages);
        for (Label label : form.errors()) {
            label.setText(beanText);
        }

        Set<ConstraintViolation<?>> unmapped = new LinkedHashSet<>();
        boolean classLevelMapped = !form.errors().isEmpty();
        for (ConstraintViolation<?> violation : violations) {
            String path = violation.getPropertyPath().toString();
            if (path.isEmpty()) {
                if (!classLevelMapped) {
                    unmapped.add(violation);
                }
            } else if (!mapped.contains(path)) {
                unmapped.add(violation);
            }
        }
        return new ValidationResult(violations, unmapped);
    }

    private static void copyPlainProperties(Object bean, FormFields form) {
        for (BoundControl control : form.controls()) {
            if (BeanProperties.isObservable(bean, control.property())) {
                continue;
            }
            ControlValues.Read read = ControlValues.read(control.node());
            if (read.supported()) {
                BeanProperties.copy(bean, control.property(), read.value());
            }
        }
    }

    private static Map<String, List<String>> messagesByProperty(Set<? extends ConstraintViolation<?>> violations) {
        Map<String, List<String>> messages = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : violations) {
            String path = violation.getPropertyPath().toString();
            if (!path.isEmpty()) {
                messages.computeIfAbsent(path, key -> new ArrayList<>()).add(violation.getMessage());
            }
        }
        messages.values().forEach(list -> list.sort(String::compareTo));
        return messages;
    }

    private static List<String> beanMessages(Set<? extends ConstraintViolation<?>> violations) {
        List<String> messages = new ArrayList<>();
        for (ConstraintViolation<?> violation : violations) {
            if (violation.getPropertyPath().toString().isEmpty()) {
                messages.add(violation.getMessage());
            }
        }
        messages.sort(String::compareTo);
        return messages;
    }

    private void requireReady() {
        if (validator == null) {
            throw new IllegalStateException("CDI client proxy");
        }
    }

    private static void requireFxThread() {
        boolean fxThread;
        try {
            fxThread = Platform.isFxApplicationThread();
        } catch (IllegalStateException exception) {
            throw new IllegalStateException("FxValidator must run on the JavaFX application thread", exception);
        }
        if (!fxThread) {
            throw new IllegalStateException("FxValidator must run on the JavaFX application thread");
        }
    }
}
