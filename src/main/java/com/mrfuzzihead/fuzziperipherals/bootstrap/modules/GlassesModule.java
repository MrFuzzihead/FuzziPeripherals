package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindingEvents;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesPocketHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.binding.BindingNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.core.lua.lib.LuaEnvironment;

/** Glasses module: item, fixed-Computer/Turtle host API, debug host, adapter and S2C channel. */
public final class GlassesModule implements IModule {

    @Override
    public String getId() {
        return "glasses";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.glassesEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat.registerSlot();
        ContentRegistry.registerGlasses();
        HeldBindings.registerBindable(ContentRegistry.glasses);
        MinecraftForge.EVENT_BUS.register(new HeldBindingEvents());
        AdapterRegistry.register(new GlassesPocketHostAdapter());
        AdapterRegistry.register(new GlassesHostAdapter());
        LuaEnvironment.instance.registerAPI(new GlassesComputerApiFactory());
        GlassesNetwork.init();
        BindingNetwork.init();
        GlassesServerEvents.init();
        GlassesCaptureEvents.init();
        GlassesResolutionEvents.init();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.glassesCrafting) {
            return;
        }
        ItemStack wirelessModem = new ItemStack(ComputerCraft.Blocks.peripheral, 1, 1);
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.glasses),
                "IGI",
                "WEI",
                "PRP",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'G',
                RecipeIngredients.ore("glowstone", Blocks.glowstone),
                'W',
                wirelessModem,
                'E',
                RecipeIngredients.ore("enderPearl", Items.ender_pearl),
                'P',
                RecipeIngredients.ore("paneGlass", Blocks.glass_pane),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone)));
        GameRegistry.addRecipe(
            new ShapelessOreRecipe(
                new ItemStack(ContentRegistry.wirelessKeyboard),
                wirelessModem.copy(),
                RecipeIngredients.ore("bone", Items.bone),
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                RecipeIngredients.ore("enderPearl", Items.ender_pearl),
                RecipeIngredients.ore("slimeball", Items.slime_ball)));
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        GlassesServerEvents.init();
        GlassesCaptureEvents.init();
        GlassesResolutionEvents.init();
        GlassesServerEvents.reset();
        GlassesCaptureEvents.reset();
        GlassesResolutionEvents.reset();
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        GlassesServerEvents.reset();
        GlassesCaptureEvents.reset();
        GlassesResolutionEvents.reset();
    }
}
