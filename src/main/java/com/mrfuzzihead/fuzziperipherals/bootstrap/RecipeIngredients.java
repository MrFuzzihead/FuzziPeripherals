package com.mrfuzzihead.fuzziperipherals.bootstrap;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Ore dictionary recipe ingredient helper. Common Forge ore names are used directly; names without a vanilla Forge
 * entry (such as enderPearl or obsidian) get the vanilla stack registered as a fallback while still accepting entries
 * contributed by other mods.
 */
public final class RecipeIngredients {

    private RecipeIngredients() {}

    public static Object ore(String oreName, Item item) {
        return ore(oreName, new ItemStack(item));
    }

    public static Object ore(String oreName, Block block) {
        return ore(oreName, new ItemStack(block));
    }

    public static Object ore(String oreName, ItemStack stack) {
        if (stack == null) {
            return oreName;
        }
        boolean present = false;
        for (ItemStack existing : OreDictionary.getOres(oreName)) {
            if (OreDictionary.itemMatches(existing, stack, false)) {
                present = true;
                break;
            }
        }
        if (!present) {
            OreDictionary.registerOre(oreName, stack);
        }
        return oreName;
    }
}
