package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceGuiHandler;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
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
        NetworkRegistry.INSTANCE.registerGuiHandler(FuzziPeripherals.instance, new PlayerInterfaceGuiHandler());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.playerInterfaceCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.playerInterface),
            "IGI",
            "GCG",
            "IGI",
            'I',
            Items.iron_ingot,
            'G',
            Blocks.glass,
            'C',
            Items.comparator);
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.permissionCard),
            "PIP",
            "IRI",
            "PIP",
            'P',
            Items.paper,
            'I',
            Items.iron_ingot,
            'R',
            Items.redstone);
    }
}
