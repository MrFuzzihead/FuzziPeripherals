package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraftforge.fluids.FluidStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadataProvider;

import thaumcraft.common.entities.golems.EntityGolemBase;

/** Read-only golem type, ownership, carry and essentia metadata for sensor results. */
public final class ThaumcraftGolemMetadata implements EntityMetadataProvider {

    @Override
    public void addDetails(Entity entity, Map<Object, Object> details) {
        if (!(entity instanceof EntityGolemBase)) {
            return;
        }
        EntityGolemBase golem = (EntityGolemBase) entity;
        Map<Object, Object> data = new LinkedHashMap<>();
        if (golem.golemType != null) {
            data.put("type", golem.golemType.name());
        }
        data.put("advanced", golem.advanced);
        data.put("paused", golem.paused);
        data.put("inactive", golem.inactive);
        data.put("owner", golem.getOwnerName());
        data.put("carryLimit", golem.getCarryLimit());
        data.put("fluidCarryLimit", golem.getFluidCarryLimit());
        try {
            data.put("health", golem.getHealth());
            data.put("maxHealth", golem.getMaxHealth());
        } catch (RuntimeException ignored) {
            // Entity state is optional and may not be initialised in lightweight tests.
        }
        data.put("carried", golem.getCarried());
        FluidStack fluid = golem.fluidCarried;
        if (fluid != null) {
            Map<Object, Object> fluidData = new LinkedHashMap<>();
            fluidData.put(
                "fluid",
                fluid.getFluid() == null ? ""
                    : fluid.getFluid()
                        .getName());
            fluidData.put("amount", fluid.amount);
            data.put("fluidCarried", fluidData);
        }
        if (golem.essentia != null) {
            data.put("essentia", golem.essentia.getTag());
            data.put("essentiaAmount", golem.essentiaAmount);
        }
        data.put("upgrades", bytes(golem.upgrades));
        data.put("colors", bytes(golem.colors));
        details.put("golem", data);
    }

    private static List<Object> bytes(byte[] values) {
        List<Object> result = new ArrayList<>();
        if (values != null) {
            for (byte value : values) {
                result.add(value & 0xFF);
            }
        }
        return result;
    }
}
