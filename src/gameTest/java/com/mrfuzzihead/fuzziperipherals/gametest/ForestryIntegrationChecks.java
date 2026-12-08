package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumBeeType;
import forestry.api.genetics.IIndividual;
import forestry.apiculture.blocks.BlockApicultureType;
import forestry.core.blocks.BlockCoreType;
import forestry.energy.blocks.BlockEngineType;
import forestry.factory.blocks.BlockFactoryPlainType;
import forestry.factory.blocks.BlockFactoryTesrType;
import forestry.plugins.PluginApiculture;
import forestry.plugins.PluginCore;
import forestry.plugins.PluginEnergy;
import forestry.plugins.PluginFactory;
import forestry.plugins.PluginFarming;

/** Real Forestry bee-housing, machine, analyzer, farm, engine and raintank coverage. */
final class ForestryIntegrationChecks {

    private static final int X = 256;
    private static final int Y = 120;
    private static final int Z = 8;

    private ForestryIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("Forestry")) {
            return;
        }
        GameTestChecks.check("Forestry integration: module loaded", ModuleRegistry.isLoaded("forestry"));

        checkApiary(world, X);
        checkAnalyzer(world, X + 2);
        checkMachine(
            world,
            X + 4,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.CENTRIFUGE.getMeta(),
            "centrifuge");
        checkMachine(
            world,
            X + 6,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.SQUEEZER.getMeta(),
            "squeezer");
        checkMachine(world, X + 8, PluginFactory.blocks.factoryTESR, BlockFactoryTesrType.STILL.getMeta(), "still");
        checkMachine(
            world,
            X + 10,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.FERMENTER.getMeta(),
            "fermenter");
        checkMachine(
            world,
            X + 12,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.BOTTLER.getMeta(),
            "bottler");
        checkMachine(
            world,
            X + 14,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.CARPENTER.getMeta(),
            "carpenter");
        checkMoistener(world, X + 16);
        checkMachine(
            world,
            X + 18,
            PluginFactory.blocks.factoryPlain,
            BlockFactoryPlainType.FABRICATOR.getMeta(),
            "fabricator");
        checkRaintank(world, X + 20);
        checkWorktable(world, X + 22);
        checkFarm(world, X + 24);
        checkEngine(world, X + 26);
        checkIndividualMetadata(world, X + 28);
    }

    private static void checkIndividualMetadata(World world, int x) {
        IIndividual individual = BeeManager.beeRoot.templateAsIndividual(BeeManager.beeRoot.getDefaultTemplate());
        ItemStack bee = BeeManager.beeRoot.getMemberStack(individual, EnumBeeType.DRONE.ordinal());
        world.setBlock(x, Y, Z, Blocks.chest, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof IInventory)) {
            GameTestChecks.check("Forestry integration: individual metadata chest exists", false);
            return;
        }
        ((IInventory) tile).setInventorySlotContents(0, bee);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        Object[] result = IntegrationTestSupport.call(peripheral, "getItemMeta", 1);
        GameTestChecks.check(
            "Forestry integration: individual item metadata is present",
            result != null && result[0] instanceof Map && ((Map<?, ?>) result[0]).get("individual") instanceof Map);
    }

    private static void checkApiary(World world, int x) {
        Block block = PluginApiculture.blocks.apiculture;
        checkBlock(
            world,
            x,
            block,
            BlockApicultureType.APIARY.getMeta(),
            "apiary",
            "forestry_apiary",
            new String[] { "canBreed", "breedingProgress", "getQueen", "getDrone", "getOwnerName", "getTemperature",
                "getHumidity", "getBlockLightValue", "canSeeSky", "hasErrors", "getBeeBreedingData", "listAllSpecies",
                "getBeeParents", "getBeeChildren" });
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check(
            "Forestry integration: apiary reports light",
            peripheral != null
                && IntegrationTestSupport.number(IntegrationTestSupport.call(peripheral, "getBlockLightValue"), 0)
                    >= 0);
    }

    private static void checkAnalyzer(World world, int x) {
        checkBlock(
            world,
            x,
            PluginCore.blocks.core,
            BlockCoreType.ANALYZER.getMeta(),
            "analyzer",
            "forestry_analyzer",
            new String[] { "getProgress", "getWorkCounter", "getWorkCycleTicks", "getEnergyPerWorkCycle",
                "getStoredEnergy", "getMaxStoredEnergy", "isWorking", "getDisplayedStack", "getDisplayedIndividual" });
    }

    private static void checkMachine(World world, int x, Block block, int meta, String label) {
        checkBlock(
            world,
            x,
            block,
            meta,
            label,
            "forestry_machine",
            new String[] { "getProgress", "getWorkCounter", "getWorkCycleTicks", "getEnergyPerWorkCycle",
                "getStoredEnergy", "getMaxStoredEnergy", "isWorking" });
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check(
            "Forestry integration: " + label + " reports energy capacity",
            peripheral != null
                && IntegrationTestSupport.number(IntegrationTestSupport.call(peripheral, "getMaxStoredEnergy"), 0)
                    >= 0);
    }

    private static void checkMoistener(World world, int x) {
        checkBlock(
            world,
            x,
            PluginFactory.blocks.factoryTESR,
            BlockFactoryTesrType.MOISTENER.getMeta(),
            "moistener",
            "forestry_moistener",
            new String[] { "isWorking", "isProducing", "getProgress", "getConsumptionProgress", "getResourceLevel" });
    }

    private static void checkRaintank(World world, int x) {
        checkBlock(
            world,
            x,
            PluginFactory.blocks.factoryPlain,
            BlockFactoryPlainType.RAINTANK.getMeta(),
            "raintank",
            "forestry_raintank",
            new String[] { "isFilling", "getProgress" });
    }

    private static void checkWorktable(World world, int x) {
        checkBlock(
            world,
            x,
            PluginFactory.blocks.factoryPlain,
            BlockFactoryPlainType.WORKTABLE.getMeta(),
            "worktable",
            "forestry_worktable",
            new String[] { "hasRecipeConflict", "getResult", "getIngredientsStorage" });
    }

    private static void checkFarm(World world, int x) {
        checkBlock(
            world,
            x,
            PluginFarming.blocks.farm,
            5,
            "farm control",
            "forestry_farm",
            new String[] { "getCoords", "getArea", "getOffset", "getStoredFertilizer", "getFarmLogicName",
                "getFarmLogicNames" });
    }

    private static void checkEngine(World world, int x) {
        checkBlock(
            world,
            x,
            PluginEnergy.blocks.engine,
            BlockEngineType.PEAT.getMeta(),
            "peat engine",
            "forestry_engine",
            new String[] { "isActive", "getCurrentOutput", "getHeat", "getTemperatureState", "getProgress",
                "getBurnTimeRemaining", "getStoredEnergy", "getMaxStoredEnergy" });
    }

    private static void checkBlock(World world, int x, Block block, int meta, String label, String type,
        String[] methods) {
        world.setBlock(x, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(x, Y, Z, block, meta, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Forestry integration: " + label + " resolves", peripheral != null);
        GameTestChecks
            .check("Forestry integration: " + label + " type", IntegrationTestSupport.hasType(peripheral, type));
        for (String method : methods) {
            GameTestChecks.check(
                "Forestry integration: " + label + " has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }
}
