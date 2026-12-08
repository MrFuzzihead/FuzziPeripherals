package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileJarFillable;

/** Fillable jar filter, contents and lid state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_jar")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftJarAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileJarFillable.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_jar";
    }

    @ScriptCallable(
        name = "getAspectFilter",
        description = "Filtered aspect display name, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getAspectFilter(TileJarFillable jar) {
        return ThaumcraftAspectUtils.name(jar.aspectFilter);
    }

    @ScriptCallable(
        name = "getAspectFilterTag",
        description = "Filtered aspect tag, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getAspectFilterTag(TileJarFillable jar) {
        return ThaumcraftAspectUtils.tag(jar.aspectFilter);
    }

    @ScriptCallable(
        name = "getAspect",
        description = "Stored aspect tag, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getAspect(TileJarFillable jar) {
        return ThaumcraftAspectUtils.tag(jar.aspect);
    }

    @ScriptCallable(name = "getAmount", description = "Stored essentia amount.", returnTypes = { ReturnType.NUMBER })
    public int getAmount(TileJarFillable jar) {
        return jar.amount;
    }

    @ScriptCallable(name = "getMaxAmount", description = "Jar capacity.", returnTypes = { ReturnType.NUMBER })
    public int getMaxAmount(TileJarFillable jar) {
        return jar.maxAmount;
    }

    @ScriptCallable(name = "getLid", description = "Jar lid state.", returnTypes = { ReturnType.NUMBER })
    public int getLid(TileJarFillable jar) {
        return jar.lid;
    }
}
