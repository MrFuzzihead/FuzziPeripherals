package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.block.BlockJukebox;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("jukebox")
@FeatureGroup("fuzziperipherals-vanilla")
public final class JukeboxAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return BlockJukebox.TileEntityJukebox.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_jukebox";
    }

    @ScriptCallable(
        name = "getRecord",
        description = "Get the record item in the jukebox, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getRecord(BlockJukebox.TileEntityJukebox jukebox) {
        return jukebox.func_145856_a();
    }

    @ScriptCallable(
        name = "hasRecord",
        description = "Whether the jukebox currently contains a record.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasRecord(BlockJukebox.TileEntityJukebox jukebox) {
        return jukebox.func_145856_a() != null;
    }
}
