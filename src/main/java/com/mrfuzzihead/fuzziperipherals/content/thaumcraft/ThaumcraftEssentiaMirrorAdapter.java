package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileMirrorEssentia;

/** Essentia mirror link state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_essentia_mirror")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftEssentiaMirrorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileMirrorEssentia.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_essentia_mirror";
    }

    @ScriptCallable(
        name = "isLinked",
        description = "Whether the mirror has a destination.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isLinked(TileMirrorEssentia mirror) {
        return mirror.linked;
    }

    @ScriptCallable(
        name = "isLinkValid",
        description = "Whether the destination is currently valid.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isLinkValid(TileMirrorEssentia mirror) {
        return mirror.isLinkValid();
    }

    @ScriptCallable(name = "getLinkX", description = "Linked x coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkX(TileMirrorEssentia mirror) {
        return mirror.linkX;
    }

    @ScriptCallable(name = "getLinkY", description = "Linked y coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkY(TileMirrorEssentia mirror) {
        return mirror.linkY;
    }

    @ScriptCallable(name = "getLinkZ", description = "Linked z coordinate.", returnTypes = { ReturnType.NUMBER })
    public int getLinkZ(TileMirrorEssentia mirror) {
        return mirror.linkZ;
    }

    @ScriptCallable(name = "getLinkDim", description = "Linked dimension id.", returnTypes = { ReturnType.NUMBER })
    public int getLinkDim(TileMirrorEssentia mirror) {
        return mirror.linkDim;
    }
}
