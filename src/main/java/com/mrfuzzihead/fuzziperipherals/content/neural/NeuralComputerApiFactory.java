package com.mrfuzzihead.fuzziperipherals.content.neural;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaAPIFactory;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Creates the per-computer {@code neural} Lua API shell. Registered once during preInit. */
public final class NeuralComputerApiFactory implements ILuaAPIFactory {

    public static final String API_NAME = "neural";

    @Override
    public ILuaAPI create(IComputerAccess computer) {
        return new NeuralComputerApi(computer);
    }

    @Override
    public String[] getNames() {
        return new String[] { API_NAME };
    }
}
