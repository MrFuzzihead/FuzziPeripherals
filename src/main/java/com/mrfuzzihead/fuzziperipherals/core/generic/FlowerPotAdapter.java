package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFlowerPot;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("flower_pot")
@FeatureGroup("fuzziperipherals-vanilla")
public final class FlowerPotAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityFlowerPot.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_flower_pot";
    }

    @ScriptCallable(
        name = "getContents",
        description = "Get the item stored in the flower pot, or nil.",
        returnTypes = { ReturnType.TABLE })
    public ItemStack getContents(TileEntityFlowerPot pot) {
        Item item = pot.getFlowerPotItem();
        return item == null ? null : new ItemStack(item, 1, pot.getFlowerPotData());
    }
}
