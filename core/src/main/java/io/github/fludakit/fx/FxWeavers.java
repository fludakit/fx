package io.github.fludakit.fx;

import net.rgielen.fxweaver.core.FxWeaver;
import javafx.util.Callback;

import java.util.Objects;

/**
 * Builds an {@link FxWeaver} without binding the caller to CDI or Spring.
 */
public final class FxWeavers {

    /**
     * Close hook that leaves the surrounding container and the JavaFX toolkit running.
     * {@link FxWeaver#shutdown()} still calls {@code Platform.exit()} after this hook.
     */
    public static final Runnable NO_OP_CLOSE = () -> {
    };

    private FxWeavers() {
    }

    /**
     * Creates a weaver whose FXML controllers come from {@code controllerFactory}.
     *
     * @param controllerFactory lookup used when a view or {@link FxWeaver#getBean(Class)} asks for a type
     * @return a weaver that does not shut down a DI container when closed
     */
    public static FxWeaver create(Callback<Class<?>, Object> controllerFactory) {
        Objects.requireNonNull(controllerFactory, "controllerFactory");
        return new FxWeaver(controllerFactory, NO_OP_CLOSE);
    }
}
