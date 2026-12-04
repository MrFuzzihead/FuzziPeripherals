package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.lang.reflect.Method;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheralDecorator;

/**
 * The single ComputerCraft compatibility probe.
 *
 * <p>
 * ComputerCraft-Legacy 3.5.0 publishes the decorator API and the fixes this add-on relies on. The mod declares a hard
 * {@code [3.5.0,)} dependency, so an older install fails at load time rather than quietly losing the decorator. The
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
                    + "Upgrade ComputerCraft-Legacy to 3.5.0 or newer.");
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
}
