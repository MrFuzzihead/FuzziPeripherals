package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.blocks.machine.alpha.TileAnchorWorld;

/** World and personal anchor fuel, ticket and sentinel state. */
@Asynchronous
@PeripheralTypeId("railcraft_anchor")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftAnchorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileAnchorWorld.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_anchor";
    }

    @ScriptCallable(name = "getAnchorFuel", description = "Remaining anchor fuel.", returnTypes = { ReturnType.NUMBER })
    public long getAnchorFuel(TileAnchorWorld anchor) {
        return anchor.getAnchorFuel();
    }

    @ScriptCallable(
        name = "hasFuel",
        description = "Whether the anchor has fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasFuel(TileAnchorWorld anchor) {
        return anchor.hasFuel();
    }

    @ScriptCallable(
        name = "hasActiveTicket",
        description = "Whether the anchor currently holds a chunk-loading ticket.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasActiveTicket(TileAnchorWorld anchor) {
        return anchor.hasActiveTicket();
    }

    @ScriptCallable(
        name = "hasSentinel",
        description = "Whether a sentinel has been set.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasSentinel(TileAnchorWorld anchor) {
        return anchor.hasSentinel();
    }

    @ScriptCallable(
        name = "getMaxSentinelChunks",
        description = "Maximum chunks the sentinel can load.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxSentinelChunks(TileAnchorWorld anchor) {
        return anchor.getMaxSentinelChunks();
    }

    @ScriptCallable(
        name = "isPowered",
        description = "Whether the anchor has a redstone signal.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPowered(TileAnchorWorld anchor) {
        return anchor.isPowered();
    }
}
