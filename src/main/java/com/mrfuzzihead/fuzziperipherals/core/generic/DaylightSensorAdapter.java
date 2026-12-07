package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.tileentity.TileEntityDaylightDetector;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("daylight_sensor")
@FeatureGroup("fuzziperipherals-vanilla")
public final class DaylightSensorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityDaylightDetector.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_daylight_sensor";
    }

    @ScriptCallable(
        name = "hasSky",
        description = "Whether this dimension has a sky.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasSky(TileEntityDaylightDetector sensor) {
        return sensor.getWorldObj() != null && sensor.getWorldObj().provider != null
            && !sensor.getWorldObj().provider.hasNoSky;
    }

    @ScriptCallable(
        name = "getBlockLight",
        description = "Get the daylight sensor output level from 0 to 15.",
        returnTypes = { ReturnType.NUMBER })
    public int getBlockLight(TileEntityDaylightDetector sensor) {
        return sensor.getWorldObj() == null ? 0
            : sensor.getWorldObj()
                .getBlockMetadata(sensor.xCoord, sensor.yCoord, sensor.zCoord);
    }
}
