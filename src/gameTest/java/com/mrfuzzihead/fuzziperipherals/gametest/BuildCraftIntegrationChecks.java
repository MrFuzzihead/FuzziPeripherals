package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import buildcraft.BuildCraftBuilders;
import buildcraft.BuildCraftTransport;
import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real BuildCraft pipe, machine, quarry and facade coverage. */
final class BuildCraftIntegrationChecks {

    private static final int X = 320;
    private static final int Y = 120;
    private static final int Z = 8;

    private BuildCraftIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("BuildCraft|Core") && !Loader.isModLoaded("BuildCraft")) {
            return;
        }
        GameTestChecks.check("BuildCraft integration: module loaded", ModuleRegistry.isLoaded("buildcraft"));
        checkPipe(world);
        checkMachine(world);
        checkFacadeMetadata(world, X + 4);
    }

    private static void checkPipe(World world) {
        GameTestChecks.check("BuildCraft integration: pipe block exists", BuildCraftTransport.genericPipeBlock != null);
        if (BuildCraftTransport.genericPipeBlock == null) {
            return;
        }
        world.setBlock(X, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(X, Y, Z, BuildCraftTransport.genericPipeBlock, 0, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("BuildCraft integration: pipe resolves", peripheral != null);
        GameTestChecks
            .check("BuildCraft integration: pipe type", IntegrationTestSupport.hasType(peripheral, "buildcraft_pipe"));
        for (String method : new String[] { "getPipeType", "getPipeColor", "isPipeConnected", "hasGate", "isWired",
            "isWireActive", "hasPipePluggable", "hasBlockingPluggable", "getPluggable", "getGate" }) {
            GameTestChecks.check(
                "BuildCraft integration: pipe has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }

    private static void checkMachine(World world) {
        Block quarry = BuildCraftBuilders.quarryBlock;
        GameTestChecks.check("BuildCraft integration: quarry block exists", quarry != null);
        if (quarry == null) {
            return;
        }
        world.setBlock(X + 2, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(X + 2, Y, Z, quarry, 0, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X + 2, Y, Z);
        GameTestChecks.check("BuildCraft integration: quarry resolves", peripheral != null);
        GameTestChecks.check(
            "BuildCraft integration: quarry has machine type",
            IntegrationTestSupport.hasType(peripheral, "buildcraft_machine"));
        GameTestChecks.check(
            "BuildCraft integration: quarry has controllable type",
            IntegrationTestSupport.hasType(peripheral, "buildcraft_controllable"));
        GameTestChecks
            .check("BuildCraft integration: quarry has work", IntegrationTestSupport.hasMethod(peripheral, "hasWork"));
        GameTestChecks.check(
            "BuildCraft integration: quarry has control mode",
            IntegrationTestSupport.hasMethod(peripheral, "getControlMode"));
    }

    private static void checkFacadeMetadata(World world, int x) {
        ItemStack facade = BuildCraftTransport.facadeItem == null ? null
            : new ItemStack(BuildCraftTransport.facadeItem);
        if (facade == null) {
            GameTestChecks.check("BuildCraft integration: facade item exists", false);
            return;
        }
        world.setBlock(x, Y, Z, Blocks.chest, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof IInventory)) {
            GameTestChecks.check("BuildCraft integration: facade chest exists", false);
            return;
        }
        ((IInventory) tile).setInventorySlotContents(0, facade);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        Object[] result = IntegrationTestSupport.call(peripheral, "getItemMeta", 1);
        GameTestChecks.check(
            "BuildCraft integration: facade metadata is present",
            result != null && result[0] instanceof Map && ((Map<?, ?>) result[0]).get("facade") instanceof Map);
        if (result != null && result[0] instanceof Map) {
            Map<?, ?> metadata = (Map<?, ?>) result[0];
            GameTestChecks.check(
                "BuildCraft integration: facade has an OPCore id",
                metadata.get("id") instanceof String && !((String) metadata.get("id")).isEmpty());
            GameTestChecks.check(
                "BuildCraft integration: facade has OPCore quantity",
                Integer.valueOf(1)
                    .equals(metadata.get("qty")));
            GameTestChecks.check(
                "BuildCraft integration: facade has an OPCore display name",
                metadata.get("display_name") instanceof String);
            GameTestChecks.check(
                "BuildCraft integration: facade keeps the FuzziPeripherals registry name",
                metadata.get("registryName") instanceof String && metadata.get("registryName")
                    .equals(metadata.get("id")));
        }
    }
}
