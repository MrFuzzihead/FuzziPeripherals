package com.mrfuzzihead.fuzziperipherals.content.glasses;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/**
 * Per-computer {@code glasses} global API.
 *
 * <p>
 * The API is a thin lifecycle owner: every script-visible method comes from {@link GlassesHostAdapter} through the
 * adapter engine, so the computer host and the debug host expose exactly the same call surface. The host resolves
 * its wearer lazily, which lets a computer started before the glasses were bound pick the binding up on a later
 * {@code advance} without a reboot.
 * </p>
 */
public final class GlassesComputerApi implements ILuaAPI {

    private static final String[] NO_METHODS = new String[0];

    private final IComputerAccess computer;
    private final ComputerGlassesHost host;
    private final IPeripheral peripheral;
    private boolean started;

    public GlassesComputerApi(IComputerAccess computer) {
        this(computer, ComputerHostResolver.createHost(computer == null ? -1 : computer.getID()));
    }

    /**
     * Build the API with an explicit host family. The factory uses the holder scan so a Pocket Computer gets the
     * binding calls while a fixed Computer or Turtle keeps the W5a surface only.
     */
    public GlassesComputerApi(IComputerAccess computer, boolean pocketComputer) {
        this(
            computer,
            pocketComputer ? new PocketComputerGlassesHost(computer == null ? -1 : computer.getID())
                : new ComputerGlassesHost(computer == null ? -1 : computer.getID()));
    }

    private GlassesComputerApi(IComputerAccess computer, ComputerGlassesHost host) {
        this.computer = computer;
        this.host = host;
        // The Lua machine wraps this object before startup(), so the adapter-backed method set must exist now.
        this.peripheral = AdapterRegistry.peripheralFor(host, 2);
    }

    public ComputerGlassesHost getHost() {
        return host;
    }

    public int getComputerId() {
        return host.getComputerId();
    }

    @Override
    public void startup() {
        started = true;
        host.activate();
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
                // A computer that is already gone must still finish host teardown.
            }
        }
        host.deactivate();
    }

    @Override
    public void advance(double timestep) {
        if (started) {
            host.requestRefresh();
        }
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
            throw new LuaException("The glasses API is not available on this computer");
        }
        return current.callMethod(computer, context, method, args);
    }

    @Override
    public Object callMethodResult(ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        IPeripheral current = peripheral;
        if (current == null) {
            throw new LuaException("The glasses API is not available on this computer");
        }
        return current.callMethodResult(computer, context, method, args);
    }
}
