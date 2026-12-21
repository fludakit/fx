package io.github.fludakit.fx.cdi;

import net.rgielen.fxweaver.core.FxWeaver;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.enterprise.inject.se.SeContainer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link CdiApplication} container lifecycle and primary-stage startup.
 */
class CdiApplicationTest {

    @BeforeAll
    static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(15, TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }

    @AfterAll
    static void stopToolkit() {
        Platform.exit();
    }

    @BeforeEach
    void resetObserver() {
        StageReadySceneInstaller.reset();
    }

    @Test
    void mainClassIsTheJavaFxApplication() throws Exception {
        assertTrue(Application.class.isAssignableFrom(CdiApplication.class));
        assertNotNull(CdiApplication.class.getMethod("main", String[].class));
    }

    @Test
    void startContainerResolvesTheCdiWeaver() {
        SeContainer container = CdiApplication.startContainer();
        try {
            assertTrue(container.isRunning());
            FxWeaver fxWeaver = container.select(FxWeaver.class).get();
            assertInstanceOf(CdiFxWeaver.class, fxWeaver);
        } finally {
            CdiApplication.closeContainer(container);
        }
        assertFalse(container.isRunning());
    }

    @Test
    void stopWithoutInitDoesNotThrow() {
        new CdiApplication().stop();
    }

    @Test
    void fireStageReadyRequiresARunningContainer() {
        CdiApplication application = new CdiApplication();
        Stage stage = newStage();
        assertThrows(IllegalStateException.class, () -> application.fireStageReady(stage));
    }

    @Test
    void lifecycleStartsTheContainerFiresTheStageShowsItAndShutsDown() throws Exception {
        CdiApplication application = new CdiApplication();
        application.init();
        SeContainer container = application.container();
        assertNotNull(container);
        assertTrue(container.isRunning());

        Stage stage = newStage();
        runOnFxThread(() -> application.start(stage));

        assertSame(stage, StageReadySceneInstaller.stage);
        assertTrue(StageReadySceneInstaller.sceneInstalled);
        assertTrue(onFxThread(stage::isShowing));

        application.stop();
        assertNull(application.container());
        assertFalse(container.isRunning());

        runOnFxThread(stage::hide);
    }

    private static Stage newStage() {
        AtomicReference<Stage> stage = new AtomicReference<>();
        runOnFxThread(() -> stage.set(new Stage()));
        return stage.get();
    }

    private static void runOnFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable throwable) {
                error.set(throwable);
            } finally {
                done.countDown();
            }
        });
        try {
            assertTrue(done.await(15, TimeUnit.SECONDS), "JavaFX action timed out");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
        if (error.get() != null) {
            throw new IllegalStateException(error.get());
        }
    }

    private static boolean onFxThread(Callable<Boolean> action) {
        AtomicReference<Boolean> value = new AtomicReference<>();
        runOnFxThread(() -> {
            try {
                value.set(action.call());
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });
        return Boolean.TRUE.equals(value.get());
    }
}
