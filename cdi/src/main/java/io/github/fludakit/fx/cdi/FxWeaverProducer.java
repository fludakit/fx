package io.github.fludakit.fx.cdi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * Produces the application-scoped {@link CdiFxWeaver}. Inject {@link net.rgielen.fxweaver.core.FxWeaver}
 * or {@link CdiFxWeaver}; both resolve to this bean.
 */
@ApplicationScoped
public class FxWeaverProducer {

    /**
     * Builds the shared weaver.
     *
     * @param controllerFactory CDI controller lookup
     * @return the application-scoped weaver
     */
    @Produces
    @ApplicationScoped
    public CdiFxWeaver produce(CdiControllerFactory controllerFactory) {
        return new CdiFxWeaver(controllerFactory);
    }
}
