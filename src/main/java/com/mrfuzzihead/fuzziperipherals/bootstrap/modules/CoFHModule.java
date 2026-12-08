package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHAugmentableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHFacingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHInventoryAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHItemMetadata;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHRedstoneAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHSecureAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHSidesAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHTransportAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadata;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Optional CoFH API inventory, tile, transport and item integration. */
public final class CoFHModule implements IModule {

    @Override
    public String getId() {
        return "cofh";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.cofhEnabled && Loader.isModLoaded("CoFHCore");
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        if (Config.cofhInventory) {
            AdapterRegistry.register(new CoFHInventoryAdapter());
        }
        if (Config.cofhTile) {
            AdapterRegistry.register(new CoFHFacingAdapter());
            AdapterRegistry.register(new CoFHSidesAdapter());
            AdapterRegistry.register(new CoFHRedstoneAdapter());
            AdapterRegistry.register(new CoFHSecureAdapter());
            AdapterRegistry.register(new CoFHAugmentableAdapter());
        }
        if (Config.cofhTransport) {
            AdapterRegistry.register(new CoFHTransportAdapter());
        }
        if (Config.cofhItems) {
            ItemMetadata.register(new CoFHItemMetadata());
        }
    }
}
