package com.mrfuzzihead.fuzziperipherals.content.tmechworks;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import tmechworks.lib.blocks.IDrawbridgeLogicBase;

/** Tinkers' Mechworks drawbridge state. */
@PeripheralTypeId("tmechworks_drawbridge")
@FeatureGroup("fuzziperipherals-tmechworks")
public final class TinkersDrawbridgeAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IDrawbridgeLogicBase.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_tmechworks_drawbridge";
    }

    @ScriptCallable(
        name = "hasExtended",
        description = "Whether the drawbridge is extended.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasExtended(IDrawbridgeLogicBase drawbridge) {
        return drawbridge.hasExtended();
    }

    @ScriptCallable(
        name = "getPlacementDirection",
        description = "Drawbridge placement direction.",
        returnTypes = { ReturnType.NUMBER })
    public int getPlacementDirection(IDrawbridgeLogicBase drawbridge) {
        return drawbridge.getPlacementDirection();
    }
}
