package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftAccess;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftBookMetadata;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftLinkPanelMetadata;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftPageMetadata;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftWritingDeskAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.versioning.DefaultArtifactVersion;

/** Mystcraft v2 writing desk and book/page metadata integration. */
public final class MystcraftModule implements IModule {

    @Override
    public String getId() {
        return "mystcraft";
    }

    @Override
    public boolean canLoad() {
        if (!Config.coreEnabled || !Config.adaptersEnabled
            || !Config.mystcraftEnabled
            || !Loader.isModLoaded("Mystcraft")) {
            return false;
        }
        String version = Loader.instance()
            .getIndexedModList()
            .get("Mystcraft")
            .getVersion();
        return new DefaultArtifactVersion(version).compareTo(new DefaultArtifactVersion("0.11.6.02")) >= 0;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        FMLInterModComms.sendMessage("Mystcraft", "API", MystcraftAccess.class.getName() + ".init");
        AdapterRegistry.register(new MystcraftWritingDeskAdapter());
        ItemMetadata.register(new MystcraftBookMetadata());
        ItemMetadata.register(new MystcraftPageMetadata());
        ItemMetadata.register(new MystcraftLinkPanelMetadata());
    }
}
