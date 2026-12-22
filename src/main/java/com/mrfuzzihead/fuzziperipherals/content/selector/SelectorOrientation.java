package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * The twelve block orientations supported by the upstream OpenPeripheral item selector.
 *
 * <p>
 * Declarations are deliberately in the same metadata order as OpenModsLib's
 * {@code BlockRotationMode.TWELVE_DIRECTIONS}. Each constant stores the local east (X), up/front (Y) and south/down
 * (Z) axes in world coordinates. Local +Y is the face that displays the selector slots.
 * </p>
 */
public enum SelectorOrientation {

    // Metadata 0-11: identical ordering to BlockRotationMode.TWELVE_DIRECTIONS.
    DOWN_NORTH(ForgeDirection.DOWN, ForgeDirection.NORTH),
    UP_SOUTH(ForgeDirection.UP, ForgeDirection.SOUTH),
    NORTH_DOWN(ForgeDirection.NORTH, ForgeDirection.DOWN),
    SOUTH_DOWN(ForgeDirection.SOUTH, ForgeDirection.DOWN),
    WEST_DOWN(ForgeDirection.WEST, ForgeDirection.DOWN),
    EAST_DOWN(ForgeDirection.EAST, ForgeDirection.DOWN),
    DOWN_SOUTH(ForgeDirection.DOWN, ForgeDirection.SOUTH),
    DOWN_WEST(ForgeDirection.DOWN, ForgeDirection.WEST),
    DOWN_EAST(ForgeDirection.DOWN, ForgeDirection.EAST),
    UP_NORTH(ForgeDirection.UP, ForgeDirection.NORTH),
    UP_EAST(ForgeDirection.UP, ForgeDirection.EAST),
    UP_WEST(ForgeDirection.UP, ForgeDirection.WEST);

    /**
     * Inventory render orientation used by the original block (south face showing the front, local south pointing
     * down).
     */
    public static final SelectorOrientation INVENTORY = SOUTH_DOWN;

    /** Metadata value corresponding to {@link #INVENTORY}. */
    public static final int INVENTORY_METADATA = INVENTORY.ordinal();

    private static final SelectorOrientation[] VALUES = values();

    /** Local +X (east) axis expressed as a world direction. */
    public final ForgeDirection xAxis;

    /** Local +Y (front / displayed slot face) axis expressed as a world direction. */
    public final ForgeDirection yAxis;

    /** Local +Z (south / down on the displayed face) axis expressed as a world direction. */
    public final ForgeDirection zAxis;

    SelectorOrientation(ForgeDirection yAxis, ForgeDirection zAxis) {
        this.yAxis = yAxis;
        this.zAxis = zAxis;
        ForgeDirection x = cross(yAxis, zAxis);
        if (x == null) {
            throw new IllegalStateException("Orientation axes must be perpendicular: " + yAxis + ", " + zAxis);
        }
        this.xAxis = x;
    }

    /** Convert a metadata value to an orientation, falling back to metadata zero for out-of-range values. */
    public static SelectorOrientation fromMetadata(int metadata) {
        return metadata >= 0 && metadata < VALUES.length ? VALUES[metadata] : VALUES[0];
    }

    /** Placement orientation for a face clicked directly (surface placement mode). */
    public static SelectorOrientation fromSurface(ForgeDirection side) {
        switch (side) {
            case DOWN:
                return VALUES[0];
            case UP:
                return VALUES[1];
            case NORTH:
                return VALUES[2];
            case SOUTH:
                return VALUES[3];
            case WEST:
                return VALUES[4];
            case EAST:
                return VALUES[5];
            default:
                return VALUES[0];
        }
    }

    /** Placement orientation matching the original entity-angle placement mode. */
    public static SelectorOrientation fromEntity(EntityLivingBase entity) {
        return fromYawPitch(entity.rotationYaw, entity.rotationPitch);
    }

    /** Pure yaw/pitch form of {@link #fromEntity(EntityLivingBase)} for tests and placement helpers. */
    public static SelectorOrientation fromYawPitch(float yaw, float pitch) {
        ForgeDirection playerDir = twoDimensionalDirection(yaw).getOpposite();
        if (pitch > 45.5F) {
            return lookupYZ(ForgeDirection.UP, playerDir);
        }
        if (pitch < -45.5F) {
            return lookupYZ(ForgeDirection.DOWN, playerDir);
        }
        return lookupYZ(playerDir, ForgeDirection.DOWN);
    }

    /** Look up the orientation whose local +Y and +Z axes equal the supplied world directions. */
    public static SelectorOrientation lookupYZ(ForgeDirection yAxis, ForgeDirection zAxis) {
        for (SelectorOrientation orientation : VALUES) {
            if (orientation.yAxis == yAxis && orientation.zAxis == zAxis) {
                return orientation;
            }
        }
        return null;
    }

    /** Rotate this orientation with a tool along the supplied world/face axis. */
    public SelectorOrientation rotateWithTool(ForgeDirection axis) {
        if (axis == null) {
            return null;
        }
        switch (axis) {
            case NORTH:
            case SOUTH:
            case EAST:
            case WEST:
                return lookupYZ(axis, ForgeDirection.DOWN);
            case UP:
                if (yAxis != ForgeDirection.UP) {
                    return lookupYZ(ForgeDirection.UP, ForgeDirection.SOUTH);
                }
                return rotateAroundLocalY();
            case DOWN:
                if (yAxis != ForgeDirection.DOWN) {
                    return lookupYZ(ForgeDirection.DOWN, ForgeDirection.NORTH);
                }
                return rotateAroundLocalY();
            default:
                return null;
        }
    }

