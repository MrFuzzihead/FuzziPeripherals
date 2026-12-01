package com.mrfuzzihead.fuzziperipherals.core.adapter;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Values the adapter engine owns for one call, used for {@code @Env} injection.
 */
public final class InvocationContext {

    private final IComputerAccess computer;
    private final ILuaContext luaContext;
    private final Object target;
    private final int side;

    public InvocationContext(IComputerAccess computer, ILuaContext luaContext, Object target, int side) {
        this.computer = computer;
        this.luaContext = luaContext;
        this.target = target;
        this.side = side;
    }

    public IComputerAccess getComputer() {
        return computer;
    }

    public ILuaContext getLuaContext() {
        return luaContext;
    }

    public Object getTarget() {
        return target;
    }

    public int getSide() {
        return side;
    }
}
