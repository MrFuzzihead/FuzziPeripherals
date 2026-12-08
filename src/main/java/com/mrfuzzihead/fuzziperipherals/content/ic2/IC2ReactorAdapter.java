package com.mrfuzzihead.fuzziperipherals.content.ic2;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.reactor.IReactor;

/** Read-only reactor state exposed by IC2 reactor blocks. */
@Asynchronous
@PeripheralTypeId("reactor")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2ReactorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IReactor.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_reactor";
    }

    @ScriptCallable(name = "getHeat", description = "Current reactor heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(IReactor reactor) {
        return reactor.getHeat();
    }

    @ScriptCallable(name = "getMaxHeat", description = "Maximum reactor heat.", returnTypes = { ReturnType.NUMBER })
    public int getMaxHeat(IReactor reactor) {
        return reactor.getMaxHeat();
    }

    @ScriptCallable(
        name = "getEUOutput",
        description = "Current reactor EU output.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUOutput(IReactor reactor) {
        return reactor.getReactorEUEnergyOutput();
    }

    @ScriptCallable(
        name = "isActive",
        description = "Whether the reactor is currently producing energy.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isActive(IReactor reactor) {
        return reactor.getReactorEUEnergyOutput() > 0.0D;
    }

    @ScriptCallable(
        name = "getHeatEffectModifier",
        description = "Current reactor heat-effect multiplier.",
        returnTypes = { ReturnType.NUMBER })
    public float getHeatEffectModifier(IReactor reactor) {
        return reactor.getHeatEffectModifier();
    }

    @ScriptCallable(
        name = "isFluidCooled",
        description = "Whether this reactor uses fluid cooling.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isFluidCooled(IReactor reactor) {
        return reactor.isFluidCooled();
    }

    @ScriptCallable(
        name = "getTickRate",
        description = "Reactor update tick rate.",
        returnTypes = { ReturnType.NUMBER })
    public int getTickRate(IReactor reactor) {
        return reactor.getTickRate();
    }
}
