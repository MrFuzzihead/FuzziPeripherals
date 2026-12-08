package com.mrfuzzihead.fuzziperipherals.content.cofh;

import net.minecraftforge.fluids.FluidStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.tank.TileTank;

/** Read-only Thermal Expansion tank state. */
@Asynchronous
@PeripheralTypeId("thermal_tank")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalTankAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTank.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_tank";
    }

    @ScriptCallable(name = "getTankCapacity", description = "Tank fluid capacity.", returnTypes = { ReturnType.NUMBER })
    public int getTankCapacity(TileTank tank) {
        return tank.getTankCapacity();
    }

    @ScriptCallable(
        name = "getTankFluidAmount",
        description = "Stored fluid amount.",
        returnTypes = { ReturnType.NUMBER })
    public int getTankFluidAmount(TileTank tank) {
        return tank.getTankFluidAmount();
    }

    @ScriptCallable(
        name = "getTankFluid",
        description = "Stored fluid stack, or nil.",
        returnTypes = { ReturnType.TABLE })
    public FluidStack getTankFluid(TileTank tank) {
        return tank.getTankFluid();
    }

    @ScriptCallable(name = "getTankType", description = "Tank tier/type.", returnTypes = { ReturnType.NUMBER })
    public int getTankType(TileTank tank) {
        return tank.type;
    }
}
