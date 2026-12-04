package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentSkipListMap;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheralDecorator;

/**
 * The single ComputerCraft compatibility probe.
 *
 * <p>
 * ComputerCraft-Legacy 3.4.0 publishes the decorator API; stock 3.3.1 does not. The mod declares a hard
 * {@code [3.4.0,)} dependency, so a 3.3.1 install fails at load time rather than quietly losing the decorator. The
 * probe remains because a runtime may be repackaged, and because the <em>only</em> reflection the Phase 1 code needs
 * belongs here, at the boundary.
 * </p>
 */
public final class CcCompat {

    private static Boolean decoratorApi;

    private CcCompat() {}

    public static synchronized boolean hasDecoratorApi() {
        if (decoratorApi == null) {
            decoratorApi = probe("registerPeripheralDecorator", IPeripheralDecorator.class);
        }
        return decoratorApi;
    }

    /** Registers the decorator through the public API when it exists. */
    public static void registerDecorator(IPeripheralDecorator decorator) {
        if (!hasDecoratorApi()) {
            FuzziPeripherals.LOG.warn(
                "ComputerCraft has no peripheral decorator API; only the pre-init provider path is active. "
                    + "Upgrade ComputerCraft-Legacy to 3.4.0 or newer.");
            return;
        }
        try {
            ComputerCraftAPI.registerPeripheralDecorator(decorator);
        } catch (LinkageError e) {
            decoratorApi = Boolean.FALSE;
            FuzziPeripherals.LOG.warn("Peripheral decorator API vanished at call time; provider path only", e);
        }
    }

    private static boolean probe(String name, Class<?>... parameters) {
        try {
            Method method = ComputerCraftAPI.class.getMethod(name, parameters);
            return method != null;
        } catch (NoSuchMethodException e) {
            return false;
        } catch (LinkageError e) {
            return false;
        }
    }

    /**
     * CC 3.4.0 iterates the live values view of a {@link java.util.HashMap} in
     * {@code ServerComputerRegistry.update()}. A wired-modem/computer attach can add or remove a registry entry
     * from another thread while that tick is running, producing a {@link java.util.ConcurrentModificationException}
     * during world load. Replace only the backing map with a concurrent ordered map; the registry API and timeout
     * iteration semantics stay the same, and its iterator supports {@code remove()}.
     *
     * <p>
     * This is a narrow compatibility workaround for a CC-owned race. Remove it when ComputerCraft fixes the
     * registry itself.
     * </p>
     */
    public static void hardenComputerRegistry() {
        try {
            Class<?> registryClass = Class.forName("dan200.computercraft.shared.computer.core.ComputerRegistry");
            Field computers = registryClass.getDeclaredField("m_computers");
            computers.setAccessible(true);
            Object current = computers.get(ComputerCraft.serverComputerRegistry);
            if (current instanceof ConcurrentSkipListMap) {
                return;
            }
            computers.set(ComputerCraft.serverComputerRegistry, new ConcurrentSkipListMap<Integer, Object>());
            FuzziPeripherals.LOG.info("Hardened the ComputerCraft server computer registry against tick/attach races");
        } catch (Throwable t) {
            FuzziPeripherals.LOG.warn("Could not harden the ComputerCraft server computer registry", t);
        }
    }

}
