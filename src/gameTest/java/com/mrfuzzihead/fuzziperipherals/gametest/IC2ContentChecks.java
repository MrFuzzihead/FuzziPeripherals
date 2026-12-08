package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import ic2.api.item.IC2Items;

/** Real IC2 machine, reactor and crop adapter coverage. */
final class IC2ContentChecks {

    private static final int X = 112;
    private static final int Y = 120;
    private static final int Z = 8;

    private IC2ContentChecks() {}

    static void run(World world) {
        GameTestChecks.check("IC2 content: module loaded", ModuleRegistry.isLoaded("ic2"));

        ItemStack furnace = IC2Items.getItem("electroFurnace");
        ItemStack macerator = IC2Items.getItem("macerator");
        ItemStack induction = IC2Items.getItem("inductionFurnace");
        ItemStack blast = IC2Items.getItem("blastfurnace");
        ItemStack massFabricator = IC2Items.getItem("massFabricator");
        ItemStack reactor = IC2Items.getItem("nuclearReactor");
        ItemStack chamber = IC2Items.getItem("reactorChamber");
        ItemStack crop = IC2Items.getItem("crop");
        ItemStack heat = IC2Items.getItem("SolidHeatGenerator");
        ItemStack kinetic = IC2Items.getItem("WindKineticGenerator");
        ItemStack battery = IC2Items.getItem("reBattery");
        GameTestChecks.check("IC2 content: electric furnace item exists", furnace != null);
        GameTestChecks.check("IC2 content: macerator item exists", macerator != null);
        GameTestChecks.check("IC2 content: induction furnace item exists", induction != null);
        GameTestChecks.check("IC2 content: blast furnace item exists", blast != null);
        GameTestChecks.check("IC2 content: mass fabricator item exists", massFabricator != null);
        GameTestChecks.check("IC2 content: heat source item exists", heat != null);
        GameTestChecks.check("IC2 content: kinetic source item exists", kinetic != null);
        GameTestChecks.check("IC2 content: electric item exists", battery != null);
        GameTestChecks.check("IC2 content: reactor item exists", reactor != null);
        GameTestChecks.check("IC2 content: chamber item exists", chamber != null);
        GameTestChecks.check("IC2 content: crop item exists", crop != null);

        checkMachine(world, X, furnace, "electric furnace");
        checkMachine(world, X + 2, macerator, "macerator");
        checkMachine(world, X + 3, induction, "induction furnace");
        checkBlastFurnace(world, X + 4, blast);
        checkMachine(world, X + 12, massFabricator, "mass fabricator");
        checkReactor(world, X + 5, reactor);
        checkChamber(world, X + 6, chamber);
        checkCrop(world, X + 8, crop);
        checkHeat(world, X + 9, heat);
        checkKinetic(world, X + 10, kinetic);
        checkElectricMetadata(world, X + 11, battery);
    }

