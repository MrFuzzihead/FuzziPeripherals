package com.mrfuzzihead.fuzziperipherals.content.pocket;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IMultiTypePeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Event-only motion detector. The holder's movement/look and block interactions are reported. */
public final class PocketMotionPeripheral implements IMultiTypePeripheral {

    private static final String[] TYPES = new String[] { "motion_detector", "motionDetector" };
    private static final String[] METHODS = new String[0];

    private IComputerAccess computer;
    private EntityPlayer holder;
    private World lastWorld;
    private double lastX;
    private double lastY;
    private double lastZ;
    private float lastYaw;
    private float lastPitch;
    private boolean hasLastLocation;

    @Override
    public String getType() {
        return "motion_detector";
    }

    @Override
    public String[] getTypes() {
        return TYPES;
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException {
        return new Object[0];
    }

    public void update(Entity entity) {
        if (!Config.pocketMotionDetectorEnabled) {
            return;
        }
        if (entity == null) {
            holder = null;
            hasLastLocation = false;
            return;
        }
        World world = entity.worldObj;
        if (world == null || world.isRemote) {
            return;
        }
        if (entity instanceof EntityPlayer) {
            holder = (EntityPlayer) entity;
        } else {
            holder = null;
        }
        if (computer == null || holder == null) {
            return;
        }

        if (!hasLastLocation) {
            lastWorld = world;
            lastX = entity.posX;
            lastY = entity.posY;
            lastZ = entity.posZ;
            lastYaw = entity.rotationYaw;
            lastPitch = entity.rotationPitch;
            hasLastLocation = true;
            return;
        }

        if (lastWorld != world) {
            int oldDimension = lastWorld.provider.dimensionId;
            int newDimension = world.provider.dimensionId;
            queue("worldChanged", oldDimension, newDimension);
            lastWorld = world;
        }

        double dx = entity.posX - lastX;
        double dy = entity.posY - lastY;
        double dz = entity.posZ - lastZ;
        if (Math.abs(dx) > 0.0001D || Math.abs(dy) > 0.0001D || Math.abs(dz) > 0.0001D) {
            queue("locationChanged", dx, dy, dz);
            lastX = entity.posX;
            lastY = entity.posY;
            lastZ = entity.posZ;
        }

        if (Math.abs(entity.rotationYaw - lastYaw) > 0.0001F || Math.abs(entity.rotationPitch - lastPitch) > 0.0001F) {
            queue("rotationChanged", entity.rotationYaw, entity.rotationPitch);
            lastYaw = entity.rotationYaw;
            lastPitch = entity.rotationPitch;
        }
    }

    private void queue(String event, Object... args) {
        if (computer != null) {
            computer.queueEvent(event, args);
        }
    }

    void handleInteraction(PlayerInteractEvent event) {
        if (!Config.pocketMotionDetectorEnabled || computer == null || holder == null) {
            return;
        }
        if (event.entityPlayer != holder || event.entityPlayer.worldObj == null
            || event.entityPlayer.worldObj.isRemote
            || event.isCanceled()) {
            return;
        }
        if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) {
            queue("blockHit");
        } else if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR
            || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                queue("rightClick");
            }
    }

    @Override
    public void attach(IComputerAccess computer) {
        this.computer = computer;
        PocketMotionEvents.register(this);
    }

    @Override
    public void detach(IComputerAccess computer) {
        this.computer = null;
        PocketMotionEvents.unregister(this);
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }
}
