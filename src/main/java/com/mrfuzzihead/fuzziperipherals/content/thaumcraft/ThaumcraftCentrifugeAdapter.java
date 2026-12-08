package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileCentrifuge;

/** Centrifuge input/output aspects and activity. */
@Asynchronous
@PeripheralTypeId("thaumcraft_centrifuge")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftCentrifugeAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileCentrifuge.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_centrifuge";
    }

    @ScriptCallable(
        name = "getAspectIn",
        description = "Input aspect tag, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getAspectIn(TileCentrifuge centrifuge) {
        return ThaumcraftAspectUtils.tag(centrifuge.aspectIn);
    }

    @ScriptCallable(
        name = "getAspectOut",
        description = "Output aspect tag, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getAspectOut(TileCentrifuge centrifuge) {
        return ThaumcraftAspectUtils.tag(centrifuge.aspectOut);
    }

    @ScriptCallable(
        name = "isProcessing",
        description = "Whether the centrifuge holds an input aspect.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isProcessing(TileCentrifuge centrifuge) {
        return centrifuge.aspectIn != null;
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the centrifuge has redstone power.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileCentrifuge centrifuge) {
        return centrifuge.gettingPower();
    }

    @ScriptCallable(
        name = "getRotation",
        description = "Current centrifuge rotation.",
        returnTypes = { ReturnType.NUMBER })
    public float getRotation(TileCentrifuge centrifuge) {
        return centrifuge.rotation;
    }
}
