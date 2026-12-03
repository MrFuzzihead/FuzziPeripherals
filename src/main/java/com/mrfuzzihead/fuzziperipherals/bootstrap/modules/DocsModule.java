package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.core.docs.FuzzipMountFactory;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import dan200.computercraft.core.lua.lib.LuaEnvironment;

/** Registers the read-only {@code /fuzzip} docs mount on every computer. */
public final class DocsModule implements IModule {

    @Override
    public String getId() {
        return "docs";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.docsEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        LuaEnvironment.instance.registerAPI(new FuzzipMountFactory());
    }
}
