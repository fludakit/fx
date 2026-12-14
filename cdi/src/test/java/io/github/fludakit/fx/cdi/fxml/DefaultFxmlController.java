package io.github.fludakit.fx.cdi.fxml;

import net.rgielen.fxweaver.core.FxmlView;

import jakarta.inject.Inject;

/**
 * Controller registered only by {@link FxmlView}. The extension supplies {@code @Dependent}.
 */
@FxmlView
public class DefaultFxmlController {

    private final SharedGreeting greeting;

    @Inject
    public DefaultFxmlController(SharedGreeting greeting) {
        this.greeting = greeting;
    }

    public SharedGreeting greeting() {
        return greeting;
    }
}
