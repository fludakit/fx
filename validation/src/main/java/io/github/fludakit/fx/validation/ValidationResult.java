package io.github.fludakit.fx.validation;

import java.util.Set;
import jakarta.validation.ConstraintViolation;

/**
 * Violations from one {@link FxValidator#validate(Object, Object)} call.
 */
public final class ValidationResult {

    private final Set<ConstraintViolation<?>> violations;
    private final Set<ConstraintViolation<?>> unmapped;

    ValidationResult(Set<? extends ConstraintViolation<?>> violations, Set<ConstraintViolation<?>> unmapped) {
        this.violations = Set.copyOf(violations);
        this.unmapped = Set.copyOf(unmapped);
    }

    /**
     * Returns whether the bean passed validation.
     *
     * @return {@code true} when there are no violations
     */
    public boolean isValid() {
        return violations.isEmpty();
    }

    /**
     * Returns every violation reported for the bean.
     *
     * @return an unmodifiable set, empty when {@link #isValid()} is {@code true}
     */
    public Set<ConstraintViolation<?>> violations() {
        return violations;
    }

    /**
     * Returns violations that were not painted on a node.
     *
     * <p>A violation is unmapped when no control claims its property path, or when the path is empty
     * and the controller has no {@link FormErrors} label.</p>
     *
     * @return an unmodifiable set
     */
    public Set<ConstraintViolation<?>> unmapped() {
        return unmapped;
    }
}
