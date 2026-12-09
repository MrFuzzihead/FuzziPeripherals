package com.mrfuzzihead.fuzziperipherals.content.mfr;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.api.IDeepStorageUnit;

@PeripheralTypeId("mfr_deep_storage")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrDeepStorageAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IDeepStorageUnit.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_deep_storage";
    }

    @ScriptCallable(
        name = "getStoredItems",
        description = "Stored item stack, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getStoredItems(IDeepStorageUnit storage) {
        return storage.getStoredItemType();
    }

    @ScriptCallable(
        name = "getMaxStoredItems",
        description = "Maximum stored item count.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxStoredItems(IDeepStorageUnit storage) {
        return storage.getMaxStoredCount();
    }
}
