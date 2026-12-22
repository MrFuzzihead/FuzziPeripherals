package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

class SelectorOrientationTest {

    private static final double EPSILON = 1e-12D;

    @Test
    void metadataOrderMatchesOpenModsTwelveDirections() {
        ForgeDirection[][] expected = {
            // x, y, z
            { ForgeDirection.EAST, ForgeDirection.DOWN, ForgeDirection.NORTH },
            { ForgeDirection.EAST, ForgeDirection.UP, ForgeDirection.SOUTH },
            { ForgeDirection.WEST, ForgeDirection.NORTH, ForgeDirection.DOWN },
            { ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.DOWN },
            { ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.DOWN },
            { ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.DOWN },
            { ForgeDirection.WEST, ForgeDirection.DOWN, ForgeDirection.SOUTH },
            { ForgeDirection.NORTH, ForgeDirection.DOWN, ForgeDirection.WEST },
            { ForgeDirection.SOUTH, ForgeDirection.DOWN, ForgeDirection.EAST },
            { ForgeDirection.WEST, ForgeDirection.UP, ForgeDirection.NORTH },
            { ForgeDirection.NORTH, ForgeDirection.UP, ForgeDirection.EAST },
            { ForgeDirection.SOUTH, ForgeDirection.UP, ForgeDirection.WEST } };
        assertEquals(12, SelectorOrientation.values().length);
        for (int metadata = 0; metadata < expected.length; metadata++) {
            SelectorOrientation orientation = SelectorOrientation.fromMetadata(metadata);
            assertEquals(metadata, orientation.ordinal());
            assertEquals(expected[metadata][0], orientation.xAxis, "x axis " + metadata);
            assertEquals(expected[metadata][1], orientation.yAxis, "y axis " + metadata);
            assertEquals(expected[metadata][2], orientation.zAxis, "z axis " + metadata);
            assertOrthogonal(orientation);
        }
    }

