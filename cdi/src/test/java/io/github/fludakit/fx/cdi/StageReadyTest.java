package io.github.fludakit.fx.cdi;

import org.jboss.weld.junit5.WeldInitiator;
import org.jboss.weld.junit5.WeldJunit5Extension;
import org.jboss.weld.junit5.WeldSetup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests {@link StageReady} as a CDI event qualifier.
 * Uses {@link WeldInitiator} to explicitly declare all beans.
 */
@ExtendWith(WeldJunit5Extension.class)
class StageReadyTest {

    @WeldSetup
    WeldInitiator setup = WeldInitiator.from(ReadyObserver.class).build();

    @Inject
    Event<String> events;

    @Inject
    ReadyObserver observer;

    @BeforeEach
    void reset() {
        observer.clear();
    }

    @Test
    void qualifiedEventReachesTheObserver() {
        events.select(StageReady.Literal.INSTANCE).fire("ready");

        assertEquals("ready", observer.value());
    }

    @Test
    void plainEventDoesNotReachTheQualifiedObserver() {
        events.fire("ignored");

        assertNull(observer.value());
    }

    @ApplicationScoped
    public static class ReadyObserver {

        private String value;

        public void onReady(@Observes @StageReady String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }

        public void clear() {
            value = null;
        }
    }
}
