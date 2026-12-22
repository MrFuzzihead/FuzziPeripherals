package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.selector.ItemSelectorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

public final class ItemSelectorModule implements IModule {

    @Override
    public String getId() {
        return "item_selector";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.itemSelectorEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerItemSelector();
        AdapterRegistry.register(new ItemSelectorAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (ContentRegistry.itemSelector == null || !Config.itemSelectorCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.itemSelector),
                "IGI",
                "GSG",
                "IGI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'G',
                RecipeIngredients.ore("paneGlass", Blocks.glass_pane),
                'S',
                RecipeIngredients.ore("dustRedstone", Items.redstone)));
    }
}
