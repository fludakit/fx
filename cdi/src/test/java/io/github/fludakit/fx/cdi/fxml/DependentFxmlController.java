package io.github.fludakit.fx.cdi.fxml;

import net.rgielen.fxweaver.core.FxmlView;

import jakarta.enterprise.context.Dependent;

/**
 * An explicit {@link Dependent} scope is not applied a second time.
 */
@Dependent
@FxmlView
public class DependentFxmlController {
}
