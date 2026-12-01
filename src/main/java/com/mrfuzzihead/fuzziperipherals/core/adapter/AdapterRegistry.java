package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.tileentity.TileEntity;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;

import dan200.computercraft.api.peripheral.IPeripheral;

/**
 * Class-keyed adapter registry.
 *
 * <p>
 * Registration happens during {@code preInit}; lookup happens on every peripheral resolution, which is once per
 * side per neighbour change. The hot path is therefore a {@link ConcurrentHashMap} hit: exact class first, then a
 * cached superclass/interface resolution. It never scans the adapter list.
 * </p>
 */
public final class AdapterRegistry {

    private static final Map<Class<?>, List<ComposedAdapter>> BY_TARGET = new ConcurrentHashMap<>();
    private static final Map<String, IPeripheralAdapter> BY_SOURCE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, List<ComposedAdapter>> RESOLUTION_CACHE = new ConcurrentHashMap<>();

    private AdapterRegistry() {}

    /**
     * Register an adapter. The source id must be unique and the adapter must expose at least one callable method.
     *
     * @throws AdapterCompositionException on a duplicate source id or an invalid adapter
     */
    public static synchronized void register(IPeripheralAdapter adapter) {
        if (adapter == null) {
            throw new AdapterCompositionException("Cannot register a null adapter");
        }

        // Compose first: a malformed adapter must not reserve a source id that a later, valid one cannot use.
        ComposedAdapter composed = MethodComposer.compose(adapter);
        String sourceId = adapter.getSourceId();
        IPeripheralAdapter previous = BY_SOURCE.putIfAbsent(sourceId, adapter);
        if (previous != null) {
            throw new AdapterCompositionException(
                "Duplicate adapter source id '" + sourceId
                    + "' ("
                    + previous.getClass()
                        .getName()
                    + " and "
                    + adapter.getClass()
                        .getName()
                    + ")");
        }

        BY_TARGET.computeIfAbsent(adapter.getTargetClass(), key -> new java.util.concurrent.CopyOnWriteArrayList<>())
            .add(composed);
        RESOLUTION_CACHE.clear();
    }

    /**
     * @return one module for this tile, or an empty list when no adapter matches
     */
    public static List<IPeripheral> modulesFor(TileEntity tile, int side) {
        if (tile == null) {
            return Collections.emptyList();
        }
        List<ComposedAdapter> adapters = adaptersFor(tile.getClass());
        if (adapters.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.<IPeripheral>singletonList(new AdapterPeripheral(adapters, tile, side));
    }

    /**
     * Resolve adapters for a target class, including adapters registered for a superclass or interface.
     */
    public static List<ComposedAdapter> adaptersFor(Class<?> targetClass) {
        List<ComposedAdapter> exact = BY_TARGET.get(targetClass);
        if (exact != null) {
            return exact;
        }

        List<ComposedAdapter> cached = RESOLUTION_CACHE.get(targetClass);
        if (cached != null) {
            return cached;
        }

        List<ComposedAdapter> resolved = new ArrayList<>();
        Class<?> current = targetClass.getSuperclass();
        while (current != null && resolved.isEmpty()) {
            List<ComposedAdapter> found = BY_TARGET.get(current);
            if (found != null) {
                resolved.addAll(found);
            }
            current = current.getSuperclass();
        }
        if (resolved.isEmpty()) {
            collectInterfaces(targetClass, resolved);
        }

        List<ComposedAdapter> immutable = Collections.unmodifiableList(resolved);
        RESOLUTION_CACHE.put(targetClass, immutable);
        return immutable;
    }

    private static void collectInterfaces(Class<?> type, List<ComposedAdapter> result) {
        if (type == null) {
            return;
        }
        for (Class<?> iface : type.getInterfaces()) {
            List<ComposedAdapter> found = BY_TARGET.get(iface);
            if (found != null) {
                result.addAll(found);
            }
            if (result.isEmpty()) {
                collectInterfaces(iface, result);
            }
        }
        if (result.isEmpty()) {
            collectInterfaces(type.getSuperclass(), result);
        }
    }

    public static Collection<IPeripheralAdapter> getRegisteredAdapters() {
        return Collections.unmodifiableCollection(BY_SOURCE.values());
    }

    public static String getAdapterSource(Object target) {
        if (target == null) {
            return null;
        }
        List<ComposedAdapter> adapters = adaptersFor(target.getClass());
        if (adapters.isEmpty()) {
            return null;
        }
        List<String> sources = new ArrayList<>();
        for (ComposedAdapter adapter : adapters) {
            sources.add(adapter.getSourceId());
        }
        return String.join(", ", sources);
    }

    public static Set<Class<?>> getTargetClasses() {
        return Collections.unmodifiableSet(BY_TARGET.keySet());
    }

    /** Test hook: forget every adapter and cached resolution. */
    public static synchronized void clear() {
        BY_TARGET.clear();
        BY_SOURCE.clear();
        RESOLUTION_CACHE.clear();
    }
}
