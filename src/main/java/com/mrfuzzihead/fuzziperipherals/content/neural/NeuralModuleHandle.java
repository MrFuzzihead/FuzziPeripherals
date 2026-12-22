package com.mrfuzzihead.fuzziperipherals.content.neural;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/**
 * Typed module Lua object handle backed by a fixed adapter peripheral snapshot. The method-name snapshot stays stable
 * for the handle's lifetime; after invalidation calls throw a clear {@link LuaException} without invoking targets or
 * retaining context/target/peripheral/computer references.
 */
final class NeuralModuleHandle implements ILuaObject {

    private final String moduleId;
    private final String[] methodNames;
    private IPeripheral peripheral;
    private IComputerAccess computer;
    private boolean active = true;
    private NeuralModuleInvalidationReason invalidationReason;

    NeuralModuleHandle(String moduleId, IPeripheral peripheral) {
        this.moduleId = moduleId;
        this.peripheral = peripheral;
        String[] names = peripheral == null ? null : peripheral.getMethodNames();
        this.methodNames = names == null ? new String[0] : names.clone();
    }

    synchronized void attachComputer(IComputerAccess computer) {
        if (active) {
            this.computer = computer;
        }
    }

    synchronized boolean isActive() {
        return active;
    }

    synchronized void invalidate(NeuralModuleInvalidationReason reason) {
        if (!active) {
            return;
        }
        active = false;
        invalidationReason = reason;
        peripheral = null;
        computer = null;
    }

    @Override
    public String[] getMethodNames() {
        return methodNames.clone();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        Object result = callMethodResult(context, method, arguments);
        if (result instanceof Object[]) {
            return (Object[]) result;
        }
        if (result instanceof MethodResult) {
            return new Object[] { result };
        }
        return new Object[] { result };
    }

    @Override
    public Object callMethodResult(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        synchronized (this) {
            if (!active || peripheral == null) {
                String suffix = invalidationReason == null ? ""
                    : " (" + invalidationReason.name()
                        .toLowerCase(java.util.Locale.ENGLISH) + ")";
                throw new LuaException("Neural module '" + moduleId + "' is no longer active" + suffix);
            }
            if (method < 0 || method >= methodNames.length) {
                throw new LuaException("No such method index " + method);
            }
            return peripheral
                .callMethodResult(computer, context, method, arguments == null ? new Object[0] : arguments);
        }
    }
}
