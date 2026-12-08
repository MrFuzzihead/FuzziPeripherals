package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.light.TileLight;

/** Read-only Thermal Expansion light state. */
@Asynchronous
@PeripheralTypeId("thermal_light")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalLightAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileLight.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_light";
    }

    @ScriptCallable(
        name = "getColor",
        description = "Light colour as an RGB integer.",
        returnTypes = { ReturnType.NUMBER })
    public int getColor(TileLight light) {
        return light.color;
    }

    @ScriptCallable(name = "getLightValue", description = "Current light level.", returnTypes = { ReturnType.NUMBER })
    public int getLightValue(TileLight light) {
        return light.getLightValue();
    }

    @ScriptCallable(
        name = "getInternalLight",
        description = "Internal light level.",
        returnTypes = { ReturnType.NUMBER })
    public int getInternalLight(TileLight light) {
        return light.getInternalLight();
    }

    @ScriptCallable(name = "getMode", description = "Light mode.", returnTypes = { ReturnType.NUMBER })
    public int getMode(TileLight light) {
        return light.mode;
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the light has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileLight light) {
        return light.isPowered;
    }

    @ScriptCallable(name = "getStyle", description = "Light style.", returnTypes = { ReturnType.NUMBER })
    public int getStyle(TileLight light) {
        return light.style;
    }

    @ScriptCallable(name = "getAlignment", description = "Light alignment.", returnTypes = { ReturnType.NUMBER })
    public int getAlignment(TileLight light) {
        return light.alignment;
    }
}
