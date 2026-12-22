package com.mrfuzzihead.fuzziperipherals.content.neural;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/** Fixed-method Lua surface for the physical Neural Link module. */
@PeripheralTypeId("neural_link")
@FeatureGroup("fuzziperipherals-neural")
public final class NeuralLinkModuleAdapter implements IPeripheralAdapter {

    public static final String SOURCE_ID = "fuzziperipherals_neural_link";

    @Override
    public Class<?> getTargetClass() {
        return NeuralLinkModuleTarget.class;
    }

    @Override
    public String getSourceId() {
        return SOURCE_ID;
    }

    @ScriptCallable(
        name = "getRole",
        description = "Return this Neural Link module's role: controller on a player host or endpoint on a mob host.",
        returnTypes = { ReturnType.STRING })
    public String getRole(NeuralLinkModuleTarget target) throws LuaException {
        return target.getRole();
    }

    @ScriptCallable(
        name = "getLinkCount",
        description = "Return the stored link count: controller links, or 1 when this mob host is an endpoint.",
        returnTypes = { ReturnType.NUMBER })
    public int getLinkCount(NeuralLinkModuleTarget target) throws LuaException {
        return target.getLinkCount();
    }
}
