package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.tileentity.TileEntityBeacon;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("beacon")
@FeatureGroup("fuzziperipherals-vanilla")
public final class BeaconAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityBeacon.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_beacon";
    }

    @ScriptCallable(
        name = "getLevels",
        description = "Get the beacon pyramid level.",
        returnTypes = { ReturnType.NUMBER })
    public int getLevels(TileEntityBeacon beacon) {
        return beacon.getLevels();
    }

    @ScriptCallable(
        name = "getPrimaryEffect",
        description = "Get the primary potion effect id, or 0 for none.",
        returnTypes = { ReturnType.NUMBER })
    public int getPrimaryEffect(TileEntityBeacon beacon) {
        return beacon.getPrimaryEffect();
    }

    @ScriptCallable(
        name = "getSecondaryEffect",
        description = "Get the secondary potion effect id, or 0 for none.",
        returnTypes = { ReturnType.NUMBER })
    public int getSecondaryEffect(TileEntityBeacon beacon) {
        return beacon.getSecondaryEffect();
    }
}
