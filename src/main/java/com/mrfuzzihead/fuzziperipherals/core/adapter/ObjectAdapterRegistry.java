package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IObjectAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IObjectAdapterRegistry;

/** Registry for adapters that expose Lua-visible objects. */
public final class ObjectAdapterRegistry implements IObjectAdapterRegistry {

    private static final Map<Class<?>, IObjectAdapter> ADAPTERS = new ConcurrentHashMap<>();

    @Override
    public boolean register(IObjectAdapter adapter) {
        if (adapter == null) {
            throw new IllegalArgumentException("Cannot register a null object adapter");
        }
        Class<?> target = adapter.getTargetClass();
        if (target == null || target == Object.class) {
            throw new IllegalArgumentException("Object adapter target must be a concrete class");
        }
        IObjectAdapter previous = ADAPTERS.putIfAbsent(target, adapter);
        if (previous != null) {
            throw new IllegalStateException(
                "Object adapter already registered for " + target.getName() + ": " + previous.getSourceId());
        }
        return true;
    }

    @Override
    @Deprecated
    public void registerInline(Class<?> cls) {
        // Inline adapters are not supported by the source-compatible API.
    }

    public IObjectAdapter get(Class<?> target) {
        if (target == null) {
            return null;
        }
        Class<?> current = target;
        while (current != null) {
            IObjectAdapter adapter = ADAPTERS.get(current);
            if (adapter != null) {
                return adapter;
            }
            current = current.getSuperclass();
        }
        return null;
    }

    /** Test hook. */
    public static void clear() {
        ADAPTERS.clear();
    }
}
