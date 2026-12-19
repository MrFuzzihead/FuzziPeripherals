package com.mrfuzzihead.fuzziperipherals.content.neural;

/**
 * A registered neural module type. Definitions supply a stable namespaced ID, an optional support check and create
 * the target object whose adapter-backed methods become the typed module Lua object.
 *
 * <p>
 * Internal K0 seam for the neural module runtime; not a stable addon API.
 * </p>
 */
public interface NeuralModuleDefinition {

    /** Exact stable namespaced module ID, validated by {@link NeuralModuleRegistry#register}. */
    String getId();

    /**
     * Whether this definition is a built-in config-gated module that does not require an installation slot in item
     * NBT. Built-in modules are activated while enabled, allowed and supported without rewriting item NBT.
     */
    default boolean isBuiltIn() {
        return false;
    }

    /** Optional host/config/state support check before activation. */
    default boolean isSupported(NeuralModuleContext context) {
        return true;
    }

    /**
     * Creates the target object for one activation. Methods become visible only through adapters registered for the
     * target's class in {@code AdapterRegistry}.
     */
    Object createTarget(NeuralModuleContext context);
}
