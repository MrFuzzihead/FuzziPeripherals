package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineContent;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Optional Railcraft routing-ticket machine. */
public final class TicketMachineModule implements IModule {

    @Override
    public String getId() {
        return "ticket_machine";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.ticketMachineEnabled
            && Loader.isModLoaded("Railcraft");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        TicketMachineContent.register();
        AdapterRegistry.register(new TicketMachineAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.ticketMachineCrafting) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(TicketMachineContent.ticketMachine),
                "III",
                "IGI",
                "III",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'G',
                RecipeIngredients.ore("paneGlass", Blocks.glass_pane)));
    }
}
