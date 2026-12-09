package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.computercraft.ComputerItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.computercraft.MediaItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.computercraft.PrintoutItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.computercraft.TurtleItemMetadata;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Computer, turtle, disk and printout item metadata. */
public final class ComputerCraftMetadataModule implements IModule {

    @Override
    public String getId() {
        return "computercraft_metadata";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.computercraftMetadata;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ItemMetadata.register(new ComputerItemMetadata());
        ItemMetadata.register(new TurtleItemMetadata());
        ItemMetadata.register(new MediaItemMetadata());
        ItemMetadata.register(new PrintoutItemMetadata());
    }
}
