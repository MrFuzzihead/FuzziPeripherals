package com.mrfuzzihead.fuzziperipherals.content.pocket;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.shared.pocket.PocketUpgrades;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** Installs the pocket container and adds contained pocket upgrades to its namespaced NBT list. */
public final class PocketContainerRecipe implements IRecipe {

    private final ItemStack containerItem;

    public PocketContainerRecipe(ItemStack containerItem) {
        this.containerItem = containerItem;
    }

    @Override
    public boolean matches(InventoryCrafting inventory, World world) {
        return getCraftingResult(inventory) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inventory) {
        ItemStack computer = null;
        ItemStack other = null;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack == null) {
                continue;
            }
            if (stack.getItem() instanceof ItemPocketComputer) {
                if (computer != null) {
                    return null;
                }
                computer = stack;
            } else {
                if (other != null) {
                    return null;
                }
                other = stack;
            }
        }
        if (computer == null || other == null) {
            return null;
        }

        ItemStack result = computer.copy();
        int existing = upgradeId(result);
        if (existing == PocketContainerUpgrade.UPGRADE_ID) {
            int id = pocketUpgradeId(other);
            if (id < 0 || id == PocketContainerUpgrade.UPGRADE_ID) {
                return null;
            }
            if (PocketContainerNbt.get(result)
                .contains(id)) {
                return null;
            }
            if (PocketContainerNbt.get(result)
                .size() >= Config.pocketContainerSlots) {
                return null;
            }
            PocketContainerNbt.add(result, id);
            return result;
        }

        if (existing >= 0 || !other.isItemEqual(containerItem)) {
            return null;
        }
        if (result.getTagCompound() == null) {
            result.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        }
        result.getTagCompound()
            .setInteger("upgrade", PocketContainerUpgrade.UPGRADE_ID);
        return result;
    }

    private static int upgradeId(ItemStack stack) {
        if (stack.getTagCompound() == null) {
            return -1;
        }
        return stack.getTagCompound()
            .hasKey("upgrade")
                ? stack.getTagCompound()
                    .getInteger("upgrade")
                : -1;
    }

    private static int pocketUpgradeId(ItemStack stack) {
        for (dan200.computercraft.api.pocket.IPocketUpgrade upgrade : PocketUpgrades.getRegisteredUpgrades()) {
            if (upgrade.getUpgradeID() != PocketContainerUpgrade.UPGRADE_ID && upgrade.getUpgradeData(stack) != null) {
                return upgrade.getUpgradeID();
            }
        }
        return -1;
    }

    @Override
    public int getRecipeSize() {
        return 9;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(new ItemPocketComputer());
    }
}
