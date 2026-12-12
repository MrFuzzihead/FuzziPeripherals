package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IndexedProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;
import com.mrfuzzihead.fuzziperipherals.api.architecture.IArchitecture;
import com.mrfuzzihead.fuzziperipherals.api.helpers.Index;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;

import dan200.computercraft.api.lua.ILuaObject;

class ScriptObjectWrapperTest {

    @Test
    void wrapsScriptObjectsWithMethodsAndProperties() throws Exception {
        Drawable drawable = new Drawable();
        ILuaObject wrapped = ScriptObjectWrapper.wrap(drawable);
        assertNotNull(wrapped);

        assertEquals("draw", wrapped.callMethod(null, method(wrapped, "getLabel"), new Object[0])[0]);
        int describe = method(wrapped, "describe");
        assertEquals("draw", wrapped.callMethod(null, describe, new Object[0])[0]);
        int alias = method(wrapped, "labelAlias");
        assertEquals("draw", wrapped.callMethod(null, alias, new Object[0])[0]);

        wrapped.callMethod(null, method(wrapped, "setLabel"), new Object[] { "changed" });
        assertEquals("changed", drawable.label);

        wrapped.callMethod(null, method(wrapped, "setEntries"), new Object[] { 1, "first" });
        assertEquals("first", drawable.entries.get(0));
        assertEquals("first", wrapped.callMethod(null, method(wrapped, "getEntries"), new Object[] { 1 })[0]);
        assertEquals(2, wrapped.callMethod(null, method(wrapped, "indexValue"), new Object[] { 2 })[0]);
    }

    @Test
    void outboundConversionWrapsAnnotatedObjects() {
        Object converted = LuaTypeConverter.toLua(new Drawable());
        assertTrue(converted instanceof ILuaObject);
    }

    @Test
    void normalObjectsAreNotWrapped() {
        assertEquals("value", LuaTypeConverter.toLua("value"));
    }

    private static int method(ILuaObject object, String name) {
        String[] names = object.getMethodNames();
        for (int i = 0; i < names.length; i++) {
            if (name.equals(names[i])) return i;
        }
        throw new AssertionError("Missing method " + name);
    }

    @ScriptObject
    public static final class Drawable {

        @Property
        private String label = "draw";

        @IndexedProperty
        private List<String> entries = new ArrayList<>();

        @ScriptCallable
        @Alias("labelAlias")
        public String describe() {
            return label;
        }

        @ScriptCallable
        public void setEntry(@Arg(name = "entry") String entry) {
            entries.add(entry);
        }

        @ScriptCallable
        public int indexValue(@Env("architecture") IArchitecture architecture, @Arg(name = "slot") Index slot) {
            return architecture.createIndex(slot.value)
                .intValue();
        }
    }
}
