package com.mrfuzzihead.fuzziperipherals.content.glasses;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaAPIFactory;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Creates the per-computer {@code glasses} Lua API. Registered once during preInit. */
public final class GlassesComputerApiFactory implements ILuaAPIFactory {

    static final String API_NAME = "glasses";

    @Override
    public ILuaAPI create(IComputerAccess computer) {
        return new GlassesComputerApi(computer);
    }

    @Override
    public String[] getNames() {
        return new String[] { API_NAME };
    }
}
