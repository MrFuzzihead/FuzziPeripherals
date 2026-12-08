package com.mrfuzzihead.fuzziperipherals.content.cofh;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.dynamo.TileDynamoBase;

/** Thermal Expansion dynamo output and fuel state. */
@Asynchronous
@PeripheralTypeId("thermal_dynamo")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalDynamoAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileDynamoBase.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_dynamo";
    }

    @ScriptCallable(name = "getStoredEnergy", description = "Stored dynamo RF.", returnTypes = { ReturnType.NUMBER })
    public int getStoredEnergy(TileDynamoBase dynamo) {
        return dynamo.getEnergyStored(ForgeDirection.UNKNOWN);
    }

    @ScriptCallable(
        name = "getMaxStoredEnergy",
        description = "Maximum dynamo RF.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxStoredEnergy(TileDynamoBase dynamo) {
        return dynamo.getMaxEnergyStored(ForgeDirection.UNKNOWN);
    }

    @ScriptCallable(
        name = "getDuration",
        description = "Remaining fuel duration as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getDuration(TileDynamoBase dynamo) {
        return Math.max(0, Math.min(100, dynamo.getScaledDuration(100)));
    }

    @ScriptCallable(
        name = "getDynamoName",
        description = "Thermal Expansion dynamo name.",
        returnTypes = { ReturnType.STRING })
    public String getDynamoName(TileDynamoBase dynamo) {
        return dynamo.getName() == null ? "" : dynamo.getName();
    }
}
