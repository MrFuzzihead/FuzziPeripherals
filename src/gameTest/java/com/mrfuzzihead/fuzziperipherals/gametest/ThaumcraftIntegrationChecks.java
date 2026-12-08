package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.entities.golems.EntityGolemBase;
import thaumcraft.common.entities.golems.EnumGolemType;
import thaumcraft.common.items.wands.ItemWandCasting;

/** Real Thaumcraft aspect, essentia, node, device and metadata coverage. */
final class ThaumcraftIntegrationChecks {

    private static final int X = 160;
    private static final int Y = 120;
    private static final int Z = 8;

    private ThaumcraftIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("Thaumcraft")) {
            return;
        }
        GameTestChecks.check("Thaumcraft integration: module loaded", ModuleRegistry.isLoaded("thaumcraft"));

        checkBlock(
            world,
            X,
            ConfigBlocks.blockJar,
            0,
            "jar",
            "thaumcraft_jar",
            new String[] { "getAspectFilter", "getAspectFilterTag", "getAspect", "getAmount", "getMaxAmount", "getLid",
                "getAspects", "getAspectsSum", "getAspectTable", "getAspectCount", "getEssentiaType",
                "getEssentiaAmount", "getSuctionType", "getSuctionAmount" });
        checkBlock(
            world,
            X + 2,
            ConfigBlocks.blockJar,
            1,
            "brain jar",
            "thaumcraft_brain",
            new String[] { "getXP", "getMaxXP" });
        checkBlock(
            world,
            X + 4,
            ConfigBlocks.blockJar,
            2,
            "node jar",
            "thaumcraft_node",
            new String[] { "getNodeType", "getNodeModifier", "getNodeId", "getAspectsBase", "getNodeVisBase" });
        checkBlock(
            world,
            X + 6,
            ConfigBlocks.blockMetalDevice,
            1,
            "alembic",
            "thaumcraft_alembic",
            new String[] { "getAspect", "getAspectFilter", "getAmount", "getMaxAmount", "isAboveFurnace",
                "isAboveAlembic" });
        checkBlock(
            world,
            X + 8,
            ConfigBlocks.blockWoodenDevice,
            5,
            "arcane bore",
            "thaumcraft_bore",
            new String[] { "hasPickaxe", "hasFocus", "isPickaxeBroken", "isWorking", "getRadius", "getSpeed",
                "hasNativeClusters", "getFortune", "hasSilkTouch" });
        checkBlock(
            world,
            X + 10,
            ConfigBlocks.blockWoodenDevice,
            1,
            "arcane ear",
            "thaumcraft_ear",
            new String[] { "getNote", "setNote", "getTone", "setTone", "getRedstoneSignal" });
        checkBlock(
            world,
            X + 12,
            ConfigBlocks.blockTable,
            14,
            "deconstructor",
            "thaumcraft_deconstructor",
            new String[] { "hasAspect", "getAspect", "hasItem", "getBreakTime", "getProgress" });
        checkBlock(
            world,
            X + 14,
            ConfigBlocks.blockMetalDevice,
            0,
            "crucible",
            "thaumcraft_crucible",
            new String[] { "getHeat", "getFluidHeight", "getAspectCount" });
        checkBlock(
            world,
            X + 16,
            ConfigBlocks.blockArcaneFurnace,
            0,
            "arcane furnace",
            "thaumcraft_arcane_furnace",
            new String[] { "getCookTime", "getMaxCookTime", "getProgress", "getSpeedyTime", "isCooking" });
        checkBlock(
            world,
            X + 18,
            ConfigBlocks.blockTube,
            2,
            "centrifuge",
            "thaumcraft_centrifuge",
            new String[] { "getAspectIn", "getAspectOut", "isProcessing", "isPowered", "getRotation" });
        checkBlock(
            world,
            X + 20,
            ConfigBlocks.blockMetalDevice,
            10,
            "thaumatorium",
            "thaumcraft_thaumatorium",
            new String[] { "getCurrentCraft", "getRecipeCount", "getMaxRecipes", "getInput", "getCurrentOutput",
                "getCurrentSuction" });
        checkBlock(
            world,
            X + 22,
            ConfigBlocks.blockEssentiaReservoir,
            0,
            "essentia reservoir",
            "thaumcraft_reservoir",
            new String[] { "getMaxAmount", "getStoredAmount", "getDisplayAspect" });
        checkBlock(
            world,
            X + 24,
            ConfigBlocks.blockTube,
            7,
            "essentia crystalizer",
            "thaumcraft_crystalizer",
            new String[] { "getAspect", "isPowered" });
        checkBlock(
            world,
            X + 26,
            ConfigBlocks.blockMetalDevice,
            8,
            "growth lamp",
            "thaumcraft_growth_lamp",
            new String[] { "getCharges" });
        checkBlock(
            world,
            X + 28,
            ConfigBlocks.blockMetalDevice,
            13,
            "fertility lamp",
            "thaumcraft_fertility_lamp",
            new String[] { "getCharges" });
        checkBlock(
            world,
            X + 30,
            ConfigBlocks.blockStoneDevice,
            14,
            "flux scrubber",
            "thaumcraft_flux_scrubber",
            new String[] { "getEssentia", "getCharges", "getPower" });
        checkBlock(
            world,
            X + 32,
            ConfigBlocks.blockMirror,
            0,
            "mirror",
            "thaumcraft_mirror",
            new String[] { "isLinked", "isLinkValid", "getLinkX", "getLinkY", "getLinkZ", "getLinkDim",
                "getInstability" });
        checkBlock(
            world,
            X + 34,
            ConfigBlocks.blockMirror,
            6,
            "essentia mirror",
            "thaumcraft_essentia_mirror",
            new String[] { "isLinked", "isLinkValid", "getLinkX", "getLinkY", "getLinkZ", "getLinkDim" });
        checkBlock(
            world,
            X + 36,
            ConfigBlocks.blockWarded,
            0,
            "warded block",
            "thaumcraft_warded",
            new String[] { "getOwnerId", "getDisguiseBlock", "getDisguiseMeta", "getLight", "isSafeToRemove" });
        checkBlock(
            world,
            X + 40,
            ConfigBlocks.blockStoneDevice,
            5,
            "wand pedestal",
            "thaumcraft_wand_pedestal",
            new String[] { "isDraining", "getDrainX", "getDrainY", "getDrainZ", "getDrainColor" });
        checkBlock(
            world,
            X + 42,
            ConfigBlocks.blockStoneDevice,
            13,
            "focal manipulator",
            "thaumcraft_focal_manipulator",
            new String[] { "getAspects", "getSize", "getUpgrade", "getRank", "isReset" });
        checkBlock(
            world,
            X + 44,
            ConfigBlocks.blockWoodenDevice,
            0,
            "bellows",
            "thaumcraft_bellows",
            new String[] { "getInflation", "getOrientation", "isOnVanillaFurnace", "isPowered" });
        checkBlock(
            world,
            X + 46,
            ConfigBlocks.blockStoneDevice,
            0,
            "alchemy furnace",
            "thaumcraft_alchemy_furnace",
            new String[] { "getAspects", "getVis", "getProgress", "getBurnProgress", "isBurning", "getSmeltTime" });
        checkBlock(
            world,
            X + 48,
            ConfigBlocks.blockAlchemyFurnace,
            0,
            "advanced alchemy furnace",
            "thaumcraft_advanced_alchemy_furnace",
            new String[] { "getAspects", "getVis", "getMaxVis", "getHeat", "getPower1", "getPower2", "getMaxPower",
                "isDestroy" });
        // Research tables are two-block structures and replace themselves when their partner is missing.
        // Place this last so a later neighbour update cannot remove it during the test setup.
        checkBlock(
            world,
            X + 50,
            ConfigBlocks.blockTable,
            2,
            "research table",
            "thaumcraft_research_table",
            new String[] { "getBonusAspects" });
        checkItemMetadata(world, X + 52);
        checkGolemMetadata(world, X + 54);
        checkBlock(
            world,
            X + 56,
            ConfigBlocks.blockTube,
            3,
            "filter tube",
            "thaumcraft_tube_filter",
            new String[] { "getAspectFilter", "getAspectFilterTag" });
        checkBlock(
            world,
            X + 58,
            ConfigBlocks.blockTube,
            4,
            "buffer tube",
            "thaumcraft_tube_buffer",
            new String[] { "getMaxAmount", "getStoredAmount" });
        checkBlock(
            world,
            X + 60,
            ConfigBlocks.blockTube,
            1,
            "valve tube",
            "thaumcraft_tube_valve",
            new String[] { "isOpen", "isPowered" });
        checkBlock(
            world,
            X + 62,
            ConfigBlocks.blockStoneDevice,
            2,
            "infusion matrix",
            "thaumcraft_infusion_matrix",
            new String[] { "isActive", "isCrafting", "getSymmetry", "getInstability", "getStartUp",
                "isValidLocation" });
        checkBlock(
            world,
            X + 64,
            ConfigBlocks.blockStoneDevice,
            3,
            "infusion pillar",
            "thaumcraft_infusion_pillar",
            new String[] { "getOrientation" });
        checkBlock(
            world,
            X + 66,
            ConfigBlocks.blockCosmeticSolid,
            3,
            "warding stone",
            "thaumcraft_warding_stone",
            new String[] { "isPowered" });
        checkBlock(
            world,
            X + 68,
            ConfigBlocks.blockCosmeticSolid,
            8,
            "node",
            "thaumcraft_node",
            new String[] { "getNodeType", "getNodeModifier", "getNodeId", "getAspectsBase", "getNodeVisBase" });
        checkBlock(
            world,
            X + 70,
            ConfigBlocks.blockMetalDevice,
            14,
            "vis relay",
            "thaumcraft_vis_relay",
            new String[] { "getAttunement", "getRange", "isSource", "getColor", "getOrientation" });
        checkBlock(
            world,
            X + 72,
            ConfigBlocks.blockStoneDevice,
            9,
            "node stabilizer",
            "thaumcraft_node_stabilizer",
            new String[] { "getLock", "getCount" });
        checkBlock(
            world,
            X + 74,
            ConfigBlocks.blockStoneDevice,
            11,
            "node converter",
            "thaumcraft_node_converter",
            new String[] { "getStatus", "getCount" });
        checkBlock(
            world,
            X + 76,
            ConfigBlocks.blockAiry,
            5,
            "energized node",
            "thaumcraft_energized_node",
            new String[] { "getNodeType", "getNodeModifier", "getAuraBase", "getRange", "getAttunement" });
    }

    private static void checkBlock(World world, int x, Block block, int meta, String label, String type,
        String[] methods) {
        world.setBlock(x, Y - 1, Z, Blocks.stone, 0, 3);
        world.setBlock(x, Y, Z, block, meta, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Thaumcraft integration: " + label + " resolves", peripheral != null);
        GameTestChecks
            .check("Thaumcraft integration: " + label + " type", IntegrationTestSupport.hasType(peripheral, type));
        for (String method : methods) {
            GameTestChecks.check(
                "Thaumcraft integration: " + label + " has " + method,
                IntegrationTestSupport.hasMethod(peripheral, method));
        }
    }

    private static void checkItemMetadata(World world, int x) {
        world.setBlock(x, Y, Z, Blocks.chest, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof IInventory)) {
            GameTestChecks.check("Thaumcraft integration: metadata chest exists", false);
            return;
        }
        IInventory inventory = (IInventory) tile;
        inventory.setInventorySlotContents(0, new ItemStack(ConfigItems.itemEssence));
        inventory.setInventorySlotContents(1, new ItemStack(ConfigItems.itemFocusFire));
        inventory.setInventorySlotContents(2, new ItemStack(ConfigItems.itemGoggles));
        inventory.setInventorySlotContents(3, new ItemStack(ConfigItems.itemAmuletRunic));
        ItemStack wandStack = new ItemStack(ConfigItems.itemWandCasting);
        ItemWandCasting wand = (ItemWandCasting) ConfigItems.itemWandCasting;
        wand.setRod(wandStack, ConfigItems.WAND_ROD_WOOD);
        wand.setCap(wandStack, ConfigItems.WAND_CAP_IRON);
        inventory.setInventorySlotContents(4, wandStack);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
        GameTestChecks.check("Thaumcraft integration: metadata chest resolves", peripheral != null);
        checkMetaKey(peripheral, 1, "essentia_container", "essentia container");
        checkMetaKey(peripheral, 2, "wand_focus", "wand focus");
        checkMetaKey(peripheral, 3, "goggles", "goggles");
        checkMetaKey(peripheral, 4, "runic", "runic");
        checkMetaKey(peripheral, 5, "wand", "wand");
    }

    private static void checkMetaKey(IPeripheral peripheral, int slot, String key, String label) {
        Object[] result = IntegrationTestSupport.call(peripheral, "getItemMeta", slot);
        GameTestChecks.check(
            "Thaumcraft integration: " + label + " metadata is present",
            result != null && result[0] instanceof Map && ((Map<?, ?>) result[0]).containsKey(key));
    }

    private static void checkGolemMetadata(World world, int x) {
        EntityGolemBase golem = new EntityGolemBase(world, EnumGolemType.WOOD, false);
        golem.setPosition(x + 0.5D, Y, Z + 0.5D);
        world.spawnEntityInWorld(golem);
        Map<Object, Object> details = new java.util.LinkedHashMap<>();
        EntityMetadata.append(golem, details);
        GameTestChecks
            .check("Thaumcraft integration: golem metadata is registered", details.get("golem") instanceof Map);
        golem.setDead();
    }
}
