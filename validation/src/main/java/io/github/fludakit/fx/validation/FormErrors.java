package io.github.fludakit.fx.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@link javafx.scene.control.Label} that shows violations whose property path is empty.
 *
 * <p>Class-level constraints land here. The label text is the messages joined by newlines, and it
 * is cleared when those constraints pass.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface FormErrors {
}
