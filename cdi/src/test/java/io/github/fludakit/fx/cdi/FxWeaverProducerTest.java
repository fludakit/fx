package io.github.fludakit.fx.cdi;

import net.rgielen.fxweaver.core.FxWeaver;
import org.jboss.weld.junit5.WeldInitiator;
import org.jboss.weld.junit5.WeldJunit5Extension;
import org.jboss.weld.junit5.WeldSetup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.UnsatisfiedResolutionException;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the CDI producer for {@link CdiFxWeaver}.
 * Uses {@link WeldInitiator} to explicitly declare all beans.
 */
@ExtendWith(WeldJunit5Extension.class)
class FxWeaverProducerTest {

    @WeldSetup
    WeldInitiator setup = WeldInitiator
            .from(FxWeaverProducer.class, CdiControllerFactory.class, Greeting.class, HelloController.class)
            .build();

    @Inject
    FxWeaver fxWeaver;

    @Inject
    CdiFxWeaver cdiFxWeaver;

    @Inject
    Instance<CdiFxWeaver> weavers;

    @Test
    void producesOneApplicationScopedWeaver() {
        assertNotNull(fxWeaver);
        assertInstanceOf(CdiFxWeaver.class, fxWeaver);
        assertFalse(weavers.isAmbiguous());
        assertTrue(weavers.isResolvable());
        assertSame(fxWeaver.getBean(Greeting.class), cdiFxWeaver.getBean(Greeting.class));
    }

    @Test
    void controllerIsCreatedByCdi() {
        HelloController first = fxWeaver.getBean(HelloController.class);
        HelloController second = fxWeaver.getBean(HelloController.class);

        assertEquals("hello", first.text());
        assertNotSame(first, second);
        assertSame(first.greeting(), second.greeting());
    }

    @Test
    void missingBeanIsUnsatisfied() {
        assertThrows(UnsatisfiedResolutionException.class, () -> fxWeaver.getBean(NotABean.class));
    }

    @Test
    void proxyConstructorIsNotAUsableWeaver() {
        CdiFxWeaver proxy = new CdiFxWeaver();
        assertThrows(IllegalStateException.class, () -> proxy.getBean(String.class));
    }

    @ApplicationScoped
    public static class Greeting {

        public String text() {
            return "hello";
        }
    }

    @Dependent
    public static class HelloController {

        private final Greeting greeting;

        @Inject
        public HelloController(Greeting greeting) {
            this.greeting = greeting;
        }

        public Greeting greeting() {
            return greeting;
        }

        public String text() {
            return greeting.text();
        }
    }

    public static class NotABean {
    }
}
