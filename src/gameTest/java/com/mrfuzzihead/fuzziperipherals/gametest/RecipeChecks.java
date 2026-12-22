package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionContent;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineContent;
import com.mrfuzzihead.fuzziperipherals.content.upgrade.CraftingComputerUpgrade;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.items.ComputerItemFactory;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;

/** Recipe registration, sensor/environment recipes and ore dictionary ingredient checks. */
final class RecipeChecks {

    private RecipeChecks() {}

    static void run(World world) {
        checkOreBackedRecipe("sensor", ContentRegistry.sensor, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("environment_sensor", ContentRegistry.environmentSensor, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("computer_upgrade", ContentRegistry.computerUpgrade, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("glasses", ContentRegistry.glasses, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("wireless_keyboard", ContentRegistry.wirelessKeyboard, 0, ShapelessOreRecipe.class);
        checkOreBackedRecipe("player_interface", ContentRegistry.playerInterface, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("permission_card", ContentRegistry.permissionCard, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("peripheral_rack", ContentRegistry.peripheralRack, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("teleporter", ContentRegistry.teleporter, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("teleporter_linker", ContentRegistry.teleporterLinker, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("teleporter_upgrade", ContentRegistry.teleporterUpgrade, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("tool_host", ContentRegistry.toolHost, 0, ShapedOreRecipe.class);
        checkOreBackedRecipe("tool_manipulator", ContentRegistry.toolHost, 1, ShapedOreRecipe.class);
        if (ContentRegistry.itemSelector != null && Config.itemSelectorCrafting) {
            checkOreBackedRecipe("item_selector", ContentRegistry.itemSelector, 0, ShapedOreRecipe.class);
        }
        if (PocketMotionContent.motionDetector != null) {
            checkOreBackedRecipe("motion_detector", PocketMotionContent.motionDetector, 0, ShapedOreRecipe.class);
        }
        if (TicketMachineContent.ticketMachine != null) {
            checkOreBackedRecipe("ticket_machine", TicketMachineContent.ticketMachine, 0, ShapedOreRecipe.class);
        }
        if (ContentRegistry.meBridge != null) {
            checkOreBackedRecipe("me_bridge", ContentRegistry.meBridge, 0, ShapedOreRecipe.class);
        }
        if (Config.neuralEnabled && ContentRegistry.neuralInterface != null) {
            checkOreBackedRecipe("neural_interface", ContentRegistry.neuralInterface, 0, ShapedOreRecipe.class);
        }

        check("sensor recipe uses obsidian ore dictionary", oreContains("obsidian", Blocks.obsidian));
        check("sensor recipe uses stickWood ore dictionary", oreContains("stickWood", Items.stick));
        check("environment recipe uses ingotIron ore dictionary", oreContains("ingotIron", Items.iron_ingot));
        check("environment recipe uses dustRedstone ore dictionary", oreContains("dustRedstone", Items.redstone));
        check("glasses recipe uses enderPearl ore dictionary", oreContains("enderPearl", Items.ender_pearl));
        check("wireless keyboard recipe uses bone ore dictionary", oreContains("bone", Items.bone));
        check("permission card recipe uses paper ore dictionary", oreContains("paper", Items.paper));
        check("peripheral rack recipe uses chestWood ore dictionary", oreContains("chestWood", Blocks.chest));

        InventoryCrafting sensorGrid = grid(
            new ItemStack(Blocks.obsidian),
            new ItemStack(Blocks.obsidian),
            new ItemStack(Blocks.obsidian),
            null,
            new ItemStack(Items.stick),
            null,
            new ItemStack(Blocks.stone_slab),
            new ItemStack(Blocks.stone_slab),
            new ItemStack(Blocks.stone_slab));
        check(
            "sensor recipe crafts the sensor block",
            crafts(sensorGrid, world, Item.getItemFromBlock(ContentRegistry.sensor)));

        InventoryCrafting environmentGrid = grid(
            new ItemStack(Items.iron_ingot),
            new ItemStack(Items.ender_eye),
            new ItemStack(Items.iron_ingot),
            new ItemStack(Items.redstone),
            new ItemStack(Items.map),
            new ItemStack(Items.redstone),
            new ItemStack(Items.iron_ingot),
            new ItemStack(Items.redstone),
            new ItemStack(Items.iron_ingot));
        check(
            "environment_sensor recipe crafts the environment sensor block",
            crafts(environmentGrid, world, Item.getItemFromBlock(ContentRegistry.environmentSensor)));

        // Forge registers stained glass and stained glass panes in the blockGlass/paneGlass ore entries.
        if (ContentRegistry.playerInterface != null) {
            InventoryCrafting glassGrid = grid(
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass, 1, 14),
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass, 1, 14),
                new ItemStack(Items.comparator),
                new ItemStack(Blocks.stained_glass, 1, 14),
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass, 1, 14),
                new ItemStack(Items.iron_ingot));
            check(
                "player interface recipe accepts ore dictionary stained glass",
                crafts(glassGrid, world, Item.getItemFromBlock(ContentRegistry.playerInterface)));
        }
        if (ContentRegistry.itemSelector != null && Config.itemSelectorCrafting) {
            InventoryCrafting paneGrid = grid(
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass_pane, 1, 14),
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass_pane, 1, 14),
                new ItemStack(Items.redstone),
                new ItemStack(Blocks.stained_glass_pane, 1, 14),
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass_pane, 1, 14),
                new ItemStack(Items.iron_ingot));
            check(
                "item selector recipe accepts ore dictionary stained glass panes",
                crafts(paneGrid, world, Item.getItemFromBlock(ContentRegistry.itemSelector)));
        }
        if (Config.neuralEnabled && Config.neuralCrafting && ContentRegistry.neuralInterface != null) {
            check("neural_interface recipe uses ingotGold ore dictionary", oreContains("ingotGold", Items.gold_ingot));
            check(
                "neural_interface recipe uses enderPearl ore dictionary",
                oreContains("enderPearl", Items.ender_pearl));
            check(
                "neural_interface recipe uses dustRedstone ore dictionary",
                oreContains("dustRedstone", Items.redstone));
            InventoryCrafting neuralGrid = grid(
                new ItemStack(Items.gold_ingot),
                new ItemStack(Items.ender_pearl),
                new ItemStack(Items.gold_ingot),
                new ItemStack(Items.ender_pearl),
                new ItemStack(Item.getItemFromBlock(ComputerCraft.Blocks.computer), 1, 16384),
                new ItemStack(Items.ender_pearl),
                new ItemStack(Items.gold_ingot),
                new ItemStack(Items.redstone),
                new ItemStack(Items.gold_ingot));
            ItemStack neuralResult = CraftingManager.getInstance()
                .findMatchingRecipe(neuralGrid, world);
            check(
                "neural_interface recipe crafts a fresh plain item",
                neuralResult != null && neuralResult.getItem() == ContentRegistry.neuralInterface
                    && neuralResult.stackSize == 1
                    && neuralResult.getTagCompound() == null);
        }

        if (Config.neuralEnabled && Config.neuralCrafting) {
            checkOreBackedRecipe("neural_control_chip", ContentRegistry.neuralControlChip, 0, ShapedOreRecipe.class);
            checkOreBackedRecipe("peripheral_bay", ContentRegistry.peripheralBay, 0, ShapedOreRecipe.class);
            checkOreBackedRecipe("neural_link", ContentRegistry.neuralLink, 0, ShapedOreRecipe.class);
            if (ContentRegistry.neuralControlChip != null) {
                InventoryCrafting controlGrid = grid(
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.ender_pearl),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot));
                ItemStack controlResult = CraftingManager.getInstance()
                    .findMatchingRecipe(controlGrid, world);
                check(
                    "neural_control_chip recipe crafts a fresh physical module item",
                    controlResult != null && controlResult.getItem() == ContentRegistry.neuralControlChip
                        && controlResult.stackSize == 1
                        && controlResult.getTagCompound() == null);
            }
            if (ContentRegistry.peripheralBay != null) {
                InventoryCrafting bayGrid = grid(
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.gold_ingot),
                    new ItemStack(Blocks.chest),
                    new ItemStack(Items.gold_ingot),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot));
                ItemStack bayResult = CraftingManager.getInstance()
                    .findMatchingRecipe(bayGrid, world);
                check(
                    "peripheral_bay recipe crafts a fresh physical module item",
                    bayResult != null && bayResult.getItem() == ContentRegistry.peripheralBay
                        && bayResult.stackSize == 1
                        && bayResult.getTagCompound() == null);
            }
            if (ContentRegistry.neuralLink != null) {
                InventoryCrafting linkGrid = grid(
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.diamond),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot),
                    new ItemStack(Items.redstone),
                    new ItemStack(Items.iron_ingot));
                ItemStack linkResult = CraftingManager.getInstance()
                    .findMatchingRecipe(linkGrid, world);
                check(
                    "neural_link recipe crafts a fresh physical module item",
                    linkResult != null && linkResult.getItem() == ContentRegistry.neuralLink
                        && linkResult.stackSize == 1
                        && linkResult.getTagCompound() == null);
            }
        }

        if (Config.glassesCrafting && ContentRegistry.glasses != null) {
            InventoryCrafting glassesGrid = grid(
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.glowstone),
                new ItemStack(Items.iron_ingot),
                new ItemStack(ComputerCraft.Blocks.peripheral, 1, 1),
                new ItemStack(Items.ender_pearl),
                new ItemStack(Items.iron_ingot),
                new ItemStack(Blocks.stained_glass_pane, 1, 14),
                new ItemStack(Items.redstone),
                new ItemStack(Blocks.stained_glass_pane, 1, 14));
            check(
                "glasses recipe accepts ore dictionary stained glass panes",
                crafts(glassesGrid, world, ContentRegistry.glasses));
        }

        checkComputerUpgradeOreDictionary(world);
    }

    private static void checkOreBackedRecipe(String name, Block block, int damage, Class<?> expectedRecipeType) {
        if (block == null) {
            GameTestChecks.check(name + " recipe item exists", false);
            return;
        }
        checkOreBackedRecipe(name, Item.getItemFromBlock(block), damage, expectedRecipeType);
    }

    private static void checkOreBackedRecipe(String name, Item item, int damage, Class<?> expectedRecipeType) {
        if (item == null) {
            GameTestChecks.check(name + " recipe item exists", false);
            return;
        }
        IRecipe recipe = findRecipe(item, damage);
        GameTestChecks.check(
            name + " recipe is registered as " + expectedRecipeType.getSimpleName(),
            expectedRecipeType.isInstance(recipe));
    }

    private static void checkComputerUpgradeOreDictionary(World world) {
        ItemStack altIngot = new ItemStack(Items.brick);
        ItemStack altBlock = new ItemStack(Blocks.brick_block);
        OreDictionary.registerOre("ingotGold", altIngot);
        OreDictionary.registerOre("blockGold", altBlock);

        CraftingComputerUpgrade recipe = new CraftingComputerUpgrade();
        ItemStack computer = ComputerItemFactory.create(901, "ore-computer", ComputerFamily.Normal);
        ItemStack crafted = recipe.getCraftingResult(grid(computer, new ItemStack(ContentRegistry.computerUpgrade)));
        GameTestChecks.check(
            "computer upgrade recipe accepts ore dictionary gold ingot",
            crafted != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) crafted.getItem()).getFamily(crafted)
                    == ComputerFamily.Advanced);

        ItemStack[] directGrid = new ItemStack[8];
        directGrid[0] = ComputerItemFactory.create(902, "ore-direct", ComputerFamily.Normal);
        for (int i = 1; i < 8; i++) {
            directGrid[i] = altIngot.copy();
        }
        ItemStack direct = recipe.getCraftingResult(grid(directGrid));
        GameTestChecks.check(
            "direct computer upgrade recipe accepts ore dictionary gold ingot",
            direct != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) direct.getItem()).getFamily(direct)
                    == ComputerFamily.Advanced);

        ItemStack[] turtleGrid = new ItemStack[9];
        turtleGrid[0] = TurtleItemFactory
            .create(903, "ore-turtle", null, ComputerFamily.Normal, null, null, 5, null, null);
        for (int i = 1; i < 8; i++) {
            turtleGrid[i] = altIngot.copy();
        }
        turtleGrid[8] = altBlock.copy();
        ItemStack turtle = recipe.getCraftingResult(grid(turtleGrid));
        GameTestChecks.check(
            "direct turtle upgrade recipe accepts ore dictionary gold block",
            turtle != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) turtle.getItem()).getFamily(turtle)
                    == ComputerFamily.Advanced);
    }

    private static boolean oreContains(String oreName, Item item) {
        return oreContains(oreName, new ItemStack(item));
    }

    private static boolean oreContains(String oreName, Block block) {
        return oreContains(oreName, new ItemStack(block));
    }

    private static boolean oreContains(String oreName, ItemStack stack) {
        for (ItemStack ore : OreDictionary.getOres(oreName)) {
            if (OreDictionary.itemMatches(ore, stack, false)) {
                return true;
            }
        }
        return false;
    }

    private static boolean crafts(InventoryCrafting grid, World world, Item expected) {
        ItemStack result = CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        return result != null && result.getItem() == expected;
    }

    private static IRecipe findRecipe(Item item, int damage) {
        for (Object entry : CraftingManager.getInstance()
            .getRecipeList()) {
            if (!(entry instanceof IRecipe)) {
                continue;
            }
            IRecipe recipe = (IRecipe) entry;
            ItemStack output = recipe.getRecipeOutput();
            if (output != null && output.getItem() == item && output.getItemDamage() == damage) {
                return recipe;
            }
        }
        return null;
    }

    private static InventoryCrafting grid(ItemStack... stacks) {
        InventoryCrafting crafting = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length && i < 9; i++) {
            crafting.setInventorySlotContents(i, stacks[i]);
        }
        return crafting;
    }

    private static void check(String name, boolean condition) {
        GameTestChecks.check(name, condition);
    }
}
