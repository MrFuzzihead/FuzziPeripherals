package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileMirror;

/** Item mirror link and instability state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_mirror")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftMirrorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMirror.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_mirror";
    }

    @ScriptCallable(
        name = "isLinked",
        description = "Whether the mirror has a destination.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isLinked(TileMirror mirror) {
        return mirror.linked;
    }

    @ScriptCallable(
        name = "isLinkValid",
        description = "Whether the destination is currently valid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isLinkValid(TileMirror mirror) {
        return mirror.isLinkValid();
    }

    @ScriptCallable(name = "getLinkX", description = "Linked x coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkX(TileMirror mirror) {
        return mirror.linkX;
    }

    @ScriptCallable(name = "getLinkY", description = "Linked y coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkY(TileMirror mirror) {
        return mirror.linkY;
    }

    @ScriptCallable(name = "getLinkZ", description = "Linked z coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkZ(TileMirror mirror) {
        return mirror.linkZ;
    }

    @ScriptCallable(name = "getLinkDim", description = "Linked dimension id.", returnTypes = { ReturnType.NUMBER })
    public int getLinkDim(TileMirror mirror) {
        return mirror.linkDim;
    }

    @ScriptCallable(
        name = "getInstability",
        description = "Current mirror instability.",
        returnTypes = { ReturnType.NUMBER })
    public int getInstability(TileMirror mirror) {
        return mirror.instability;
    }
}
