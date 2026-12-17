package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ae2.MEBridgeAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import appeng.api.AEApi;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Optional Applied Energistics 2 integration. */
public final class AE2Module implements IModule {

    @Override
    public String getId() {
        return "ae2";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.ae2Enabled
            && Loader.isModLoaded("appliedenergistics2");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ContentRegistry.registerMEBridge();
        AdapterRegistry.register(new MEBridgeAdapter());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.ae2Crafting || ContentRegistry.meBridge == null) {
            return;
        }
        ItemStack fluix = AEApi.instance()
            .definitions()
            .materials()
            .fluixCrystal()
            .maybeStack(1)
            .orNull();
        ItemStack processor = AEApi.instance()
            .definitions()
            .materials()
            .engProcessor()
            .maybeStack(1)
            .orNull();
        if (fluix == null || processor == null) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ContentRegistry.meBridge),
                "FQF",
                "QCQ",
                "FQF",
                'F',
                fluix,
                'Q',
                RecipeIngredients.ore("gemQuartz", Items.quartz),
                'C',
                processor));
    }
}
