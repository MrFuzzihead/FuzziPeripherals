package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileFocalManipulator;

/** Focal-manipulator aspects and upgrade state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_focal_manipulator")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftFocalManipulatorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileFocalManipulator.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_focal_manipulator";
    }

    @ScriptCallable(name = "getAspects", description = "Stored aspects.", returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAspects(TileFocalManipulator manipulator) {
        return ThaumcraftAspectUtils.entries(manipulator.aspects);
    }

    @ScriptCallable(name = "getSize", description = "Configured focus size.", returnTypes = { ReturnType.NUMBER })
    public int getSize(TileFocalManipulator manipulator) {
        return manipulator.size;
    }

    @ScriptCallable(name = "getUpgrade", description = "Configured upgrade id.", returnTypes = { ReturnType.NUMBER })
    public int getUpgrade(TileFocalManipulator manipulator) {
        return manipulator.upgrade;
    }

    @ScriptCallable(name = "getRank", description = "Configured upgrade rank.", returnTypes = { ReturnType.NUMBER })
    public int getRank(TileFocalManipulator manipulator) {
        return manipulator.rank;
    }

    @ScriptCallable(
        name = "isReset",
        description = "Whether the manipulator is resetting.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isReset(TileFocalManipulator manipulator) {
        return manipulator.reset;
    }
}
