package com.mrfuzzihead.fuzziperipherals.content.neural;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/**
 * Per-computer {@code neural} global API shell. N1 wires the adapter-backed contract; N2 registers a live
 * {@link NeuralHost} in {@link NeuralHosts} while the item-hosted computer is active.
 */
public final class NeuralComputerApi implements ILuaAPI {

    private static final String[] NO_METHODS = new String[0];

    private final IComputerAccess computer;
    private final IPeripheral peripheral;
    private boolean started;

    public NeuralComputerApi(IComputerAccess computer) {
        this.computer = computer;
        NeuralHost host = computer == null ? null : NeuralHosts.get(computer.getID());
        this.peripheral = host == null ? null : AdapterRegistry.peripheralFor(host, 2);
    }

    @Override
    public void startup() {
        started = true;
        if (peripheral != null && computer != null) {
            peripheral.attach(computer);
        }
    }

    @Override
    public void shutdown() {
        started = false;
        if (peripheral != null && computer != null) {
            try {
                peripheral.detach(computer);
            } catch (RuntimeException ignored) {
                // A computer that is already gone must still finish teardown.
            }
        }
    }

    @Override
    public void advance(double timestep) {
        // N2 host refresh hooks may be added here when lifecycle management lands.
    }

    public boolean isStarted() {
        return started;
    }

    @Override
    public String[] getMethodNames() {
        IPeripheral current = peripheral;
        return current == null ? NO_METHODS : current.getMethodNames();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        IPeripheral current = peripheral;
        if (current == null) {
            throw new LuaException("The neural API is not available on this computer");
        }
        return current.callMethod(computer, context, method, args);
    }

    @Override
    public Object callMethodResult(ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        IPeripheral current = peripheral;
        if (current == null) {
            throw new LuaException("The neural API is not available on this computer");
        }
        return current.callMethodResult(computer, context, method, args);
    }
}
