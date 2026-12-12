package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.CallbackProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IIndexedPropertyCallback;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPropertyCallback;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IndexedProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.property.IIndexedPropertyListener;
import com.mrfuzzihead.fuzziperipherals.api.property.ISinglePropertyListener;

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
        assertTrue(target.singleGets > 0);
        assertTrue(target.singleSets > 0);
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
        assertEquals("one", call(composed, "getEntries", target, 1));
        assertTrue(target.indexedGets > 0);
    }

    @Test
    void exposesCallbackProperties() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new CallbackAdapter());
        CallbackTarget target = new CallbackTarget();

        assertEquals("callback-value", call(composed, "getValue", target));
        call(composed, "setValue", target, "changed");
        assertEquals("changed", target.value);
    }

    private static boolean has(ComposedAdapter composed, String name) {
        return composed.getMethods()
            .indexOf(name) >= 0;
    }

    private static Object call(ComposedAdapter composed, String name, Object target, Object... args) throws Exception {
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

    public static final class CallbackAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "test_callback_properties";
        }

        @Override
        public Class<?> getTargetClass() {
            return CallbackTarget.class;
        }
    }

    public static final class CallbackTarget implements IPropertyCallback, IIndexedPropertyCallback {

        @CallbackProperty
        private String value = "callback-value";

        @CallbackProperty
        private int values = 42;

        @Override
        public void setField(Field field, Object value) {
            if ("value".equals(field.getName())) {
                this.value = (String) value;
            } else {
                this.values = (Integer) value;
            }
        }

        @Override
        public Object getField(Field field) {
            return "value".equals(field.getName()) ? value : values;
        }

        @Override
        public void setField(Field field, Object index, Object value) {
            setField(field, value);
        }

        @Override
        public Object getField(Field field, Object index) {
            return getField(field);
        }
    }

    public static final class Target implements ISinglePropertyListener, IIndexedPropertyListener {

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

        private int singleGets;
        private int singleSets;
        private int indexedGets;

        Target() {
            lookup.put("a", 10);
        }

        @Override
        public void onPropertySet(Field field, Object value) {
            singleSets++;
        }

        @Override
        public void onPropertyGet(Field field) {
            singleGets++;
        }

        @Override
        public void onPropertySet(Field field, Object key, Object value) {
            indexedGets++;
        }

        @Override
        public void onPropertyGet(Field field, Object key) {
            indexedGets++;
        }
    }
}
