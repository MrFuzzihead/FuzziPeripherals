package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldAppearance.Batch;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.CameraContext;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.DrawItem;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.RenderPlan;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.SurfaceView;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Basis;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

/** Pure planner: dimensions, wearer/absolute transforms, billboards, culling, hierarchy and deterministic sorting. */
class GlassesWorldRenderPlannerTest {

    private static final CameraContext CAMERA = new CameraContext(
        new Vec3(0.0D, 0.0D, 0.0D),
        Basis.identity(),
        new Vec3(0.0D, 0.0D, 0.0D),
        Basis.identity());

    @Test
    void emptyAndContainerOnlyInputsUseFastPath() {
        assertTrue(
            GlassesWorldRenderPlanner.plan(null, CAMERA, 0, 128, 16, 64)
                .isEmpty());
        assertTrue(
            GlassesWorldRenderPlanner.plan(Collections.emptyList(), CAMERA, 0, 128, 16, 64)
                .isEmpty());
        RenderPlan containerOnly = GlassesWorldRenderPlanner.plan(
            GlassesSurfaceType.GLOBAL,
            Collections.singletonList(
                E.root(1, 0, 0, 0)
                    .build()),
            CAMERA,
            0,
            128,
            16,
            64);
        assertTrue(containerOnly.isEmpty());
        assertEquals(0, containerOnly.size());
        assertEquals(
            0,
            GlassesWorldRenderPlanner.emptyPlan()
                .size());
    }

