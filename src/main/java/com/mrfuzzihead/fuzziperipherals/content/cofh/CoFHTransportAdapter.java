package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.transport.IEnderAttuned;
import cofh.api.transport.IEnderEnergyHandler;
import cofh.api.transport.IEnderFluidHandler;
import cofh.api.transport.IEnderItemHandler;

/** Read-only ender transport frequency and capability state. */
@Asynchronous
@PeripheralTypeId("cofh_ender")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHTransportAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnderAttuned.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_transport";
    }

    @ScriptCallable(name = "getChannelName", description = "Ender channel name.", returnTypes = { ReturnType.STRING })
    public String getChannelName(IEnderAttuned attuned) {
        return attuned.getChannelString() == null ? "" : attuned.getChannelString();
    }

    @ScriptCallable(name = "getFrequency", description = "Ender frequency.", returnTypes = { ReturnType.NUMBER })
    public int getFrequency(IEnderAttuned attuned) {
        return attuned.getFrequency();
    }

    @ScriptCallable(
        name = "canSendItems",
        description = "Whether this ender endpoint can send items.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSendItems(IEnderAttuned attuned) {
        return attuned instanceof IEnderItemHandler && ((IEnderItemHandler) attuned).canSendItems();
    }

    @ScriptCallable(
        name = "canReceiveItems",
        description = "Whether this ender endpoint can receive items.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canReceiveItems(IEnderAttuned attuned) {
        return attuned instanceof IEnderItemHandler && ((IEnderItemHandler) attuned).canReceiveItems();
    }

    @ScriptCallable(
        name = "canSendFluid",
        description = "Whether this ender endpoint can send fluid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSendFluid(IEnderAttuned attuned) {
        return attuned instanceof IEnderFluidHandler && ((IEnderFluidHandler) attuned).canSendFluid();
    }

    @ScriptCallable(
        name = "canReceiveFluid",
        description = "Whether this ender endpoint can receive fluid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canReceiveFluid(IEnderAttuned attuned) {
        return attuned instanceof IEnderFluidHandler && ((IEnderFluidHandler) attuned).canReceiveFluid();
    }

    @ScriptCallable(
        name = "canSendEnergy",
        description = "Whether this ender endpoint can send energy.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSendEnergy(IEnderAttuned attuned) {
        return attuned instanceof IEnderEnergyHandler && ((IEnderEnergyHandler) attuned).canSendEnergy();
    }

    @ScriptCallable(
        name = "canReceiveEnergy",
        description = "Whether this ender endpoint can receive energy.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canReceiveEnergy(IEnderAttuned attuned) {
        return attuned instanceof IEnderEnergyHandler && ((IEnderEnergyHandler) attuned).canReceiveEnergy();
    }
}
