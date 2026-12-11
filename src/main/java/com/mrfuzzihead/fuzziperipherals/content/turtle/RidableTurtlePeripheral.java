package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;

/** Lua surface for the Ridable turtle. */
public final class RidableTurtlePeripheral implements IPeripheral {

    private static final String[] METHODS = new String[] { "getEntity", "mountNearbyEntity", "unmount", "up" };

    private final ITurtleAccess turtle;

    public RidableTurtlePeripheral(ITurtleAccess turtle, TurtleSide side) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "ridable";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException {
        if (!Config.turtleRidableEnabled) {
            throw new LuaException("Ridable turtles are disabled");
        }
        switch (method) {
            case 0:
                return new Object[] { getEntity() };
            case 1:
                return new Object[] { mountNearbyEntity() };
            case 2:
                return new Object[] { unmount() };
            case 3:
                return new Object[] { up() };
            default:
                throw new LuaException("No such method " + method);
        }
    }

    private Map<Object, Object> getEntity() {
        RidableTurtleEntity entity = TurtleUpgradeRidable.findFor(turtle);
        Map<Object, Object> result = new LinkedHashMap<>();
        if (entity == null || entity.riddenByEntity == null) {
            return result;
        }
        Entity rider = entity.riddenByEntity;
        String name = rider instanceof EntityPlayer ? ((EntityPlayer) rider).getDisplayName()
            : EntityList.getEntityString(rider);
        result.put(
            "name",
            name == null ? rider.getClass()
                .getSimpleName() : name);
        result.put(
            "type",
            rider.getClass()
                .getSimpleName());
        result.put(
            "uuid",
            rider.getUniqueID()
                .toString());
        return result;
    }

    private boolean mountNearbyEntity() {
        RidableTurtleEntity entity = TurtleUpgradeRidable.findFor(turtle);
        if (entity == null || entity.riddenByEntity != null) {
            return false;
        }
        Entity target = TurtleUpgradeRidable.nearestMountable(turtle, 2.0D);
        if (target == null) {
            return false;
        }
        target.mountEntity(entity);
        return true;
    }

    private boolean unmount() {
        RidableTurtleEntity entity = TurtleUpgradeRidable.findFor(turtle);
        if (entity == null || entity.riddenByEntity == null) {
            return false;
        }
        entity.riddenByEntity.mountEntity(null);
        return true;
    }

    private boolean up() {
        RidableTurtleEntity entity = TurtleUpgradeRidable.findFor(turtle);
        return entity != null && entity.canMoveUp() && entity.queueAction(RidableTurtleEntity.ACTION_ASCEND);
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
