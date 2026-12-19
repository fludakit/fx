package io.github.fludakit.fx.validation;

import javafx.application.Platform;
import javafx.scene.Parent;

import java.util.Objects;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Validator;

/**
 * Creates forms that bind a model to UI nodes and validate it.
 *
 * <p>Constraints stay on the model, in the Bean Validation style used by the Hibernate Validator
 * JavaFX samples. This class binds those properties to controls. It does not read mapping
 * annotations from the controller.</p>
 *
 * <p>{@link #bind(Object, Parent)} matches a node {@code id} to a property name. The loaded view
 * root is enough, so the controller scope does not matter. {@link FxForm#bind(String, Node)}
 * assembles the same form in code. A control shows its error indicator when it loses focus.
 * {@link FxForm#validate()} checks the whole model.</p>
 *
 * <p>Call these methods on the JavaFX application thread.</p>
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
     * Creates an unbound form for {@code model}.
     *
     * @param model constrained model
     * @return a form that is not yet bound to controls
     */
    public FxForm form(Object model) {
        requireReady();
        requireFxThread();
        Objects.requireNonNull(model, "model");
        return new FxForm(validator, model);
    }

    /**
     * Creates a form and binds descendant nodes whose id equals a model property path.
     *
     * @param model constrained model
     * @param root loaded view or another parent that contains the controls
     * @return the bound form
     */
    public FxForm bind(Object model, Parent root) {
        return form(model).bind(root);
    }

    private void requireReady() {
        if (validator == null) {
            throw new IllegalStateException("CDI client proxy");
        }
    }

    static void requireFxThread() {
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
