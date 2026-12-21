package io.github.fludakit.fx.cdi;

import io.github.fludakit.fx.FxWeavers;
import net.rgielen.fxweaver.core.FxWeaver;
import javafx.util.Callback;

import java.util.Objects;

/**
 * {@link FxWeaver} whose controllers are created by {@link CdiControllerFactory}.
 *
 * <p>This is the CDI counterpart of {@code SpringFxWeaver}. The CDI container does not own
 * the JavaFX toolkit, so the close hook does not call {@code Platform.exit()}.
 * {@link CdiApplication} shuts the container down from {@code Application.stop()}.</p>
 */
public class CdiFxWeaver extends FxWeaver {

    /**
     * Creates a weaver that delegates controller lookup to {@code controllerFactory}.
     *
     * @param controllerFactory CDI-backed controller factory
     */
    public CdiFxWeaver(Callback<Class<?>, Object> controllerFactory) {
        super(Objects.requireNonNull(controllerFactory, "controllerFactory"), FxWeavers.NO_OP_CLOSE);
    }

    /**
     * No-arg constructor required for CDI client proxies. A weaver created this way throws
     * {@link IllegalStateException} from controller lookup. The produced bean uses
     * {@link #CdiFxWeaver(Callback)}.
     */
    public CdiFxWeaver() {
        super(type -> {
            throw new IllegalStateException("CDI client proxy");
        }, FxWeavers.NO_OP_CLOSE);
    }
}
