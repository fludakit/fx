package io.github.fludakit.fx.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Names the bean property validated by an FXML node when the field name differs from that property.
 *
 * <p>Without this annotation, an {@code @FXML} field named {@code email} matches the bean property
 * {@code email}. {@code @Validates("email")} on {@code emailField} matches that same property.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Validates {

    /**
     * Bean property path matched against {@code ConstraintViolation#getPropertyPath()}.
     *
     * @return the property name, such as {@code email}
     */
    String value();
}