    /**
     * OpenMods rotation around local +Y: new local east is the old local south while local up is unchanged.
     */
    public SelectorOrientation rotateAroundLocalY() {
        ForgeDirection oldZ = zAxis;
        ForgeDirection oldY = yAxis;
        for (SelectorOrientation orientation : VALUES) {
            if (orientation.xAxis == oldZ && orientation.yAxis == oldY) {
                return orientation;
            }
        }
        throw new IllegalStateException("No valid rotation around local Y for " + this);
    }

    /** Convert a world-space side (face normal) into the local face that has the matching icon. */
    public ForgeDirection worldToLocalSide(ForgeDirection worldSide) {
        if (worldSide == xAxis) {
            return ForgeDirection.EAST;
        }
        if (worldSide == xAxis.getOpposite()) {
            return ForgeDirection.WEST;
        }
        if (worldSide == yAxis) {
            return ForgeDirection.UP;
        }
        if (worldSide == yAxis.getOpposite()) {
            return ForgeDirection.DOWN;
        }
        if (worldSide == zAxis) {
            return ForgeDirection.SOUTH;
        }
        if (worldSide == zAxis.getOpposite()) {
            return ForgeDirection.NORTH;
        }
        return ForgeDirection.UNKNOWN;
    }

    /** Convert a local face direction to the world face direction it occupies in this orientation. */
    public ForgeDirection localToWorldSide(ForgeDirection localSide) {
        switch (localSide) {
            case EAST:
                return xAxis;
            case WEST:
                return xAxis.getOpposite();
            case UP:
                return yAxis;
            case DOWN:
                return yAxis.getOpposite();
            case SOUTH:
                return zAxis;
            case NORTH:
                return zAxis.getOpposite();
            default:
                return ForgeDirection.UNKNOWN;
        }
    }

    /**
     * Convert block-relative world coordinates (0..1 inside the block) into local block coordinates (0..1). Both
     * coordinate spaces are centered on the block center, matching OpenMods block-space transforms.
     */
    public double toLocalX(double worldX, double worldY, double worldZ) {
        return 0.5D + xAxis.offsetX * (worldX - 0.5D)
            + xAxis.offsetY * (worldY - 0.5D)
            + xAxis.offsetZ * (worldZ - 0.5D);
    }

    public double toLocalY(double worldX, double worldY, double worldZ) {
        return 0.5D + yAxis.offsetX * (worldX - 0.5D)
            + yAxis.offsetY * (worldY - 0.5D)
            + yAxis.offsetZ * (worldZ - 0.5D);
    }

    public double toLocalZ(double worldX, double worldY, double worldZ) {
        return 0.5D + zAxis.offsetX * (worldX - 0.5D)
            + zAxis.offsetY * (worldY - 0.5D)
            + zAxis.offsetZ * (worldZ - 0.5D);
    }

    /** Convert local block coordinates (0..1) back to block-relative world coordinates (0..1). */
    public double toWorldX(double localX, double localY, double localZ) {
        return 0.5D + xAxis.offsetX * (localX - 0.5D)
            + yAxis.offsetX * (localY - 0.5D)
            + zAxis.offsetX * (localZ - 0.5D);
    }

    public double toWorldY(double localX, double localY, double localZ) {
        return 0.5D + xAxis.offsetY * (localX - 0.5D)
            + yAxis.offsetY * (localY - 0.5D)
            + zAxis.offsetY * (localZ - 0.5D);
    }

    public double toWorldZ(double localX, double localY, double localZ) {
        return 0.5D + xAxis.offsetZ * (localX - 0.5D)
            + yAxis.offsetZ * (localY - 0.5D)
            + zAxis.offsetZ * (localZ - 0.5D);
    }

    /**
     * Column-major 4x4 matrix mapping local centered coordinates into world coordinates. Suitable for
     * {@code GL11.glMultMatrix(FloatBuffer)} after copying into a buffer.
     */
    public float[] glMatrix() {
        return new float[] { xAxis.offsetX, xAxis.offsetY, xAxis.offsetZ, 0.0F, yAxis.offsetX, yAxis.offsetY,
            yAxis.offsetZ, 0.0F, zAxis.offsetX, zAxis.offsetY, zAxis.offsetZ, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F };
    }

    private static ForgeDirection twoDimensionalDirection(float yaw) {
        int quadrant = ((int) Math.floor(yaw * 4.0F / 360.0F + 0.5D)) & 3;
        switch (quadrant) {
            case 0:
                return ForgeDirection.SOUTH;
            case 1:
                return ForgeDirection.WEST;
            case 2:
                return ForgeDirection.NORTH;
            case 3:
                return ForgeDirection.EAST;
            default:
                return ForgeDirection.SOUTH;
        }
    }

    private static ForgeDirection cross(ForgeDirection a, ForgeDirection b) {
        int x = a.offsetY * b.offsetZ - a.offsetZ * b.offsetY;
        int y = a.offsetZ * b.offsetX - a.offsetX * b.offsetZ;
        int z = a.offsetX * b.offsetY - a.offsetY * b.offsetX;
        for (ForgeDirection direction : ForgeDirection.values()) {
            if (direction != ForgeDirection.UNKNOWN && direction.offsetX == x
                && direction.offsetY == y
                && direction.offsetZ == z) {
                return direction;
            }
        }
        return null;
    }
}
