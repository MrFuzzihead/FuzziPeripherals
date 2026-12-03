package com.mrfuzzihead.fuzziperipherals.core.docs;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaAPIFactory;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Creates the per-computer {@code /fuzzip} mount API. */
public final class FuzzipMountFactory implements ILuaAPIFactory {

    private static IMount mount;

    @Override
    public ILuaAPI create(IComputerAccess computer) {
        return new FuzzipMountApi(computer, getMount());
    }

    @Override
    public String[] getNames() {
        return new String[0];
    }

    private static synchronized IMount getMount() {
        if (mount == null) {
            mount = new FuzzipResourceMount();
        }
        return mount;
    }
}
