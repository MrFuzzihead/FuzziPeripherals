package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAdvancedAlchemyFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAlchemyFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAlembicAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneBoreAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneEarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAspectContainerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftBellowsAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftBrainJarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftCentrifugeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftCrucibleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftDeconstructionAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEnergizedNodeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaCrystalizerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaMirrorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaReservoirAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaTransportAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFertilityLampAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFluxScrubberAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFocalManipulatorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftGolemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftGrowthLampAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftInfusionMatrixAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftInfusionPillarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftJarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftMirrorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeConverterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeStabilizerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftResearchTableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftThaumatoriumAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeBufferAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeFilterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeValveAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftVisRelayAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWandPedestalAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWardedAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWardingStoneAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional Thaumcraft 4 aspect, essentia, node, device, item and golem integration. */
public final class ThaumcraftModule implements IModule {

    @Override
    public String getId() {
        return "thaumcraft";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled
            && Config.thaumcraftEnabled
            && Loader.isModLoaded("Thaumcraft");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.thaumcraftAspects) {
            AdapterRegistry.register(new ThaumcraftAspectContainerAdapter());
        }
        if (Config.thaumcraftEssentia) {
            AdapterRegistry.register(new ThaumcraftEssentiaTransportAdapter());
        }
        if (Config.thaumcraftNodes) {
            AdapterRegistry.register(new ThaumcraftNodeAdapter());
        }
        if (Config.thaumcraftDevices) {
            AdapterRegistry.register(new ThaumcraftJarAdapter());
            AdapterRegistry.register(new ThaumcraftBrainJarAdapter());
            AdapterRegistry.register(new ThaumcraftAlembicAdapter());
            AdapterRegistry.register(new ThaumcraftArcaneBoreAdapter());
            AdapterRegistry.register(new ThaumcraftArcaneEarAdapter());
            AdapterRegistry.register(new ThaumcraftDeconstructionAdapter());
            AdapterRegistry.register(new ThaumcraftCrucibleAdapter());
            AdapterRegistry.register(new ThaumcraftArcaneFurnaceAdapter());
            AdapterRegistry.register(new ThaumcraftCentrifugeAdapter());
            AdapterRegistry.register(new ThaumcraftThaumatoriumAdapter());
            AdapterRegistry.register(new ThaumcraftEssentiaReservoirAdapter());
            AdapterRegistry.register(new ThaumcraftEssentiaCrystalizerAdapter());
            AdapterRegistry.register(new ThaumcraftGrowthLampAdapter());
            AdapterRegistry.register(new ThaumcraftFertilityLampAdapter());
            AdapterRegistry.register(new ThaumcraftFluxScrubberAdapter());
            AdapterRegistry.register(new ThaumcraftMirrorAdapter());
            AdapterRegistry.register(new ThaumcraftEssentiaMirrorAdapter());
            AdapterRegistry.register(new ThaumcraftWardedAdapter());
            AdapterRegistry.register(new ThaumcraftResearchTableAdapter());
            AdapterRegistry.register(new ThaumcraftWandPedestalAdapter());
            AdapterRegistry.register(new ThaumcraftFocalManipulatorAdapter());
            AdapterRegistry.register(new ThaumcraftBellowsAdapter());
            AdapterRegistry.register(new ThaumcraftAlchemyFurnaceAdapter());
            AdapterRegistry.register(new ThaumcraftAdvancedAlchemyFurnaceAdapter());
            AdapterRegistry.register(new ThaumcraftTubeFilterAdapter());
            AdapterRegistry.register(new ThaumcraftTubeBufferAdapter());
            AdapterRegistry.register(new ThaumcraftTubeValveAdapter());
            AdapterRegistry.register(new ThaumcraftInfusionMatrixAdapter());
            AdapterRegistry.register(new ThaumcraftInfusionPillarAdapter());
            AdapterRegistry.register(new ThaumcraftWardingStoneAdapter());
            AdapterRegistry.register(new ThaumcraftVisRelayAdapter());
            AdapterRegistry.register(new ThaumcraftNodeStabilizerAdapter());
            AdapterRegistry.register(new ThaumcraftNodeConverterAdapter());
            AdapterRegistry.register(new ThaumcraftEnergizedNodeAdapter());
        }
        if (Config.thaumcraftItems) {
            ItemMetadata.register(new ThaumcraftItemMetadata());
        }
        if (Config.thaumcraftGolems) {
            EntityMetadata.register(new ThaumcraftGolemMetadata());
        }
    }
}
