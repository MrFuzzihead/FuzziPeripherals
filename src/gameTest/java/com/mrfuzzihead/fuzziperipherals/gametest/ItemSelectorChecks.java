package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;

import dan200.computercraft.api.peripheral.IPeripheral;

/** Real block/peripheral checks for the item selector, including persistence and ghost display slots. */
final class ItemSelectorChecks {

    private static final int X = 110;
    private static final int Y = 120;
    private static final int Z = 8;

    private ItemSelectorChecks() {}

    static void run(World world) {
        if (!Config.itemSelectorEnabled || ContentRegistry.itemSelector == null) {
            return;
        }
        IntegrationTestSupport.placeStack(world, X, Y, Z, new ItemStack(ContentRegistry.itemSelector));
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("item selector resolves", p != null);
        GameTestChecks.check("item selector type is item_selector", p != null && "item_selector".equals(p.getType()));
        GameTestChecks.check(
            "item selector has the OpenPeripheral alias",
            IntegrationTestSupport.hasType(p, "openperipheral_selector"));
        GameTestChecks.check("item selector exposes getSlot", IntegrationTestSupport.hasMethod(p, "getSlot"));
        GameTestChecks.check("item selector exposes setSlot", IntegrationTestSupport.hasMethod(p, "setSlot"));
        GameTestChecks.check("item selector exposes getSlots", IntegrationTestSupport.hasMethod(p, "getSlots"));
        GameTestChecks.check("item selector exposes setSlots", IntegrationTestSupport.hasMethod(p, "setSlots"));
        GameTestChecks.check("item selector exposes clear", IntegrationTestSupport.hasMethod(p, "clear"));
        GameTestChecks.check("item selector exposes getGridSize", IntegrationTestSupport.hasMethod(p, "getGridSize"));

        Object[] set = IntegrationTestSupport.call(p, "setSlot", 1, new ItemStack(Items.apple, 5));
        GameTestChecks.check("item selector setSlot succeeds", set != null && Boolean.TRUE.equals(set[0]));
        Object[] slot = IntegrationTestSupport.call(p, "getSlot", 1);
        GameTestChecks.check(
            "item selector returns a display item",
            slot != null && slot[0] instanceof Map
                && Integer.valueOf(1)
                    .equals(((Map<?, ?>) slot[0]).get("count")));
        Object[] grid = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector grid is one",
            grid != null && Integer.valueOf(1)
                .equals(grid[0]));

        Map<Integer, ItemStack> slots = new LinkedHashMap<>();
        slots.put(2, new ItemStack(Blocks.stone));
        Object[] setSlots = IntegrationTestSupport.call(p, "setSlots", slots);
        GameTestChecks.check("item selector setSlots succeeds", setSlots != null && Boolean.TRUE.equals(setSlots[0]));
        Object[] grid2 = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector grid is two",
            grid2 != null && Integer.valueOf(2)
                .equals(grid2[0]));

        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("item selector tile exists", tile instanceof TileItemSelector);
        if (!(tile instanceof TileItemSelector)) {
            return;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        GameTestChecks.check("item selector one-based slot works", selector.getDisplay(1) != null);
        GameTestChecks
            .check("item selector click maps to the display", selector.getClickedSlot(1, 0.7F, 0.5F, 0.7F) == 1);

        NBTTagCompound tag = new NBTTagCompound();
        selector.writeToNBT(tag);
        TileItemSelector loaded = new TileItemSelector();
        loaded.readFromNBT(tag);
        GameTestChecks.check("item selector NBT round-trip", loaded.getDisplay(1) != null);

        Object[] cleared = IntegrationTestSupport.call(p, "clear");
        GameTestChecks.check("item selector clear succeeds", cleared != null && Boolean.TRUE.equals(cleared[0]));
        Object[] emptyGrid = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector clears the grid",
            emptyGrid != null && Integer.valueOf(0)
                .equals(emptyGrid[0]));

        InventoryCrafting recipeGrid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        ItemStack[] recipe = new ItemStack[] { new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane),
            new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane), new ItemStack(Items.redstone),
            new ItemStack(Blocks.glass_pane), new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane),
            new ItemStack(Items.iron_ingot) };
        for (int i = 0; i < recipe.length; i++) {
            recipeGrid.setInventorySlotContents(i, recipe[i]);
        }
        ItemStack crafted = CraftingManager.getInstance()
            .findMatchingRecipe(recipeGrid, world);
        GameTestChecks.check(
            "item selector recipe is registered",
            crafted != null
                && crafted.getItem() == net.minecraft.item.Item.getItemFromBlock(ContentRegistry.itemSelector));

        world.setBlockToAir(X, Y, Z);
        world.setBlockToAir(X, Y - 1, Z);
    }
}
