package com.mrfuzzihead.fuzziperipherals.content.pocket;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Aggregated peripheral for a pocket computer carrying the pocket peripheral container. */
final class PocketPeripheralContainerPeripheral implements IPeripheral {

    private final Map<Integer, IPeripheral> contained;
    private boolean valid = true;

    PocketPeripheralContainerPeripheral(Map<Integer, IPeripheral> contained) {
        this.contained = new LinkedHashMap<>(contained);
    }

    boolean isValid() {
        return valid;
    }

    @Override
    public String getType() {
        return "peripheral_container";
    }

    @Override
    public String[] getMethodNames() {
        return new String[] { "list", "getTypes", "getCapacity", "wrap", "getContainedPeripherals", "wrapPeripheral" };
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        switch (method) {
            case 0:
            case 4:
                return new Object[] { list() };
            case 1:
                return new Object[] { types() };
            case 2:
                return new Object[] { Config.pocketContainerSlots };
            case 3:
            case 5:
                return new Object[] { wrap(computer, args) };
            default:
                throw new LuaException("No such method " + method);
        }
    }

    Map<Integer, IPeripheral> getContained() {
        return contained;
    }

    private Map<Object, Object> list() {
        Map<Object, Object> result = new LinkedHashMap<>();
        int index = 1;
        for (IPeripheral peripheral : contained.values()) {
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("index", index);
            entry.put("type", peripheral.getType());
            result.put(index, entry);
            index++;
        }
        return result;
    }

    private Map<Object, Object> types() {
        // A direct IPeripheral result is converted by ComputerCraft's Lua bridge, which
        // understands Map but not List. Use a numeric map so Lua sees a normal array table.
        Map<Object, Object> result = new LinkedHashMap<>();
        int index = 1;
        for (IPeripheral peripheral : contained.values()) {
            result.put(index++, peripheral.getType());
        }
        return result;
    }

    private Object wrap(IComputerAccess computer, Object[] args) throws LuaException {
        if (args.length < 1) {
            throw new LuaException("Too few arguments");
        }
        String wanted = String.valueOf(args[0]);
        for (IPeripheral peripheral : contained.values()) {
            if (peripheral.getType()
                .equalsIgnoreCase(wanted)) {
                return new PocketPeripheralObject(this, peripheral, computer);
            }
        }
        throw new LuaException("No contained peripheral named " + wanted);
    }

    @Override
    public void attach(IComputerAccess computer) {
        for (IPeripheral peripheral : contained.values()) {
            peripheral.attach(computer);
        }
    }

    @Override
    public void detach(IComputerAccess computer) {
        valid = false;
        for (IPeripheral peripheral : contained.values()) {
            peripheral.detach(computer);
        }
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }
}
