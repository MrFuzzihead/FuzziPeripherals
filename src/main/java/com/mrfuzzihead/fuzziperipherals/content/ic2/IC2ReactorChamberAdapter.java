package com.mrfuzzihead.fuzziperipherals.content.ic2;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorChamber;

/** Reactor-chamber view; delegates the state to the connected reactor. */
@Asynchronous
@PeripheralTypeId("reactor")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2ReactorChamberAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IReactorChamber.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_reactor_chamber";
    }

    @ScriptCallable(
        name = "isValid",
        description = "Whether this chamber is connected to a reactor.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isValid(IReactorChamber chamber) {
        return chamber.getReactor() != null;
    }

    @ScriptCallable(name = "getHeat", description = "Current reactor heat.", returnTypes = { ReturnType.NUMBER })
    public int getHeat(IReactorChamber chamber) {
        IReactor reactor = chamber.getReactor();
        return reactor == null ? 0 : reactor.getHeat();
    }

    @ScriptCallable(name = "getMaxHeat", description = "Maximum reactor heat.", returnTypes = { ReturnType.NUMBER })
    public int getMaxHeat(IReactorChamber chamber) {
        IReactor reactor = chamber.getReactor();
        return reactor == null ? 0 : reactor.getMaxHeat();
    }

    @ScriptCallable(
        name = "getEUOutput",
        description = "Current reactor EU output.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUOutput(IReactorChamber chamber) {
        IReactor reactor = chamber.getReactor();
        return reactor == null ? 0.0D : reactor.getReactorEUEnergyOutput();
    }

    @ScriptCallable(
        name = "isActive",
        description = "Whether the connected reactor is producing energy.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isActive(IReactorChamber chamber) {
        IReactor reactor = chamber.getReactor();
        return reactor != null && reactor.getReactorEUEnergyOutput() > 0.0D;
    }
}
