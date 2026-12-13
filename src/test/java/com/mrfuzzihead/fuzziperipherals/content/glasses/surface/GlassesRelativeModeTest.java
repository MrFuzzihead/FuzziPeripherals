package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ScriptObjectWrapper;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W4a.2 relative/virtual canvas: validation, anchoring, scaling and codec persistence. */
class GlassesRelativeModeTest {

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
    void relativeModeValidationAndRoundTrip() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        assertEquals(0, surface.getRelativeWidth());
        assertEquals(0, surface.getRelativeHeight());
        assertFalse(surface.isRelativeModeEnabled());
        assertRelativeDisabled(surface.isRelativeMode());

        surface.setRelativeMode(320, 180);
        assertTrue(surface.isRelativeModeEnabled());
        assertEquals(320, surface.getRelativeWidth());
        assertEquals(180, surface.getRelativeHeight());
        Object[] state = surface.isRelativeMode();
        assertEquals(3, state.length);
        assertEquals(Boolean.TRUE, state[0]);
        assertEquals(320, state[1]);
        assertEquals(180, state[2]);

        surface.setRelativeMode(0, 0);
        assertFalse(surface.isRelativeModeEnabled());
        assertEquals(0, surface.getRelativeWidth());
        assertRelativeDisabled(surface.isRelativeMode());

