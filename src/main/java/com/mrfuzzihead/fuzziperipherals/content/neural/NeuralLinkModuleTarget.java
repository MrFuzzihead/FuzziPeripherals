package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.nbt.NBTTagCompound;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * Host-neutral Neural Link module target. Reads controller links and endpoint authorization live from the active
 * module data through the schema-1 storage parser; no session-service calls are made here.
 */
public final class NeuralLinkModuleTarget implements NeuralModuleLifecycle {

    private NeuralModuleContext context;

    NeuralLinkModuleTarget(NeuralModuleContext context) {
        this.context = context;
    }

    @Override
    public synchronized void onActivate(NeuralModuleContext activationContext) {
        this.context = activationContext != null && activationContext.isActive() ? activationContext : null;
    }

    @Override
    public synchronized void onInvalidate(NeuralModuleContext invalidationContext,
        NeuralModuleInvalidationReason reason) {
        this.context = null;
    }

    public synchronized String getRole() throws LuaException {
        NeuralHost host = requireActiveHost();
        if (host instanceof PlayerNeuralHost) {
            return "controller";
        }
        if (host instanceof MobNeuralHost) {
            return "endpoint";
        }
        throw new LuaException("Neural Link module requires a player or mob host");
    }

    public synchronized int getLinkCount() throws LuaException {
        NeuralHost host = requireActiveHost();
        NBTTagCompound data = context.getData();
        if (host instanceof PlayerNeuralHost) {
            return NeuralLinkStorage.readLinks(data)
                .size();
        }
        if (host instanceof MobNeuralHost) {
            return NeuralLinkStorage.readEndpoint(data) == null ? 0 : 1;
        }
        throw new LuaException("Neural Link module requires a player or mob host");
    }

    private NeuralHost requireActiveHost() throws LuaException {
        NeuralModuleContext current = context;
        if (current == null || !current.isActive()) {
            throw new LuaException("Neural Link module is no longer active");
        }
        if (!Config.coreEnabled || !Config.adaptersEnabled || !Config.neuralEnabled || !Config.neuralLinkEnabled) {
            throw new LuaException("Neural Link module is disabled in server configuration");
        }
        if (!NeuralModuleItems.matchesModule(current.getModuleStack(), NeuralLinkModuleDefinition.ID)) {
            throw new LuaException("Neural Link module item is missing or invalid");
        }
        NeuralHost host = current.getHost();
        if (!(host instanceof PlayerNeuralHost) && !(host instanceof MobNeuralHost)) {
            throw new LuaException("Neural Link module requires a player or mob host");
        }
        return host;
    }
}
