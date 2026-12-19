package io.github.fludakit.fx.validation;

import java.util.List;
import java.util.Map;
import java.util.Set;
import jakarta.validation.ConstraintViolation;

/**
 * Outcome of {@link FxForm#validate()} or of the latest field check.
 */
public final class ValidationResult {

    private final Set<ConstraintViolation<?>> violations;
    private final Map<String, List<String>> errors;
    private final Set<ConstraintViolation<?>> unmapped;

    ValidationResult(Set<? extends ConstraintViolation<?>> violations, Map<String, List<String>> errors,
            Set<ConstraintViolation<?>> unmapped) {
        this.violations = Set.copyOf(violations);
        this.errors = Map.copyOf(errors);
        this.unmapped = Set.copyOf(unmapped);
    }

    /**
     * Returns whether the model and every remote check passed.
     *
     * @return {@code true} when there are no violations, conversion errors, or remote errors
     */
    public boolean isValid() {
        return violations.isEmpty() && errors.isEmpty();
    }

    /**
     * Returns the bean-validation violations from the last full validation.
     *
     * @return an unmodifiable set
     */
    public Set<ConstraintViolation<?>> violations() {
        return violations;
    }

    /**
     * Returns the messages currently associated with each property path.
     *
     * <p>The map includes conversion errors, constraint messages, and remote-check messages.
     * A class-level constraint uses the empty path.</p>
     *
     * @return an unmodifiable map of property path to messages
     */
    public Map<String, List<String>> errors() {
        return errors;
    }

    /**
     * Returns bean-validation violations that were not painted on a bound node.
     *
     * @return an unmodifiable set
     */
    public Set<ConstraintViolation<?>> unmapped() {
        return unmapped;
    }
}
