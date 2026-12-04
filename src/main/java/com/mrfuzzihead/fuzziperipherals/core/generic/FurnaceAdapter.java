package com.mrfuzzihead.fuzziperipherals.core.generic;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.tileentity.TileEntityFurnace;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

/**
 * The first generic machine adapter: vanilla furnace state. It adds only methods the target really has, and is
 * merged onto the native {@code inventory} peripheral rather than replacing it.
 */
@Asynchronous
@PeripheralTypeId("machine")
@FeatureGroup("fuzziperipherals-generic-machine")
public final class FurnaceAdapter implements IPeripheralAdapter {

    private static final int COOK_TICKS = 200;

    @Override
    public Class<?> getTargetClass() {
        return TileEntityFurnace.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_machine_vanilla";
    }

    @ScriptCallable(
        name = "isRunning",
        description = "Whether the furnace is currently burning fuel.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isRunning(TileEntityFurnace furnace) {
        return furnace.isBurning();
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Cooking progress from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public int getProgress(TileEntityFurnace furnace) {
        return Math.min(100, Math.max(0, furnace.furnaceCookTime * 100 / COOK_TICKS));
    }

    @ScriptCallable(
        name = "getProgressTime",
        description = "Cooking progress as current and total ticks, plus raw burn/cook state.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getProgressTime(TileEntityFurnace furnace) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("current", furnace.furnaceCookTime);
        result.put("total", COOK_TICKS);
        result.put("burnTime", furnace.furnaceBurnTime);
        result.put("fuelBurnTime", furnace.currentItemBurnTime);
        return result;
    }

    @ScriptCallable(
        name = "getMachineClass",
        description = "The concrete tile class this adapter is reading, for diagnosing subclass shadowing.",
        returnTypes = { ReturnType.STRING })
    public String getMachineClass(TileEntityFurnace furnace) {
        return furnace.getClass()
            .getName();
    }

    @ScriptCallable(
        name = "getMachineType",
        description = "Identify the machine adapter that served this peripheral.",
        returnTypes = { ReturnType.STRING })
    public String getMachineType(TileEntityFurnace furnace) {
        return "vanilla_furnace";
    }
}
