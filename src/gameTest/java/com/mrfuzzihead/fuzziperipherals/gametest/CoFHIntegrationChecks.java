package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Method;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real Thermal Expansion blocks, guarded so compile-only dependencies do not require a runtime install. */
final class CoFHIntegrationChecks {

    private static final int X = 80;
    private static final int Y = 120;
    private static final int Z = 8;

    private CoFHIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("CoFHCore") || !Loader.isModLoaded("ThermalExpansion")) {
            return;
        }

        ItemStack furnaceStack = IntegrationTestSupport
            .staticStack("cofh.thermalexpansion.block.machine.BlockMachine", "furnace");
        ItemStack cellStack = IntegrationTestSupport
            .staticStack("cofh.thermalexpansion.block.cell.BlockCell", "cellBasic");
        ItemStack dynamoStack = IntegrationTestSupport
            .staticStack("cofh.thermalexpansion.block.dynamo.BlockDynamo", "dynamoSteam");

        GameTestChecks.check("TE integration: furnace item exists", furnaceStack != null);
        GameTestChecks.check("TE integration: cell item exists", cellStack != null);
        GameTestChecks.check("TE integration: dynamo item exists", dynamoStack != null);

        checkFurnace(world, furnaceStack);
        checkCell(world, cellStack);
        checkDynamo(world, dynamoStack);
    }

    private static void checkFurnace(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X, Y, Z, stack)) {
            GameTestChecks.check("TE integration: furnace placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("TE integration: furnace resolves", p != null);
        GameTestChecks.check("TE furnace has inventory", IntegrationTestSupport.hasType(p, "inventory"));
        GameTestChecks.check("TE furnace has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks
            .check("TE furnace is not a machine adapter target", !IntegrationTestSupport.hasType(p, "machine"));
        GameTestChecks.check("TE furnace has native energy", IntegrationTestSupport.hasMethod(p, "getEnergy"));
        GameTestChecks.check("TE furnace has CoFH storage", IntegrationTestSupport.hasMethod(p, "getEnergyStored"));
        GameTestChecks
            .check("TE furnace has CoFH per-tick info", IntegrationTestSupport.hasMethod(p, "getEnergyPerTick"));

        int before = value(p, "getEnergy");
        TileEntity tile = world.getTileEntity(X, Y, Z);
        charge(tile, 1000);
        int after = value(p, "getEnergy");
        Integer stored = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getEnergyStored"), 0);
        Integer capacity = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getMaxEnergyStored"), 0);
        GameTestChecks.check("TE furnace stores RF", after > before);
        GameTestChecks.check("TE furnace exposes stored RF", stored != null && stored == after);
        GameTestChecks.check("TE furnace exposes RF capacity", capacity != null && capacity > 0);
    }

    private static void checkCell(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X + 2, Y, Z, stack)) {
            GameTestChecks.check("TE integration: cell placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X + 2, Y, Z);
        GameTestChecks.check("TE integration: cell resolves", p != null);
        GameTestChecks.check("TE cell has inventory", IntegrationTestSupport.hasType(p, "inventory"));
        GameTestChecks.check("TE cell has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks.check("TE cell is not a machine adapter target", !IntegrationTestSupport.hasType(p, "machine"));
        GameTestChecks.check("TE cell has native energy", IntegrationTestSupport.hasMethod(p, "getEnergy"));
        GameTestChecks.check("TE cell has CoFH storage", IntegrationTestSupport.hasMethod(p, "getEnergyStored"));
        GameTestChecks
            .check("TE cell has side-aware storage", IntegrationTestSupport.hasMethod(p, "getMaxEnergyStored"));

        int before = value(p, "getEnergy");
        TileEntity tile = world.getTileEntity(X + 2, Y, Z);
        charge(tile, 1000);
        int after = value(p, "getEnergy");
        GameTestChecks.check("TE cell stores RF", after > before);
    }

    private static void checkDynamo(World world, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, X + 4, Y, Z, stack)) {
            GameTestChecks.check("TE integration: dynamo placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, X + 4, Y, Z);
        GameTestChecks.check("TE integration: dynamo resolves", p != null);
        GameTestChecks.check("TE dynamo has energy_storage", IntegrationTestSupport.hasType(p, "energy_storage"));
        GameTestChecks.check("TE dynamo has CoFH storage", IntegrationTestSupport.hasMethod(p, "getEnergyStored"));
        GameTestChecks
            .check("TE dynamo has CoFH per-tick info", IntegrationTestSupport.hasMethod(p, "getEnergyPerTick"));
        Integer capacity = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getMaxEnergyStored"), 0);
        GameTestChecks.check("TE dynamo exposes RF capacity", capacity != null && capacity > 0);
    }

    private static int value(IPeripheral peripheral, String method) {
        Integer value = IntegrationTestSupport.number(IntegrationTestSupport.call(peripheral, method), 0);
        return value == null ? 0 : value;
    }

    private static void charge(TileEntity tile, int amount) {
        if (tile == null) {
            return;
        }
        try {
            Method getStorage = tile.getClass()
                .getMethod("getEnergyStorage");
            Object storage = getStorage.invoke(tile);
            if (storage != null) {
                Method receive = storage.getClass()
                    .getMethod("receiveEnergy", int.class, boolean.class);
                receive.invoke(storage, amount, false);
                return;
            }
        } catch (Throwable ignored) {
            // Fall through to the tile-level paths below.
        }
        try {
            Method setStored = tile.getClass()
                .getMethod("setEnergyStored", int.class);
            setStored.invoke(tile, amount);
            return;
        } catch (Throwable ignored) {
            // Fall back to the normal receiver path below.
        }
        try {
            Method receive = tile.getClass()
                .getMethod("receiveEnergy", ForgeDirection.class, int.class, boolean.class);
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                Object accepted = receive.invoke(tile, side, amount, false);
                if (accepted instanceof Number && ((Number) accepted).intValue() > 0) {
                    return;
                }
            }
        } catch (Throwable ignored) {
            // The assertion below reports the observable result.
        }
    }
}
