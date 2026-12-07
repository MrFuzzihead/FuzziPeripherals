package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.TeleporterAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Teleporter anchor, linker and link-capacity upgrade. */
public final class TeleporterModule implements IModule {

    @Override
    public String getId() {
        return "teleporter";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.teleporterEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerTeleporter();
        AdapterRegistry.register(new TeleporterAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.teleporterCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.teleporter),
            "PEP",
            "EOE",
            "PEP",
            'P',
            Items.ender_pearl,
            'E',
            Items.ender_eye,
            'O',
            Blocks.obsidian);
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.teleporterLinker),
            "IRI",
            "RER",
            "IRI",
            'I',
            Items.iron_ingot,
            'R',
            Items.redstone,
            'E',
            Items.ender_pearl);
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.teleporterUpgrade),
            "ERE",
            "RTR",
            "ERE",
            'E',
            Items.ender_eye,
            'R',
            Items.redstone,
            'T',
            new ItemStack(ContentRegistry.teleporter));
    }
}
