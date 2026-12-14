package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W4a.2 coverage gaps: canvas lifecycle, every root anchor family, scaling and relative codec headers. */
class GlassesRelativeModeGapTest {

    private static final String TEXTURE = "fuzziperipherals:textures/gui/test.png";

    private int maxRelativeDimension;

    @BeforeEach
    void captureConfig() {
        maxRelativeDimension = Config.glassesMaxRelativeDimension;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxRelativeDimension = maxRelativeDimension;
    }

    @Test
    void partialZeroArgumentsDisableInsteadOfErroring() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        surface.setRelativeMode(100, 50);
        surface.setRelativeMode(null, 0);
        assertFalse(surface.isRelativeModeEnabled());
        assertEquals(0, surface.getRelativeWidth());
        assertEquals(0, surface.getRelativeHeight());

        surface.setRelativeMode(100, 50);
        surface.setRelativeMode(0, null);
        assertFalse(surface.isRelativeModeEnabled());
        assertEquals(0, surface.getRelativeWidth());
        assertEquals(0, surface.getRelativeHeight());

        surface.setRelativeMode(64, 48);
        assertTrue(surface.isRelativeModeEnabled());
    }

    @Test
    void dimensionsAtTheCapAreAcceptedButOneAboveIsRejected() throws Exception {
        Config.glassesMaxRelativeDimension = 16;
        GlassesSurface surface = new GlassesSurface(1L);

        surface.setRelativeMode(16, 16);
        assertTrue(surface.isRelativeModeEnabled());
        assertEquals(16, surface.getRelativeWidth());
        assertEquals(16, surface.getRelativeHeight());

        assertThrows(LuaException.class, () -> surface.setRelativeMode(17, 16));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(16, 17));
        assertEquals(16, surface.getRelativeWidth());
        assertEquals(16, surface.getRelativeHeight());
    }

    @Test
    void disablingKeepsObjectsAndDoesNotDirtyAnAlreadyDisabledSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-10, -5, 20, 10, 0xFFFFFF);
        surface.markClean();

        surface.setRelativeMode(0, 0);
        assertTrue(surface.isDirty(), "clearing an active canvas must persist the change");
        assertNotNull(surface.getById(box.getId()));
        assertEquals(-10.0F, box.getX(), 0.0001F, "authored coordinates never move");

        surface.markClean();
        surface.setRelativeMode(0, 0);
        assertFalse(surface.isDirty(), "disabling an already disabled canvas is a no-op");
        surface.setRelativeMode(null, null);
        assertFalse(surface.isDirty());

        assertNotNull(surface.getById(box.getId()));
        assertEquals(
            1,
            surface.getAllIds()
                .size());
    }

    @Test
    void reEnablingOrResizingTheCanvasReanchorsWithoutMovingAuthoredCoordinates() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-10, -10, 20, 20, 0xFFFFFF);

        assertEquals(
            box.getId(),
            surface.findHit(95, 45)
                .getId());
        surface.setRelativeMode(0, 0);
        assertEquals(-10.0F, box.getX(), 0.0001F);
        assertEquals(-10.0F, box.getY(), 0.0001F);
        assertNull(surface.findHit(95, 45), "without a canvas the negative offset stays literal");

        surface.setRelativeMode(200, 100);
        assertEquals(-10.0F, box.getX(), 0.0001F);
        assertEquals(
            box.getId(),
            surface.findHit(195, 95)
                .getId());
        assertNull(surface.findHit(95, 45), "the larger canvas moved the anchored box");
    }

    @Test
    void negativeAnchorsResolveForEveryRootDrawableFamily() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);

        TextObject text = surface.addText(-18, -8, "abc", 0xFFFFFF);
        TextureObject texture = surface.addTexture(-16, -16, 16, 16, TEXTURE);
        FluidIconObject fluid = surface.addFluidIcon(-8, -8, 8, 8, "water", 0xFFFFFF);
        ItemIconObject icon = surface.addItemIcon(-16, -16, "minecraft:stone", null, null);
        GradientBoxObject gradient = surface.addGradientBox(-10, -5, 10, 10, 0x111111, 0x222222, 0.5, 1);
        LineObject line = surface.addLine(-20, -10, 10, 10, 0xFFFFFF);
        ShapeObject triangle = surface.addTriangle(-10, -10, 10, -10, -10, 10, 0xFFFFFF);

        assertResolved(surface, text.toEntry(), 82.0F, 42.0F);
        assertResolved(surface, texture.toEntry(), 84.0F, 34.0F);
        assertResolved(surface, fluid.toEntry(), 92.0F, 42.0F);
        assertResolved(surface, icon.toEntry(), 84.0F, 34.0F);
        assertResolved(surface, gradient.toEntry(), 90.0F, 45.0F);

        GlassesObjectEntry lineEntry = GlassesCoordinates.resolveRootEntry(line.toEntry(), 100, 50);
        assertEquals(80.0F, lineEntry.x, 0.0001F);
        assertEquals(40.0F, lineEntry.y, 0.0001F);
        assertEquals(10.0F, lineEntry.x2, 0.0001F);
        assertEquals(10.0F, lineEntry.y2, 0.0001F);

        GlassesObjectEntry shapeEntry = GlassesCoordinates.resolveRootEntry(triangle.toEntry(), 100, 50);
        assertEquals(90.0F, shapeEntry.points[0], 0.0001F);
        assertEquals(40.0F, shapeEntry.points[1], 0.0001F);
        assertEquals(10.0F, shapeEntry.points[2], 0.0001F);
        assertEquals(40.0F, shapeEntry.points[3], 0.0001F);

        assertEquals(
            gradient.getId(),
            surface.findHit(99, 49)
                .getId(),
            "the last painted anchored object at the bottom-right corner wins");
        assertNull(surface.findHit(5, 5));
    }

    @Test
    void negativeZeroStaysZeroOnLineEndpointsAndShapePoints() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);

        LineObject line = surface.addLine(-0.0F, -0.0F, -0.0F, -0.0F, 0xFFFFFF);
        GlassesObjectEntry lineEntry = line.toEntry();
        assertSame(lineEntry, GlassesCoordinates.resolveRootEntry(lineEntry, 100, 50));
        assertEquals(0.0F, lineEntry.x2, 0.0F);
        assertEquals(0.0F, lineEntry.y2, 0.0F);

        ShapeObject polygon = surface.addPolygon(points(0, 0, -0.0F, -0.0F, 10, 10), 0xFFFFFF);
        GlassesObjectEntry shapeEntry = polygon.toEntry();
        assertSame(
            shapeEntry,
            GlassesCoordinates.resolveRootEntry(shapeEntry, 100, 50),
            "an untouched entry keeps its identity");
        assertEquals(0.0F, shapeEntry.points[2], 0.0F);
        assertEquals(0.0F, shapeEntry.points[3], 0.0F);
    }

    @Test
    void nonIntegerAndIndependentAxesScaleTheCapturePoint() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(300, 200);
        BoxObject box = surface.addBox(10, 10, 20, 10, 0xFFFFFF);

        assertEquals(800.0F / 300.0F, GlassesCoordinates.scaleX(300, 800), 0.0001F);
        assertEquals(3.0F, GlassesCoordinates.scaleY(200, 600), 0.0001F);
        assertEquals(30.0F, GlassesCoordinates.toVirtualX(80.0F, 300, 800), 0.0001F);
        assertEquals(10.0F, GlassesCoordinates.toVirtualY(30.0F, 200, 600), 0.0001F);

        assertEquals(
            box.getId(),
            surface.findHit(70, 50, 800, 600)
                .getId());
        assertNull(surface.findHit(10, 10, 800, 600), "scaled point falls left of the box");

        GlassesSurface independent = new GlassesSurface(2L);
        independent.setRelativeMode(100, 100);
        BoxObject wide = independent.addBox(10, 10, 20, 10, 0xFFFFFF);
        assertEquals(2.0F, GlassesCoordinates.scaleX(100, 200), 0.0001F);
        assertEquals(0.5F, GlassesCoordinates.scaleY(100, 50), 0.0001F);
        assertEquals(
            wide.getId(),
            independent.findHit(40, 8, 200, 50)
                .getId(),
            "x and y use independent scale factors");
        assertNull(independent.findHit(40, 30, 200, 50));
    }

    @Test
    void scaledHitsResolveNegativeRootAnchors() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-10, -10, 20, 20, 0xFFFFFF);

        assertEquals(
            box.getId(),
            surface.findHit(200, 100, 200, 100)
                .getId(),
            "actual point scales to the anchored virtual center");
        assertNull(surface.findHit(100, 100, 200, 100), "actual x scales left of the anchored box");
        assertEquals(
            box.getId(),
            surface.findHit(100, 50, 0, 0)
                .getId(),
            "an unknown resolution keeps the virtual interpretation");
        assertNull(surface.findHit(200, 100, 0, 0), "the unconverted point is outside the virtual canvas");
    }

    @Test
    void scaledHitsResolveLineEndpointAndShapePointAnchors() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        LineObject line = surface.addLine(-20, -10, 10, 10, 0xFFFFFF);
        ShapeObject triangle = surface.addTriangle(-10, -10, 10, -10, -10, 10, 0xFFFFFF);

        assertEquals(
            line.getId(),
            surface.findHit(100, 83, 200, 100)
                .getId(),
            "virtual (50,41.5) sits inside the anchored line bounds and outside the shape bounds");
        assertNull(surface.findHit(10, 10, 200, 100), "virtual (5,5) is outside the line bounds");

        assertEquals(
            triangle.getId(),
            surface.findHit(100, 50, 200, 100)
                .getId(),
            "virtual (50,25) sits inside the anchored shape bounds");
        assertNull(surface.findHit(190, 20, 200, 100), "virtual (95,10) is outside the shape bounds");
    }

    @Test
    void groupLocalNegativesStayLiteralUnderScaleAndClipping() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        GroupObject group = surface.addGroup(10, 10);
        BoxObject child = group.addBox(-5, -5, 20, 20, 0xFFFFFF);

        assertEquals(-5.0F, child.getX(), 0.0001F);
        assertEquals(-5.0F, child.getY(), 0.0001F);
        assertEquals(
            child.getId(),
            surface.findHit(20, 20, 200, 100)
                .getId(),
            "actual (20,20) scales to virtual (10,10), inside the literal parent-local offset");
        assertNull(surface.findHit(190, 90, 200, 100), "group-local negatives never anchor to the far edge");

        GroupObject frame = surface.addFrame(10, 10, 20, 20);
        BoxObject clipped = frame.addBox(-10, -10, 40, 40, 0xFFFFFF);
        assertEquals(
            clipped.getId(),
            surface.findHit(12, 12)
                .getId());
        assertNull(surface.findHit(2, 2), "the frame clips the parent-local overflow");
    }

    @Test
    void codecKeepsAuthoredCoordinatesAndRejectsMalformedRelativeHeaders() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-10, -5, 20, 10, 0xFFFFFF);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(100, snapshot.relativeWidth);
        assertEquals(50, snapshot.relativeHeight);
        assertEquals(-10.0F, snapshot.objects.get(0).x, 0.0001F, "the wire format keeps authored root coordinates");
        assertEquals(-5.0F, snapshot.objects.get(0).y, 0.0001F);
        assertEquals(box.getId(), snapshot.objects.get(0).id);

        ByteBuf oversizedWidth = encoded(surface);
        oversizedWidth.setInt(19, Config.glassesMaxRelativeDimension + 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(oversizedWidth));

        ByteBuf oversizedHeight = encoded(surface);
        oversizedHeight.setInt(23, Config.glassesMaxRelativeDimension + 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(oversizedHeight));

        ByteBuf negativeWidth = encoded(surface);
        negativeWidth.setInt(19, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeWidth));

        ByteBuf negativeHeight = encoded(surface);
        negativeHeight.setInt(23, -5);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeHeight));
    }

    private static void assertResolved(GlassesSurface surface, GlassesObjectEntry entry, float x, float y) {
        GlassesObjectEntry resolved = GlassesCoordinates
            .resolveRootEntry(entry, surface.getRelativeWidth(), surface.getRelativeHeight());
        assertEquals(x, resolved.x, 0.0001F);
        assertEquals(y, resolved.y, 0.0001F);
    }

    private static ByteBuf encoded(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        return buffer;
    }

    private static Map<Object, Object> points(float... coordinates) {
        Map<Object, Object> table = new LinkedHashMap<>();
        for (int i = 0; i + 1 < coordinates.length; i += 2) {
            Map<Object, Object> point = new LinkedHashMap<>();
            point.put("x", coordinates[i]);
            point.put("y", coordinates[i + 1]);
            table.put(i / 2 + 1, point);
        }
        return table;
    }
}
