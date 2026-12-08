package com.mrfuzzihead.fuzziperipherals.content.cofh;

import java.util.List;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.inventory.IInventoryHandler;

/** CoFH inventory-handler view separate from the native ComputerCraft inventory. */
@Asynchronous
@PeripheralTypeId("cofh_inventory")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHInventoryAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IInventoryHandler.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_inventory";
    }

    @ScriptCallable(
        name = "getInventoryContents",
        description = "CoFH inventory contents for a side.",
        returnTypes = { ReturnType.TABLE })
    public List<ItemStack> getInventoryContents(IInventoryHandler handler,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        return handler.getInventoryContents(CoFHSideUtils.direction(side));
    }

    @ScriptCallable(
        name = "getSizeInventory",
        description = "CoFH inventory size for a side.",
        returnTypes = { ReturnType.NUMBER })
    public int getSizeInventory(IInventoryHandler handler,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        return handler.getSizeInventory(CoFHSideUtils.direction(side));
    }

    @ScriptCallable(
        name = "isEmpty",
        description = "Whether the CoFH inventory is empty.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isEmpty(IInventoryHandler handler,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        return handler.isEmpty(CoFHSideUtils.direction(side));
    }

    @ScriptCallable(
        name = "isFull",
        description = "Whether the CoFH inventory is full.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isFull(IInventoryHandler handler,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        return handler.isFull(CoFHSideUtils.direction(side));
    }

    @ScriptCallable(
        name = "getInventoryConnection",
        description = "CoFH inventory connection type on a side.",
        returnTypes = { ReturnType.STRING })
    public String getInventoryConnection(IInventoryHandler handler,
        @Optionals @Arg(name = "side", description = "Optional side 0-5.") Integer side) {
        return handler.canConnectInventory(CoFHSideUtils.direction(side))
            .name();
    }
}
