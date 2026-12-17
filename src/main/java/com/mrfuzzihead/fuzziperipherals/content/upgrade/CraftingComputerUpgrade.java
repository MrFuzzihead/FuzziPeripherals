package com.mrfuzzihead.fuzziperipherals.content.upgrade;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.items.ComputerItemFactory;
import dan200.computercraft.shared.computer.items.IComputerItem;
import dan200.computercraft.shared.computer.items.ItemComputer;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;
import dan200.computercraft.shared.turtle.items.ItemTurtleBase;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;

/**
 * Inventory upgrade recipe: a normal computer/turtle/pocket computer plus the upgrade item becomes the advanced
 * variant, retaining ID, label and the type-specific extras. Turtles additionally require seven gold ingots (one per
 * crafting slot, matching the crafting grid semantics).
 *
 * <p>
 * The CC:Tweaked 1.120 direct forms are also accepted: seven gold ingots around/below a computer or pocket computer,
 * or seven gold ingots plus a gold block for a turtle. The upgrade item remains the CCTweaks-compatible form and is
 * required for the in-place item action.
 * </p>
 */
public class CraftingComputerUpgrade implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting inventory, World world) {
        return getComputerStack(inventory) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inventory) {
        ItemStack computerStack = getComputerStack(inventory);
        if (computerStack == null) {
            return null;
        }

        IComputerItem computerItem = (IComputerItem) computerStack.getItem();
        int id = computerItem.getComputerID(computerStack);
        String label = computerItem.getLabel(computerStack);

        if (computerItem instanceof ItemComputer) {
            return ComputerItemFactory.create(id, label, ComputerFamily.Advanced);
        }
        if (computerItem instanceof ItemTurtleBase) {
            ItemTurtleBase turtle = (ItemTurtleBase) computerItem;
            return TurtleItemFactory.create(
                id,
                label,
                turtle.getColour(computerStack),
                ComputerFamily.Advanced,
                turtle.getUpgrade(computerStack, TurtleSide.Left),
                turtle.getUpgrade(computerStack, TurtleSide.Right),
                turtle.getFuelLevel(computerStack),
                turtle.getOverlay(computerStack),
                turtle.getHatOverlay(computerStack));
        }
        if (computerItem instanceof ItemPocketComputer) {
            ItemPocketComputer pocket = (ItemPocketComputer) computerItem;
            ItemStack result = PocketComputerItemFactory
                .create(id, label, ComputerFamily.Advanced, pocket.getHasModem(computerStack));
            if (result == null) {
                return null;
            }

            // PocketComputerItemFactory knows the wireless-modem flag but not the other upgrade ids or their data.
            int upgrade = pocket.getUpgrade(computerStack);
            NBTTagCompound source = computerStack.getTagCompound();
            if (upgrade > 0 && source != null) {
                NBTTagCompound tag = result.getTagCompound();
                if (tag == null) {
                    tag = new NBTTagCompound();
                    result.setTagCompound(tag);
                }
                tag.setInteger("upgrade", upgrade);
                if (source.hasKey("upgradeData")) {
                    tag.setTag(
                        "upgradeData",
                        source.getTag("upgradeData")
                            .copy());
                }
            }
            return result;
        }
        return null;
    }

    private static ItemStack getComputerStack(InventoryCrafting crafting) {
        ItemStack computerStack = null;
        boolean hasUpgrade = false;
        int gold = 0;
        boolean hasGoldBlock = false;

        for (int i = 0; i < crafting.getSizeInventory(); i++) {
            ItemStack stack = crafting.getStackInSlot(i);
            if (stack == null) {
                continue;
            }
            Item item = stack.getItem();
            if (isOre(stack, "ingotGold")) {
                // Count slots, not stack size: a vanilla crafting grid consumes one item per slot.
                gold++;
            } else if (isOre(stack, "blockGold")) {
                hasGoldBlock = true;
            } else if (item instanceof IComputerItem) {
                if (!(item instanceof ItemComputer) && !(item instanceof ItemTurtleBase)
                    && !(item instanceof ItemPocketComputer)) {
                    return null;
                }
                if (computerStack != null || ((IComputerItem) item).getFamily(stack) != ComputerFamily.Normal) {
                    return null;
                }
                computerStack = stack;
            } else if (item instanceof ItemComputerUpgrade) {
                if (hasUpgrade) {
                    return null;
                }
                hasUpgrade = true;
            }
        }

        if (computerStack == null) {
            return null;
        }

        boolean turtle = computerStack.getItem() instanceof ItemTurtleBase;
        if (hasUpgrade) {
            return !turtle || gold >= 7 ? computerStack : null;
        }

        // CC:Tweaked-style direct recipes, without the upgrade item.
        if (gold < 7) {
            return null;
        }
        return !turtle || hasGoldBlock ? computerStack : null;
    }

    private static boolean isOre(ItemStack stack, String oreName) {
        if (stack == null) {
            return false;
        }
        for (ItemStack ore : OreDictionary.getOres(oreName)) {
            if (OreDictionary.itemMatches(ore, stack, false)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getRecipeSize() {
        return 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ComputerItemFactory.create(-1, null, ComputerFamily.Advanced);
    }
}
