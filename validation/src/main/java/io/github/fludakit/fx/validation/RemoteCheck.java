package io.github.fludakit.fx.validation;

/**
 * Synchronous check for one form field, typically a remote call.
 *
 * <p>The check runs on the JavaFX application thread when that field loses focus and when
 * {@link FxForm#validate()} runs. Return {@code null} or a blank string when the value is accepted.
 * Any other string is shown as the field error.</p>
 */
@FunctionalInterface
public interface RemoteCheck {

    /**
     * Checks the current field value.
     *
     * @param value converted model value, or the raw control value when conversion failed
     * @return an error message, or {@code null} or blank when the value is accepted
     */
    String check(Object value);
}
