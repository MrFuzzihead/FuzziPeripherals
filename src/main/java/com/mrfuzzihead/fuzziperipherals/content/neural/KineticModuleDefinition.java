package com.mrfuzzihead.fuzziperipherals.content.neural;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

/**
 * Built-in config-gated player-host kinetic neural module definition. It has a stable module ID, requires no item NBT
 * installation slot, and activates only while {@link Config#neuralKineticEnabled} is true on an active player host.
 */
public final class KineticModuleDefinition implements NeuralModuleDefinition {

    public static final String ID = "fuzziperipherals:kinetic";

    /**
     * Registers the kinetic module definition and its adapter idempotently. Safe to call more than once; existing
     * registration is left untouched.
     */
    public static synchronized void register() {
        if (!NeuralModuleRegistry.contains(ID)) {
            NeuralModuleRegistry.register(new KineticModuleDefinition());
        }
        if (!AdapterRegistry.isRegistered(KineticModuleAdapter.SOURCE_ID)) {
            AdapterRegistry.register(new KineticModuleAdapter());
        }
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean isBuiltIn() {
        return true;
    }

    @Override
    public boolean isSupported(NeuralModuleContext context) {
        return Config.neuralKineticEnabled && context != null
            && context.isActive()
            && context.getHost() instanceof PlayerNeuralHost
            && context.getOwnerId() != null
            && context.getWorld() != null
            && context.getComputer() != null
            && context.getComputer()
                .getID() > 0;
    }

    @Override
    public Object createTarget(NeuralModuleContext context) {
        return new KineticModuleTarget(context);
    }
}
