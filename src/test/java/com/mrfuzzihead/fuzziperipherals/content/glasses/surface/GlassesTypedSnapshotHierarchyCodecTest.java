package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * W4a codec-v2 hierarchy validation gaps: cycles, non-group parents, exact cap boundaries, group bodies, texture
 * bodies and truncation for the W4a-only payloads. Uses a raw frame builder so a single malformed field can be
 * expressed without patching byte offsets.
 */
class GlassesTypedSnapshotHierarchyCodecTest {

    private int maxObjects;
    private int maxGroups;
    private int maxGroupDepth;
    private int maxChildrenPerGroup;
    private int maxId;
    private int maxPolygonPoints;
    private int maxTextureObjects;
    private int maxTextureSize;
    private int maxRelativeDimension;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxGroups = Config.glassesMaxGroups;
        maxGroupDepth = Config.glassesMaxGroupDepth;
        maxChildrenPerGroup = Config.glassesMaxChildrenPerGroup;
        maxId = Config.glassesMaxId;
        maxPolygonPoints = Config.glassesMaxPolygonPoints;
        maxTextureObjects = Config.glassesMaxTextureObjects;
        maxTextureSize = Config.glassesMaxTextureSize;
        maxRelativeDimension = Config.glassesMaxRelativeDimension;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxGroups = maxGroups;
        Config.glassesMaxGroupDepth = maxGroupDepth;
        Config.glassesMaxChildrenPerGroup = maxChildrenPerGroup;
        Config.glassesMaxId = maxId;
        Config.glassesMaxPolygonPoints = maxPolygonPoints;
        Config.glassesMaxTextureObjects = maxTextureObjects;
        Config.glassesMaxTextureSize = maxTextureSize;
        Config.glassesMaxRelativeDimension = maxRelativeDimension;
    }

    @Test
    void decodesAWellFormedNestedGroupFrameTree() {
        ByteBuf buffer = frame(4).group(1, 0, 10, 20, 0, 0, false, 0, true)
            .group(2, 1, 5, 6, 30, 40, true, 0, true)
            .box(3, 2, 1, 2, 3, 4, 0, true)
            .text(4, 2, 7, 8, "hi", 0, true)
            .bytes();

        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(4, snapshot.objects.size());
        GlassesObjectEntry root = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.GROUP, root.type);
        assertEquals(0, root.parentId);
        assertFalse(root.clip);
        GlassesObjectEntry frame = snapshot.objects.get(1);
        assertEquals(root.id, frame.parentId);
        assertTrue(frame.clip);
        assertEquals(30.0F, frame.width, 0.0001F);
        assertEquals(40.0F, frame.height, 0.0001F);
        assertEquals(frame.id, snapshot.objects.get(2).parentId);
        assertEquals(frame.id, snapshot.objects.get(3).parentId);
    }

    @Test
    void rejectsSelfParentingAndForwardReferencedCycles() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 1, 0, 0, 0, 0, false, 0, true)
                    .bytes()));

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(2).group(1, 2, 0, 0, 0, 0, false, 0, true)
                    .group(2, 0, 0, 0, 0, 0, false, 0, true)
                    .bytes()));

        // Control: a plain parent-first pair decodes.
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(
            frame(2).group(1, 0, 0, 0, 0, 0, false, 0, true)
                .group(2, 1, 0, 0, 2, 2, true, 0, true)
                .bytes());
        assertEquals(2, snapshot.objects.size());
    }

    @Test
    void rejectsAParentThatIsNotAGroup() {
        // Text id 5 precedes the box, so only the "parent is a group" rule can reject it.
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(2).text(5, 0, 0, 0, "root text", 0, true)
                    .box(6, 5, 0, 0, 1, 1, 0, true)
                    .bytes()));
    }

    @Test
    void rejectsDuplicateNonPositiveAndOversizedIds() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(2).box(1, 0, 0, 0, 1, 1, 0, true)
                    .box(1, 0, 0, 0, 1, 1, 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).box(0, 0, 0, 0, 1, 1, 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).box(-3, 0, 0, 0, 1, 1, 0, true)
                    .bytes()));

        Config.glassesMaxId = 5;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).box(6, 0, 0, 0, 1, 1, 0, true)
                    .bytes()));
    }

    @Test
    void rejectsNegativeAndOversizedParentIds() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).box(1, -1, 0, 0, 1, 1, 0, true)
                    .bytes()));

        Config.glassesMaxId = 10;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).box(1, 11, 0, 0, 1, 1, 0, true)
                    .bytes()));
    }

    @Test
    void groupDepthAllowsExactlyTheConfiguredLevels() {
        Config.glassesMaxGroupDepth = 3;
        GlassesTypedSnapshot accepted = GlassesTypedSnapshotCodec.decode(
            frame(3).group(1, 0, 0, 0, 0, 0, false, 0, true)
                .group(2, 1, 0, 0, 0, 0, false, 0, true)
                .group(3, 2, 0, 0, 0, 0, false, 0, true)
                .bytes());
        assertEquals(3, accepted.objects.size());

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(4).group(1, 0, 0, 0, 0, 0, false, 0, true)
                    .group(2, 1, 0, 0, 0, 0, false, 0, true)
                    .group(3, 2, 0, 0, 0, 0, false, 0, true)
                    .group(4, 3, 0, 0, 0, 0, false, 0, true)
                    .bytes()));
    }

    @Test
    void childCountAllowsExactlyTheCapAcrossEveryFamily() {
        Config.glassesMaxChildrenPerGroup = 2;
        GlassesTypedSnapshot accepted = GlassesTypedSnapshotCodec.decode(
            frame(3).group(1, 0, 0, 0, 0, 0, false, 0, true)
                .text(2, 1, 0, 0, "a", 0, true)
                .fluid(3, 1, 0, 0, 1, 1, "water", 0, true)
                .bytes());
        assertEquals(3, accepted.objects.size());

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(4).group(1, 0, 0, 0, 0, 0, false, 0, true)
                    .text(2, 1, 0, 0, "a", 0, true)
                    .fluid(3, 1, 0, 0, 1, 1, "water", 0, true)
                    .box(4, 1, 0, 0, 1, 1, 0, true)
                    .bytes()));
    }

    @Test
    void groupCountAllowsExactlyTheCap() {
        Config.glassesMaxGroups = 2;
        GlassesTypedSnapshot accepted = GlassesTypedSnapshotCodec.decode(
            frame(2).group(1, 0, 0, 0, 0, 0, false, 0, true)
                .group(2, 1, 0, 0, 1, 1, true, 0, true)
                .bytes());
        assertEquals(2, accepted.objects.size());

        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(3).group(1, 0, 0, 0, 0, 0, false, 0, true)
                    .group(2, 1, 0, 0, 1, 1, true, 0, true)
                    .group(3, 2, 0, 0, 0, 0, false, 0, true)
                    .bytes()));
    }

    @Test
    void rejectsRotatedClippedFramesButAllowsAFullTurn() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 0, 0, 0, 10, 10, true, 45, true)
                    .bytes()));

        GlassesTypedSnapshot plainRotated = GlassesTypedSnapshotCodec.decode(
            frame(1).group(1, 0, 0, 0, 0, 0, false, 45, true)
                .bytes());
        assertEquals(45.0F, plainRotated.objects.get(0).rotation, 0.0001F);

        GlassesTypedSnapshot fullTurn = GlassesTypedSnapshotCodec.decode(
            frame(1).group(1, 0, 0, 0, 10, 10, true, 360, true)
                .bytes());
        assertTrue(fullTurn.objects.get(0).clip);
    }

    @Test
    void rejectsAClippedFrameUnderAnyRotatedAncestor() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(3).group(1, 0, 0, 0, 0, 0, false, 30, true)
                    .group(2, 1, 0, 0, 0, 0, false, 0, true)
                    .group(3, 2, 0, 0, 5, 5, true, 0, true)
                    .bytes()));

        GlassesTypedSnapshot accepted = GlassesTypedSnapshotCodec.decode(
            frame(3).group(1, 0, 0, 0, 0, 0, false, 360, true)
                .group(2, 1, 0, 0, 0, 0, false, 0, true)
                .group(3, 2, 0, 0, 5, 5, true, 0, true)
                .bytes());
        assertEquals(
            3,
            accepted.objects.size(),
            "a full 360 degree turn counts as unrotated for the frame-under-rotated-ancestor rule");
    }

    @Test
    void rejectsNegativeGroupBounds() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 0, 0, 0, -1, 10, false, 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 0, 0, 0, 10, -1, false, 0, true)
                    .bytes()));
    }

    @Test
    void rejectsBadTextureBodiesAndTheTextureCap() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).texture(1, 0, 0, 0, 8, 8, "http://example.com/a.png", 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).texture(1, 0, 0, 0, -1, 8, "fuzziperipherals:textures/gui/a.png", 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).texture(1, 0, 0, 0, 9999, 8, "fuzziperipherals:textures/gui/a.png", 0, true)
                    .bytes()));

        Config.glassesMaxTextureObjects = 0;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).texture(1, 0, 0, 0, 8, 8, "fuzziperipherals:textures/gui/a.png", 0, true)
                    .bytes()));
    }

    @Test
    void rejectsTruncatedBodiesForEveryW4aPayload() {
        assertTruncated(
            frame(1).group(1, 0, 0, 0, 10, 10, true, 0, true)
                .bytes());
        assertTruncated(
            frame(1).gradientBox(1, 0, 0, 0, 8, 8, 0x111111, 1.0F, 1, 0, true)
                .bytes());
        assertTruncated(
            frame(1).shape(1, 0, GlassesObjectEntry.TRIANGLE, new float[] { 0, 0, 4, 0, 0, 4 }, 0, true)
                .bytes());
        assertTruncated(
            frame(1).texture(1, 0, 0, 0, 8, 8, "fuzziperipherals:textures/gui/a.png", 0, true)
                .bytes());
        assertTruncated(
            frame(1).itemIcon(1, 0, 0, 0, "minecraft:stone", 0, 0, true)
                .bytes());
        assertTruncated(
            frame(1).fluid(1, 0, 0, 0, 8, 8, "water", 0, true)
                .bytes());
    }

    @Test
    void rejectsTrailingBytesAfterAGroupTree() {
        ByteBuf buffer = frame(2).group(1, 0, 0, 0, 0, 0, false, 0, true)
            .group(2, 1, 0, 0, 4, 4, true, 0, true)
            .bytes();
        buffer.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));
    }

    @Test
    void rejectsBadShapePointCounts() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).shape(1, 0, GlassesObjectEntry.TRIANGLE, new float[0], 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).shape(1, 0, GlassesObjectEntry.TRIANGLE, new float[] { 0, 0, 1 }, 0, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).shape(1, 0, GlassesObjectEntry.TRIANGLE, new float[] { 0, 0, 1, 1, 2 }, 0, true)
                    .bytes()));

        Config.glassesMaxPolygonPoints = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).shape(1, 0, GlassesObjectEntry.POLYGON, new float[] { 0, 0, 1, 0, 0, 1 }, 0, true)
                    .bytes()));
    }

    @Test
    void rejectsNonFiniteRotation() {
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 0, 0, 0, 0, 0, false, Float.NaN, true)
                    .bytes()));
        assertThrows(
            IllegalArgumentException.class,
            () -> GlassesTypedSnapshotCodec.decode(
                frame(1).group(1, 0, 0, 0, 0, 0, false, Float.POSITIVE_INFINITY, true)
                    .bytes()));
    }

    @Test
    void relativeHeaderAcceptsTheMaximumAndRejectsOutOfRangeValues() throws Exception {
        Config.glassesMaxRelativeDimension = maxRelativeDimension;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(maxRelativeDimension, maxRelativeDimension);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        assertEquals(maxRelativeDimension, snapshot.relativeWidth);
        assertEquals(maxRelativeDimension, snapshot.relativeHeight);

        // Header layout: magic 4, version 2, terminal 8, surface type 1, revision 4, width at 19, height at 23.
        ByteBuf oversizedHeight = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, oversizedHeight);
        oversizedHeight.setInt(23, maxRelativeDimension + 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(oversizedHeight));

        ByteBuf negativeWidth = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, negativeWidth);
        negativeWidth.setInt(19, -1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(negativeWidth));
    }

    @Test
    void groupEntriesPreserveCommonFieldsAndFrameClip() {
        ByteBuf buffer = frame(3).group(1, 0, 12, 34, 0, 0, false, 0, false)
            .group(2, 1, 0, 0, 0, 0, false, 15, true)
            .group(3, 1, 5, 6, 30, 40, true, 0, true)
            .bytes();
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);
        GlassesObjectEntry root = snapshot.objects.get(0);
        assertEquals(12.0F, root.x, 0.0001F);
        assertEquals(34.0F, root.y, 0.0001F);
        assertFalse(root.clickable);
        assertFalse(root.clip);
        assertEquals(15.0F, snapshot.objects.get(1).rotation, 0.0001F);
        GlassesObjectEntry frame = snapshot.objects.get(2);
        assertEquals(30.0F, frame.width, 0.0001F);
        assertEquals(40.0F, frame.height, 0.0001F);
        assertTrue(frame.clip);
        assertEquals(root.id, frame.parentId);
    }

    private static void assertTruncated(ByteBuf buffer) {
        ByteBuf truncated = buffer.copy();
        truncated.writerIndex(truncated.writerIndex() - 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(truncated));
        GlassesTypedSnapshotCodec.decode(buffer);
    }

    private static FrameBuilder frame(int count) {
        return new FrameBuilder(count, 0, 0);
    }

    /** Raw v2 frame writer; every value is written verbatim so malformed frames stay expressible. */
    private static final class FrameBuilder {

        private final ByteBuf buffer = Unpooled.buffer();

        private FrameBuilder(int count, int relativeWidth, int relativeHeight) {
            buffer.writeInt(GlassesTypedSnapshotCodec.MAGIC);
            buffer.writeShort(GlassesTypedSnapshotCodec.VERSION_2);
            buffer.writeLong(1L);
            buffer.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
            buffer.writeInt(1);
            buffer.writeInt(relativeWidth);
            buffer.writeInt(relativeHeight);
            buffer.writeInt(count);
        }

        private FrameBuilder head(int type, int id, int parentId) {
            buffer.writeByte(type);
            buffer.writeInt(id);
            buffer.writeFloat(0.0F);
            buffer.writeBoolean(true);
            buffer.writeInt(0xFFFFFF);
            buffer.writeFloat(1.0F);
            buffer.writeByte(0);
            buffer.writeByte(0);
            buffer.writeInt(parentId);
            return this;
        }

        private FrameBuilder tail(float rotation, boolean clickable) {
            buffer.writeFloat(rotation);
            buffer.writeBoolean(clickable);
            return this;
        }

        private FrameBuilder group(int id, int parentId, float x, float y, float width, float height, boolean clip,
            float rotation, boolean clickable) {
            head(GlassesObjectEntry.GROUP, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            buffer.writeBoolean(clip);
            return tail(rotation, clickable);
        }

        private FrameBuilder box(int id, int parentId, float x, float y, float width, float height, float rotation,
            boolean clickable) {
            head(GlassesObjectEntry.BOX, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            return tail(rotation, clickable);
        }

        private FrameBuilder text(int id, int parentId, float x, float y, String text, float rotation,
            boolean clickable) {
            head(GlassesObjectEntry.TEXT, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            writeString(text);
            return tail(rotation, clickable);
        }

        private FrameBuilder itemIcon(int id, int parentId, float x, float y, String itemId, int damage, float rotation,
            boolean clickable) {
            head(GlassesObjectEntry.ITEM_ICON, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            writeString(itemId);
            buffer.writeInt(damage);
            return tail(rotation, clickable);
        }

        private FrameBuilder gradientBox(int id, int parentId, float x, float y, float width, float height, int color2,
            float opacity2, int gradient, float rotation, boolean clickable) {
            head(GlassesObjectEntry.GRADIENT_BOX, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            buffer.writeInt(color2);
            buffer.writeFloat(opacity2);
            buffer.writeInt(gradient);
            return tail(rotation, clickable);
        }

        private FrameBuilder shape(int id, int parentId, int type, float[] points, float rotation, boolean clickable) {
            head(type, id, parentId);
            buffer.writeInt(points.length);
            for (float point : points) {
                buffer.writeFloat(point);
            }
            return tail(rotation, clickable);
        }

        private FrameBuilder fluid(int id, int parentId, float x, float y, float width, float height, String fluidId,
            float rotation, boolean clickable) {
            head(GlassesObjectEntry.FLUID_ICON, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            writeString(fluidId);
            return tail(rotation, clickable);
        }

        private FrameBuilder texture(int id, int parentId, float x, float y, float width, float height,
            String textureId, float rotation, boolean clickable) {
            head(GlassesObjectEntry.TEXTURE, id, parentId);
            buffer.writeFloat(x);
            buffer.writeFloat(y);
            buffer.writeFloat(width);
            buffer.writeFloat(height);
            writeString(textureId);
            return tail(rotation, clickable);
        }

        private void writeString(String value) {
            byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
            buffer.writeInt(bytes.length);
            buffer.writeBytes(bytes);
        }

        private ByteBuf bytes() {
            return buffer;
        }
    }
}
