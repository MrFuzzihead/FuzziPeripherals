package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import mods.railcraft.api.fuel.FuelManager;
import mods.railcraft.common.plugins.forge.FuelPlugin;

/** Adds boiler fuel values to inventory item details. */
public final class RailcraftFuelMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Map<Object, Object> fuel = new LinkedHashMap<>();
        if (stack.getItem() instanceof IFluidContainerItem) {
            FluidStack fluid = ((IFluidContainerItem) stack.getItem()).getFluid(stack);
            if (fluid != null && fluid.amount > 0) {
                fuel.putAll(fluidFuel(fluid.getFluid(), fluid.amount));
            }
        }
        int burnTime = FuelPlugin.getBurnTime(stack);
        if (burnTime > 0) {
            fuel.put("burnTime", burnTime);
        }
        if (!fuel.isEmpty()) {
            details.put("boiler_fuel", fuel);
        }
    }

    static Map<Object, Object> fluidFuel(Fluid fluid, int amount) {
        Map<Object, Object> fuel = new LinkedHashMap<>();
        if (fluid == null || amount <= 0) {
            return fuel;
        }
        int perBucket = FuelManager.getBoilerFuelValue(fluid);
        if (perBucket > 0) {
            fuel.put("fluid", fluid.getName());
            fuel.put("amount", amount);
            fuel.put("perBucket", perBucket);
            fuel.put("per_bucket", perBucket);
            fuel.put("total", perBucket / 1000.0F * amount);
        }
        return fuel;
    }
}
