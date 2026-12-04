package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.generic.BrewingStandAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.CoFHEnergyAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FluidAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergyConductorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergySinkAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergySourceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergyStorageAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.InventoryAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.NoteBlockAdapter;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * Generic adapters for blocks we do not own. These are decorator-only: they add methods to ComputerCraft's native
 * {@code inventory}/{@code fluid_storage} and to adapted machine tiles without replacing the native type.
 */
public final class GenericModule implements IModule {

    @Override
    public String getId() {
        return "generic";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.genericEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        // Register the most specific type first: a furnace gets machine as its module type, then the inventory
        // interface contributes its extra methods. The registry also adds method-less type modules for the union.
        if (Config.genericMachine) {
            AdapterRegistry.register(new FurnaceAdapter());
            AdapterRegistry.register(new BrewingStandAdapter());
        }
        if (Config.genericInventory) {
            AdapterRegistry.register(new InventoryAdapter());
        }
        if (Config.genericFluid) {
            AdapterRegistry.register(new FluidAdapter());
        }
        if (Config.genericNoteBlock) {
            AdapterRegistry.register(new NoteBlockAdapter());
        }
        if (Config.genericEnergy) {
            registerCoFH();
            registerIC2();
        }
        FuzziPeripherals.LOG.info(
            "Generic module registered {} adapters",
            AdapterRegistry.getRegisteredAdapters()
                .size());
    }

    private static void registerCoFH() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("CoFHCore")) {
            return;
        }
        try {
            Class.forName("cofh.api.energy.IEnergyHandler");
            AdapterRegistry.register(new CoFHEnergyAdapter());
        } catch (Throwable ignored) {
            // CoFH is optional; never fail startup if its API is absent or half-loaded.
        }
    }

    private static void registerIC2() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("IC2")) {
            return;
        }
        try {
            Class.forName("ic2.api.tile.IEnergyStorage");
            AdapterRegistry.register(new IC2EnergyStorageAdapter());
            AdapterRegistry.register(new IC2EnergySinkAdapter());
            AdapterRegistry.register(new IC2EnergySourceAdapter());
            AdapterRegistry.register(new IC2EnergyConductorAdapter());
        } catch (Throwable ignored) {
            // IC2 is optional; a different API version must not break startup.
        }
    }

}
