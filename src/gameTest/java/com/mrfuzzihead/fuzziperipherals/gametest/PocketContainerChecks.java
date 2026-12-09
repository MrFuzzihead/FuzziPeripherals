package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketContainerRecipe;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketContainerUpgrade;

import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.pocket.PocketUpgrades;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;

/** Registration and crafting checks for the pocket peripheral container. */
final class PocketContainerChecks {

    private PocketContainerChecks() {}

    static void run() {
        GameTestChecks.check("pocket container: module loaded", ModuleRegistry.isLoaded("pocket_container"));
        GameTestChecks.check(
            "pocket container: upgrade registered",
            PocketUpgrades.getUpgrade(PocketContainerUpgrade.UPGRADE_ID) != null);
        if (ContentRegistry.peripheralRack == null) {
            GameTestChecks.check("pocket container: rack item exists", false);
            return;
        }
        ItemStack rack = new ItemStack(ContentRegistry.peripheralRack);
        InventoryCrafting inventory = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        inventory.setInventorySlotContents(0, PocketComputerItemFactory.create(-1, null, ComputerFamily.Normal, false));
        inventory.setInventorySlotContents(1, rack);
        ItemStack installed = new PocketContainerRecipe(rack).getCraftingResult(inventory);
        GameTestChecks.check(
            "pocket container: rack installs on a pocket computer",
            installed != null && installed.getTagCompound() != null
                && installed.getTagCompound()
                    .getInteger("upgrade") == PocketContainerUpgrade.UPGRADE_ID);
    }
}
