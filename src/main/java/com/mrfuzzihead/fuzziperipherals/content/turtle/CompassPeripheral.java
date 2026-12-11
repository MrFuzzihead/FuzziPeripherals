package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;

/** Compass turtle peripheral. */
public final class CompassPeripheral implements IPeripheral {

    private static final String[] METHODS = new String[] { "getFacing" };

    private final ITurtleAccess turtle;

    public CompassPeripheral(ITurtleAccess turtle) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "compass";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException {
        if (!Config.turtleCompassEnabled) {
            throw new LuaException("Compass turtle upgrade is disabled");
        }
        if (method != 0) {
            throw new LuaException("No such method " + method);
        }
        return new Object[] { getFacing() };
    }

    public String getFacing() {
        return ForgeDirection.getOrientation(turtle.getDirection())
            .name()
            .toLowerCase();
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}
}