    private static void checkMachine(World world, int x, ItemStack stack, String label) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: " + label + " placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: " + label + " resolves", p != null);
        GameTestChecks
            .check("IC2 content: " + label + " has machine type", IntegrationTestSupport.hasType(p, "machine"));
        for (String method : new String[] { "getProgress", "isRunning", "getEnergy", "getEnergyCapacity", "getTier" }) {
            GameTestChecks
                .check("IC2 content: " + label + " has " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        Integer capacity = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getEnergyCapacity"), 0);
        Integer progress = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getProgress"), 0);
        GameTestChecks.check("IC2 content: " + label + " reports capacity", capacity != null && capacity > 0);
        GameTestChecks.check("IC2 content: " + label + " reports progress", progress != null && progress >= 0);
    }

    private static void checkReactor(World world, int x, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: reactor placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: reactor resolves", p != null);
        GameTestChecks.check("IC2 content: reactor has reactor type", IntegrationTestSupport.hasType(p, "reactor"));
        for (String method : new String[] { "getHeat", "getMaxHeat", "getEUOutput", "isActive", "getTickRate" }) {
            GameTestChecks.check("IC2 content: reactor has " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        Integer maxHeat = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getMaxHeat"), 0);
        GameTestChecks.check("IC2 content: reactor reports max heat", maxHeat != null && maxHeat > 0);
    }

    private static void checkChamber(World world, int x, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: chamber placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: chamber resolves", p != null);
        GameTestChecks.check("IC2 content: chamber has reactor type", IntegrationTestSupport.hasType(p, "reactor"));
        GameTestChecks.check(
            "IC2 content: chamber has heat",
            IntegrationTestSupport.hasMethod(p, "getHeat") && IntegrationTestSupport.hasMethod(p, "getMaxHeat"));
        GameTestChecks.check(
            "IC2 content: chamber exposes isValid",
            IntegrationTestSupport.hasMethod(p, "isValid")
                && Boolean.TRUE.equals(IntegrationTestSupport.call(p, "isValid")[0]));
        GameTestChecks.check(
            "IC2 content: chamber sees the connected reactor heat",
            IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getMaxHeat"), 0) > 0);
    }

    private static void checkCrop(World world, int x, ItemStack stack) {
        Block crop = Block.getBlockFromItem(stack.getItem());
        if (crop == null) {
            GameTestChecks.check("IC2 content: crop block exists", false);
            return;
        }
        world.setBlock(x, Y - 1, Z, Blocks.farmland, 0, 3);
        world.setBlock(x, Y, Z, crop, stack.getItemDamage(), 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        GameTestChecks.check("IC2 content: crop tile exists", tile != null);
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: crop resolves", p != null);
        GameTestChecks.check("IC2 content: crop has crop type", IntegrationTestSupport.hasType(p, "crop"));
        for (String method : new String[] { "getID", "getNumericID", "getSize", "getGrowth", "getNutrientStorage",
            "canGrow", "harvest", "pick", "reset" }) {
            GameTestChecks.check("IC2 content: crop has " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        Integer size = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getSize"), 0);
        GameTestChecks.check("IC2 content: crop reports size", size != null && size >= 0);
    }

    private static void checkHeat(World world, int x, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: heat source placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: heat source resolves", p != null);
        GameTestChecks.check("IC2 content: heat source type", IntegrationTestSupport.hasType(p, "heat_source"));
        GameTestChecks.check(
            "IC2 content: heat source exposes capacity",
            IntegrationTestSupport.hasMethod(p, "getMaxHeat")
                && IntegrationTestSupport.hasMethod(p, "getMaxKineticEnergy"));
        Integer value = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getMaxHeat", "north"), 0);
        GameTestChecks.check("IC2 content: heat capacity is readable", value != null && value >= 0);
    }

    private static void checkKinetic(World world, int x, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: kinetic source placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: kinetic source resolves", p != null);
        GameTestChecks.check("IC2 content: kinetic source type", IntegrationTestSupport.hasType(p, "kinetic_source"));
        GameTestChecks.check(
            "IC2 content: kinetic source exposes capacity",
            IntegrationTestSupport.hasMethod(p, "getMaxKineticEnergy"));
        Integer value = IntegrationTestSupport
            .number(IntegrationTestSupport.call(p, "getMaxKineticEnergy", "north"), 0);
        GameTestChecks.check("IC2 content: kinetic capacity is readable", value != null && value >= 0);
    }

    private static void checkElectricMetadata(World world, int x, ItemStack battery) {
        if (battery == null) {
            GameTestChecks.check("IC2 content: electric item exists for metadata", false);
            return;
        }
        world.setBlock(x, Y, Z, Blocks.chest, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof IInventory)) {
            GameTestChecks.check("IC2 content: metadata chest exists", false);
            return;
        }
        ((IInventory) tile).setInventorySlotContents(0, battery.copy());
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: metadata chest resolves", p != null);
        Object[] result = IntegrationTestSupport.call(p, "getItemMeta", 1);
        GameTestChecks.check(
            "IC2 content: electric item metadata is present",
            result != null && result[0] instanceof java.util.Map
                && ((java.util.Map<?, ?>) result[0]).get("electric") instanceof java.util.Map);
    }

    private static void checkBlastFurnace(World world, int x, ItemStack stack) {
        if (!IntegrationTestSupport.placeStack(world, x, Y, Z, stack)) {
            GameTestChecks.check("IC2 content: blast furnace placed", false);
            return;
        }
        IPeripheral p = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("IC2 content: blast furnace resolves", p != null);
        GameTestChecks
            .check("IC2 content: blast furnace has machine type", IntegrationTestSupport.hasType(p, "machine"));
        for (String method : new String[] { "getProgress", "isRunning", "getHeat", "getMaxHeat", "isHot" }) {
            GameTestChecks
                .check("IC2 content: blast furnace has " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        Integer progress = IntegrationTestSupport.number(IntegrationTestSupport.call(p, "getProgress"), 0);
        GameTestChecks.check("IC2 content: blast furnace reports progress", progress != null && progress >= 0);
    }
}
