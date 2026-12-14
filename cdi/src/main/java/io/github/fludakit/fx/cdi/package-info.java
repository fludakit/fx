/**
 * CDI integration for {@link net.rgielen.fxweaver.core.FxWeaver}.
 *
 * <p>{@link io.github.fludakit.fx.cdi.CdiFxWeaver} is the CDI counterpart of
 * {@code SpringFxWeaver}: FXML controllers are CDI beans.
 * {@link io.github.fludakit.fx.cdi.FxmlViewExtension} registers types annotated with
 * {@link net.rgielen.fxweaver.core.FxmlView}, which names the FXML file attached to the
 * controller, and gives them {@code @Dependent} when they do not already declare a scope.
 * Fire the primary stage with {@link io.github.fludakit.fx.cdi.StageReady} so application
 * code can observe it.</p>
 */
package io.github.fludakit.fx.cdi;
