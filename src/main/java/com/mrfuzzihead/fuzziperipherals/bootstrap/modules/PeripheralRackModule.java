package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.rack.PeripheralRackAdapter;
import com.mrfuzzihead.fuzziperipherals.content.rack.PeripheralRackGuiHandler;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.ComputerCraft;

/** Peripheral rack block, module adapter and GUI. */
public final class PeripheralRackModule implements IModule {

    @Override
    public String getId() {
        return "peripheral_rack";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.peripheralRackEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerPeripheralRack();
        AdapterRegistry.register(new PeripheralRackAdapter());
        NetworkRegistry.INSTANCE.registerGuiHandler(FuzziPeripherals.instance, new PeripheralRackGuiHandler());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.peripheralRackCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ItemStack(ContentRegistry.peripheralRack),
            "IRI",
            "RCR",
            "IMI",
            'I',
            Items.iron_ingot,
            'R',
            Items.redstone,
            'C',
            Blocks.chest,
            'M',
            new ItemStack(ComputerCraft.Blocks.cable, 1, 1));
    }
}
