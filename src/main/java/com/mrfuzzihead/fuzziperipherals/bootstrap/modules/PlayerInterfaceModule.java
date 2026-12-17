package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Combined remote player access and local PIM plate. */
public final class PlayerInterfaceModule implements IModule {

    @Override
    public String getId() {
        return "player_interface";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.playerInterfaceEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerPlayerInterface();
        AdapterRegistry.register(new PlayerInterfaceAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.playerInterfaceCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.playerInterface),
                "IGI",
                "GCG",
                "IGI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'G',
                RecipeIngredients.ore("blockGlass", Blocks.glass),
                'C',
                Items.comparator));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.permissionCard),
                "PIP",
                "IRI",
                "PIP",
                'P',
                RecipeIngredients.ore("paper", Items.paper),
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone)));

        // A card in the crafting grid by itself returns a blank card. This is intentionally
        // shapeless and matches regardless of the card's NBT, so any bound/configured card can be reset.
        GameRegistry.addShapelessRecipe(
            new ItemStack(ContentRegistry.permissionCard),
            new ItemStack(ContentRegistry.permissionCard));
    }
}
