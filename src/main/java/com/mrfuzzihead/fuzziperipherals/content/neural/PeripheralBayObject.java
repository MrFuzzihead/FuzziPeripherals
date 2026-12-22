package com.mrfuzzihead.fuzziperipherals.content.neural;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Lua object wrapper around one peripheral hardware entry inside the Neural Peripheral Bay. */
final class PeripheralBayObject implements ILuaObject {

    private final PeripheralBayTarget target;
    private final PeripheralBayHardware hardware;
    private final IComputerAccess computer;
    private final String[] methodNames;

    PeripheralBayObject(PeripheralBayTarget target, PeripheralBayHardware hardware, IComputerAccess computer) {
        this.target = target;
        this.hardware = hardware;
        this.computer = computer;
        IPeripheral peripheral = hardware == null ? null : hardware.getPeripheral();
        String[] names = peripheral == null ? new String[0] : peripheral.getMethodNames();
        this.methodNames = names == null ? new String[0] : names.clone();
        if (hardware != null && hardware.isValid()) {
            hardware.attach(computer);
        }
    }

    @Override
    public String[] getMethodNames() {
        return methodNames.clone();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        if (hardware == null || !hardware.isValid() || target == null || !target.isWrapperValid(hardware)) {
            throw new LuaException("Peripheral hardware was removed from the Neural Peripheral Bay");
        }
        IPeripheral peripheral = hardware.getPeripheral();
        if (peripheral == null) {
            throw new LuaException("Peripheral hardware was removed from the Neural Peripheral Bay");
        }
        if (method < 0 || method >= methodNames.length) {
            throw new LuaException("No such method index " + method);
        }
        return peripheral.callMethod(computer, context, method, arguments == null ? new Object[0] : arguments);
    }
}
