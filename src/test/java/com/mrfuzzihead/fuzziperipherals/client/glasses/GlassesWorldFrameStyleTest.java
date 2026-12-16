package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldFrameStyle.Part;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldFrameStyle.Source;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.CameraContext;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.DrawItem;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.RenderPlan;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Basis;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

/** Pure style-part layout and frame-to-world mapping tests (no OpenGL). */
class GlassesWorldFrameStyleTest {

    @Test
    void solidFrameOrdersPanelHeaderBorderAndTextBacking() {
        GlassesWorldEntry frame = frame(1, 0, 32.0F, 24.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text");
        List<Part> parts = GlassesWorldFrameStyle.build(frame, 1.0F, 20, false, true);
        assertEquals(4, parts.size());
        assertRegions(
            parts,
            GlassesUiTheme.Region.FRAME_PANEL,
            GlassesUiTheme.Region.FRAME_HEADER,
            GlassesUiTheme.Region.FRAME_BORDER,
            GlassesUiTheme.Region.FRAME_TEXT_BACKING);
        for (Part part : parts) {
            assertEquals(Source.ATLAS, part.source);
        }
        assertRect(parts.get(0), 0.0F, 0.0F, 32.0F, 24.0F);
        assertRect(parts.get(1), 0.0F, 0.0F, 32.0F, 12.0F);
        assertRect(parts.get(2), 0.0F, 0.0F, 32.0F, 24.0F);
        assertRect(parts.get(3), 2.0F, 6.0F, 30.0F, 18.0F);
        assertEquals(GlassesWorldAppearance.framePanelTint(frame, 1.0F), parts.get(0).argb);
        assertEquals(GlassesWorldAppearance.frameHeaderColor(frame, 1.0F), parts.get(1).argb);
        assertEquals(GlassesWorldAppearance.frameBorderTint(frame, 1.0F), parts.get(2).argb);
        assertEquals(GlassesWorldAppearance.frameTextBackingColor(frame, 1.0F), parts.get(3).argb);
        assertEquals(parts.get(0).argb, parts.get(0).color);
    }

    @Test
    void texturedFrameOmitsPanelAndHeaderButKeepsBorderAndBacking() {
        GlassesWorldEntry frame = frame(
            1,
            0,
            32.0F,
            24.0F,
            1.0F,
            0x112233,
            0xFFFFFF,
            "fuzziperipherals:textures/x.png",
            "hi");
        List<Part> parts = GlassesWorldFrameStyle.build(frame, 1.0F, 12, true, true);
        assertRegions(parts, GlassesUiTheme.Region.FRAME_BORDER, GlassesUiTheme.Region.FRAME_TEXT_BACKING);
        assertEquals(2, parts.size());
        assertRect(parts.get(0), 0.0F, 0.0F, 32.0F, 24.0F);
        assertRect(parts.get(1), 6.0F, 6.0F, 26.0F, 18.0F);
    }

    @Test
    void buildReturnsEmptyForMissingAtlasInvalidFrameOrZeroOpacity() {
        GlassesWorldEntry frame = frame(1, 0, 16.0F, 16.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text");
        assertTrue(
            GlassesWorldFrameStyle.build(frame, 1.0F, 10, false, false)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle.build(null, 1.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle.build(frame, 0.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle.build(frame, -1.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle.build(frame, Float.NaN, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle
                .build(frame(1, 0, 0.0F, 16.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text"), 1.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle
                .build(frame(1, 0, 16.0F, -2.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text"), 1.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle
                .build(frame(1, 0, Float.NaN, 16.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text"), 1.0F, 10, false, true)
                .isEmpty());
        assertTrue(
            GlassesWorldFrameStyle
                .build(
                    frame(1, 0, 16.0F, Float.POSITIVE_INFINITY, 1.0F, 0x112233, 0xFFFFFF, null, "text"),
                    1.0F,
                    10,
                    false,
                    true)
                .isEmpty());
    }

    @Test
    void headerOmittedOnShortOrNarrowFramesAndBackingOmittedWithoutText() {
        GlassesWorldEntry shortFrame = frame(1, 0, 32.0F, 8.0F, 1.0F, 0x112233, 0xFFFFFF, null, "");
        List<Part> shortParts = GlassesWorldFrameStyle.build(shortFrame, 1.0F, 0, false, true);
        assertRegions(shortParts, GlassesUiTheme.Region.FRAME_PANEL, GlassesUiTheme.Region.FRAME_BORDER);

        GlassesWorldEntry narrowFrame = frame(1, 0, 7.0F, 32.0F, 1.0F, 0x112233, 0xFFFFFF, null, "");
        List<Part> narrowParts = GlassesWorldFrameStyle.build(narrowFrame, 1.0F, 0, false, true);
        assertRegions(narrowParts, GlassesUiTheme.Region.FRAME_PANEL, GlassesUiTheme.Region.FRAME_BORDER);

        List<Part> noText = GlassesWorldFrameStyle
            .build(frame(1, 0, 32.0F, 24.0F, 1.0F, 0x112233, 0xFFFFFF, null, ""), 1.0F, 0, false, true);
        assertEquals(3, noText.size());
        assertFalse(
            noText.stream()
                .anyMatch(part -> part.region == GlassesUiTheme.Region.FRAME_TEXT_BACKING));
    }

    @Test
    void tinyAndDegenerateFrameRectsStayClampedAndFinite() {
        float[][] sizes = { { 1.0F, 1.0F }, { 2.0F, 2.0F }, { 4.0F, 4.0F }, { 5.0F, 5.0F }, { 6.0F, 6.0F } };
        for (float[] size : sizes) {
            GlassesWorldEntry frame = frame(1, 0, size[0], size[1], 1.0F, 0x112233, 0xFFFFFF, null, "wide text");
            for (boolean textured : new boolean[] { false, true }) {
                List<Part> parts = GlassesWorldFrameStyle.build(frame, 0.75F, 200, textured, true);
                assertFalse(parts.isEmpty());
                for (Part part : parts) {
                    assertTrue(Float.isFinite(part.left));
                    assertTrue(Float.isFinite(part.top));
                    assertTrue(Float.isFinite(part.right));
                    assertTrue(Float.isFinite(part.bottom));
                    assertTrue(part.right > part.left, "inverted/empty horizontal rect");
                    assertTrue(part.bottom > part.top, "inverted/empty vertical rect");
                    assertTrue(part.left >= 0.0F && part.top >= 0.0F);
                    assertTrue(part.right <= size[0] + 1.0E-6F);
                    assertTrue(part.bottom <= size[1] + 1.0E-6F);
                }
            }
        }
        List<Part> tiny = GlassesWorldFrameStyle
            .build(frame(1, 0, 4.0F, 4.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text"), 1.0F, 20, false, true);
        assertRegions(tiny, GlassesUiTheme.Region.FRAME_PANEL, GlassesUiTheme.Region.FRAME_BORDER);

        List<Part> five = GlassesWorldFrameStyle
            .build(frame(1, 0, 5.0F, 5.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text"), 1.0F, 20, false, true);
        assertEquals(3, five.size());
        assertRect(five.get(2), 2.0F, 2.0F, 3.0F, 3.0F);
    }

    @Test
    void textBackingWidthIsClampedCenteredAndSkipsZeroWidth() {
        GlassesWorldEntry frame = frame(1, 0, 100.0F, 20.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text");
        List<Part> normal = GlassesWorldFrameStyle.build(frame, 1.0F, 20, false, true);
        Part normalBacking = normal.get(normal.size() - 1);
        assertEquals(GlassesUiTheme.Region.FRAME_TEXT_BACKING, normalBacking.region);
        assertRect(normalBacking, 36.0F, 4.0F, 64.0F, 16.0F);
        assertEquals(28.0F, normalBacking.width(), 0.0001F);
        assertEquals(12.0F, normalBacking.height(), 0.0001F);

        List<Part> wide = GlassesWorldFrameStyle.build(frame, 1.0F, 1000, false, true);
        Part wideBacking = wide.get(wide.size() - 1);
        assertRect(wideBacking, 2.0F, 4.0F, 98.0F, 16.0F);

        List<Part> zeroWidth = GlassesWorldFrameStyle.build(frame, 1.0F, 0, false, true);
        assertFalse(
            zeroWidth.stream()
                .anyMatch(part -> part.region == GlassesUiTheme.Region.FRAME_TEXT_BACKING));

        GlassesWorldEntry small = frame(1, 0, 6.0F, 6.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text");
        List<Part> smallParts = GlassesWorldFrameStyle.build(small, 1.0F, 100, false, true);
        assertRect(smallParts.get(smallParts.size() - 1), 2.0F, 2.0F, 4.0F, 4.0F);
    }

    @Test
    void textBackingContrastUsesLightAndDarkScrimsScaledByOpacity() {
        GlassesWorldEntry lightText = frame(1, 0, 40.0F, 20.0F, 1.0F, 0x112233, 0xFFFFFF, null, "text");
        GlassesWorldEntry darkText = frame(1, 0, 40.0F, 20.0F, 1.0F, 0x112233, 0x000000, null, "text");
        Part lightBacking = last(GlassesWorldFrameStyle.build(lightText, 1.0F, 12, false, true));
        Part darkBacking = last(GlassesWorldFrameStyle.build(darkText, 1.0F, 12, false, true));
        int darkScrim = GlassesWorldAppearance.frameTextBackingColor(lightText, 1.0F);
        int lightScrim = GlassesWorldAppearance.frameTextBackingColor(darkText, 1.0F);
        assertEquals(darkScrim, lightBacking.argb);
        assertEquals(lightScrim, darkBacking.argb);
        assertEquals(0x94, darkScrim >>> 24);
        assertEquals(0xAD, lightScrim >>> 24);
        assertTrue(GlassesWorldAppearance.luminance(darkScrim & 0xFFFFFF) < 0.2F);
        assertTrue(GlassesWorldAppearance.luminance(lightScrim & 0xFFFFFF) > 0.8F);

        Part half = last(GlassesWorldFrameStyle.build(lightText, 0.5F, 12, false, true));
        assertEquals(GlassesWorldAppearance.frameTextBackingColor(lightText, 0.5F), half.argb);
        Part clamped = last(GlassesWorldFrameStyle.build(lightText, 3.0F, 12, false, true));
        assertEquals(GlassesWorldAppearance.frameTextBackingColor(lightText, 1.0F), clamped.argb);
    }

    @Test
    void mapFramePointInterpolatesCornersAndRespectsPlannedScaleAndAnchors() {
        Vec3[] corners = { new Vec3(0.0D, 0.0D, 0.0D), new Vec3(2.0D, 0.0D, 0.0D), new Vec3(2.0D, 1.0D, 0.0D),
            new Vec3(0.0D, 1.0D, 0.0D) };
        assertVec(0.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 0.0D, 10.0D));
        assertVec(2.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 20.0D, 10.0D));
        assertVec(2.0D, 1.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 20.0D, 0.0D));
        assertVec(0.0D, 1.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 0.0D, 0.0D));
        assertVec(0.5D, 0.75D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 5.0D, 2.5D));
        assertVec(1.0D, 0.5D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 10.0D, 10.0D, 5.0D));
        assertVec(0.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(null, 20.0D, 10.0D, 1.0D, 1.0D));
        assertVec(0.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 0.0D, 10.0D, 1.0D, 1.0D));
        assertVec(0.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(corners, 20.0D, 0.0D, 1.0D, 1.0D));

        List<GlassesWorldEntry> entries = Arrays.asList(
            anchor(1, 10.0D, 20.0D, 30.0D),
            frameEntry(2, 1, 0.0D, 0.0D, 0.0D, 20.0F, 10.0F, 0.1F, 1.0F, 0, 1, 1));
        RenderPlan plan = GlassesWorldRenderPlanner.plan(
            GlassesSurfaceType.GLOBAL,
            entries,
            new CameraContext(
                new Vec3(0.0D, 0.0D, 0.0D),
                Basis.identity(),
                new Vec3(0.0D, 0.0D, 0.0D),
                Basis.identity()),
            0,
            1000,
            16,
            64);
        DrawItem item = plan.all.get(0);
        assertVec(
            item.geometry[0].x,
            item.geometry[0].y,
            item.geometry[0].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 0.0D, 10.0D));
        assertVec(
            item.geometry[1].x,
            item.geometry[1].y,
            item.geometry[1].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 20.0D, 10.0D));
        assertVec(
            item.geometry[2].x,
            item.geometry[2].y,
            item.geometry[2].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 20.0D, 0.0D));
        assertVec(
            item.geometry[3].x,
            item.geometry[3].y,
            item.geometry[3].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 0.0D, 0.0D));
        assertVec(
            item.center.x,
            item.center.y,
            item.center.z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 10.0D, 5.0D));
        assertVec(9.5D, 20.25D, 30.0D, GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 5.0D, 2.5D));
    }

    @Test
    void mapFramePointFollowsBillboardBasisAndRolledCameraOrientation() {
        Basis cameraBasis = GlassesWorldGeometry.fixedOrientation(0.0F, 0.0F, 90.0F);
        CameraContext camera = new CameraContext(
            new Vec3(0.0D, 0.0D, 0.0D),
            cameraBasis,
            new Vec3(0.0D, 0.0D, 0.0D),
            Basis.identity());
        List<GlassesWorldEntry> entries = Arrays
            .asList(anchor(1, 0.0D, 0.0D, 0.0D), frameEntry(2, 1, 0.0D, 0.0D, 0.0D, 20.0F, 10.0F, 0.1F, 1.0F, 1, 1, 1));
        RenderPlan plan = GlassesWorldRenderPlanner.plan(GlassesSurfaceType.GLOBAL, entries, camera, 0, 1000, 16, 64);
        DrawItem item = plan.all.get(0);
        assertVec(
            item.geometry[0].x,
            item.geometry[0].y,
            item.geometry[0].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 0.0D, 10.0D));
        assertVec(
            item.geometry[2].x,
            item.geometry[2].y,
            item.geometry[2].z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 20.0D, 0.0D));
        assertVec(0.0D, 0.0D, 0.0D, GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 10.0D, 5.0D));
        assertVec(
            item.center.x,
            item.center.y,
            item.center.z,
            GlassesWorldFrameStyle.mapFramePoint(item.geometry, 20.0D, 10.0D, 10.0D, 5.0D));
    }

    private static GlassesWorldEntry frame(int id, int parentId, float width, float height, float opacity, int color,
        int color2, String textureId, String text) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_FRAME,
            id,
            parentId,
            0.0F,
            true,
            color,
            color2,
            opacity,
            true,
            2,
            0,
            0,
            1,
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
            0.1F,
            width,
            height,
            0.0F,
            0.0F,
            textureId,
            text,
            0);
    }

