package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketContainerRecipe;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketContainerUpgrade;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import dan200.computercraft.api.ComputerCraftAPI;

/** Registers the pocket peripheral container and its recipes. */
public final class PocketContainerModule implements IModule {

    @Override
    public String getId() {
        return "pocket_container";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.peripheralRackEnabled && Config.pocketContainerEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ComputerCraftAPI.registerPocketUpgrade(new PocketContainerUpgrade());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (ContentRegistry.peripheralRack == null) {
            return;
        }
        ItemStack rack = new ItemStack(ContentRegistry.peripheralRack);
        @SuppressWarnings("unchecked")
        List<net.minecraft.item.crafting.IRecipe> recipes = CraftingManager.getInstance()
            .getRecipeList();
        recipes.add(0, new PocketContainerRecipe(rack));
    }
}
