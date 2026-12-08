package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import binnie.botany.Botany;
import binnie.extrabees.apiary.ModuleApiary;
import binnie.extratrees.ExtraTrees;
import binnie.genetics.Genetics;
import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real Binnie machine, flower and alveary coverage. */
final class BinnieIntegrationChecks {

    private static final int X = 288;
    private static final int Y = 120;
    private static final int Z = 8;

    private BinnieIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("BinnieCore")) {
            return;
        }
        GameTestChecks.check("Binnie integration: module loaded", ModuleRegistry.isLoaded("binnie"));

        checkMachine(world, X, ExtraTrees.blockMachine, 0, "Extra Trees machine");
        checkMachine(
            world,
            X + 2,
            Genetics.packageGenetic.getBlock(),
            Genetics.packageGenetic.getPackage(0)
                .getMetadata(),
            "Genetics machine");
        checkMachine(
            world,
            X + 4,
            Genetics.packageLabMachine.getBlock(),
            Genetics.packageLabMachine.getPackage(0)
                .getMetadata(),
            "Genetics lab machine");
        checkFlower(world, X + 6);
        checkAlveary(world, X + 8);
    }

    private static void checkMachine(World world, int x, Block block, int meta, String label) {
        world.setBlock(x, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(x, Y, Z, block, meta, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Binnie integration: " + label + " resolves", peripheral != null);
        GameTestChecks.check(
            "Binnie integration: " + label + " type",
            IntegrationTestSupport.hasType(peripheral, "binnie_machine"));
        for (String method : new String[] { "getPackageUID", "getPackageName", "getMachineOwnerName", "getStoredEnergy",
            "getMaxStoredEnergy", "isInProgress", "getProcessProgress", "getProcessTime", "getProcessEnergy",
            "getProcessEnergyPerTick", "getBinnieTanks" }) {
            GameTestChecks.check(
                "Binnie integration: " + label + " has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }

    private static void checkFlower(World world, int x) {
        world.setBlock(x, Y - 1, Z, Blocks.grass, 0, 3);
        world.setBlock(x, Y, Z, Botany.flower, 0, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Binnie integration: flower resolves", peripheral != null);
        GameTestChecks
            .check("Binnie integration: flower type", IntegrationTestSupport.hasType(peripheral, "binnie_flower"));
        for (String method : new String[] { "getFlower", "getAge", "getMaxAge", "isWilted", "isFlowered",
            "isPollinated", "isBreeding", "getPrimaryColor", "getSecondaryColor", "getStemColor", "getSoilPH",
            "getSoilMoisture", "getSoilType" }) {
            GameTestChecks.check(
                "Binnie integration: flower has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }

    private static void checkAlveary(World world, int x) {
        if (!Loader.isModLoaded("ExtraBees")) {
            return;
        }
        world.setBlock(x, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(x, Y, Z, ModuleApiary.blockComponent, 0, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Binnie integration: alveary resolves", peripheral != null);
        GameTestChecks
            .check("Binnie integration: alveary type", IntegrationTestSupport.hasType(peripheral, "binnie_alveary"));
        for (String method : new String[] { "isAssembled", "getAlvearyBlockCount", "getBeeModifierCount",
            "getBinnieSystems", "getBinnieSpecies", "getBinnieBranches", "getBinnieMutations",
            "getBinnieResultantMutations", "getBinnieFurtherMutations", "getBinnieDiscoveredSpecies",
            "getBinnieDiscoveredMutations", "getBinnieDiscoveredBranches" }) {
            GameTestChecks.check(
                "Binnie integration: alveary has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }
}
