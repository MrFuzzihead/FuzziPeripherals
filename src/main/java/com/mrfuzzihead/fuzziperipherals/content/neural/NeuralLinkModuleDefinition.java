package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

/**
 * Physical, config-gated Neural Link module definition. It requires an installed stored module entry whose stack is
 * the Neural Link Module item and activates on an active player or mob host while all neural gates are enabled.
 */
public final class NeuralLinkModuleDefinition implements NeuralModuleDefinition {

    public static final String ID = NeuralModuleItems.NEURAL_LINK_MODULE_ID;

    /** Registers the neural link module definition and its fixed-method adapter idempotently. */
    public static synchronized void register() {
        if (!NeuralModuleRegistry.contains(ID)) {
            NeuralModuleRegistry.register(new NeuralLinkModuleDefinition());
        }
        if (!AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID)) {
            AdapterRegistry.register(new NeuralLinkModuleAdapter());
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
        if (!Config.coreEnabled || !Config.adaptersEnabled || !Config.neuralEnabled || !Config.neuralLinkEnabled) {
            return false;
        }
        if (context == null || !context.isActive()) {
            return false;
        }
        NeuralHost host = context.getHost();
        if (host instanceof PlayerNeuralHost) {
            if (!((PlayerNeuralHost) host).isActive()) {
                return false;
            }
        } else if (host instanceof MobNeuralHost) {
            MobNeuralHost mobHost = (MobNeuralHost) host;
            if (!mobHost.isActive()) {
                return false;
            }
            Entity entity = mobHost.getEntity();
            if (entity == null || entity.isDead || entity.worldObj == null || entity.worldObj != context.getWorld()) {
                return false;
            }
            if (mobHost.getOwnerUuid() == null || !mobHost.getOwnerUuid()
                .toString()
                .equals(context.getOwnerId())) {
                return false;
            }
        } else {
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
        return new NeuralLinkModuleTarget(context);
    }
}
