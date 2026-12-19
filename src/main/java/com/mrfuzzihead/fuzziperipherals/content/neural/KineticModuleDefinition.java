package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

/**
 * Physical, config-gated kinetic neural module definition. It requires an installed stored module entry whose stack is
 * the Kinetic Augment item and activates only while {@link Config#neuralKineticEnabled} is true on an active player or
 * mob host.
 */
public final class KineticModuleDefinition implements NeuralModuleDefinition {

    public static final String ID = NeuralModuleItems.KINETIC_MODULE_ID;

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
        return false;
    }

    @Override
    public boolean isSupported(NeuralModuleContext context) {
        if (!Config.neuralKineticEnabled || context == null || !context.isActive()) {
            return false;
        }
        NeuralHost host = context.getHost();
        if (host instanceof PlayerNeuralHost) {
            if (!((PlayerNeuralHost) host).isActive()) {
                return false;
            }
        } else if (host instanceof MobNeuralHost) {
            if (!((MobNeuralHost) host).isActive()) {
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
        if (host instanceof MobNeuralHost) {
            MobNeuralHost mobHost = (MobNeuralHost) host;
            Entity entity = mobHost.getEntity();
            if (entity == null || entity.isDead || entity.worldObj == null || entity.worldObj != context.getWorld()) {
                return false;
            }
            if (mobHost.getOwnerUuid() == null || !mobHost.getOwnerUuid()
                .toString()
                .equals(context.getOwnerId())) {
                return false;
            }
        }
        ItemStack moduleStack = context.getModuleStack();
        return NeuralModuleItems.matchesModule(moduleStack, ID);
    }

    @Override
    public Object createTarget(NeuralModuleContext context) {
        return new KineticModuleTarget(context);
    }
}
