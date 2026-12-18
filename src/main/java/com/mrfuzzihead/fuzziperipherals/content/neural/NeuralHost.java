package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Host abstraction for the item-hosted neural interface. N1 defines the contract and registry shell; v1 runtime
 * lifecycle is player-only and implemented in N2. Keep this interface independent of {@code EntityPlayer} so future
 * mob hosts can implement it without Baubles assumptions.
 */
public interface NeuralHost {

    int getComputerId();

    String getHostId();

    /** Friendly owner display name, with a stable id fallback when no name is available. */
    String getOwner();

    /** Stable owner UUID string used for identity and authorization. */
    String getOwnerId();

    String getLabel();

    String setLabel(String label);

    boolean isWorn();

    boolean isBoundToGlasses();

    String getBoundGlassesTerminal();

    Map<String, Object> getCapabilities();

    /** Stable IDs of currently installed, enabled and supported modules in deterministic slot order. */
    default List<String> listModules() {
        return Collections.emptyList();
    }

    /** Whether the exact module ID is installed, enabled and supported for this host. */
    default boolean hasModule(String moduleId) {
        return false;
    }

    /** Returns the typed module Lua handle, or null when absent/disabled/unsupported. */
    default ILuaObject getModule(String moduleId, IComputerAccess computer) {
        return null;
    }

    /** Convenience overload for direct callers without an attached computer context. */
    default ILuaObject getModule(String moduleId) {
        return getModule(moduleId, null);
    }
}