        surface.setRelativeMode(64, 48);
        surface.setRelativeMode(null, null);
        assertFalse(surface.isRelativeModeEnabled());
    }

    @Test
    void invalidDimensionsAreRejectedWithoutChangingState() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(64, 48);

        assertThrows(LuaException.class, () -> surface.setRelativeMode(-1, 0));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(-1, 10));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(10, -1));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(0, 10));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(10, 0));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(10, null));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(null, 10));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(Config.glassesMaxRelativeDimension + 1, 10));
        assertThrows(LuaException.class, () -> surface.setRelativeMode(10, Config.glassesMaxRelativeDimension + 1));

        assertTrue(surface.isRelativeModeEnabled());
        assertEquals(64, surface.getRelativeWidth());
        assertEquals(48, surface.getRelativeHeight());
    }

    @Test
    void relativeHeaderSurvivesCodecV2RoundTrip() throws Exception {
        GlassesSurface surface = new GlassesSurface(21L);
        surface.setRelativeMode(200, 100);
        surface.addBox(1, 2, 3, 4, 0xFFFFFF);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 4, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);

        assertEquals(200, snapshot.relativeWidth);
        assertEquals(100, snapshot.relativeHeight);
        assertEquals(1, snapshot.objects.size());
        assertEquals(200, surface.getRelativeWidth());
        assertEquals(100, surface.getRelativeHeight());

        surface.setRelativeMode(0, 0);
        ByteBuf disabled = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 5, disabled);
        GlassesTypedSnapshot decoded = GlassesTypedSnapshotCodec.decode(disabled);
        assertEquals(0, decoded.relativeWidth);
        assertEquals(0, decoded.relativeHeight);
    }

    @Test
    void negativeRootAnchorsResolveAgainstTheVirtualCanvas() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-10, -5, 20, 10, 0xFFFFFF);

        assertEquals(
            box.getId(),
            surface.findHit(95, 48)
                .getId());
        assertNull(surface.findHit(5, 5));
        assertNull(surface.findHit(115, 60));

        GlassesObjectEntry entry = GlassesCoordinates.resolveRootEntry(box.toEntry(), 100, 50);
        assertEquals(90.0F, entry.x, 0.0001F);
        assertEquals(45.0F, entry.y, 0.0001F);
        assertEquals(90.0F, GlassesCoordinates.rootX(-10.0F, 100), 0.0001F);
        assertEquals(45.0F, GlassesCoordinates.rootY(-5.0F, 50), 0.0001F);
        assertEquals(10.0F, GlassesCoordinates.rootX(10.0F, 100), 0.0001F);
    }

    @Test
    void negativeZeroCountsAsZeroAtTheRoot() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(-0.0D, -0.0D, 10, 10, 0xFFFFFF);

        GlassesObjectEntry entry = GlassesCoordinates.resolveRootEntry(box.toEntry(), 100, 50);
        assertEquals(0.0F, entry.x, 0.0F);
        assertEquals(0.0F, entry.y, 0.0F);
        assertEquals(0.0F, GlassesCoordinates.rootX(-0.0F, 100), 0.0F);
        assertEquals(
            box.getId(),
            surface.findHit(5, 5)
                .getId());
    }

    @Test
    void groupLocalNegativesStayLiteral() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        GroupObject group = surface.addGroup(10, 10);
        BoxObject child = group.addBox(-5, -5, 20, 10, 0xFFFFFF);

        GlassesObjectEntry childEntry = child.toEntry();
        assertEquals(-5.0F, childEntry.x, 0.0001F);
        assertEquals(-5.0F, childEntry.y, 0.0001F);
        assertEquals(group.getId(), childEntry.parentId);
        assertEquals(
            child.getId(),
            surface.findHit(10, 10)
                .getId());
        assertNull(surface.findHit(95, 45));
    }

    @Test
    void virtualCoordinatesScaleToTheActualGuiResolution() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(10, 10, 20, 10, 0xFFFFFF);

        assertEquals(2.0F, GlassesCoordinates.scaleX(100, 200), 0.0001F);
        assertEquals(2.0F, GlassesCoordinates.scaleY(50, 100), 0.0001F);
        assertEquals(20.0F, GlassesCoordinates.toVirtualX(40.0F, 100, 200), 0.0001F);
        assertEquals(15.0F, GlassesCoordinates.toVirtualY(30.0F, 50, 100), 0.0001F);

        assertEquals(
            box.getId(),
            surface.findHit(40, 30, 200, 100)
                .getId());
        assertNull(surface.findHit(40, 10, 200, 100));
        assertNull(surface.findHit(80, 70, 200, 100));
    }

    @Test
    void unknownResolutionFallsBackToVirtualCoordinates() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        BoxObject box = surface.addBox(40, 20, 10, 10, 0xFFFFFF);

        assertEquals(
            box.getId(),
            surface.findHit(45, 25)
                .getId(),
            "no reported resolution keeps the virtual interpretation");
        assertEquals(
            box.getId(),
            surface.findHit(45, 25, 0, 0)
                .getId(),
            "zero actual dimensions keep the virtual interpretation");
        assertNull(surface.findHit(45, 25, 200, 100));
        assertEquals(
            box.getId(),
            surface.findHit(90, 50, 200, 100)
                .getId());
    }

    @Test
    void globalAndPrivateSurfacesKeepIndependentCanvases() throws Exception {
        GlassesSurface global = new GlassesSurface(9L);
        GlassesSurface priv = new GlassesSurface(9L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        global.setRelativeMode(100, 50);

        BoxObject anchored = global.addBox(-10, -10, 20, 20, 0xFFFFFF);
        BoxObject plain = priv.addBox(0, 0, 10, 10, 0xFFFFFF);

        assertTrue(global.isRelativeModeEnabled());
        assertFalse(priv.isRelativeModeEnabled());
        assertEquals(0, priv.getRelativeWidth());
        assertEquals(
            anchored.getId(),
            global.findHit(95, 45)
                .getId());
        assertNull(global.findHit(5, 5));
        assertEquals(
            plain.getId(),
            priv.findHit(5, 5)
                .getId());

        ByteBuf globalBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(global, 1, globalBuffer);
        GlassesTypedSnapshot globalSnapshot = GlassesTypedSnapshotCodec.decode(globalBuffer);
        assertEquals(GlassesSurfaceType.GLOBAL, globalSnapshot.surfaceType);
        assertEquals(100, globalSnapshot.relativeWidth);

        ByteBuf privateBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(priv, 1, privateBuffer);
        GlassesTypedSnapshot privateSnapshot = GlassesTypedSnapshotCodec.decode(privateBuffer);
        assertEquals(GlassesSurfaceType.PRIVATE, privateSnapshot.surfaceType);
        assertEquals(0, privateSnapshot.relativeWidth);
        assertEquals(0, privateSnapshot.relativeHeight);
    }

    @Test
    void rootResolutionCoversLineEndpointsAndShapePoints() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        LineObject line = surface.addLine(-20, -10, 10, 10, 0xFFFFFF);
        GlassesObjectEntry lineEntry = GlassesCoordinates.resolveRootEntry(line.toEntry(), 100, 50);
        assertEquals(80.0F, lineEntry.x, 0.0001F);
        assertEquals(40.0F, lineEntry.y, 0.0001F);
        assertEquals(10.0F, lineEntry.x2, 0.0001F);
        assertEquals(10.0F, lineEntry.y2, 0.0001F);

        ShapeObject triangle = surface.addTriangle(-10, -10, 10, -10, -10, 10, 0xFFFFFF);
        GlassesObjectEntry shapeEntry = GlassesCoordinates.resolveRootEntry(triangle.toEntry(), 100, 50);
        assertNotNull(shapeEntry.points);
        assertEquals(90.0F, shapeEntry.points[0], 0.0001F);
        assertEquals(40.0F, shapeEntry.points[1], 0.0001F);
        assertEquals(10.0F, shapeEntry.points[2], 0.0001F);
        assertEquals(40.0F, shapeEntry.points[3], 0.0001F);
    }

    @Test
    void resolveRootEntryIsAStableIdentityWithoutACanvas() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GlassesObjectEntry entry = surface.addBox(-10, -10, 5, 5, 0xFFFFFF)
            .toEntry();
        assertSame(entry, GlassesCoordinates.resolveRootEntry(entry, 0, 0));
        assertSame(entry, GlassesCoordinates.resolveRootEntry(entry, 100, 0));
    }

    @Test
    void relativeModeIsReachableThroughTheScriptAdapter() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ILuaObject wrapped = ScriptObjectWrapper.wrap(surface);
        assertNotNull(wrapped);

        Object[] setResult = wrapped
            .callMethod(null, methodIndex(wrapped, "setRelativeMode"), new Object[] { 64.0, 48.0 });
        assertEquals(0, setResult.length);

        Object[] state = wrapped.callMethod(null, methodIndex(wrapped, "isRelativeMode"), new Object[0]);
        assertEquals(3, state.length);
        assertEquals(Boolean.TRUE, state[0]);
        assertEquals(64, state[1]);
        assertEquals(48, state[2]);

        wrapped.callMethod(null, methodIndex(wrapped, "setRelativeMode"), new Object[] { 0.0, 0.0 });
        Object[] disabled = wrapped.callMethod(null, methodIndex(wrapped, "isRelativeMode"), new Object[0]);
        assertEquals(1, disabled.length);
        assertEquals(Boolean.FALSE, disabled[0]);
    }

    private static int methodIndex(ILuaObject object, String name) {
        String[] names = object.getMethodNames();
        for (int i = 0; i < names.length; i++) {
            if (name.equals(names[i])) {
                return i;
            }
        }
        throw new AssertionError("Missing method " + name);
    }

    private static void assertRelativeDisabled(Object[] state) {
        assertEquals(1, state.length);
        assertEquals(Boolean.FALSE, state[0]);
    }
}
