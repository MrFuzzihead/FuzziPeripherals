package com.mrfuzzihead.fuzziperipherals.content.cofh;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.cache.TileCache;

/** Read-only Thermal Expansion cache state. */
@Asynchronous
@PeripheralTypeId("thermal_cache")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalCacheAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileCache.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_cache";
    }

    @ScriptCallable(
        name = "getStoredItem",
        description = "Stored item stack, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getStoredItem(TileCache cache) {
        return cache.getStoredItemType();
    }

    @ScriptCallable(
        name = "getStoredCount",
        description = "Number of stored items.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredCount(TileCache cache) {
        return cache.getStoredCount();
    }

    @ScriptCallable(name = "getCapacity", description = "Cache item capacity.", returnTypes = { ReturnType.NUMBER })
    public int getCapacity(TileCache cache) {
        return cache.getMaxStoredCount();
    }

    @ScriptCallable(
        name = "isLocked",
        description = "Whether the cache is locked.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isLocked(TileCache cache) {
        return cache.locked;
    }

    @ScriptCallable(name = "getCacheType", description = "Cache tier/type.", returnTypes = { ReturnType.NUMBER })
    public int getCacheType(TileCache cache) {
        return cache.type;
    }
}
