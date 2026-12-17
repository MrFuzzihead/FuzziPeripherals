package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W4b typed snapshot codec v2/v3/v4 behavior and strict world-entry validation. */
class GlassesWorldCodecTest {

    private static final int VERSION_OFFSET = 4;
    private static final int WORLD_COUNT_OFFSET = 31;
    private static final int WORLD_START_OFFSET = 35;
    private static final int WORLD_ID_OFFSET = WORLD_START_OFFSET + 1;
    private static final int WORLD_PARENT_OFFSET = WORLD_START_OFFSET + 5;
    private static final int WORLD_ORDER_OFFSET = WORLD_START_OFFSET + 9;
    private static final int WORLD_VISIBLE_OFFSET = WORLD_START_OFFSET + 13;
    private static final int WORLD_COLOR_OFFSET = WORLD_START_OFFSET + 14;
    private static final int WORLD_COLOR2_OFFSET = WORLD_START_OFFSET + 18;
    private static final int WORLD_OPACITY_OFFSET = WORLD_START_OFFSET + 22;
    private static final int WORLD_DEPTH_TESTED_OFFSET = WORLD_START_OFFSET + 26;
    private static final int WORLD_INTERPOLATION_OFFSET = WORLD_START_OFFSET + 27;
    private static final int WORLD_DIMENSION_OFFSET = WORLD_START_OFFSET + 31;
    private static final int WORLD_ANCHOR_X_OFFSET = WORLD_START_OFFSET + 32;
    private static final int WORLD_X_OFFSET = WORLD_START_OFFSET + 35;
    private static final int WORLD_YAW_OFFSET = WORLD_START_OFFSET + 59;
    private static final int WORLD_SCALE_OFFSET = WORLD_START_OFFSET + 71;
    private static final int WORLD_BODY_OFFSET = WORLD_START_OFFSET + 75;

