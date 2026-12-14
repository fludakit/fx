package io.github.fludakit.fx.cdi;

import io.github.fludakit.fx.cdi.fxml.ApplicationScopedFxmlController;
import io.github.fludakit.fx.cdi.fxml.DefaultFxmlController;
import io.github.fludakit.fx.cdi.fxml.DependentFxmlController;
import io.github.fludakit.fx.cdi.fxml.UnannotatedController;
import net.rgielen.fxweaver.core.FxWeaver;
import org.jboss.weld.bootstrap.spi.BeanDiscoveryMode;
import org.jboss.weld.environment.se.Weld;
import org.jboss.weld.environment.se.WeldContainer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.util.ServiceLoader;
import java.util.Set;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.Extension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Annotated discovery of {@link net.rgielen.fxweaver.core.FxmlView} controllers.
 * The extension is the instance loaded from the service file.
 */
class FxmlViewExtensionTest {

    private static WeldContainer container;

    @BeforeAll
    static void start() {
        container = new Weld()
                .containerId("fxml-view-extension")
                .disableDiscovery()
                .setBeanDiscoveryMode(BeanDiscoveryMode.ANNOTATED)
                .addPackage(false, DefaultFxmlController.class)
                .addBeanClasses(FxWeaverProducer.class, CdiControllerFactory.class)
                .addExtension(extensionFromServiceFile())
                .initialize();
    }

    @AfterAll
    static void stop() {
        if (container != null) {
            container.shutdown();
        }
    }

    @Test
    void fxmlViewAloneIsDependentAndInjectsTheSharedCollaborator() {
        FxWeaver fxWeaver = container.select(FxWeaver.class).get();
        DefaultFxmlController first = fxWeaver.getBean(DefaultFxmlController.class);
        DefaultFxmlController second = fxWeaver.getBean(DefaultFxmlController.class);

        assertEquals(Dependent.class, scope(DefaultFxmlController.class));
        assertEquals("hello", first.greeting().text());
        assertNotSame(first, second);
        assertSame(first.greeting(), second.greeting());
    }

    @Test
    void applicationScopeOnFxmlViewIsKept() {
        FxWeaver fxWeaver = container.select(FxWeaver.class).get();

        assertEquals(ApplicationScoped.class, scope(ApplicationScopedFxmlController.class));
        assertSame(fxWeaver.getBean(ApplicationScopedFxmlController.class),
                fxWeaver.getBean(ApplicationScopedFxmlController.class));
    }

    @Test
    void explicitDependentScopeStaysASingleScope() {
        assertEquals(Dependent.class, scope(DependentFxmlController.class));
        FxWeaver fxWeaver = container.select(FxWeaver.class).get();
        assertNotSame(fxWeaver.getBean(DependentFxmlController.class), fxWeaver.getBean(DependentFxmlController.class));
    }

    @Test
    void typeWithoutFxmlViewOrScopeIsNotABean() {
        assertTrue(container.getBeanManager().getBeans(UnannotatedController.class).isEmpty());
    }

    private static Class<? extends Annotation> scope(Class<?> type) {
        Set<Bean<?>> beans = container.getBeanManager().getBeans(type);
        assertEquals(1, beans.size());
        return beans.iterator().next().getScope();
    }

    private static FxmlViewExtension extensionFromServiceFile() {
        FxmlViewExtension found = null;
        for (Extension extension : ServiceLoader.load(Extension.class)) {
            if (extension instanceof FxmlViewExtension) {
                if (found != null) {
                    throw new AssertionError("FxmlViewExtension is registered more than once");
                }
                found = (FxmlViewExtension) extension;
            }
        }
        if (found == null) {
            throw new AssertionError("FxmlViewExtension is not registered as a CDI extension");
        }
        return found;
    }
}
