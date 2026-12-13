package io.github.fludakit.fx;

import net.rgielen.fxweaver.core.FxWeaver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FxWeaversTest {

    @Test
    void createUsesTheControllerFactory() {
        Object bean = new Object();
        FxWeaver fxWeaver = FxWeavers.create(type -> bean);

        assertSame(bean, fxWeaver.getBean(Object.class));
    }

    @Test
    void createRejectsANullFactory() {
        assertThrows(NullPointerException.class, () -> FxWeavers.create(null));
    }

    @Test
    void closeHookDoesNotThrow() {
        assertEquals("ok", FxWeavers.create(type -> "ok").getBean(String.class));
        FxWeavers.NO_OP_CLOSE.run();
    }
}
