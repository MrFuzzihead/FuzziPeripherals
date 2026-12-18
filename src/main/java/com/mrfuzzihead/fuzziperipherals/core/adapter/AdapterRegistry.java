package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.tileentity.TileEntity;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IAdapterWithConstraints;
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
        if (composed.getMethods()
            .size() == 0) {
            return;
        }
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
     * Build a peripheral for an arbitrary target object, or {@code null} when no adapter applies.
     *
     * <p>
     * Lua APIs use this to reuse an existing adapter's methods without owning a tile entity. The call is cheap but
     * still resolves the class-keyed adapter list, so construct the result once per API session.
     * </p>
     */
    public static IPeripheral peripheralFor(Object target, int side) {
        if (target == null) {
            return null;
        }
        List<ComposedAdapter> adapters = adaptersFor(target.getClass());
        if (adapters.isEmpty()) {
            return null;
        }
        return new AdapterPeripheral(adapters, target, side);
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

        IPeripheral main = new AdapterPeripheral(adapters, tile, side);
        List<IPeripheral> modules = new ArrayList<>(
            1 + main.getAdditionalTypes()
                .size());
        modules.add(main);
        // GenericCombinedPeripheral only copies getType() from each module (CC-UPSTREAM gap 11.1). Add a tiny
        // method-less module for each extra type so inventory + fluid + machine remains discoverable together.
        for (String type : main.getAdditionalTypes()) {
            if (!type.equals(main.getType())) {
                modules.add(new TypeOnlyPeripheral(type, tile));
            }
        }
        return modules;
    }

    /**
     * Resolve adapters for a target class, including adapters registered for a superclass or interface.
     *
     * <p>
     * Order is exact class first, then the superclass chain, then interfaces. That makes a class-specific machine
     * adapter the primary type while the generic inventory adapter still contributes its methods.
     * </p>
     */
    public static List<ComposedAdapter> adaptersFor(Class<?> targetClass) {
        if (AdapterBlacklist.isBlacklisted(targetClass)) {
            return Collections.emptyList();
        }
        List<ComposedAdapter> cached = RESOLUTION_CACHE.get(targetClass);
        if (cached != null) {
            return cached;
        }

        List<ComposedAdapter> resolved = new ArrayList<>();
        java.util.Set<String> seenSources = new java.util.HashSet<>();
        collectClass(targetClass, targetClass, resolved, seenSources);

        List<ComposedAdapter> immutable = Collections.unmodifiableList(resolved);
        RESOLUTION_CACHE.put(targetClass, immutable);
        return immutable;
    }

    private static void collectClass(Class<?> type, Class<?> requestedTarget, List<ComposedAdapter> result,
        java.util.Set<String> seenSources) {
        if (type == null || type == Object.class) {
            return;
        }
        addAll(BY_TARGET.get(type), requestedTarget, result, seenSources);
        collectClass(type.getSuperclass(), requestedTarget, result, seenSources);
        for (Class<?> iface : type.getInterfaces()) {
            collectInterface(iface, requestedTarget, result, seenSources);
        }
    }

    private static void collectInterface(Class<?> iface, Class<?> requestedTarget, List<ComposedAdapter> result,
        java.util.Set<String> seenSources) {
        if (iface == null) {
            return;
        }
        addAll(BY_TARGET.get(iface), requestedTarget, result, seenSources);
        for (Class<?> parent : iface.getInterfaces()) {
            collectInterface(parent, requestedTarget, result, seenSources);
        }
    }

    private static void addAll(List<ComposedAdapter> found, Class<?> requestedTarget, List<ComposedAdapter> result,
        java.util.Set<String> seenSources) {
        if (found == null) {
            return;
        }
        for (ComposedAdapter adapter : found) {
            if (!seenSources.add(adapter.getSourceId())) {
                continue;
            }
            if (adapter.getAdapter() instanceof IAdapterWithConstraints
                && !((IAdapterWithConstraints) adapter.getAdapter()).canApply(requestedTarget)) {
                continue;
            }
            result.add(adapter);
        }
    }

    public static Collection<IPeripheralAdapter> getRegisteredAdapters() {
        return Collections.unmodifiableCollection(BY_SOURCE.values());
    }

    public static boolean isRegistered(String sourceId) {
        return sourceId != null && BY_SOURCE.containsKey(sourceId);
    }

    /** Removes one adapter by source id and clears cached resolutions. Used by test/cleanup seams. */
    public static synchronized boolean unregister(String sourceId) {
        if (sourceId == null) {
            return false;
        }
        IPeripheralAdapter removed = BY_SOURCE.remove(sourceId);
        if (removed == null) {
            return false;
        }
        List<ComposedAdapter> adapters = BY_TARGET.get(removed.getTargetClass());
        if (adapters != null) {
            for (int i = adapters.size() - 1; i >= 0; i--) {
                if (sourceId.equals(
                    adapters.get(i)
                        .getSourceId())) {
                    adapters.remove(i);
                }
            }
            if (adapters.isEmpty()) {
                BY_TARGET.remove(removed.getTargetClass(), adapters);
            }
        }
        RESOLUTION_CACHE.clear();
        return true;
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

    /**
     * A module that contributes only a type, not methods. Used to work around CC's merge primitive reporting only
     * each module's primary type; an empty module adds no method names and therefore cannot collide.
     */
    private static final class TypeOnlyPeripheral
        implements IPeripheral, dan200.computercraft.api.peripheral.IPeripheralTargeted {

        private static final String[] NO_METHODS = new String[0];

        private final String type;
        private final Object target;

        private TypeOnlyPeripheral(String type, Object target) {
            this.type = type;
            this.target = target;
        }

        @Override
        public String getType() {
            return type;
        }

        @Override
        public String[] getMethodNames() {
            return NO_METHODS;
        }

        @Override
        public Object[] callMethod(dan200.computercraft.api.peripheral.IComputerAccess computer,
            dan200.computercraft.api.lua.ILuaContext context, int method, Object[] args) {
            return NO_METHODS;
        }

        @Override
        public void attach(dan200.computercraft.api.peripheral.IComputerAccess computer) {}

        @Override
        public void detach(dan200.computercraft.api.peripheral.IComputerAccess computer) {}

        @Override
        public boolean equals(IPeripheral other) {
            return other instanceof TypeOnlyPeripheral && ((TypeOnlyPeripheral) other).type.equals(type)
                && ((TypeOnlyPeripheral) other).target == target;
        }

        @Override
        public Object getTarget() {
            return target;
        }
    }

}
