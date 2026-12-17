package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.upgrade.CraftingComputerUpgrade;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The computer upgrade item and its recipes.
 */
public final class ComputerUpgradeModule implements IModule {

    @Override
    public String getId() {
        return "computer_upgrade";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.computerUpgradeEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerComputerUpgrade();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.computerUpgradeCrafting) {
            return;
        }

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.computerUpgrade),
                "GGG",
                "GSG",
                "GSG",
                'G',
                RecipeIngredients.ore("ingotGold", Items.gold_ingot),
                'S',
                RecipeIngredients.ore("stone", Blocks.stone)));

        RecipeSorter.register(
            "fuzziperipherals:computer_upgrade_crafting",
            CraftingComputerUpgrade.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new CraftingComputerUpgrade());
    }
}
