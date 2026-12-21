package io.github.fludakit.fx.cdi;

import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.stage.Stage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

/**
 * Test observer that installs a scene when {@link CdiApplication} fires the primary stage.
 */
@ApplicationScoped
public class StageReadySceneInstaller {

    static volatile Stage stage;

    static volatile boolean sceneInstalled;

    public void onReady(@Observes @StageReady Stage stage) {
        StageReadySceneInstaller.stage = stage;
        stage.setScene(new Scene(new Group(), 240, 160));
        sceneInstalled = true;
    }

    static void reset() {
        stage = null;
        sceneInstalled = false;
    }
}
