package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Basis;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.ProjectedPoint;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

/** Pure world-space geometry: head/fixed/camera/billboard bases, anchors, lines, fade and projection. */
class GlassesWorldGeometryTest {

    @Test
    void headBasisUsesMinecraftCardinalAngles() {
        Basis forward = GlassesWorldGeometry.headBasis(0.0F, 0.0F);
        assertVec(0.0D, 0.0D, 1.0D, forward.forward);
        assertVec(-1.0D, 0.0D, 0.0D, forward.right);
        assertVec(0.0D, 1.0D, 0.0D, forward.up);
        assertTrue(forward.isOrthonormal(1.0E-9D));

        Basis west = GlassesWorldGeometry.headBasis(90.0F, 0.0F);
        assertVec(-1.0D, 0.0D, 0.0D, west.forward);
        assertVec(0.0D, 0.0D, -1.0D, west.right);
        assertVec(0.0D, 1.0D, 0.0D, west.up);
        assertTrue(west.isOrthonormal(1.0E-9D));

        Basis down = GlassesWorldGeometry.headBasis(0.0F, 90.0F);
        assertVec(0.0D, -1.0D, 0.0D, down.forward);
        assertVec(0.0D, 0.0D, 1.0D, down.up);
        assertTrue(down.isOrthonormal(1.0E-9D));

        Basis upTilt = GlassesWorldGeometry.headBasis(0.0F, -90.0F);
        assertVec(0.0D, 1.0D, 0.0D, upTilt.forward);
        assertVec(0.0D, 0.0D, -1.0D, upTilt.up);

        for (float yaw : new float[] { -180.0F, -75.0F, 33.0F, 179.0F }) {
            for (float pitch : new float[] { -89.0F, -20.0F, 0.0F, 47.0F, 89.0F }) {
                assertTrue(
                    GlassesWorldGeometry.headBasis(yaw, pitch)
                        .isOrthonormal(1.0E-9D));
            }
        }
    }

    @Test
    void fixedOrientationAppliesRollAboutLocalForward() {
        Basis noRoll = GlassesWorldGeometry.fixedOrientation(35.0F, -20.0F, 0.0F);
        Basis rolled = GlassesWorldGeometry.fixedOrientation(35.0F, -20.0F, 90.0F);
        assertTrue(rolled.isOrthonormal(1.0E-9D));
        assertVec(noRoll.forward.x, noRoll.forward.y, noRoll.forward.z, rolled.forward);
        assertVec(noRoll.up.x, noRoll.up.y, noRoll.up.z, rolled.right);
        assertVec(-noRoll.right.x, -noRoll.right.y, -noRoll.right.z, rolled.up);
        assertEquals(0.0D, rolled.right.dot(rolled.forward), 1.0E-9D);
        assertEquals(0.0D, rolled.up.dot(rolled.forward), 1.0E-9D);
    }

    @Test
    void extractsCameraBasisAndBuildsBillboardBasis() {
        // Column-major modelview for the Minecraft yaw-0 camera: right=-X, up=+Y, back=-Z.
        float[] matrix = { -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F,
            1.0F };
        Basis camera = GlassesWorldGeometry.cameraBasisFromModelview(matrix);
        assertVec(-1.0D, 0.0D, 0.0D, camera.right);
        assertVec(0.0D, 1.0D, 0.0D, camera.up);
        assertVec(0.0D, 0.0D, -1.0D, camera.forward);
        assertTrue(camera.isOrthonormal(1.0E-9D));

        Basis billboard = GlassesWorldGeometry.billboardBasis(camera, 0.0F);
        assertVec(camera.right.x, camera.right.y, camera.right.z, billboard.right);
        assertVec(camera.up.x, camera.up.y, camera.up.z, billboard.up);
        assertVec(camera.forward.x, camera.forward.y, camera.forward.z, billboard.forward);
        assertVec(-1.0D, 0.0D, 0.0D, billboard.right);
        assertVec(0.0D, 0.0D, -1.0D, billboard.forward);

        Basis rolled = GlassesWorldGeometry.billboardBasis(camera, 90.0F);
        assertVec(camera.up.x, camera.up.y, camera.up.z, rolled.right);
        assertVec(camera.forward.x, camera.forward.y, camera.forward.z, rolled.forward);
        assertVec(1.0D, 0.0D, 0.0D, rolled.up);
        assertTrue(rolled.isOrthonormal(1.0E-9D));

        assertEquals(Basis.identity().right.x, GlassesWorldGeometry.cameraBasisFromModelview(null).right.x, 0.0D);
    }

