package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import net.minecraft.block.Block;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileWarded;

/** Warded-block owner, disguise and light state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_warded")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftWardedAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileWarded.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_warded";
    }

    @ScriptCallable(name = "getOwnerId", description = "Warded owner id.", returnTypes = { ReturnType.NUMBER })
    public int getOwnerId(TileWarded warded) {
        return warded.owner;
    }

    @ScriptCallable(
        name = "getDisguiseBlock",
        description = "Disguised block registry name, or empty.",
        returnTypes = { ReturnType.STRING })
    public String getDisguiseBlock(TileWarded warded) {
        Block block = warded.block;
        String name = block == null ? null : Block.blockRegistry.getNameForObject(block);
        return name == null ? "" : name;
    }

    @ScriptCallable(
        name = "getDisguiseMeta",
        description = "Disguised block metadata.",
        returnTypes = { ReturnType.NUMBER })
    public int getDisguiseMeta(TileWarded warded) {
        return warded.blockMd & 0xFF;
    }

    @ScriptCallable(name = "getLight", description = "Warded light level.", returnTypes = { ReturnType.NUMBER })
    public int getLight(TileWarded warded) {
        return warded.light & 0xFF;
    }

    @ScriptCallable(
        name = "isSafeToRemove",
        description = "Whether the warded block is safe to remove.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSafeToRemove(TileWarded warded) {
        return warded.safeToRemove;
    }
}
