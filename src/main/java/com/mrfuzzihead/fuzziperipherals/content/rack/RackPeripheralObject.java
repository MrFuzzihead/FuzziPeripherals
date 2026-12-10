package com.mrfuzzihead.fuzziperipherals.content.rack;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Lua object wrapper around one contained rack module. */
final class RackPeripheralObject implements ILuaObject {

    private final RackModule module;
    private final IComputerAccess computer;

    RackPeripheralObject(RackModule module, IComputerAccess computer) {
        this.module = module;
        this.computer = computer;
        module.attach(computer);
    }

    @Override
    public String[] getMethodNames() {
        return module.getPeripheral()
            .getMethodNames();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        if (!module.isValid()) {
            throw new LuaException("Peripheral module was removed from the rack");
        }
        return module.getPeripheral()
            .callMethod(computer, context, method, arguments);
    }
}
