package io.github.fludakit.fx.cdi;

import javafx.util.Callback;

import java.util.Objects;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

/**
 * FXML controller factory that returns the CDI bean for the requested type.
 */
@ApplicationScoped
public class CdiControllerFactory implements Callback<Class<?>, Object> {

    private final Instance<Object> instance;

    /**
     * No-arg constructor required for CDI client proxies.
     */
    public CdiControllerFactory() {
        this.instance = null;
    }

    /**
     * Creates a factory that looks controllers up from {@code instance}.
     *
     * @param instance CDI instance used as {@code Instance.select(controllerType)}
     */
    @Inject
    public CdiControllerFactory(Instance<Object> instance) {
        this.instance = Objects.requireNonNull(instance, "instance");
    }

    /**
     * Returns the CDI bean of {@code type}.
     *
     * @param type controller type requested by FxWeaver
     * @return the contextual instance
     */
    @Override
    public Object call(Class<?> type) {
        Objects.requireNonNull(type, "type");
        return instance.select(type).get();
    }
}
