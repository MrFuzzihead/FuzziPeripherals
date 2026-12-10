package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.client.turtle.RidableTurtleInput;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleAnimation;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import dan200.computercraft.shared.util.DirectionUtil;

/**
 * The mount entity attached to a Ridable turtle. The turtle remains the source of
 * truth for position/direction; this entity follows it and forwards player input.
 */
public class RidableTurtleEntity extends Entity {

    public static final int ACTION_FORWARD = 0;
    public static final int ACTION_TURN_LEFT = 1;
    public static final int ACTION_TURN_RIGHT = 2;
    public static final int ACTION_ASCEND = 3;
    public static final int ACTION_DESCEND = 4;

    private static final int ACTION_COOLDOWN = 10;
    private static final int CLIENT_PACKET_INTERVAL = 4;
    private static final double FOLLOW_STEP = 0.25D;
    private static final double SNAP_DISTANCE = 2.0D;

    private ITurtleAccess turtle;
    private int[] turtlePosition;
    private int queuedAction = -1;
    private int actionCooldown;
    private int clientPacketCooldown;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean interpolating;

    public RidableTurtleEntity(World world) {
        super(world);
        setSize(1.0F, 1.0F);
        noClip = true;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        turtlePosition = tag.getIntArray("TurtlePos");
        if (turtlePosition != null && turtlePosition.length != 3) {
            turtlePosition = null;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        ChunkCoordinates position = turtlePosition();
        if (position != null) {
            tag.setIntArray("TurtlePos", new int[] { position.posX, position.posY, position.posZ });
        }
    }

    public void setTurtle(ITurtleAccess turtle) {
        this.turtle = turtle;
        this.turtlePosition = null;
    }

    public ITurtleAccess getTurtle() {
        return turtle;
    }

    public boolean belongsTo(ITurtleAccess turtle) {
        if (this.turtle == null) {
            resolveTurtle();
        }
        return this.turtle == turtle;
    }

    private ChunkCoordinates turtlePosition() {
        if (turtle != null) {
            return turtle.getPosition();
        }
        if (turtlePosition != null && turtlePosition.length == 3) {
            return new ChunkCoordinates(turtlePosition[0], turtlePosition[1], turtlePosition[2]);
        }
        return null;
    }

    private boolean resolveTurtle() {
        if (turtle != null) {
            if (worldObj == null) {
                return false;
            }
            ChunkCoordinates position = turtle.getPosition();
            if (position == null) {
                turtle = null;
                return false;
            }
            TileEntity tile = worldObj.getTileEntity(position.posX, position.posY, position.posZ);
            if (!(tile instanceof TileTurtle) || ((TileTurtle) tile).getAccess() != turtle) {
                turtle = null;
                return false;
            }
            return true;
        }
        ChunkCoordinates position = turtlePosition();
        if (position == null) {
            return false;
        }
        TileEntity tile = worldObj.getTileEntity(position.posX, position.posY, position.posZ);
        if (tile instanceof TileTurtle) {
            turtle = ((TileTurtle) tile).getAccess();
            return turtle != null;
        }
        return false;
    }

    private boolean hasRidableUpgrade() {
        return turtle != null && (turtle.getUpgrade(TurtleSide.Left) instanceof TurtleUpgradeRidable
            || turtle.getUpgrade(TurtleSide.Right) instanceof TurtleUpgradeRidable);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            interpolateClientPosition();
            sendClientMovement();
            return;
        }
        if (!resolveTurtle() || !hasRidableUpgrade()) {
            setDead();
            return;
        }
        if (actionCooldown > 0) {
            actionCooldown--;
        }
        if (queuedAction >= 0 && actionCooldown <= 0) {
            performAction(queuedAction);
            queuedAction = -1;
            actionCooldown = ACTION_COOLDOWN;
        }
        followTurtle();
    }

