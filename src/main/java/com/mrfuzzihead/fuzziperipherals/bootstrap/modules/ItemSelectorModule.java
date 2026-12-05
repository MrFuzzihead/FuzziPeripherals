package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.selector.ItemSelectorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.selector.ItemSelectorGuiHandler;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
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
        NetworkRegistry.INSTANCE.registerGuiHandler(FuzziPeripherals.instance, new ItemSelectorGuiHandler());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.itemSelectorCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.itemSelector),
            "IGI",
            "GSG",
            "IGI",
            'I',
            Items.iron_ingot,
            'G',
            Blocks.glass_pane,
            'S',
            Items.redstone);
    }
}
