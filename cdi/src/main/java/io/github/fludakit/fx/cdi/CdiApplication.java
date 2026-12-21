package io.github.fludakit.fx.cdi;

import javafx.application.Application;
import javafx.stage.Stage;

import java.util.Objects;
import jakarta.enterprise.inject.se.SeContainer;
import jakarta.enterprise.inject.se.SeContainerInitializer;

/**
 * JavaFX {@link Application} that starts a CDI SE container, fires the primary stage, and shuts the
 * container down.
 *
 * <p>Declare this class as the application main class. {@link #main(String[])} launches JavaFX.
 * {@link #init()} starts the container, {@link #start(Stage)} fires the stage with
 * {@link StageReady}, and {@link #stop()} closes the container. Application code names the view by
 * observing that event and calling {@code FxWeaver.loadView} with the controller class.</p>
 *
 * <pre>{@code
 * public void onReady(@Observes @StageReady Stage stage) {
 *     stage.setScene(new Scene(fxWeaver.loadView(HelloController.class)));
 * }
 * }</pre>
 *
 * <p>The runtime needs a CDI SE implementation, such as Weld SE, and the application archive should
 * contain {@code META-INF/beans.xml} so its controllers and observers are discovered.</p>
 */
public class CdiApplication extends Application {

    private SeContainer container;

    /**
     * Launches this application. JavaFX constructs {@link CdiApplication} and drives {@link #init()},
     * {@link #start(Stage)}, and {@link #stop()}.
     *
     * @param args arguments passed through to JavaFX
     */
    public static void main(String[] args) {
        launch(CdiApplication.class, args);
    }

    /**
     * Starts the CDI SE container before the primary stage is shown.
     */
    @Override
    public void init() {
        container = startContainer();
    }

    /**
     * Fires the primary stage to {@link StageReady} observers, then shows the stage when an observer
     * installed a scene.
     *
     * @param stage the primary stage
     */
    @Override
    public void start(Stage stage) {
        fireStageReady(stage);
        showPrimaryStage(stage);
    }

    /**
     * Shuts the CDI SE container down. Safe to call when the container was never started.
     */
    @Override
    public void stop() {
        closeContainer(container);
        container = null;
    }

    /**
     * Starts a CDI SE container with the providers on the classpath.
     *
     * @return the running container
     */
    static SeContainer startContainer() {
        return SeContainerInitializer.newInstance().initialize();
    }

    /**
     * Fires {@code stage} as a {@link StageReady} event.
     *
     * @param stage the primary stage
     */
    void fireStageReady(Stage stage) {
        Objects.requireNonNull(stage, "stage");
        SeContainer running = requireContainer();
        running.getBeanManager()
                .getEvent()
                .select(Stage.class, StageReady.Literal.INSTANCE)
                .fire(stage);
    }

    /**
     * Shows {@code stage} when it already has a scene. Observers that call {@link Stage#show()}
     * themselves remain valid; showing an already visible stage has no further effect.
     *
     * @param stage the primary stage
     */
    static void showPrimaryStage(Stage stage) {
        Objects.requireNonNull(stage, "stage");
        if (stage.getScene() != null) {
            stage.show();
        }
    }

    /**
     * Closes {@code container} when it is still running.
     *
     * @param container the container to close, or {@code null}
     */
    static void closeContainer(SeContainer container) {
        if (container != null && container.isRunning()) {
            container.close();
        }
    }

    /**
     * Returns the container started by {@link #init()}.
     *
     * @return the running container
     */
    SeContainer container() {
        return container;
    }

    private SeContainer requireContainer() {
        if (container == null || !container.isRunning()) {
            throw new IllegalStateException("CDI container is not running");
        }
        return container;
    }
}