    @Test
    void wearerRootUsesHeadBasisAndAnchorDimensionIsGated() {
        CameraContext camera = new CameraContext(
            new Vec3(0.0D, 0.0D, 0.0D),
            Basis.identity(),
            new Vec3(10.0D, 20.0D, 30.0D),
            GlassesWorldGeometry.headBasis(0.0F, 0.0F));
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.root(1, 1, 2, 3)
                .build(),
            E.box(2, 1, 0, 0, 0)
                .build(),
            E.anchor(3, 0, 100, 0, 0)
                .build(),
            E.box(4, 3, 0, 0, 0)
                .build(),
            E.anchor(5, 1, 50, 0, 0)
                .build(),
            E.box(6, 5, 0, 0, 0)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, camera, 1, 1000, 16, 64);
        assertEquals(2, plan.opaque.size());
        DrawItem wearer = find(plan, 2);
        assertEquals(9.0D, wearer.geometry[0].x, 1.0E-9D);
        assertEquals(22.0D, wearer.geometry[0].y, 1.0E-9D);
        assertEquals(33.0D, wearer.geometry[0].z, 1.0E-9D);
        DrawItem anchor = find(plan, 6);
        assertEquals(50.0D, anchor.geometry[0].x, 1.0E-9D);
        assertEquals(0.0D, anchor.geometry[0].y, 1.0E-9D);
    }

    @Test
    void rangeFadeCullsAndScalesAlpha() {
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.anchor(1, 0, 0, 0, 0)
                .build(),
            E.box(2, 1, 120, 0, 0)
                .anchored(1, 1, 1)
                .build(),
            E.box(3, 1, 128, 0, 0)
                .anchored(1, 1, 1)
                .build(),
            E.box(4, 1, 0, 0, 0)
                .anchored(1, 1, 1)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, 128, 16, 64);
        assertEquals(2, plan.size());
        DrawItem faded = find(plan, 2);
        assertEquals(120.0D, faded.distance, 1.0E-9D);
        assertEquals(0.5D, faded.fadeAlpha, 1.0E-6D);
        assertEquals(0.5D, faded.opacity, 1.0E-6D);
        assertEquals(Batch.TRANSLUCENT, faded.batch);
        DrawItem full = find(plan, 4);
        assertEquals(1.0D, full.fadeAlpha, 1.0E-6D);
        assertEquals(Batch.OPAQUE, full.batch);
    }

    @Test
    void billboardUsesCameraBasisWithAuthoredRollAndFixedUsesOrientation() {
        Basis cameraBasis = Basis.identity();
        CameraContext camera = new CameraContext(
            new Vec3(0.0D, 0.0D, 0.0D),
            cameraBasis,
            new Vec3(0.0D, 0.0D, 0.0D),
            Basis.identity());
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.anchor(1, 0, 0, 0, 0)
                .build(),
            E.frame(2, 1, 0, 0, 0)
                .yaw(90)
                .pitch(45)
                .width(20)
                .height(10)
                .scale(0.1F)
                .billboard(1)
                .build(),
            E.frame(3, 1, 0, 0, 0)
                .yaw(90)
                .width(20)
                .height(10)
                .scale(0.1F)
                .billboard(0)
                .build(),
            E.frame(4, 1, 0, 0, 0)
                .width(20)
                .height(10)
                .scale(0.1F)
                .billboard(1)
                .roll(90)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, camera, 0, 1000, 16, 64);
        DrawItem billboard = find(plan, 2);
        assertVec(1.0D, 0.0D, 0.0D, billboard.basis.right);
        assertVec(0.0D, 1.0D, 0.0D, billboard.basis.up);
        assertVec(0.0D, 0.0D, 1.0D, billboard.basis.forward);
        assertVec(0.0D, 0.0D, 0.0D, billboard.geometry[0]);
        assertVec(2.0D, 0.0D, 0.0D, billboard.geometry[1]);
        assertVec(2.0D, 1.0D, 0.0D, billboard.geometry[2]);
        assertVec(0.0D, 1.0D, 0.0D, billboard.geometry[3]);

        DrawItem fixed = find(plan, 3);
        assertVec(0.0D, 0.0D, 1.0D, fixed.basis.right);
        assertVec(-1.0D, 0.0D, 0.0D, fixed.basis.forward);
        assertVec(0.0D, 0.0D, 0.0D, fixed.geometry[0]);
        assertVec(0.0D, 0.0D, 2.0D, fixed.geometry[1]);

        DrawItem rolled = find(plan, 4);
        assertVec(0.0D, 1.0D, 0.0D, rolled.basis.right);
        assertVec(-1.0D, 0.0D, 0.0D, rolled.basis.up);
        assertVec(0.0D, 0.0D, 1.0D, rolled.basis.forward);
        assertVec(0.0D, 0.0D, 0.0D, rolled.geometry[0]);
        assertVec(0.0D, 2.0D, 0.0D, rolled.geometry[1]);
    }

    @Test
    void hierarchyComposesTranslationRotationAndScale() {
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.anchor(1, 0, 0, 0, 0)
                .build(),
            E.group(2, 1, 2, 0, 0)
                .scale(2.0F)
                .build(),
            E.box(3, 2, 1, 0, 0)
                .build(),
            E.group(4, 1, 0, 0, 0)
                .yaw(90)
                .build(),
            E.box(5, 4, 1, 0, 0)
                .build(),
            E.group(6, 1, 0, 0, 0)
                .visible(false)
                .build(),
            E.box(7, 6, 0, 0, 0)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, 1000, 16, 64);
        assertEquals(2, plan.size());
        DrawItem scaled = find(plan, 3);
        // Group origin (2,0,0), child offset (1,0,0) scaled by 2 -> origin (4,0,0); box size scaled by 2.
        assertVec(4.0D, 0.0D, 0.0D, scaled.geometry[0]);
        assertVec(6.0D, 2.0D, 2.0D, scaled.geometry[7]);
        assertNotNull(find(plan, 5));
        DrawItem rotated = find(plan, 5);
        assertVec(0.0D, 0.0D, 1.0D, rotated.geometry[0]);
        assertVec(-1.0D, 1.0D, 2.0D, rotated.geometry[7]);
        assertFalse(hasId(plan, 7), "a hidden container must hide its subtree");
    }

    @Test
    void sortingIsDeterministicAndPartitionsBatches() {
        List<GlassesWorldEntry> global = Arrays.asList(
            E.root(1, 0, 0, 0)
                .build(),
            E.box(2, 1, 0, 0, 0)
                .order(2)
                .build(),
            E.box(3, 1, 0, 0, 0)
                .order(1)
                .build(),
            E.box(4, 1, -20, 0, 0)
                .order(0)
                .opacity(0.5F)
                .build(),
            E.box(5, 1, -5, 0, 0)
                .order(0)
                .opacity(0.5F)
                .build(),
            E.box(6, 1, 0, 0, 0)
                .order(0)
                .depthTested(false)
                .build(),
            E.box(7, 1, 0, 0, 0)
                .order(1)
                .depthTested(false)
                .build());
        List<GlassesWorldEntry> privateSurface = Arrays.asList(
            E.root(8, 0, 0, 0)
                .build(),
            E.box(9, 8, 0, 0, 0)
                .order(0)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(
            Arrays.asList(
                new SurfaceView(GlassesSurfaceType.PRIVATE, privateSurface),
                new SurfaceView(GlassesSurfaceType.GLOBAL, global)),
            CAMERA,
            0,
            1000,
            16,
            64);
        assertEquals(3, plan.opaque.size());
        assertEquals(3, plan.opaque.get(0).entry.id);
        assertEquals(2, plan.opaque.get(1).entry.id);
        assertEquals(9, plan.opaque.get(2).entry.id);
        assertEquals(GlassesSurfaceType.PRIVATE, plan.opaque.get(2).surfaceType);

        assertEquals(2, plan.translucent.size());
        assertEquals(4, plan.translucent.get(0).entry.id);
        assertEquals(5, plan.translucent.get(1).entry.id);

        assertEquals(2, plan.depthDisabled.size());
        assertEquals(6, plan.depthDisabled.get(0).entry.id);
        assertEquals(7, plan.depthDisabled.get(1).entry.id);
        assertEquals(7, plan.all.size());
        assertEquals(6, plan.all.get(5).entry.id);
    }

    @Test
    void objectCapLimitsPlannedDrawables() {
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.anchor(1, 0, 0, 0, 0)
                .build(),
            E.box(2, 1, 0, 0, 0)
                .order(1)
                .build(),
            E.box(3, 1, 0, 0, 0)
                .order(2)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, 1000, 16, 1);
        assertEquals(1, plan.size());
    }

    @Test
    void groupOpacityFadeEdgesLineCenterAndRangeGatingCompose() {
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.root(1, 0, 0, 0)
                .opacity(0.8F)
                .build(),
            E.group(2, 1, 0, 0, 0)
                .opacity(0.5F)
                .build(),
            E.box(3, 2, 0, 0, 0)
                .anchored(1, 1, 1)
                .opacity(0.5F)
                .build(),
            E.group(4, 1, 0, 0, 0)
                .opacity(0.0F)
                .build(),
            E.box(5, 4, 0, 0, 0)
                .build(),
            E.anchor(6, 0, 127, 0, 0)
                .build(),
            E.box(7, 6, 0, 0, 0)
                .anchored(1, 1, 1)
                .build(),
            E.anchor(8, 0, 128, 0, 0)
                .build(),
            E.box(9, 8, 0, 0, 0)
                .anchored(1, 1, 1)
                .build(),
            E.root(10, 120, 0, 0)
                .opacity(0.8F)
                .build(),
            E.box(11, 10, 0, 0, 0)
                .anchored(1, 1, 1)
                .opacity(0.5F)
                .build(),
            E.anchor(12, 0, 0, 0, 0)
                .build(),
            E.line(13, 12, 0, 0, 0, 10, 0, 0)
                .opacity(0.5F)
                .thickness(0.5F)
                .build());
        RenderPlan noRange = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, -1, 16, 64);
        DrawItem box = find(noRange, 3);
        assertEquals(0.2F, box.opacity, 1.0E-6F);
        assertEquals(1.0F, box.fadeAlpha, 1.0E-6F);
        assertEquals(Batch.TRANSLUCENT, box.batch);
        assertFalse(hasId(noRange, 5));
        assertTrue(hasId(noRange, 9), "a non-positive range disables range culling");
        DrawItem farBox = find(noRange, 11);
        assertEquals(0.4F, farBox.opacity, 1.0E-6F);
        DrawItem line = find(noRange, 13);
        assertEquals(2, line.geometry.length);
        assertVec(0.0D, 0.0D, 0.0D, line.geometry[0]);
        assertVec(10.0D, 0.0D, 0.0D, line.geometry[1]);
        assertVec(5.0D, 0.0D, 0.0D, line.center);
        assertEquals(5.0D, line.distance, 1.0E-9D);
        assertEquals(0.5F, line.opacity, 1.0E-6F);
        assertEquals(Batch.TRANSLUCENT, line.batch);
        assertEquals(1.0D, line.scale, 1.0E-9D);

        RenderPlan fade = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, 128, 16, 64);
        assertFalse(hasId(fade, 9));
        DrawItem faded = find(fade, 11);
        assertEquals(0.5F, faded.fadeAlpha, 1.0E-6F);
        assertEquals(0.2F, faded.opacity, 1.0E-6F);
        assertEquals(120.0D, faded.distance, 1.0E-6D);
        assertEquals(0.5F, find(fade, 11).entry.opacity, 0.0F);
        assertFalse(hasId(fade, 5), "zero opacity hides a subtree");
    }

    @Test
    void frameScaleHierarchyBillboardOrphansAndCapsAreResolved() {
        List<GlassesWorldEntry> entries = Arrays.asList(
            E.root(1, 0, 0, 0)
                .scale(2.0F)
                .build(),
            E.group(2, 1, 1, 0, 0)
                .scale(3.0F)
                .build(),
            E.frame(3, 2, 0, 0, 0)
                .width(20.0F)
                .height(10.0F)
                .scale(0.5F)
                .anchored(1, 1, 0)
                .colors(0x112233, 0x445566)
                .texture("fuzziperipherals:textures/gui/a.png")
                .text("face")
                .build(),
            E.anchor(10, 0, 0, 0, 0)
                .build(),
            E.group(11, 10, 0, 0, 0)
                .scale(2.0F)
                .yaw(90.0F)
                .build(),
            E.frame(12, 11, 1, 0, 0)
                .yaw(35.0F)
                .pitch(20.0F)
                .width(20.0F)
                .height(10.0F)
                .scale(0.5F)
                .billboard(1)
                .build());
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, CAMERA, 0, 1000, 16, 64);
        DrawItem frame = find(plan, 3);
        assertVec(2.0D, 0.0D, 0.0D, frame.origin);
        assertEquals(3.0D, frame.scale, 1.0E-9D);
        assertVec(-28.0D, -15.0D, 0.0D, frame.geometry[0]);
        assertVec(32.0D, 15.0D, 0.0D, frame.geometry[2]);
        assertEquals(0x112233, frame.entry.color);
        assertEquals(0x445566, frame.entry.color2);
        assertEquals("fuzziperipherals:textures/gui/a.png", frame.entry.textureId);
        assertEquals("face", frame.entry.text);

        DrawItem billboard = find(plan, 12);
        assertVec(0.0D, 0.0D, 2.0D, billboard.origin);
        assertVec(1.0D, 0.0D, 0.0D, billboard.basis.right);
        assertVec(0.0D, 1.0D, 0.0D, billboard.basis.up);
        assertVec(0.0D, 0.0D, 1.0D, billboard.basis.forward);
        assertVec(0.0D, 0.0D, 2.0D, billboard.geometry[0]);
        assertVec(20.0D, 10.0D, 2.0D, billboard.geometry[2]);
        assertEquals(1.0D, billboard.scale, 1.0E-9D);

        List<GlassesWorldEntry> malformed = Arrays.asList(
            E.root(20, 0, 0, 0)
                .build(),
            E.box(21, 999, 0, 0, 0)
                .build(),
            E.group(22, 0, 0, 0, 0)
                .build(),
            E.box(23, 21, 0, 0, 0)
                .build(),
            E.box(25, 20, 0, 0, 0)
                .build(),
            E.box(26, 25, 0, 0, 0)
                .build(),
            null,
            E.box(27, 20, 0, 0, 0)
                .build(),
            E.box(27, 20, 5, 0, 0)
                .build());
        RenderPlan filtered = GlassesWorldRenderPlanner
            .plan(GlassesSurfaceType.GLOBAL, malformed, CAMERA, 0, 1000, 16, 0);
        assertEquals(2, filtered.size());
        assertFalse(hasId(filtered, 21));
        assertFalse(hasId(filtered, 22));
        assertFalse(hasId(filtered, 23));
        assertFalse(hasId(filtered, 26));
        assertEquals(5.0D, find(filtered, 27).origin.x, 1.0E-9D);
        assertTrue(
            GlassesWorldRenderPlanner.plan(null, CAMERA, 0, 128, 16, 64)
                .isEmpty());
        List<SurfaceView> nullCameraSurfaces = Collections
            .singletonList(new SurfaceView(GlassesSurfaceType.GLOBAL, malformed));
        assertTrue(
            GlassesWorldRenderPlanner.plan(nullCameraSurfaces, null, 0, 128, 16, 64)
                .isEmpty());

        GlassesTypedSnapshot empty = new GlassesTypedSnapshot(
            1L,
            GlassesSurfaceType.GLOBAL,
            1,
            Collections.emptyList(),
            Collections.emptyList());
        GlassesTypedSnapshot privateSnapshot = new GlassesTypedSnapshot(
            1L,
            GlassesSurfaceType.PRIVATE,
            2,
            Collections.emptyList(),
            Arrays.asList(
                E.anchor(30, 0, 0, 0, 0)
                    .build(),
                E.box(31, 30, 0, 0, 0)
                    .anchored(1, 1, 1)
                    .build()));
        assertTrue(
            GlassesWorldRenderPlanner.planTyped(null, 0.0F, CAMERA, 0, 128, 16, 64)
                .isEmpty());
        assertTrue(
            GlassesWorldRenderPlanner.planTyped(Arrays.asList(null, empty), 0.0F, CAMERA, 0, 128, 16, 64)
                .isEmpty());
        RenderPlan typed = GlassesWorldRenderPlanner
            .planTyped(Arrays.asList(null, empty, privateSnapshot), 0.0F, CAMERA, 0, 128, 16, 64);
        assertEquals(1, typed.size());
        assertEquals(GlassesSurfaceType.PRIVATE, find(typed, 31).surfaceType);
    }

    private static boolean hasId(RenderPlan plan, int id) {
        for (DrawItem item : plan.all) {
            if (item.entry.id == id) {
                return true;
            }
        }
        return false;
    }

    private static DrawItem find(RenderPlan plan, int id) {
        for (DrawItem item : plan.all) {
            if (item.entry.id == id) {
                return item;
            }
        }
        throw new AssertionError("missing draw item " + id);
    }

    private static void assertVec(double x, double y, double z, Vec3 actual) {
        assertEquals(x, actual.x, 1.0E-6D);
        assertEquals(y, actual.y, 1.0E-6D);
        assertEquals(z, actual.z, 1.0E-6D);
    }

    private static final class E {

        private final int type;
        private final int id;
        private final int parentId;
        private float order;
        private boolean visible = true;
        private float opacity = 1.0F;
        private boolean depthTested = true;
        private int dimension;
        private int anchorX;
        private int anchorY;
        private int anchorZ;
        private double x;
        private double y;
        private double z;
        private double x2;
        private double y2;
        private double z2;
        private float yaw;
        private float pitch;
        private float roll;
        private float scale = 1.0F;
        private float width = 1.0F;
        private float height = 1.0F;
        private float depth = 1.0F;
        private float thickness = 0.1F;
        private String textureId;
        private String text;
        private int billboard;
        private int color = 0xFFFFFF;
        private int color2 = 0xFFFFFF;

        private E(int type, int id, int parentId, double x, double y, double z) {
            this.type = type;
            this.id = id;
            this.parentId = parentId;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        static E root(int id, double x, double y, double z) {
            return new E(GlassesWorldEntry.WORLD_ROOT, id, 0, x, y, z);
        }

        static E anchor(int id, int dimension, double x, double y, double z) {
            E entry = new E(GlassesWorldEntry.WORLD_ANCHOR, id, 0, x, y, z);
            entry.dimension = dimension;
            return entry;
        }

        static E group(int id, int parentId, double x, double y, double z) {
            return new E(GlassesWorldEntry.WORLD_GROUP, id, parentId, x, y, z);
        }

        static E box(int id, int parentId, double x, double y, double z) {
            E entry = new E(GlassesWorldEntry.WORLD_BOX, id, parentId, x, y, z);
            entry.width = 1.0F;
            entry.height = 1.0F;
            entry.depth = 1.0F;
            return entry;
        }

        static E line(int id, int parentId, double x1, double y1, double z1, double x2, double y2, double z2) {
            E entry = new E(GlassesWorldEntry.WORLD_LINE, id, parentId, x1, y1, z1);
            entry.x2 = x2;
            entry.y2 = y2;
            entry.z2 = z2;
            entry.thickness = 0.5F;
            return entry;
        }

        static E frame(int id, int parentId, double x, double y, double z) {
            E entry = new E(GlassesWorldEntry.WORLD_FRAME, id, parentId, x, y, z);
            entry.width = 16.0F;
            entry.height = 16.0F;
            entry.scale = 1.0F;
            return entry;
        }

        E order(float value) {
            order = value;
            return this;
        }

        E visible(boolean value) {
            visible = value;
            return this;
        }

        E opacity(float value) {
            opacity = value;
            return this;
        }

        E depthTested(boolean value) {
            depthTested = value;
            return this;
        }

        E yaw(float value) {
            yaw = value;
            return this;
        }

        E pitch(float value) {
            pitch = value;
            return this;
        }

        E roll(float value) {
            roll = value;
            return this;
        }

        E scale(float value) {
            scale = value;
            return this;
        }

        E width(float value) {
            width = value;
            return this;
        }

        E anchored(int x, int y, int z) {
            anchorX = x;
            anchorY = y;
            anchorZ = z;
            return this;
        }

        E height(float value) {
            height = value;
            return this;
        }

        E billboard(int value) {
            billboard = value;
            return this;
        }

        E thickness(float value) {
            thickness = value;
            return this;
        }

        E colors(int newColor, int newColor2) {
            color = newColor;
            color2 = newColor2;
            return this;
        }

        E texture(String value) {
            textureId = value;
            return this;
        }

        E text(String value) {
            text = value;
            return this;
        }

        GlassesWorldEntry build() {
            return new GlassesWorldEntry(
                type,
                id,
                parentId,
                order,
                visible,
                color,
                color2,
                opacity,
                depthTested,
                2,
                dimension,
                anchorX,
                anchorY,
                anchorZ,
                x,
                y,
                z,
                x2,
                y2,
                z2,
                yaw,
                pitch,
                roll,
                scale,
                width,
                height,
                depth,
                thickness,
                textureId,
                text,
                billboard);
        }
    }
}
