package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Method;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real IC2 blocks, guarded so compile-only dependencies do not require a runtime install. */
final class IC2IntegrationChecks {

    private static final int X = 90;
    private static final int Y = 120;
    private static final int Z = 8;

    private IC2IntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("IC2")) {
            return;
        }

        ItemStack batbox = IntegrationTestSupport.ic2Item("batBox");
        ItemStack furnace = IntegrationTestSupport.ic2Item("electroFurnace");
        ItemStack generator = IntegrationTestSupport.ic2Item("generator");
        ItemStack cable = IntegrationTestSupport.ic2Item("glassFiberCableBlock");

        GameTestChecks.check("IC2 integration: batbox item exists", batbox != null);
        GameTestChecks.check("IC2 integration: electric furnace item exists", furnace != null);
        GameTestChecks.check("IC2 integration: generator item exists", generator != null);
        GameTestChecks.check("IC2 integration: glass fibre cable item exists", cable != null);

        checkBatbox(world, batbox);
        checkSink(world, furnace);
        checkSource(world, generator);
        checkConductor(world, cable);
        IC2ContentChecks.run(world);
    }

    private static void checkBatbox(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X, Y, Z, stack)) {
            GameTestChecks.check("IC2 integration: batbox placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("IC2 integration: batbox resolves", p != null);
        GameTestChecks.check("IC2 batbox has inventory", IntegrationTestSupport.hasType(p, "inventory"));
        GameTestChecks.check("IC2 batbox has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks.check("IC2 batbox exposes EU capacity", IntegrationTestSupport.hasMethod(p, "getEUCapacity"));
        GameTestChecks.check("IC2 batbox exposes EU stored", IntegrationTestSupport.hasMethod(p, "getEUStored"));
        GameTestChecks
            .check("IC2 batbox exposes sink demand", IntegrationTestSupport.hasMethod(p, "getDemandedEnergy"));
        GameTestChecks
            .check("IC2 batbox exposes source offer", IntegrationTestSupport.hasMethod(p, "getOfferedEnergy"));
        GameTestChecks.check("IC2 batbox exposes sink tier", IntegrationTestSupport.hasMethod(p, "getEUSinkTier"));
        GameTestChecks.check("IC2 batbox exposes source tier", IntegrationTestSupport.hasMethod(p, "getEUSourceTier"));

        TileEntity tile = world.getTileEntity(X, Y, Z);
        setStored(tile, 1000);
        Integer stored = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getEUStored"), 0);
        Integer capacity = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getEUCapacity"), 0);
        GameTestChecks.check("IC2 batbox reports stored EU", stored != null && stored == 1000);
        GameTestChecks.check("IC2 batbox reports EU capacity", capacity != null && capacity > 0);
    }

    private static void checkSink(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X + 2, Y, Z, stack)) {
            GameTestChecks.check("IC2 integration: electric furnace placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X + 2, Y, Z);
        GameTestChecks.check("IC2 integration: electric furnace resolves", p != null);
        GameTestChecks.check("IC2 electric furnace has inventory", IntegrationTestSupport.hasType(p, "inventory"));
        GameTestChecks
            .check("IC2 electric furnace has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks.check(
            "IC2 electric furnace exposes sink demand",
            IntegrationTestSupport.hasMethod(p, "getDemandedEnergy"));
        GameTestChecks
            .check("IC2 electric furnace exposes sink tier", IntegrationTestSupport.hasMethod(p, "getEUSinkTier"));
        GameTestChecks
            .check("IC2 electric furnace is not a storage block", !IntegrationTestSupport.hasMethod(p, "getEUStored"));
    }

    private static void checkSource(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X + 4, Y, Z, stack)) {
            GameTestChecks.check("IC2 integration: generator placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X + 4, Y, Z);
        GameTestChecks.check("IC2 integration: generator resolves", p != null);
        GameTestChecks.check("IC2 generator has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks
            .check("IC2 generator exposes source offer", IntegrationTestSupport.hasMethod(p, "getOfferedEnergy"));
        GameTestChecks
            .check("IC2 generator exposes source tier", IntegrationTestSupport.hasMethod(p, "getEUSourceTier"));
    }

    private static void checkConductor(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X + 6, Y, Z, stack)) {
            GameTestChecks.check("IC2 integration: glass fibre cable placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X + 6, Y, Z);
        GameTestChecks.check("IC2 integration: glass fibre cable resolves", p != null);
        GameTestChecks
            .check("IC2 glass fibre cable has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks
            .check("IC2 cable exposes conduction loss", IntegrationTestSupport.hasMethod(p, "getEUConductionLoss"));
        GameTestChecks.check(
            "IC2 cable exposes conductor breakdown",
            IntegrationTestSupport.hasMethod(p, "getEUConductorBreakdownEnergy"));
        GameTestChecks.check(
            "IC2 cable exposes insulation breakdown",
            IntegrationTestSupport.hasMethod(p, "getEUInsulationBreakdownEnergy"));
        GameTestChecks.check(
            "IC2 cable exposes insulation absorption",
            IntegrationTestSupport.hasMethod(p, "getEUInsulationEnergyAbsorption"));
    }

    private static void setStored(TileEntity tile, int value) {
        if (tile == null) {
            return;
        }
        try {
            Method setStored = tile.getClass()
                .getMethod("setStored", int.class);
            setStored.invoke(tile, value);
        } catch (Throwable ignored) {
            // The assertion below reports the observable result.
        }
    }
}