    private void followTurtle() {
        ChunkCoordinates position = turtle.getPosition();
        if (position == null) {
            return;
        }
        double targetX = position.posX + 0.5D;
        double targetY = position.posY;
        double targetZ = position.posZ + 0.5D;
        double dx = targetX - posX;
        double dy = targetY - posY;
        double dz = targetZ - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > SNAP_DISTANCE) {
            setPosition(targetX, targetY, targetZ);
        } else if (distance > 0.001D) {
            double step = Math.min(1.0D, FOLLOW_STEP / distance);
            setPosition(posX + dx * step, posY + dy * step, posZ + dz * step);
        }
        rotationYaw = DirectionUtil.toYawAngle(turtle.getDirection());
        if (riddenByEntity != null) {
            riddenByEntity.setPosition(posX, posY + getMountedYOffset() + riddenByEntity.getYOffset(), posZ);
        }
    }

    private void interpolateClientPosition() {
        if (!interpolating) {
            return;
        }
        double dx = targetX - posX;
        double dy = targetY - posY;
        double dz = targetZ - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance <= 0.01D) {
            setPosition(targetX, targetY, targetZ);
            interpolating = false;
            return;
        }
        double step = Math.min(1.0D, FOLLOW_STEP / distance);
        setPosition(posX + dx * step, posY + dy * step, posZ + dz * step);
    }

    private void sendClientMovement() {
        if (clientPacketCooldown > 0) {
            clientPacketCooldown--;
            return;
        }
        if (riddenByEntity == null) {
            return;
        }
        int action = RidableTurtleInput.requestedMovement(riddenByEntity);
        if (action < 0) {
            return;
        }
        RidableTurtleNetwork.sendToServer(getEntityId(), action, worldObj.provider.dimensionId);
        clientPacketCooldown = CLIENT_PACKET_INTERVAL;
    }

    public boolean queueAction(int action) {
        if (action < ACTION_FORWARD || action > ACTION_DESCEND || actionCooldown > 0) {
            return false;
        }
        queuedAction = action;
        return true;
    }

    public boolean canMoveUp() {
        if (turtle == null) {
            return false;
        }
        ChunkCoordinates position = turtle.getPosition();
        return position.posY < 255 && worldObj.isAirBlock(position.posX, position.posY + 1, position.posZ) && hasFuel();
    }

    private boolean performAction(int action) {
        if (turtle == null) {
            return false;
        }
        switch (action) {
            case ACTION_TURN_LEFT:
                turn(-1, TurtleAnimation.TurnLeft);
                return true;
            case ACTION_TURN_RIGHT:
                turn(1, TurtleAnimation.TurnRight);
                return true;
            case ACTION_FORWARD:
                return moveForward();
            case ACTION_ASCEND:
                return moveVertical(1, TurtleAnimation.MoveUp);
            case ACTION_DESCEND:
                return moveVertical(-1, TurtleAnimation.MoveDown);
            default:
                return false;
        }
    }

    private void turn(int delta, TurtleAnimation animation) {
        int[] directions = { 2, 5, 3, 4 };
        int index = 0;
        for (int i = 0; i < directions.length; i++) {
            if (directions[i] == turtle.getDirection()) {
                index = i;
                break;
            }
        }
        index = (index + delta + directions.length) % directions.length;
        turtle.setDirection(directions[index]);
        turtle.playAnimation(animation);
    }

    private boolean moveForward() {
        ChunkCoordinates position = turtle.getPosition();
        int x = position.posX;
        int y = position.posY;
        int z = position.posZ;
        switch (turtle.getDirection()) {
            case 2:
                z--;
                break;
            case 5:
                x++;
                break;
            case 3:
                z++;
                break;
            case 4:
                x--;
                break;
            default:
                return false;
        }
        return moveTo(x, y, z, TurtleAnimation.MoveForward);
    }

    private boolean moveVertical(int delta, TurtleAnimation animation) {
        ChunkCoordinates position = turtle.getPosition();
        int y = position.posY + delta;
        if (y < 0 || y > 255) {
            return false;
        }
        return moveTo(position.posX, y, position.posZ, animation);
    }

    private boolean moveTo(int x, int y, int z, TurtleAnimation animation) {
        if (!worldObj.isAirBlock(x, y, z) || !hasFuel()) {
            return false;
        }
        turtle.playAnimation(animation);
        turtle.teleportTo(worldObj, x, y, z);
        turtle.consumeFuel(Config.turtleRidableFuelPerMove);
        followTurtle();
        return true;
    }

    private boolean hasFuel() {
        return !turtle.isFuelNeeded() || turtle.getFuelLevel() >= Config.turtleRidableFuelPerMove;
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        if (riddenByEntity != null && riddenByEntity != player) {
            return false;
        }
        if (!worldObj.isRemote) {
            player.mountEntity(this);
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return worldObj.isRemote ? RidableTurtleInput.wantsToRide() : true;
    }

    @Override
    public boolean canAttackWithItem() {
        return false;
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        double dx = x - posX;
        double dy = y - posY;
        double dz = z - posZ;
        if (Math.abs(dx) > SNAP_DISTANCE || Math.abs(dy) > SNAP_DISTANCE || Math.abs(dz) > SNAP_DISTANCE) {
            setPosition(x, y, z);
            interpolating = false;
        } else {
            targetX = x;
            targetY = y;
            targetZ = z;
            interpolating = true;
        }
        setRotation(yaw, pitch);
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    public static List<RidableTurtleEntity> findNear(ITurtleAccess turtle, int radius) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            turtle.getPosition().posX - radius,
            turtle.getPosition().posY - radius,
            turtle.getPosition().posZ - radius,
            turtle.getPosition().posX + radius + 1,
            turtle.getPosition().posY + radius + 1,
            turtle.getPosition().posZ + radius + 1);
        @SuppressWarnings("unchecked")
        List<RidableTurtleEntity> found = turtle.getWorld()
            .getEntitiesWithinAABB(RidableTurtleEntity.class, box);
        return found;
    }
}
