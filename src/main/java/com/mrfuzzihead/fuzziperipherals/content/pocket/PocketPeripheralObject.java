package com.mrfuzzihead.fuzziperipherals.content.pocket;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Lua object wrapper around one contained pocket peripheral. */
final class PocketPeripheralObject implements ILuaObject {

    private final PocketPeripheralContainerPeripheral container;
    private final IPeripheral peripheral;
    private final IComputerAccess computer;

    PocketPeripheralObject(PocketPeripheralContainerPeripheral container, IPeripheral peripheral,
        IComputerAccess computer) {
        this.container = container;
        this.peripheral = peripheral;
        this.computer = computer;
    }

    @Override
    public String[] getMethodNames() {
        return peripheral.getMethodNames();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        if (!container.isValid()) {
            throw new LuaException("Pocket container is no longer attached");
        }
        return peripheral.callMethod(computer, context, method, arguments);
    }
}
