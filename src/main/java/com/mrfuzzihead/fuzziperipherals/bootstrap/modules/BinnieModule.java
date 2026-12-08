package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieAlvearyAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieBreedingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieFlowerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieGeneMetadata;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieIndividualMetadata;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieProductMetadata;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieWoodMetadata;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Binnie genetics, machines, alveary, botany and Extra Trees integration. */
public final class BinnieModule implements IModule {

    @Override
    public String getId() {
        return "binnie";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.binnieEnabled
            && Loader.isModLoaded("BinnieCore")
            && Loader.isModLoaded("Forestry");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.binnieGenetics) {
            AdapterRegistry.register(new BinnieBreedingAdapter());
            ItemMetadata.register(new BinnieIndividualMetadata());
            if (Loader.isModLoaded("Genetics")) {
                ItemMetadata.register(new BinnieGeneMetadata());
            }
        }
        if (Config.binnieMachines && machineClassesAvailable()) {
            AdapterRegistry.register(new BinnieMachineAdapter());
        }
        if (Config.binnieAlveary && Loader.isModLoaded("ExtraBees")) {
            AdapterRegistry.register(new BinnieAlvearyAdapter());
        }
        if (Config.binnieBotany && Loader.isModLoaded("Botany")) {
            AdapterRegistry.register(new BinnieFlowerAdapter());
        }
        if (Config.binnieExtraTrees && Loader.isModLoaded("ExtraTrees")) {
            ItemMetadata.register(new BinnieWoodMetadata());
        }
        if (Config.binnieGenetics && Loader.isModLoaded("ExtraBees")) {
            ItemMetadata.register(new BinnieProductMetadata());
        }
    }

    private static boolean machineClassesAvailable() {
        try {
            Class.forName("ic2.api.energy.tile.IEnergySink");
            Class.forName("cofh.api.energy.IEnergyHandler");
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }
}
