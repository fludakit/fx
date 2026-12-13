package io.github.fludakit.fx.cdi;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.inject.Qualifier;

/**
 * Qualifies the CDI event fired with the primary {@code Stage} once JavaFX has started.
 *
 * <pre>{@code
 * public void onReady(@Observes @StageReady Stage stage) {
 *     stage.setScene(new Scene(fxWeaver.loadView(MainController.class)));
 *     stage.show();
 * }
 * }</pre>
 */
@Qualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE})
public @interface StageReady {

    /**
     * Literal for {@link StageReady}, used when firing the event from code that is not a CDI bean.
     */
    final class Literal extends AnnotationLiteral<StageReady> implements StageReady {

        /** Shared literal. */
        public static final Literal INSTANCE = new Literal();

        private Literal() {
        }
    }
}