    @Test
    void frameLocalPixelMappingAndAnchors() {
        GlassesWorldEntry frame = frame(64.0F, 32.0F, 0.5F, 0, 0);
        assertEquals(32.0D, GlassesWorldGeometry.framePhysicalWidth(frame), 1.0E-9D);
        assertEquals(16.0D, GlassesWorldGeometry.framePhysicalHeight(frame), 1.0E-9D);
        Vec3[] corners = GlassesWorldGeometry.frameLocalCorners(frame);
        assertEquals(4, corners.length);
        assertVec(0.0D, 0.0D, 0.0D, corners[0]);
        assertVec(32.0D, 0.0D, 0.0D, corners[1]);
        assertVec(32.0D, 16.0D, 0.0D, corners[2]);
        assertVec(0.0D, 16.0D, 0.0D, corners[3]);

        GlassesWorldEntry centered = frame(64.0F, 32.0F, 0.5F, 1, 1);
        Vec3[] centeredCorners = GlassesWorldGeometry.frameLocalCorners(centered);
        assertVec(-16.0D, -8.0D, 0.0D, centeredCorners[0]);
        assertVec(16.0D, 8.0D, 0.0D, centeredCorners[2]);

        GlassesWorldEntry endAnchored = frame(64.0F, 32.0F, 0.5F, 2, 2);
        Vec3[] endCorners = GlassesWorldGeometry.frameLocalCorners(endAnchored);
        assertVec(-32.0D, -16.0D, 0.0D, endCorners[0]);
        assertVec(0.0D, 0.0D, 0.0D, endCorners[2]);

        assertVec(3.0D, 4.0D, 0.0D, GlassesWorldGeometry.frameLocalPoint(6.0D, 8.0D, 0.5D));
        assertVec(3.0D, 4.0D, 0.0D, GlassesWorldGeometry.frameLocalPoint(6.0D, 8.0D, frame));
    }

    @Test
    void boxBoundsAndCornersRespectAnchors() {
        GlassesWorldEntry box = box(2.0D, 4.0D, 6.0D, 0, 0, 0);
        double[] bounds = GlassesWorldGeometry.boxLocalBounds(box);
        assertEquals(0.0D, bounds[0], 1.0E-9D);
        assertEquals(0.0D, bounds[1], 1.0E-9D);
        assertEquals(0.0D, bounds[2], 1.0E-9D);
        assertEquals(2.0D, bounds[3], 1.0E-9D);
        assertEquals(4.0D, bounds[4], 1.0E-9D);
        assertEquals(6.0D, bounds[5], 1.0E-9D);

        GlassesWorldEntry centered = box(2.0D, 4.0D, 6.0D, 1, 1, 1);
        Vec3[] local = GlassesWorldGeometry.boxLocalCorners(centered);
        assertVec(-1.0D, -2.0D, -3.0D, local[0]);
        assertVec(1.0D, 2.0D, 3.0D, local[7]);

        GlassesWorldEntry end = box(2.0D, 4.0D, 6.0D, 2, 2, 2);
        Vec3[] endCorners = GlassesWorldGeometry.boxLocalCorners(end);
        assertVec(-2.0D, -4.0D, -6.0D, endCorners[0]);
        assertVec(0.0D, 0.0D, 0.0D, endCorners[7]);

        Vec3[] world = GlassesWorldGeometry.boxWorldCorners(box, Basis.identity(), new Vec3(10.0D, 20.0D, 30.0D), 2.0D);
        assertVec(10.0D, 20.0D, 30.0D, world[0]);
        assertVec(14.0D, 28.0D, 42.0D, world[7]);
    }

    @Test
    void lineEndpointsAndBoundingRadii() {
        GlassesWorldEntry line = new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_LINE,
            2,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            2,
            0,
            0,
            0,
            0,
            1.0D,
            2.0D,
            3.0D,
            4.0D,
            6.0D,
            8.0D,
            0.0F,
            0.0F,
            0.0F,
            2.0F,
            0.0F,
            0.0F,
            0.0F,
            0.5F,
            null,
            null,
            0);
        Vec3[] local = GlassesWorldGeometry.lineLocalEndpoints(line);
        assertVec(0.0D, 0.0D, 0.0D, local[0]);
        assertVec(3.0D, 4.0D, 5.0D, local[1]);
        Vec3[] world = GlassesWorldGeometry
            .lineWorldEndpoints(line, Basis.identity(), new Vec3(10.0D, 20.0D, 30.0D), 2.0D);
        assertVec(10.0D, 20.0D, 30.0D, world[0]);
        assertVec(16.0D, 28.0D, 40.0D, world[1]);
        assertEquals(Math.sqrt(50.0D) + 0.5D, GlassesWorldGeometry.boundingRadius(line), 1.0E-9D);

