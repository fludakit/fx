/**
 * CDI integration for {@link net.rgielen.fxweaver.core.FxWeaver}.
 *
 * <p>{@link io.github.fludakit.fx.cdi.CdiFxWeaver} is the CDI counterpart of
 * {@code SpringFxWeaver}: FXML controllers are CDI beans. Declare
 * {@link io.github.fludakit.fx.cdi.CdiApplication} as the main class to start JavaFX and the
 * CDI container. It fires the primary stage with
 * {@link io.github.fludakit.fx.cdi.StageReady} so application code can observe it and name
 * the view.</p>
 */
package io.github.fludakit.fx.cdi;
