package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.tileentity.TileEntityChest;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

/**
 * Game-test-only adapter for a vanilla chest. It proves the decorator path: ComputerCraft's native {@code inventory}
 * stays primary and keeps its methods, while our adapter adds one more.
 */
@PeripheralTypeId("debug_chest")
public final class ChestDebugAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityChest.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_gametest_chest";
    }

    @ScriptCallable(
        name = "getChestTag",
        description = "Return a tag proving the decorator added this method.",
        returnTypes = { ReturnType.STRING })
    public String getChestTag(TileEntityChest chest) {
        return "chest:" + chest.xCoord + "," + chest.yCoord + "," + chest.zCoord;
    }
}
