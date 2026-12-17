package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionContent;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionEvents;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionUpgrade;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.api.ComputerCraftAPI;

/** Optional motion-detector pocket upgrade. */
public final class PocketMotionModule implements IModule {

    @Override
    public String getId() {
        return "pocket_motion";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.pocketMotionDetectorEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        PocketMotionContent.register();
        PocketMotionEvents.init();
        ComputerCraftAPI.registerPocketUpgrade(new PocketMotionUpgrade());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        if (!Config.pocketMotionDetectorCrafting || PocketMotionContent.motionDetector == null) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(PocketMotionContent.motionDetector),
                "SRS",
                "RER",
                "SRS",
                'S',
                RecipeIngredients.ore("stone", Blocks.stone),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'E',
                RecipeIngredients.ore("enderPearl", Items.ender_pearl)));
    }
}
