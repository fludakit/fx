package io.github.fludakit.fx.cdi.fxml;

import net.rgielen.fxweaver.core.FxmlView;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * An explicit normal scope on an {@link FxmlView} controller is left in place.
 */
@ApplicationScoped
@FxmlView
public class ApplicationScopedFxmlController {
}