    private static GlassesWorldEntry frameEntry(int id, int parentId, double x, double y, double z, float width,
        float height, float scale, float opacity, int billboardMode, int anchorX, int anchorY) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_FRAME,
            id,
            parentId,
            0.0F,
            true,
            0x112233,
            0xFFFFFF,
            opacity,
            true,
            2,
            0,
            anchorX,
            anchorY,
            0,
            x,
            y,
            z,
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
            billboardMode);
    }

    private static GlassesWorldEntry anchor(int id, double x, double y, double z) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_ANCHOR,
            id,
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
            x,
            y,
            z,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            null,
            "",
            0);
    }

    private static Part last(List<Part> parts) {
        return parts.get(parts.size() - 1);
    }

    private static void assertRegions(List<Part> parts, GlassesUiTheme.Region... expected) {
        assertEquals(expected.length, parts.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], parts.get(i).region);
        }
    }

    private static void assertRect(Part part, float left, float top, float right, float bottom) {
        assertEquals(left, part.left, 0.0001F);
        assertEquals(top, part.top, 0.0001F);
        assertEquals(right, part.right, 0.0001F);
        assertEquals(bottom, part.bottom, 0.0001F);
    }

    private static void assertVec(double x, double y, double z, Vec3 actual) {
        assertEquals(x, actual.x, 1.0E-6D);
        assertEquals(y, actual.y, 1.0E-6D);
        assertEquals(z, actual.z, 1.0E-6D);
    }
}
