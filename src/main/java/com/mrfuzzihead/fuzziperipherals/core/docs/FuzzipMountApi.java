package com.mrfuzzihead.fuzziperipherals.core.docs;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Per-computer API whose only job is to mount the read-only {@code /fuzzip} resource tree.
 *
 * <p>
 * ComputerCraft has no global computer-mount hook, so an API factory is the supported way to
 * attach a mod-provided resource mount to every computer at startup.
 * </p>
 */
public final class FuzzipMountApi implements ILuaAPI {

    public static final String MOUNT_NAME = "fuzzip";

    private final IComputerAccess computer;
    private final IMount mount;

    FuzzipMountApi(IComputerAccess computer, IMount mount) {
        this.computer = computer;
        this.mount = mount;
    }

    @Override
    public void startup() {
        if (mount == null) {
            return;
        }
        try {
            computer.mount(MOUNT_NAME, mount, MOUNT_NAME);
        } catch (RuntimeException ignored) {
            // A computer that already has /fuzzip mounted should still boot.
        }
    }

    @Override
    public void shutdown() {
        try {
            computer.unmount(MOUNT_NAME);
        } catch (RuntimeException ignored) {}
    }

    @Override
    public void advance(double timestep) {}

    @Override
    public String[] getMethodNames() {
        return new String[0];
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] args) throws LuaException {
        throw new LuaException("No such method " + method);
    }
}
