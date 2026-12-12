package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IndexedProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;

import dan200.computercraft.api.lua.LuaException;

class PropertyComposerTest {

    @Test
    void exposesSingleReadWriteAndReadOnlyFields() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new Adapter());
        Target target = new Target();

        assertTrue(has(composed, "getName"));
        assertTrue(has(composed, "setName"));
        assertTrue(has(composed, "getReadOnly"));
        assertFalse(has(composed, "setReadOnly"));

        assertEquals("alpha", call(composed, "getName", target));
        call(composed, "setName", target, "beta");
        assertEquals("beta", call(composed, "getName", target));
    }

    @Test
    void exposesAndMutatesIndexedListAndMapFields() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new Adapter());
        Target target = new Target();

        assertEquals("one", call(composed, "getEntries", target, 1));
        call(composed, "setEntries", target, 1, "changed");
        assertEquals("changed", target.entries.get(0));
        assertThrows(LuaException.class, () -> call(composed, "getEntries", target, 9));

        assertEquals(10, call(composed, "getLookup", target, "a"));
        call(composed, "setLookup", target, "a", 20);
        assertEquals(20, target.lookup.get("a"));
        assertEquals(null, call(composed, "getLookup", target, "missing"));
    }

    @Test
    void rejectsInvalidIndexesAndReadOnlyIndexedWrites() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new Adapter());
        Target target = new Target();

        assertThrows(LuaException.class, () -> call(composed, "getEntries", target, 0));
        assertThrows(LuaException.class, () -> call(composed, "setEntries", target, 1.5, "x"));
        assertFalse(has(composed, "setFixedValues"));
    }

    private static boolean has(ComposedAdapter composed, String name) {
        return composed.getMethods()
            .indexOf(name) >= 0;
    }

    private static Object call(ComposedAdapter composed, String name, Target target, Object... args) throws Exception {
        int index = composed.getMethods()
            .indexOf(name);
        Object[] result = composed.getMethods()
            .get(index)
            .invoke(new InvocationContext(null, null, target, 0), args);
        return result.length == 0 ? null : result[0];
    }

    public static final class Adapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "test_properties";
        }

        @Override
        public Class<?> getTargetClass() {
            return Target.class;
        }
    }

    public static final class Target {

        @Property
        private String name = "alpha";

        @Property(readOnly = true)
        private int readOnly = 42;

        @IndexedProperty
        private List<String> entries = new ArrayList<>(java.util.Arrays.asList("one", "two"));

        @IndexedProperty
        private Map<String, Integer> lookup = new LinkedHashMap<>();

        @IndexedProperty(readOnly = true)
        private List<String> fixedValues = new ArrayList<>();

        Target() {
            lookup.put("a", 10);
        }
    }
}
