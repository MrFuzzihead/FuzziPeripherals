package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileJarBrain;

/** Brain-jar experience storage. */
@Asynchronous
@PeripheralTypeId("thaumcraft_brain")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftBrainJarAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileJarBrain.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_brain";
    }

    @ScriptCallable(name = "getXP", description = "Stored experience.", returnTypes = { ReturnType.NUMBER })
    public int getXP(TileJarBrain jar) {
        return jar.xp;
    }

    @ScriptCallable(
        name = "getMaxXP",
        description = "Brain-jar experience capacity.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxXP(TileJarBrain jar) {
        return jar.xpMax;
    }
}
