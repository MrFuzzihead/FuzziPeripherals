package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

/**
 * Physical player-host Peripheral Bay neural module definition. Requires an installed stored module entry whose stack
 * is the Peripheral Bay item and that carries a structurally valid bounded hardware payload.
 */
public final class PeripheralBayModuleDefinition implements NeuralModuleDefinition {

    public static final String ID = NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID;

    /** Registers the peripheral bay definition and its fixed-method adapter idempotently. */
    public static synchronized void register() {
        if (!NeuralModuleRegistry.contains(ID)) {
            NeuralModuleRegistry.register(new PeripheralBayModuleDefinition());
        }
        if (!AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID)) {
            AdapterRegistry.register(new PeripheralBayAdapter());
        }
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean isBuiltIn() {
        return false;
    }

    @Override
    public boolean isSupported(NeuralModuleContext context) {
        if (!Config.coreEnabled || !Config.adaptersEnabled || !Config.neuralEnabled) {
            return false;
        }
        if (context == null || !context.isActive()) {
            return false;
        }
        if (!(context.getHost() instanceof PlayerNeuralHost) && !(context.getHost() instanceof MobNeuralHost)) {
            return false;
        }
        if (context.getOwnerId() == null || context.getWorld() == null
            || context.getComputer() == null
            || context.getComputer()
                .getID() <= 0) {
            return false;
        }
        ItemStack moduleStack = context.getModuleStack();
        return NeuralModuleItems.matchesModule(moduleStack, ID);
    }

    @Override
    public Object createTarget(NeuralModuleContext context) {
        return new PeripheralBayTarget(context);
    }
}
