package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileTubeFilter;

/** Filter-tube aspect filter. */
@Asynchronous
@PeripheralTypeId("thaumcraft_tube_filter")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftTubeFilterAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTubeFilter.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_tube_filter";
    }

    @ScriptCallable(
        name = "getAspectFilter",
        description = "Filtered aspect display name.",
        returnTypes = { ReturnType.STRING })
    public String getAspectFilter(TileTubeFilter tube) {
        return ThaumcraftAspectUtils.name(tube.aspectFilter);
    }

    @ScriptCallable(
        name = "getAspectFilterTag",
        description = "Filtered aspect tag.",
        returnTypes = { ReturnType.STRING })
    public String getAspectFilterTag(TileTubeFilter tube) {
        return ThaumcraftAspectUtils.tag(tube.aspectFilter);
    }
}