        GlassesWorldEntry box = box(2.0D, 4.0D, 6.0D, 0, 0, 0);
        assertEquals(Math.sqrt(56.0D) * 0.5D, GlassesWorldGeometry.boundingRadius(box), 1.0E-9D);
        GlassesWorldEntry frame = frame(6.0F, 8.0F, 0.5F, 0, 0);
        assertEquals(2.5D, GlassesWorldGeometry.boundingRadius(frame), 1.0E-9D);
        assertEquals(0.0D, GlassesWorldGeometry.boundingRadius(null), 1.0E-9D);
    }

    @Test
    void rangeFadeAlphaIsLinearAndBounded() {
        assertEquals(1.0F, GlassesWorldGeometry.rangeFadeAlpha(10.0D, 0.0D, 16.0D), 1.0E-6F);
        assertEquals(1.0F, GlassesWorldGeometry.rangeFadeAlpha(0.0D, 128.0D, 16.0D), 1.0E-6F);
        assertEquals(1.0F, GlassesWorldGeometry.rangeFadeAlpha(112.0D, 128.0D, 16.0D), 1.0E-6F);
        assertEquals(0.5F, GlassesWorldGeometry.fadeAlpha(120.0D, 128.0D, 16.0D), 1.0E-6F);
        assertEquals(0.0F, GlassesWorldGeometry.rangeFadeAlpha(128.0D, 128.0D, 16.0D), 1.0E-6F);
        assertEquals(0.0F, GlassesWorldGeometry.rangeFadeAlpha(200.0D, 128.0D, 16.0D), 1.0E-6F);
        assertEquals(1.0F, GlassesWorldGeometry.rangeFadeAlpha(127.0D, 128.0D, 0.0D), 1.0E-6F);
        assertEquals(0.0F, GlassesWorldGeometry.rangeFadeAlpha(128.0D, 128.0D, 0.0F), 1.0E-6F);
    }

    @Test
    void cameraRelativeSubtractionPreservesDoublePrecision() {
        Vec3 world = new Vec3(30000000.125D, 64.5D, -30000000.75D);
        Vec3 camera = new Vec3(30000000.0D, 64.25D, -30000000.5D);
        Vec3 relative = GlassesWorldGeometry.cameraRelative(world, camera);
        assertEquals(0.125D, relative.x, 1.0E-12D);
        assertEquals(0.25D, relative.y, 1.0E-12D);
        assertEquals(-0.25D, relative.z, 1.0E-12D);
        float[] floats = GlassesWorldGeometry.cameraRelativeFloat(world, camera);
        assertEquals(0.125F, floats[0], 0.0F);
        assertEquals(0.25F, floats[1], 0.0F);
        assertEquals(-0.25F, floats[2], 0.0F);
    }

    @Test
    void pureProjectionHandlesCenterRightUpNearFarAndBehind() {
        Vec3 camera = new Vec3(0.0D, 0.0D, 0.0D);
        Basis basis = GlassesWorldGeometry.cameraBasisFromModelview(
            new float[] { 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                1.0F });
        ProjectedPoint center = GlassesWorldGeometry
            .project(new Vec3(0.0D, 0.0D, -10.0D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertTrue(center.visible);
        assertEquals(0.0D, center.ndcX, 1.0E-9D);
        assertEquals(0.0D, center.ndcY, 1.0E-9D);
        assertEquals(10.0D, center.depth, 1.0E-9D);
        assertEquals(50.0D, center.toScreenX(100), 1.0E-9D);
        assertEquals(50.0D, center.toScreenY(100), 1.0E-9D);

        ProjectedPoint right = GlassesWorldGeometry
            .project(new Vec3(10.0D, 0.0D, -10.0D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertTrue(right.visible);
        assertEquals(1.0D, right.ndcX, 1.0E-9D);
        ProjectedPoint up = GlassesWorldGeometry
            .project(new Vec3(0.0D, 10.0D, -10.0D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertTrue(up.visible);
        assertEquals(1.0D, up.ndcY, 1.0E-9D);
        assertEquals(0.0D, up.toScreenY(100), 1.0E-9D);

        ProjectedPoint behind = GlassesWorldGeometry
            .project(new Vec3(0.0D, 0.0D, 10.0D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertFalse(behind.visible);
        ProjectedPoint tooFar = GlassesWorldGeometry
            .project(new Vec3(0.0D, 0.0D, -200.0D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertFalse(tooFar.visible);
        ProjectedPoint tooNear = GlassesWorldGeometry
            .project(new Vec3(0.0D, 0.0D, -0.01D), camera, basis, 90.0D, 1.0D, 0.1D, 100.0D);
        assertFalse(tooNear.visible);
    }

    private static GlassesWorldEntry frame(float width, float height, float scale, int anchorX, int anchorY) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_FRAME,
            1,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            2,
            0,
            anchorX,
            anchorY,
            0,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            scale,
            width,
            height,
            0.0F,
            0.0F,
            null,
            "",
            0);
    }

    private static GlassesWorldEntry box(double width, double height, double depth, int anchorX, int anchorY,
        int anchorZ) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_BOX,
            1,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            2,
            0,
            anchorX,
            anchorY,
            anchorZ,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            (float) width,
            (float) height,
            (float) depth,
            0.0F,
            null,
            null,
            0);
    }

    private static void assertVec(double x, double y, double z, Vec3 actual) {
        assertEquals(x, actual.x, 1.0E-9D);
        assertEquals(y, actual.y, 1.0E-9D);
        assertEquals(z, actual.z, 1.0E-9D);
    }
}