    private boolean oldEnabled;
    private boolean oldWidgetsEnabled;
    private int oldMaxObjects;
    private int oldMaxWorldObjects;
    private int oldMaxWorldDepth;
    private int oldMaxWorldExtent;
    private int oldMaxWorldFrameSize;
    private int oldMaxInterp;
    private int oldDefaultInterp;
    private int oldMaxId;
    private int oldMaxChildren;
    private int oldMaxTextLength;
    private int oldMaxTexturePathLength;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWorldEnabled;
        oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxWorldObjects = Config.glassesMaxWorldObjects;
        oldMaxWorldDepth = Config.glassesMaxWorldDepth;
        oldMaxWorldExtent = Config.glassesMaxWorldExtent;
        oldMaxWorldFrameSize = Config.glassesMaxWorldFrameSize;
        oldMaxInterp = Config.glassesMaxWorldInterpolationTicks;
        oldDefaultInterp = Config.glassesWorldDefaultInterpolationTicks;
        oldMaxId = Config.glassesMaxId;
        oldMaxChildren = Config.glassesMaxChildrenPerGroup;
        oldMaxTextLength = Config.glassesMaxTextLength;
        oldMaxTexturePathLength = Config.glassesMaxTexturePathLength;
        Config.glassesWorldEnabled = true;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWorldEnabled = oldEnabled;
        Config.glassesWidgetsEnabled = oldWidgetsEnabled;
        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWorldObjects = oldMaxWorldObjects;
        Config.glassesMaxWorldDepth = oldMaxWorldDepth;
        Config.glassesMaxWorldExtent = oldMaxWorldExtent;
        Config.glassesMaxWorldFrameSize = oldMaxWorldFrameSize;
        Config.glassesMaxWorldInterpolationTicks = oldMaxInterp;
        Config.glassesWorldDefaultInterpolationTicks = oldDefaultInterp;
        Config.glassesMaxId = oldMaxId;
        Config.glassesMaxChildrenPerGroup = oldMaxChildren;
        Config.glassesMaxTextLength = oldMaxTextLength;
        Config.glassesMaxTexturePathLength = oldMaxTexturePathLength;
    }

    @Test
    void encoderUsesV2V3V4ConditionallyAndOldVersionsHaveNoWorlds() throws Exception {
        GlassesSurface plain = new GlassesSurface(1L);
        plain.addText(0, 0, "plain", null);
        ByteBuf v2 = encode(plain, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_2, v2.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedV2 = GlassesTypedSnapshotCodec.decode(v2);
        assertTrue(decodedV2.worldObjects.isEmpty());
        assertEquals(1, decodedV2.objects.size());

        GlassesSurface widgets = new GlassesSurface(2L);
        widgets.addButton(0, 0, 10, 10, "OK", null);
        ByteBuf v3 = encode(widgets, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_3, v3.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedV3 = GlassesTypedSnapshotCodec.decode(v3);
        assertTrue(decodedV3.worldObjects.isEmpty());
        assertEquals(1, decodedV3.objects.size());

        GlassesSurface world = new GlassesSurface(3L);
        world.addWorldRoot(0, 0, 0, null);
        ByteBuf v4 = encode(world, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, v4.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedV4 = GlassesTypedSnapshotCodec.decode(v4);
        assertEquals(1, decodedV4.worldObjects.size());
        assertTrue(decodedV4.objects.isEmpty());
        assertEquals(
            1,
            decodedV4.getWorldObjects()
                .size());
        assertTrue(decodedV4.hasWorldObjects());

        GlassesSurface mixed = new GlassesSurface(4L);
        mixed.addButton(0, 0, 10, 10, "OK", null);
        WorldRoot mixedRoot = mixed.addWorldRoot(0, 0, 0, null);
        mixedRoot.addBox(0, 0, 0, 1, 1, 1, null, null);
        ByteBuf v4Mixed = encode(mixed, 2);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, v4Mixed.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedMixed = GlassesTypedSnapshotCodec.decode(v4Mixed);
        assertEquals(GlassesObjectEntry.BUTTON, decodedMixed.objects.get(0).type);
        assertEquals(2, decodedMixed.worldObjects.size());
    }

    @Test
    void roundTripsEveryWorldTypeAndDoublePrecision() throws Exception {
        GlassesSurface surface = new GlassesSurface(99L);
        surface.setRelativeMode(320, 180);
        surface.addText(0, 0, "screen", null);

        WorldRoot root = surface.addWorldRoot(1.25D, -2.5D, 3.75D, 0x112233);
        root.setZ(3.5D);
        root.setVisible(false);
        root.setDepthTest(false);
        root.setInterpolation(5);
        root.setAnchor(1, 2, 0);
        root.setRotation(10.5D, 20.25D, -30.75D);
        root.setTextColor(0x010203);

        WorldAnchor anchor = surface.addWorldAnchor(100000.125D, -200000.25D, 300000.5D, 2, 0x445566);
        anchor.setZ(-1.5D);
        anchor.setInterpolation(0);
        anchor.setAnchor(2, 1, 2);

        WorldGroup group = root.addGroup(0.125D, 0.25D, 0.5D);
        group.setRotation(45.0D, -30.0D, 15.0D);
        group.setScale(1.5D);
        group.setZ(2.25D);

        WorldBox box = group.addBox(1.5D, 2.5D, 3.5D, 4.5D, 5.5D, 6.5D, 0x778899, 0.75D);
        box.setSize(7.125D, 8.25D, 9.5D);
        box.setOpacity(0.5D);
        box.setZ(4.0D);
        box.setAnchor(0, 1, 1);

        WorldLine line = anchor.addLine(1.125D, 2.25D, 3.5D, 4.75D, 5.875D, 6.125D, 0xAABBCC, 2.5D);
        line.setEnd(-7.125D, 8.25D, -9.5D);
        line.setThickness(0.25D);
        line.setZ(-2.0D);

        WorldFrame frame = group.addFrame(0.5D, -0.5D, 1.5D, 320, 180, 0.5D, 0xDDEEFF, 0.5D);
        frame.setTexture("fuzziperipherals:textures/gui/test.png");
        frame.setText("label");
        frame.setTextColor(0x123456);
        frame.setBillboardMode(1);
        frame.setOpacity(0.25D);
        frame.setZ(6.0D);
        frame.setAnchor(2, 1, 0);
        frame.setInterpolation(7);
        frame.setSize(160, 90);
        frame.setScale(1.25D);

        ByteBuf buffer = encode(surface, 9);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, buffer.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(1, snapshot.objects.size());
        assertEquals(6, snapshot.worldObjects.size());
        assertEquals(320, snapshot.relativeWidth);
        assertEquals(180, snapshot.relativeHeight);

        GlassesWorldEntry rootEntry = snapshot.worldObjects.get(0);
        assertEquals(GlassesWorldEntry.WORLD_ROOT, rootEntry.type);
        assertEquals(root.getId(), rootEntry.id);
        assertEquals(0, rootEntry.parentId);
        assertEquals(3.5F, rootEntry.order, 0.0001F);
        assertEquals(3.5F, rootEntry.zOrder, 0.0001F);
        assertFalse(rootEntry.visible);
        assertEquals(0x112233, rootEntry.color);
        assertEquals(0x010203, rootEntry.color2);
        assertEquals(1.0F, rootEntry.opacity, 0.0001F);
        assertFalse(rootEntry.depthTested);
        assertEquals(5, rootEntry.interpolationTicks);
        assertEquals(0, rootEntry.dimension);
        assertEquals(1, rootEntry.anchorX);
        assertEquals(2, rootEntry.anchorY);
        assertEquals(0, rootEntry.anchorZ);
        assertEquals(1.25D, rootEntry.x, 0.0000001D);
        assertEquals(-2.5D, rootEntry.y, 0.0000001D);
        assertEquals(3.75D, rootEntry.z, 0.0000001D);
        assertEquals(10.5F, rootEntry.yaw, 0.0001F);
        assertEquals(20.25F, rootEntry.pitch, 0.0001F);
        assertEquals(-30.75F, rootEntry.roll, 0.0001F);
        assertEquals(1.0F, rootEntry.scale, 0.0001F);

        GlassesWorldEntry anchorEntry = snapshot.worldObjects.get(1);
        assertEquals(GlassesWorldEntry.WORLD_ANCHOR, anchorEntry.type);
        assertEquals(2, anchorEntry.dimension);
        assertEquals(100000.125D, anchorEntry.x, 0.0000001D);
        assertEquals(-200000.25D, anchorEntry.y, 0.0000001D);
        assertEquals(300000.5D, anchorEntry.z, 0.0000001D);
        assertEquals(0, anchorEntry.interpolationTicks);
        assertEquals(2, anchorEntry.anchorX);
        assertEquals(1, anchorEntry.anchorY);
        assertEquals(2, anchorEntry.anchorZ);

        GlassesWorldEntry groupEntry = snapshot.worldObjects.get(2);
        assertEquals(GlassesWorldEntry.WORLD_GROUP, groupEntry.type);
        assertEquals(root.getId(), groupEntry.parentId);
        assertEquals(1.5F, groupEntry.scale, 0.0001F);
        assertEquals(45.0F, groupEntry.yaw, 0.0001F);

        GlassesWorldEntry boxEntry = snapshot.worldObjects.get(3);
        assertEquals(GlassesWorldEntry.WORLD_BOX, boxEntry.type);
        assertEquals(group.getId(), boxEntry.parentId);
        assertEquals(7.125F, boxEntry.width, 0.0001F);
        assertEquals(8.25F, boxEntry.height, 0.0001F);
        assertEquals(9.5F, boxEntry.depth, 0.0001F);
        assertEquals(0.5F, boxEntry.opacity, 0.0001F);
        assertEquals(0x778899, boxEntry.color);

        GlassesWorldEntry lineEntry = snapshot.worldObjects.get(4);
        assertEquals(GlassesWorldEntry.WORLD_LINE, lineEntry.type);
        assertEquals(anchor.getId(), lineEntry.parentId);
        assertEquals(1.125D, lineEntry.x, 0.0000001D);
        assertEquals(-7.125D, lineEntry.x2, 0.0000001D);
        assertEquals(8.25D, lineEntry.y2, 0.0000001D);
        assertEquals(-9.5D, lineEntry.z2, 0.0000001D);
        assertEquals(0.25F, lineEntry.thickness, 0.0001F);
        assertEquals(0xAABBCC, lineEntry.color);

        GlassesWorldEntry frameEntry = snapshot.worldObjects.get(5);
        assertEquals(GlassesWorldEntry.WORLD_FRAME, frameEntry.type);
        assertEquals(group.getId(), frameEntry.parentId);
        assertEquals(160.0F, frameEntry.width, 0.0001F);
        assertEquals(90.0F, frameEntry.height, 0.0001F);
        assertEquals(1.25F, frameEntry.scale, 0.0001F);
        assertEquals(0xDDEEFF, frameEntry.color);
        assertEquals(0x123456, frameEntry.color2);
        assertEquals(0.25F, frameEntry.opacity, 0.0001F);
        assertEquals("fuzziperipherals:textures/gui/test.png", frameEntry.textureId);
        assertEquals("label", frameEntry.text);
        assertEquals(1, frameEntry.billboardMode);
        assertEquals(7, frameEntry.interpolationTicks);
        assertEquals(2, frameEntry.anchorX);
        assertEquals(0, frameEntry.anchorZ);
        assertEquals(frame.getId(), frameEntry.id);
    }

    @Test
    void roundTripsDefaultFrameAndIsolatedIds() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L);
        WorldRoot root = surface.addWorldRootWithId(50, 0, 0, 0, null);
        WorldFrame frame = root.addFrameWithId(40, 0, 0, 0, 10, 20, null, null, null);
        ByteBuf buffer = encode(surface, 1);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(root.getId(), snapshot.worldObjects.get(0).id);
        GlassesWorldEntry entry = snapshot.worldObjects.get(1);
        assertEquals(frame.getId(), entry.id);
        assertEquals("", entry.text);
        assertNull(entry.textureId);
        assertEquals(0, entry.billboardMode);
        assertEquals(0xFFFFFF, entry.color2);
        assertEquals(1.0F, entry.scale, 0.0001F);
    }

    @Test
    void decodesVersion2And3FramesAndRejectsWorldBytesInThem() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addWorldRoot(0, 0, 0, null);
        ByteBuf buffer = encode(surface, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, buffer.getUnsignedShort(VERSION_OFFSET));

        ByteBuf asV2 = buffer.copy();
        asV2.setShort(VERSION_OFFSET, GlassesTypedSnapshotCodec.VERSION_2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(asV2));

        ByteBuf asV3 = buffer.copy();
        asV3.setShort(VERSION_OFFSET, GlassesTypedSnapshotCodec.VERSION_3);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(asV3));
    }

    @Test
    void worldCountCapsTotalCapsAndTrailingBytesAreStrict() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "", null);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        root.addBox(0, 0, 0, 1, 1, 1, null, null);
        ByteBuf buffer = encode(surface, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, buffer.getUnsignedShort(VERSION_OFFSET));

        ByteBuf negativeCount = buffer.copy();
        negativeCount.setInt(72, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeCount));

        ByteBuf overWorldCap = buffer.copy();
        overWorldCap.setInt(72, Config.glassesMaxWorldObjects + 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(overWorldCap));

        Config.glassesMaxWorldObjects = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer.copy()));
        Config.glassesMaxWorldObjects = oldMaxWorldObjects;

        Config.glassesMaxObjects = 2;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer.copy()));
        Config.glassesMaxObjects = oldMaxObjects;

        ByteBuf trailing = buffer.copy();
        trailing.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(trailing));

        ByteBuf missingCount = buffer.copy();
        missingCount.writerIndex(72);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(missingCount));

        ByteBuf truncated = buffer.copy();
        truncated.writerIndex(truncated.writerIndex() - 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(truncated));
    }

    @Test
    void malformedWorldCommonFieldsAreRejected() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addWorldRoot(1, 2, 3, 0x112233);
        ByteBuf valid = encode(surface, 1);
        GlassesTypedSnapshotCodec.decode(valid.copy());

        assertPatchingFails(valid, b -> b.setFloat(WORLD_ORDER_OFFSET, Float.NaN));
        assertPatchingFails(valid, b -> b.setByte(WORLD_VISIBLE_OFFSET, 2));
        assertPatchingFails(valid, b -> b.setInt(WORLD_COLOR_OFFSET, -1));
        assertPatchingFails(valid, b -> b.setInt(WORLD_COLOR_OFFSET, 0x1000000));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_OPACITY_OFFSET, 1.5F));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_OPACITY_OFFSET, Float.NaN));
        assertPatchingFails(valid, b -> b.setInt(WORLD_INTERPOLATION_OFFSET, -1));
        assertPatchingFails(
            valid,
            b -> b.setInt(WORLD_INTERPOLATION_OFFSET, Config.glassesMaxWorldInterpolationTicks + 1));
        assertPatchingFails(valid, b -> b.setByte(WORLD_DIMENSION_OFFSET, 1));
        assertPatchingFails(valid, b -> b.setByte(WORLD_ANCHOR_X_OFFSET, 3));
        assertPatchingFails(valid, b -> b.setDouble(WORLD_X_OFFSET, Double.NaN));
        assertPatchingFails(valid, b -> b.setDouble(WORLD_X_OFFSET, Config.glassesMaxWorldExtent + 1.0D));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_YAW_OFFSET, Float.POSITIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_SCALE_OFFSET, 0.0F));

        ByteBuf badType = valid.copy();
        badType.setByte(WORLD_START_OFFSET, 99);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badType));

        ByteBuf rootWithParent = valid.copy();
        rootWithParent.setInt(WORLD_PARENT_OFFSET, 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(rootWithParent));

        ByteBuf badId = valid.copy();
        badId.setInt(WORLD_ID_OFFSET, 0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(badId));

        ByteBuf duplicateAcross2D = encode(duplicateSurface(), 1);
        // Header 31 + empty text entry (24 + 8 + 4 + 0 + 5 = 41) + world count 4 = 76.
        duplicateAcross2D.setInt(77, 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(duplicateAcross2D));
    }

    @Test
    void malformedWorldParentsDepthTypesAndBodiesAreRejected() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .box(2, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(3).root(1, 0)
                    .box(2, 1)
                    .box(3, 2)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).group(1, 3)
                    .root(3, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).group(1, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).root(1, -1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).rootWithDimension(1, 0, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(5).root(1, 0)
                    .group(2, 1)
                    .group(3, 2)
                    .group(4, 3)
                    .group(5, 4)
                    .bytes()));

        Config.glassesMaxWorldDepth = 3;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(4).root(1, 0)
                    .group(2, 1)
                    .group(3, 2)
                    .group(4, 3)
                    .bytes()));
        Config.glassesMaxWorldDepth = oldMaxWorldDepth;

        Config.glassesMaxChildrenPerGroup = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(3).root(1, 0)
                    .box(2, 1)
                    .box(3, 1)
                    .bytes()));
        Config.glassesMaxChildrenPerGroup = oldMaxChildren;

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .root(1, 0)
                    .bytes()));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).rootWithDimension(1, 0, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, -1, 1, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, Config.glassesMaxWorldExtent + 1, 1, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineWithEndpoint(2, 1, Config.glassesMaxWorldExtent + 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineWithThickness(2, 1, 0.0F)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frame(2, 1, Config.glassesMaxWorldFrameSize + 1, 10, "fuzziperipherals:textures/gui/a.png", "x", 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frame(2, 1, 10, 10, "http://example.com/a.png", "x", 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frame(2, 1, 10, 10, "fuzziperipherals:textures/gui/a.png", "x", 2)
                    .bytes()));
        GlassesTypedSnapshot noTexture = GlassesTypedSnapshotCodec.decode(
            new RawWorld(2).root(1, 0)
                .frame(2, 1, 10, 10, null, "x", 0)
                .bytes());
        assertNull(noTexture.worldObjects.get(1).textureId);
        assertEquals("x", noTexture.worldObjects.get(1).text);
        assertTrue(GlassesTypedSnapshotCodec.decode(new RawWorld(0).bytes()).worldObjects.isEmpty());

        ByteBuf negativeWorldCount = new RawWorld(0).bytes();
        negativeWorldCount.setInt(WORLD_COUNT_OFFSET, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeWorldCount));
    }

    @Test
    void rejectsEveryMalformedWorldFieldBodyAndUtf8Case() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addWorldRoot(1, 2, 3, 0x112233);
        ByteBuf valid = encode(surface, 1);
        GlassesTypedSnapshotCodec.decode(valid.copy());

        assertPatchingFails(valid, b -> b.setInt(WORLD_COLOR2_OFFSET, -1));
        assertPatchingFails(valid, b -> b.setInt(WORLD_COLOR2_OFFSET, 0x1000000));
        assertPatchingFails(valid, b -> b.setByte(WORLD_DEPTH_TESTED_OFFSET, 2));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_OPACITY_OFFSET, -0.1F));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_ORDER_OFFSET, Float.POSITIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setByte(WORLD_ANCHOR_X_OFFSET + 1, 3));
        assertPatchingFails(valid, b -> b.setByte(WORLD_ANCHOR_X_OFFSET + 2, 3));
        assertPatchingFails(valid, b -> b.setDouble(WORLD_X_OFFSET, Double.NaN));
        assertPatchingFails(valid, b -> b.setDouble(WORLD_X_OFFSET + 8, Double.NEGATIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setDouble(WORLD_X_OFFSET + 16, Double.POSITIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_YAW_OFFSET + 4, Float.NaN));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_YAW_OFFSET + 8, Float.NEGATIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_SCALE_OFFSET, Float.NaN));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_SCALE_OFFSET, Float.POSITIVE_INFINITY));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_SCALE_OFFSET, -1.0F));
        assertPatchingFails(valid, b -> b.setFloat(WORLD_SCALE_OFFSET, Config.glassesMaxWorldExtent + 1.0F));

        ByteBuf maxInterp = valid.copy();
        maxInterp.setInt(WORLD_INTERPOLATION_OFFSET, Config.glassesMaxWorldInterpolationTicks);
        assertEquals(
            Config.glassesMaxWorldInterpolationTicks,
            GlassesTypedSnapshotCodec.decode(maxInterp).worldObjects.get(0).interpolationTicks);
        ByteBuf zeroInterp = valid.copy();
        zeroInterp.setInt(WORLD_INTERPOLATION_OFFSET, 0);
        assertEquals(0, GlassesTypedSnapshotCodec.decode(zeroInterp).worldObjects.get(0).interpolationTicks);

        assertEquals(
            -128,
            GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).anchor(1, 0, -128)
                    .bytes()).worldObjects.get(0).dimension);
        assertEquals(
            127,
            GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).anchor(1, 0, 127)
                    .bytes()).worldObjects.get(0).dimension);
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).anchor(1, 1, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).group(1, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).root(Config.glassesMaxId + 1, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(1).root(1, Config.glassesMaxId + 1)
                    .bytes()));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, Float.NaN, 1, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, 1, Float.POSITIVE_INFINITY, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, 1, 1, -1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .boxWithSize(2, 1, 1, 1, Config.glassesMaxWorldExtent + 1)
                    .bytes()));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, Double.NaN, 0, 0, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 0, Double.POSITIVE_INFINITY, 0, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 0, 0, Config.glassesMaxWorldExtent + 1, 1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 1, 1, 1, Float.NaN)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 1, 1, 1, Float.POSITIVE_INFINITY)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 1, 1, 1, -1)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .lineRaw(2, 1, 1, 1, 1, Config.glassesMaxWorldExtent + 1)
                    .bytes()));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, Float.NaN, 10, null, null, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, -1, null, null, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, 10, new byte[] { (byte) 0xFF }, null, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, 10, null, new byte[] { (byte) 0xC0, (byte) 0xAF }, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, 10, new byte[] { (byte) 0xED, (byte) 0xA0, (byte) 0x80 }, null, 0)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, 10, "   ".getBytes(StandardCharsets.UTF_8), null, 0)
                    .bytes()));
        Config.glassesMaxTextLength = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(2, 1, 10, 10, null, "ab".getBytes(StandardCharsets.UTF_8), 0)
                    .bytes()));
        Config.glassesMaxTextLength = oldMaxTextLength;
        Config.glassesMaxTexturePathLength = 8;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                new RawWorld(2).root(1, 0)
                    .frameRaw(
                        2,
                        1,
                        10,
                        10,
                        "fuzziperipherals:textures/gui/a.png".getBytes(StandardCharsets.UTF_8),
                        null,
                        0)
                    .bytes()));
        Config.glassesMaxTexturePathLength = oldMaxTexturePathLength;

        ByteBuf trailingFrame = new RawWorld(2).root(1, 0)
            .frameRaw(2, 1, 10, 10, null, null, 0)
            .bytes();
        trailingFrame.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(trailingFrame));
    }

    @Test
    void mixedV4TruncationsAndV2V3CompatibilityAreStrict() throws Exception {
        GlassesSurface mixed = new GlassesSurface(42L);
        mixed.setRelativeMode(320, 180);
        mixed.addText(1, 2, "screen", 0x112233);
        mixed.addItemIcon(3, 4, "minecraft:stone", 2, 0x445566);
        mixed.addButton(5, 6, 70, 20, "OK", 0x223344);
        mixed.addTextField(7, 8, 100, 16, "field", 12, 0x334455);
        WorldRoot root = mixed.addWorldRoot(1.5D, -2.5D, 3.5D, 0x556677);
        WorldGroup group = root.addGroup(0.25D, 0.5D, 0.75D);
        WorldBox box = group.addBox(1, 2, 3, 4, 5, 6, 0x778899, 0.5D);
        WorldLine line = group.addLine(0, 0, 0, 1, 2, 3, 0xAABBCC, 0.5D);
        WorldFrame frame = group.addFrame(0, 0, 0, 80, 40, 0.25D, 0xDDEEFF, 0.75D);
        frame.setTexture("fuzziperipherals:textures/gui/a.png");
        frame.setText("label");
        frame.setTextColor(0x123456);
        frame.setBillboardMode(1);

        ByteBuf full = encode(mixed, 7);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_4, full.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(full.copy());
        assertEquals(4, snapshot.objects.size());
        assertEquals(5, snapshot.worldObjects.size());
        assertEquals("minecraft:stone", snapshot.objects.get(1).itemId);
        assertEquals(2, snapshot.objects.get(1).damage);
        assertEquals(GlassesObjectEntry.TEXT_FIELD, snapshot.objects.get(3).type);
        assertEquals("field", snapshot.objects.get(3).text);
        assertEquals(12, snapshot.objects.get(3).maxLength);
        assertEquals(box.getId(), snapshot.worldObjects.get(2).id);
        assertEquals(line.getId(), snapshot.worldObjects.get(3).id);
        GlassesWorldEntry frameEntry = snapshot.worldObjects.get(4);
        assertEquals(frame.getId(), frameEntry.id);
        assertEquals("fuzziperipherals:textures/gui/a.png", frameEntry.textureId);
        assertEquals("label", frameEntry.text);
        assertEquals(0x123456, frameEntry.color2);
        assertEquals(1, frameEntry.billboardMode);

        for (int length = 0; length < full.writerIndex(); length++) {
            ByteBuf truncated = full.copy();
            truncated.writerIndex(length);
            assertThrows(
                IllegalArgumentException.class,
                () -> GlassesTypedSnapshotCodec.decode(truncated),
                "truncation at " + length + " must fail");
        }

        GlassesSurface v2Surface = new GlassesSurface(2L);
        v2Surface.addText(1, 2, "v2", 0x123456);
        ByteBuf v2 = encode(v2Surface, 1);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_2, v2.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedV2 = GlassesTypedSnapshotCodec.decode(v2.copy());
        assertTrue(decodedV2.worldObjects.isEmpty());
        assertEquals("v2", decodedV2.objects.get(0).text);
        ByteBuf v2Trailing = v2.copy();
        v2Trailing.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(v2Trailing));

        GlassesSurface v3Surface = new GlassesSurface(3L);
        v3Surface.addText(1, 2, "v3", null);
        v3Surface.addButton(3, 4, 60, 20, "Go", 0x010203);
        v3Surface.addTextField(5, 6, 90, 18, "v3field", 20, 0x040506);
        ByteBuf v3 = encode(v3Surface, 2);
        assertEquals(GlassesTypedSnapshotCodec.VERSION_3, v3.getUnsignedShort(VERSION_OFFSET));
        GlassesTypedSnapshot decodedV3 = GlassesTypedSnapshotCodec.decode(v3.copy());
        assertTrue(decodedV3.worldObjects.isEmpty());
        assertEquals(3, decodedV3.objects.size());
        assertEquals("v3", decodedV3.objects.get(0).text);
        assertEquals("Go", decodedV3.objects.get(1).text);
        assertEquals("v3field", decodedV3.objects.get(2).text);
        assertEquals(20, decodedV3.objects.get(2).maxLength);
        ByteBuf v3Trailing = v3.copy();
        v3Trailing.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(v3Trailing));
    }

    private static GlassesSurface duplicateSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "", null);
        surface.addWorldRoot(0, 0, 0, null);
        return surface;
    }

    private static void assertPatchingFails(ByteBuf original, java.util.function.Consumer<ByteBuf> patch) {
        ByteBuf copy = original.copy();
        patch.accept(copy);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(copy));
    }

    private static ByteBuf encode(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        return buffer;
    }

    /** Raw world-only v4 frame writer for malformed structural cases. */
    private static final class RawWorld {

        private final ByteBuf buffer = Unpooled.buffer();

        private RawWorld(int worldCount) {
            this(worldCount, 0);
        }

        private RawWorld(int worldCount, int objectCount) {
            buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
            buffer.writeShort(GlassesTypedSnapshotCodec.VERSION_4);
            buffer.writeLong(1L);
            buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
            buffer.writeInt(1);
            buffer.writeInt(0);
            buffer.writeInt(0);
            buffer.writeInt(objectCount);
            buffer.writeInt(worldCount);
        }

        private RawWorld root(int id, int parentId) {
            return entry(GlassesWorldEntry.WORLD_ROOT, id, parentId, 0, 0.0D, 0.0D, 0.0D);
        }

        private RawWorld rootWithDimension(int id, int parentId, int dimension) {
            return entry(GlassesWorldEntry.WORLD_ROOT, id, parentId, dimension, 0.0D, 0.0D, 0.0D);
        }

        private RawWorld anchor(int id, int parentId, int dimension) {
            return entry(GlassesWorldEntry.WORLD_ANCHOR, id, parentId, dimension, 0.0D, 0.0D, 0.0D);
        }

        private RawWorld group(int id, int parentId) {
            return entry(GlassesWorldEntry.WORLD_GROUP, id, parentId, 0, 0.0D, 0.0D, 0.0D);
        }

        private RawWorld box(int id, int parentId) {
            return boxWithSize(id, parentId, 1, 1, 1);
        }

        private RawWorld boxWithSize(int id, int parentId, float width, float height, float depth) {
            entry(GlassesWorldEntry.WORLD_BOX, id, parentId, 0, 0.0D, 0.0D, 0.0D);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            buffer.writeFloat(depth);
            return this;
        }

        private RawWorld lineWithEndpoint(int id, int parentId, double endX) {
            entry(GlassesWorldEntry.WORLD_LINE, id, parentId, 0, 0.0D, 0.0D, 0.0D);
            buffer.writeDouble(endX);
            buffer.writeDouble(0.0D);
            buffer.writeDouble(0.0D);
            buffer.writeFloat(1.0F);
            return this;
        }

        private RawWorld lineWithThickness(int id, int parentId, float thickness) {
            entry(GlassesWorldEntry.WORLD_LINE, id, parentId, 0, 0.0D, 0.0D, 0.0D);
            buffer.writeDouble(1.0D);
            buffer.writeDouble(1.0D);
            buffer.writeDouble(1.0D);
            buffer.writeFloat(thickness);
            return this;
        }

        private RawWorld lineRaw(int id, int parentId, double x2, double y2, double z2, float thickness) {
            entry(GlassesWorldEntry.WORLD_LINE, id, parentId, 0, 0.0D, 0.0D, 0.0D);
            buffer.writeDouble(x2);
            buffer.writeDouble(y2);
            buffer.writeDouble(z2);
            buffer.writeFloat(thickness);
            return this;
        }

        private RawWorld frame(int id, int parentId, double width, double height, String texture, String text,
            int billboard) {
            return frameRaw(
                id,
                parentId,
                (float) width,
                (float) height,
                texture == null ? null : texture.getBytes(StandardCharsets.UTF_8),
                text == null ? null : text.getBytes(StandardCharsets.UTF_8),
                billboard);
        }

        private RawWorld frameRaw(int id, int parentId, float width, float height, byte[] textureBytes,
            byte[] textBytes, int billboard) {
            entry(GlassesWorldEntry.WORLD_FRAME, id, parentId, 0, 0.0D, 0.0D, 0.0D);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            writeRawString(buffer, textureBytes);
            writeRawString(buffer, textBytes);
            buffer.writeByte(billboard);
            return this;
        }

        private static void writeRawString(ByteBuf out, byte[] bytes) {
            byte[] value = bytes == null ? new byte[0] : bytes;
            out.writeInt(value.length);
            out.writeBytes(value);
        }

        private RawWorld entry(int type, int id, int parentId, int dimension, double x, double y, double z) {
            buffer.writeByte(type);
            buffer.writeInt(id);
            buffer.writeInt(parentId);
            buffer.writeFloat(0.0F);
            buffer.writeBoolean(true);
            buffer.writeInt(0xFFFFFF);
            buffer.writeInt(0xFFFFFF);
            buffer.writeFloat(1.0F);
            buffer.writeBoolean(true);
            buffer.writeInt(2);
            buffer.writeByte(dimension);
            buffer.writeByte(0);
            buffer.writeByte(0);
            buffer.writeByte(0);
            buffer.writeDouble(x);
            buffer.writeDouble(y);
            buffer.writeDouble(z);
            buffer.writeFloat(0.0F);
            buffer.writeFloat(0.0F);
            buffer.writeFloat(0.0F);
            buffer.writeFloat(1.0F);
            return this;
        }

        private ByteBuf bytes() {
            return buffer;
        }

        private static void writeString(ByteBuf out, String value) {
            byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
            out.writeInt(bytes.length);
            out.writeBytes(bytes);
        }
    }
}
