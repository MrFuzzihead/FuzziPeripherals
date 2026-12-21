package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class NeuralModuleRegistryTest {

    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;

    @BeforeEach
    void setUp() {
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];
        NeuralModuleRegistry.reset();
    }

    @AfterEach
    void tearDown() {
        NeuralModuleRegistry.reset();
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void registerLookupUnregisterAndReset() {
        NeuralModuleDefinition first = definition("fuzziperipherals:test");
        NeuralModuleDefinition second = definition("other:module_2");
        NeuralModuleRegistry.register(first);
        NeuralModuleRegistry.register(second);

        assertEquals(2, NeuralModuleRegistry.size());
        assertEquals(first, NeuralModuleRegistry.get("fuzziperipherals:test"));
        assertEquals(second, NeuralModuleRegistry.get("other:module_2"));
        assertTrue(NeuralModuleRegistry.contains("other:module_2"));
        assertEquals(Arrays.asList("fuzziperipherals:test", "other:module_2"), NeuralModuleRegistry.registeredIds());
        assertNull(NeuralModuleRegistry.get("FUZZIPERIPHERALS:test"));
        assertFalse(NeuralModuleRegistry.contains("fuzziperipherals:TEST"));

        assertTrue(NeuralModuleRegistry.unregister("fuzziperipherals:test"));
        assertFalse(NeuralModuleRegistry.unregister("fuzziperipherals:test"));
        assertEquals(1, NeuralModuleRegistry.size());

        NeuralModuleRegistry.reset();
        assertEquals(0, NeuralModuleRegistry.size());
        assertNull(NeuralModuleRegistry.get("other:module_2"));
    }

    @Test
    void duplicateNullAndInvalidDefinitionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(null));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition(null)));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition("")));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition("neural_control")));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition("Bad:Module")));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition("a:b c")));
        assertThrows(IllegalArgumentException.class, () -> NeuralModuleRegistry.register(definition("a:b\n")));
        assertThrows(
            IllegalArgumentException.class,
            () -> NeuralModuleRegistry.register(definition("test:" + repeat('a', NeuralModuleId.MAX_LENGTH))));

        NeuralModuleRegistry.register(definition("fuzziperipherals:test"));
        assertThrows(
            IllegalArgumentException.class,
            () -> NeuralModuleRegistry.register(definition("fuzziperipherals:test")));
        assertEquals(1, NeuralModuleRegistry.size());
    }

    @Test
    void configAllowlistDenylistAndDenyPrecedenceUseExactIds() {
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:neural_control"));

        Config.neuralModuleAllowlist = new String[] { "fuzziperipherals:neural_control" };
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:neural_control"));
        assertFalse(NeuralModuleRegistry.isAllowed("fuzziperipherals:other"));
        assertFalse(NeuralModuleRegistry.isAllowed("FUZZIPERIPHERALS:kinetic"));

        Config.neuralModuleDenylist = new String[] { "fuzziperipherals:neural_control" };
        assertFalse(NeuralModuleRegistry.isAllowed("fuzziperipherals:neural_control"), "denylist wins over allowlist");

        Config.neuralModuleAllowlist = new String[0];
        assertFalse(NeuralModuleRegistry.isAllowed("fuzziperipherals:neural_control"));
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:other"));

        Config.neuralModuleAllowlist = new String[] { null, "  ", " fuzziperipherals:other " };
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:other"));
        assertFalse(NeuralModuleRegistry.isAllowed("fuzziperipherals:neural_control"));

        Config.neuralModuleDenylist = new String[] { null, "   ", "stale invalid id", "fuzziperipherals:other" };
        assertFalse(NeuralModuleRegistry.isAllowed("fuzziperipherals:other"));
        assertFalse(NeuralModuleRegistry.isAllowed(null));
        assertFalse(NeuralModuleRegistry.isAllowed("not namespaced"));
    }

    @Test
    void nullConfigArraysAreTreatedAsAllowingAll() {
        Config.neuralModuleAllowlist = null;
        Config.neuralModuleDenylist = null;
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:test"));
        Config.neuralModuleAllowlist = Collections.emptyList()
            .toArray(new String[0]);
        assertTrue(NeuralModuleRegistry.isAllowed("fuzziperipherals:test"));
    }

    private static NeuralModuleDefinition definition(String id) {
        return new NeuralModuleDefinition() {

            @Override
            public String getId() {
                return id;
            }

            @Override
            public Object createTarget(NeuralModuleContext context) {
                return new Object();
            }
        };
    }

    private static String repeat(char c, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(c);
        }
        return builder.toString();
    }
}