    @Test
    void metadataFallsBackToFirstOrientationWhenOutOfRange() {
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromMetadata(-1));
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromMetadata(12));
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromMetadata(99));
    }

    @Test
    void inventoryOrientationIsSouthFrontWithDownPointingDown() {
        assertEquals(SelectorOrientation.SOUTH_DOWN, SelectorOrientation.INVENTORY);
        assertEquals(3, SelectorOrientation.INVENTORY_METADATA);
        assertEquals(ForgeDirection.SOUTH, SelectorOrientation.INVENTORY.yAxis);
        assertEquals(ForgeDirection.DOWN, SelectorOrientation.INVENTORY.zAxis);
    }

    @Test
    void surfacePlacementMatchesOriginalMapping() {
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromSurface(ForgeDirection.DOWN));
        assertEquals(SelectorOrientation.UP_SOUTH, SelectorOrientation.fromSurface(ForgeDirection.UP));
        assertEquals(SelectorOrientation.NORTH_DOWN, SelectorOrientation.fromSurface(ForgeDirection.NORTH));
        assertEquals(SelectorOrientation.SOUTH_DOWN, SelectorOrientation.fromSurface(ForgeDirection.SOUTH));
        assertEquals(SelectorOrientation.WEST_DOWN, SelectorOrientation.fromSurface(ForgeDirection.WEST));
        assertEquals(SelectorOrientation.EAST_DOWN, SelectorOrientation.fromSurface(ForgeDirection.EAST));
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromSurface(ForgeDirection.UNKNOWN));
    }

    @Test
    void entityPlacementUsesYawAndPitchThresholds() {
        assertEquals(SelectorOrientation.NORTH_DOWN, SelectorOrientation.fromYawPitch(0.0F, 0.0F));
        assertEquals(SelectorOrientation.EAST_DOWN, SelectorOrientation.fromYawPitch(90.0F, 0.0F));
        assertEquals(SelectorOrientation.SOUTH_DOWN, SelectorOrientation.fromYawPitch(180.0F, 0.0F));
        assertEquals(SelectorOrientation.WEST_DOWN, SelectorOrientation.fromYawPitch(270.0F, 0.0F));
        assertEquals(SelectorOrientation.WEST_DOWN, SelectorOrientation.fromYawPitch(-90.0F, 0.0F));

        assertEquals(SelectorOrientation.NORTH_DOWN, SelectorOrientation.fromYawPitch(0.0F, 45.5F));
        assertEquals(SelectorOrientation.UP_NORTH, SelectorOrientation.fromYawPitch(0.0F, 45.6F));
        assertEquals(SelectorOrientation.DOWN_NORTH, SelectorOrientation.fromYawPitch(0.0F, -45.6F));
        assertEquals(SelectorOrientation.NORTH_DOWN, SelectorOrientation.fromYawPitch(0.0F, -45.5F));
        assertEquals(SelectorOrientation.UP_EAST, SelectorOrientation.fromYawPitch(90.0F, 46.0F));
        assertEquals(SelectorOrientation.DOWN_EAST, SelectorOrientation.fromYawPitch(90.0F, -46.0F));

        EntityLivingBase entity = mock(EntityLivingBase.class);
        entity.rotationYaw = 90.0F;
        entity.rotationPitch = 46.0F;
        assertEquals(SelectorOrientation.UP_EAST, SelectorOrientation.fromEntity(entity));
        entity.rotationPitch = 10.0F;
        assertEquals(SelectorOrientation.EAST_DOWN, SelectorOrientation.fromEntity(entity));
    }

    @Test
    void worldAndLocalCoordinatesRoundTripInBothDirections() {
        double[][] points = { { 0.0D, 0.0D, 0.0D }, { 1.0D, 1.0D, 1.0D }, { 0.5D, 0.5D, 0.5D }, { 0.25D, 0.75D, 0.33D },
            { 0.9D, 0.1D, 0.6D } };
        for (SelectorOrientation o : SelectorOrientation.values()) {
            for (double[] p : points) {
                double wx = o.toWorldX(p[0], p[1], p[2]);
                double wy = o.toWorldY(p[0], p[1], p[2]);
                double wz = o.toWorldZ(p[0], p[1], p[2]);
                assertEquals(p[0], o.toLocalX(wx, wy, wz), EPSILON, o + " x");
                assertEquals(p[1], o.toLocalY(wx, wy, wz), EPSILON, o + " y");
                assertEquals(p[2], o.toLocalZ(wx, wy, wz), EPSILON, o + " z");

                double lx = o.toLocalX(p[0], p[1], p[2]);
                double ly = o.toLocalY(p[0], p[1], p[2]);
                double lz = o.toLocalZ(p[0], p[1], p[2]);
                assertEquals(p[0], o.toWorldX(lx, ly, lz), EPSILON, o + " world x");
                assertEquals(p[1], o.toWorldY(lx, ly, lz), EPSILON, o + " world y");
                assertEquals(p[2], o.toWorldZ(lx, ly, lz), EPSILON, o + " world z");
            }
        }
    }

    @Test
    void knownOrientationsMapCornersCorrectly() {
        assertEquals(0.2D, SelectorOrientation.UP_SOUTH.toWorldX(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.3D, SelectorOrientation.UP_SOUTH.toWorldY(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.4D, SelectorOrientation.UP_SOUTH.toWorldZ(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.2D, SelectorOrientation.UP_SOUTH.toLocalX(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.3D, SelectorOrientation.UP_SOUTH.toLocalY(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.4D, SelectorOrientation.UP_SOUTH.toLocalZ(0.2D, 0.3D, 0.4D), EPSILON);

        // DOWN_NORTH maps the local front (+Y) to world down and local south (+Z) to world north.
        assertEquals(0.2D, SelectorOrientation.DOWN_NORTH.toWorldX(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.7D, SelectorOrientation.DOWN_NORTH.toWorldY(0.2D, 0.3D, 0.4D), EPSILON);
        assertEquals(0.6D, SelectorOrientation.DOWN_NORTH.toWorldZ(0.2D, 0.3D, 0.4D), EPSILON);
    }

    @Test
    void worldAndLocalSidesAreInverseAndFrontFollowsYAxis() {
        for (SelectorOrientation o : SelectorOrientation.values()) {
            for (ForgeDirection world : ForgeDirection.VALID_DIRECTIONS) {
                ForgeDirection local = o.worldToLocalSide(world);
                assertNotNull(local, o + " " + world);
                assertEquals(world, o.localToWorldSide(local), o + " " + world);
            }
            assertEquals(ForgeDirection.UNKNOWN, o.worldToLocalSide(ForgeDirection.UNKNOWN));
            assertEquals(ForgeDirection.UNKNOWN, o.localToWorldSide(ForgeDirection.UNKNOWN));
            assertEquals(o.yAxis, o.localToWorldSide(ForgeDirection.UP));
            assertEquals(o.yAxis.getOpposite(), o.localToWorldSide(ForgeDirection.DOWN));
            assertEquals(o.xAxis, o.localToWorldSide(ForgeDirection.EAST));
            assertEquals(o.zAxis, o.localToWorldSide(ForgeDirection.SOUTH));
        }
    }

    @Test
    void lookupYZReturnsNullForInvalidAxisPairs() {
        assertNull(SelectorOrientation.lookupYZ(ForgeDirection.UP, ForgeDirection.UP));
        assertNull(SelectorOrientation.lookupYZ(ForgeDirection.UNKNOWN, ForgeDirection.DOWN));
        assertNull(SelectorOrientation.lookupYZ(ForgeDirection.UP, ForgeDirection.UNKNOWN));
        assertNull(SelectorOrientation.lookupYZ(null, ForgeDirection.DOWN));
        assertNull(SelectorOrientation.lookupYZ(ForgeDirection.UP, null));
    }

    @Test
    void toolRotationMatchesTwelveDirectionRules() {
        assertEquals(SelectorOrientation.EAST_DOWN, SelectorOrientation.NORTH_DOWN.rotateWithTool(ForgeDirection.EAST));
        assertEquals(
            SelectorOrientation.DOWN_NORTH,
            SelectorOrientation.NORTH_DOWN.rotateWithTool(ForgeDirection.DOWN));
        assertEquals(SelectorOrientation.NORTH_DOWN, SelectorOrientation.UP_WEST.rotateWithTool(ForgeDirection.NORTH));
        assertEquals(SelectorOrientation.UP_SOUTH, SelectorOrientation.NORTH_DOWN.rotateWithTool(ForgeDirection.UP));
        assertEquals(SelectorOrientation.DOWN_WEST, SelectorOrientation.DOWN_NORTH.rotateWithTool(ForgeDirection.DOWN));
        assertNull(SelectorOrientation.UP_SOUTH.rotateWithTool(ForgeDirection.UNKNOWN));
        assertNull(SelectorOrientation.UP_SOUTH.rotateWithTool(null));

        SelectorOrientation up = SelectorOrientation.UP_SOUTH;
        for (SelectorOrientation expected : new SelectorOrientation[] { SelectorOrientation.UP_WEST,
            SelectorOrientation.UP_NORTH, SelectorOrientation.UP_EAST }) {
            up = up.rotateWithTool(ForgeDirection.UP);
            assertEquals(expected, up);
            assertEquals(ForgeDirection.UP, up.yAxis);
        }
        assertEquals(SelectorOrientation.UP_SOUTH, up.rotateWithTool(ForgeDirection.UP));

        SelectorOrientation down = SelectorOrientation.DOWN_NORTH;
        for (SelectorOrientation expected : new SelectorOrientation[] { SelectorOrientation.DOWN_WEST,
            SelectorOrientation.DOWN_SOUTH, SelectorOrientation.DOWN_EAST }) {
            down = down.rotateWithTool(ForgeDirection.DOWN);
            assertEquals(expected, down);
            assertEquals(ForgeDirection.DOWN, down.yAxis);
        }
        assertEquals(SelectorOrientation.DOWN_NORTH, down.rotateWithTool(ForgeDirection.DOWN));
    }

    @Test
    void glMatrixUsesColumnMajorBasisVectors() {
        for (SelectorOrientation o : SelectorOrientation.values()) {
            float[] matrix = o.glMatrix();
            assertEquals(16, matrix.length);
            assertEquals(o.xAxis.offsetX, matrix[0], 0.0F);
            assertEquals(o.xAxis.offsetY, matrix[1], 0.0F);
            assertEquals(o.xAxis.offsetZ, matrix[2], 0.0F);
            assertEquals(0.0F, matrix[3], 0.0F);
            assertEquals(o.yAxis.offsetX, matrix[4], 0.0F);
            assertEquals(o.yAxis.offsetY, matrix[5], 0.0F);
            assertEquals(o.yAxis.offsetZ, matrix[6], 0.0F);
            assertEquals(0.0F, matrix[7], 0.0F);
            assertEquals(o.zAxis.offsetX, matrix[8], 0.0F);
            assertEquals(o.zAxis.offsetY, matrix[9], 0.0F);
            assertEquals(o.zAxis.offsetZ, matrix[10], 0.0F);
            assertEquals(0.0F, matrix[11], 0.0F);
            assertEquals(0.0F, matrix[12], 0.0F);
            assertEquals(0.0F, matrix[13], 0.0F);
            assertEquals(0.0F, matrix[14], 0.0F);
            assertEquals(1.0F, matrix[15], 0.0F);
        }
    }

    private static void assertOrthogonal(SelectorOrientation orientation) {
        assertEquals(0, dot(orientation.xAxis, orientation.yAxis), orientation + " x.y");
        assertEquals(0, dot(orientation.zAxis, orientation.yAxis), orientation + " z.y");
        assertEquals(0, dot(orientation.xAxis, orientation.zAxis), orientation + " x.z");
        assertTrue(
            orientation.xAxis != orientation.yAxis && orientation.xAxis != orientation.zAxis
                && orientation.yAxis != orientation.zAxis);
    }

    private static int dot(ForgeDirection a, ForgeDirection b) {
        return a.offsetX * b.offsetX + a.offsetY * b.offsetY + a.offsetZ * b.offsetZ;
    }
}
