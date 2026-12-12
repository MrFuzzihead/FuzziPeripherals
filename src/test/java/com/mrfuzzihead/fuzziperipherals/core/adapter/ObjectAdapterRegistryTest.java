package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IObjectAdapter;

class ObjectAdapterRegistryTest {

    @AfterEach
    void clear() {
        ObjectAdapterRegistry.clear();
    }

    @Test
    void registersAndResolvesObjectAdaptersBySuperclass() {
        ObjectAdapterRegistry registry = new ObjectAdapterRegistry();
        IObjectAdapter adapter = new TestObjectAdapter();
        registry.register(adapter);

        assertEquals(adapter, registry.get(Child.class));
        assertNull(registry.get(String.class));
    }

    @Test
    void rejectsDuplicateAndObjectAdapters() {
        ObjectAdapterRegistry registry = new ObjectAdapterRegistry();
        registry.register(new TestObjectAdapter());
        assertThrows(IllegalStateException.class, () -> registry.register(new TestObjectAdapter()));
        assertThrows(IllegalArgumentException.class, () -> registry.register(new IObjectAdapter() {

            @Override
            public String getSourceId() {
                return "object";
            }

            @Override
            public Class<?> getTargetClass() {
                return Object.class;
            }
        }));
    }

    private static class Parent {
    }

    private static final class Child extends Parent {
    }

    private static final class TestObjectAdapter implements IObjectAdapter {

        @Override
        public String getSourceId() {
            return "test_object";
        }

        @Override
        public Class<?> getTargetClass() {
            return Parent.class;
        }
    }
}
