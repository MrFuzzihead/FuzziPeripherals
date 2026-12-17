package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GlassesHierarchyTest {

    private int maxObjects;
    private int maxGroups;
    private int maxGroupDepth;
    private int maxChildrenPerGroup;
    private int maxId;
    private int maxRelativeDimension;
    private int maxComposedCoordinate;

    @BeforeEach
    void captureConfig() {
        maxObjects = Config.glassesMaxObjects;
        maxGroups = Config.glassesMaxGroups;
        maxGroupDepth = Config.glassesMaxGroupDepth;
        maxChildrenPerGroup = Config.glassesMaxChildrenPerGroup;
        maxId = Config.glassesMaxId;
        maxRelativeDimension = Config.glassesMaxRelativeDimension;
        maxComposedCoordinate = Config.glassesMaxComposedCoordinate;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxGroups = maxGroups;
        Config.glassesMaxGroupDepth = maxGroupDepth;
        Config.glassesMaxChildrenPerGroup = maxChildrenPerGroup;
        Config.glassesMaxId = maxId;
        Config.glassesMaxRelativeDimension = maxRelativeDimension;
        Config.glassesMaxComposedCoordinate = maxComposedCoordinate;
    }

    @Test
    void groupScopedAddsSetAFixedParent() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(10, 20);
        TextObject text = group.addText(1, 2, "child", 0xFFFFFF);
        BoxObject box = group.addBox(3, 4, 5, 6, 0xFFFFFF);
        LineObject line = group.addLine(0, 0, 5, 5, 0xFFFFFF);
        ItemIconObject icon = group.addItemIcon(7, 8, "minecraft:stone", null, null);
        GradientBoxObject gradient = group.addGradientBox(0, 0, 4, 4, 1, 2, 0.5, 1);
        ShapeObject triangle = group.addTriangle(0, 0, 4, 0, 0, 4, 0xFFFFFF);
        ShapeObject gradientTriangle = group.addGradientTriangle(0, 0, 4, 0, 0, 4, 1, 2, 0.5);
        ShapeObject quad = group.addQuad(0, 0, 4, 0, 4, 4, 0, 4, 0xFFFFFF);
        ShapeObject gradientQuad = group.addGradientQuad(0, 0, 4, 0, 4, 4, 0, 4, 1, 2, 0.5);
        ShapeObject polygon = group.addPolygon(points(3), 0xFFFFFF);
        ShapeObject gradientPolygon = group.addGradientPolygon(points(3), 1, 2, 0.5);
        ShapeObject strip = group.addLineStrip(points(3), 0xFFFFFF);
        ShapeObject gradientStrip = group.addGradientLineStrip(points(3), 1, 2, 0.5);
        FluidIconObject fluid = group.addFluidIcon(0, 0, 4, 4, "water", 0xFFFFFF);
        TextureObject texture = group.addTexture(0, 0, 4, 4, "fuzziperipherals:textures/gui/test.png");
        GroupObject nested = group.addGroup(1, 1);
        GroupObject frame = group.addFrame(2, 2, 20, 20);

        assertEquals(0, group.getParentId());
        for (GlassesObject child : Arrays.<GlassesObject>asList(
            text,
            box,
            line,
            icon,
            gradient,
            triangle,
            gradientTriangle,
            quad,
            gradientQuad,
            polygon,
            gradientPolygon,
            strip,
            gradientStrip,
            fluid,
            texture,
            nested,
            frame)) {
            assertEquals(group.getId(), child.getParentId());
        }
        assertEquals(
            17,
            group.getChildren()
                .size());
        assertEquals(
            0,
            surface.addBox(0, 0, 1, 1, null)
                .getParentId());
        assertEquals(group.getId(), nested.getParentId());
    }

    @Test
    void dfsOrderSortsEachLevelByZThenIdAndGroupZOrdersItsSubtree() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject firstRoot = surface.addBox(0, 0, 1, 1, null);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject child = group.addBox(0, 0, 1, 1, null);
        BoxObject secondRoot = surface.addBox(0, 0, 1, 1, null);
        child.setZ(-5);
        group.setZ(1);

        assertEquals(
            Arrays.asList(firstRoot.getId(), secondRoot.getId(), group.getId(), child.getId()),
            surface.orderedObjects()
                .stream()
                .map(GlassesObject::getId)
                .collect(java.util.stream.Collectors.toList()));
    }

    @Test
    void visibilityAndOpacityInheritFromAncestorGroups() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject inner = outer.addGroup(0, 0);
        BoxObject child = inner.addBox(0, 0, 10, 10, null);
        outer.setOpacity(0.5);
        inner.setOpacity(0.5);
        child.setOpacity(0.5);

        assertTrue(surface.isEffectivelyVisible(child));
        assertEquals(0.125F, surface.effectiveOpacity(child), 0.0001F);
        inner.setVisible(false);
        assertFalse(surface.isEffectivelyVisible(child));
        assertFalse(surface.isEffectivelyVisible(inner));
        assertTrue(surface.isEffectivelyVisible(outer));
    }

    @Test
    void groupTranslationMovesChildHitAreas() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(10, 20);
        BoxObject child = group.addBox(5, 5, 10, 10, null);

        assertEquals(
            child.getId(),
            surface.findHit(16, 26)
                .getId());
        assertNull(surface.findHit(6, 6));
    }

    @Test
    void groupRotationComposesWithChildHitAreas() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(50, 50);
        BoxObject child = group.addBox(0, 0, 100, 10, null);
        group.setRotation(90);

        assertEquals(
            child.getId(),
            surface.findHit(45, 100)
                .getId());
        assertNull(surface.findHit(100, 45));
    }

    @Test
    void groupZOrdersTheSubtreeForHitTesting() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addBox(0, 0, 100, 100, 0xFF0000);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject child = group.addBox(0, 0, 100, 100, 0x00FF00);
        group.setZ(5);
        child.setZ(-10);

        assertEquals(
            child.getId(),
            surface.findHit(50, 50)
                .getId());
    }

    @Test
    void clippedFrameRejectsOutsideHits() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject frame = surface.addFrame(10, 10, 50, 50);
        BoxObject child = frame.addBox(-20, -20, 200, 200, null);

        assertEquals(
            child.getId(),
            surface.findHit(30, 30)
                .getId());
        assertNull(surface.findHit(5, 5));
        assertNull(surface.findHit(70, 70));
    }

    @Test
    void clippedFrameRejectsRotationButAllowsZero() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject frame = surface.addFrame(0, 0, 10, 10);
        assertThrows(LuaException.class, () -> frame.setRotation(45));
        frame.setRotation(0);
        assertEquals(0.0F, frame.getRotation(), 0.0001F);
        GroupObject plain = surface.addGroup(0, 0);
        plain.setRotation(45);
        assertEquals(45.0F, plain.getRotation(), 0.0001F);
    }

    @Test
    void clippedFrameUnderARotatedAncestorIsRejected() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject rotated = surface.addGroup(0, 0);
        rotated.setRotation(30);
        assertThrows(LuaException.class, () -> rotated.addFrame(0, 0, 10, 10));

        GroupObject plainParent = surface.addGroup(0, 0);
        GroupObject nested = plainParent.addGroup(0, 0);
        nested.setRotation(15);
        assertThrows(LuaException.class, () -> nested.addFrame(0, 0, 10, 10));
    }

    @Test
    void rotatingAGroupWithAClippedDescendantIsRejected() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject nested = outer.addGroup(0, 0);
        nested.addFrame(0, 0, 10, 10);
        assertThrows(LuaException.class, () -> outer.setRotation(10));
        assertThrows(LuaException.class, () -> nested.setRotation(10));
        assertEquals(0.0F, outer.getRotation(), 0.0001F);
    }

    @Test
    void textItemAndFluidIconsInheritGroupOpacity() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject outer = surface.addGroup(0, 0);
        GroupObject inner = outer.addGroup(0, 0);
        TextObject text = inner.addText(0, 0, "hi", null);
        ItemIconObject icon = inner.addItemIcon(0, 0, "minecraft:stone", null, null);
        FluidIconObject fluid = inner.addFluidIcon(0, 0, 8, 8, "water", null);
        outer.setOpacity(0.5);
        inner.setOpacity(0.5);
        text.setOpacity(0.5);
        icon.setOpacity(0.5);
        fluid.setOpacity(0.5);

        assertEquals(0.125F, surface.effectiveOpacity(text), 0.0001F);
        assertEquals(0.125F, surface.effectiveOpacity(icon), 0.0001F);
        assertEquals(0.125F, surface.effectiveOpacity(fluid), 0.0001F);
        assertEquals(32, (GlassesPaint.argb(0xFFFFFF, surface.effectiveOpacity(icon)) >>> 24) & 0xFF);
    }

    @Test
    void removingAGroupCascadesThroughDescendants() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        GroupObject nested = group.addGroup(0, 0);
        BoxObject child = nested.addBox(0, 0, 1, 1, null);

        assertTrue(surface.remove(group.getId()));
        assertNull(surface.getById(group.getId()));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(child.getId()));
        assertFalse(surface.remove(group.getId()));
    }

    @Test
    void groupClearRemovesChildrenButKeepsTheGroup() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        GroupObject nested = group.addGroup(0, 0);
        BoxObject child = nested.addBox(0, 0, 1, 1, null);

        group.clear();
        assertNotNull(surface.getById(group.getId()));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(child.getId()));
        assertTrue(
            group.getChildren()
                .isEmpty());
    }

    @Test
    void groupDepthAndChildCapsAreEnforced() throws Exception {
        Config.glassesMaxGroupDepth = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject root = surface.addGroup(0, 0);
        GroupObject child = root.addGroup(0, 0);
        assertThrows(LuaException.class, () -> child.addGroup(0, 0));

        Config.glassesMaxGroupDepth = maxGroupDepth;
        Config.glassesMaxChildrenPerGroup = 1;
        GlassesSurface narrow = new GlassesSurface(2L);
        GroupObject parent = narrow.addGroup(0, 0);
        parent.addBox(0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> parent.addBox(0, 0, 1, 1, null));
    }

    @Test
    void groupCountObjectAndIdCapsAreEnforced() throws Exception {
        Config.glassesMaxGroups = 1;
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addGroup(0, 0);
        assertThrows(LuaException.class, () -> surface.addGroup(0, 0));

        Config.glassesMaxGroups = maxGroups;
        Config.glassesMaxObjects = 1;
        GlassesSurface objects = new GlassesSurface(2L);
        objects.addBox(0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> objects.addGroup(0, 0));

        Config.glassesMaxObjects = maxObjects;
        Config.glassesMaxId = 1;
        GlassesSurface ids = new GlassesSurface(3L);
        ids.addBox(0, 0, 1, 1, null);
        assertThrows(LuaException.class, () -> ids.addBox(0, 0, 1, 1, null));
    }

    @Test
    void codecV2RoundTripsGroupsAndChildren() throws Exception {
        GlassesSurface surface = new GlassesSurface(55L);
        GroupObject group = surface.addGroup(10, 20);
        group.setZ(3);
        GroupObject frame = group.addFrame(5, 6, 30, 40);
        BoxObject child = frame.addBox(1, 2, 3, 4, 0x112233);
        child.setOpacity(0.5);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 7, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);

        assertEquals(0, snapshot.relativeWidth);
        assertEquals(0, snapshot.relativeHeight);
        assertEquals(3, snapshot.objects.size());
        GlassesObjectEntry groupEntry = snapshot.objects.get(0);
        assertEquals(GlassesObjectEntry.GROUP, groupEntry.type);
        assertEquals(0, groupEntry.parentId);
        assertFalse(groupEntry.clip);
        assertEquals(10.0F, groupEntry.x, 0.0001F);
        assertEquals(3.0F, groupEntry.z, 0.0001F);
        GlassesObjectEntry frameEntry = snapshot.objects.get(1);
        assertEquals(group.getId(), frameEntry.parentId);
        assertTrue(frameEntry.clip);
        assertEquals(30.0F, frameEntry.width, 0.0001F);
        assertEquals(40.0F, frameEntry.height, 0.0001F);
        GlassesObjectEntry childEntry = snapshot.objects.get(2);
        assertEquals(frame.getId(), childEntry.parentId);
        assertEquals(0.5F, childEntry.opacity, 0.0001F);
    }

    @Test
    void codecRejectsV1AndForwardParentReferences() throws Exception {
        ByteBuf v1 = Unpooled.buffer();
        v1.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        v1.writeShort(1);
        v1.writeLong(1L);
        v1.writeByte(GlassesSurfaceType.GLOBAL.ordinal());
        v1.writeInt(1);
        v1.writeInt(0);
        v1.writeInt(0);
        v1.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(v1));

        GlassesSurface surface = new GlassesSurface(1L);
        surface.addText(0, 0, "first", null);
        ByteBuf forward = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, forward);
        forward.setInt(31 + 20, 2);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(forward));
    }

    @Test
    void codecRejectsGroupDepthChildGroupAndCoordinateCaps() throws Exception {
        GlassesSurface deep = new GlassesSurface(1L);
        GroupObject root = deep.addGroup(0, 0);
        GroupObject child = root.addGroup(0, 0);
        child.addGroup(0, 0);
        ByteBuf deepBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(deep, 1, deepBuffer);
        Config.glassesMaxGroupDepth = 2;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(deepBuffer));

        Config.glassesMaxGroupDepth = maxGroupDepth;
        GlassesSurface children = new GlassesSurface(2L);
        GroupObject parent = children.addGroup(0, 0);
        parent.addBox(0, 0, 1, 1, null);
        parent.addBox(0, 0, 1, 1, null);
        ByteBuf childBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(children, 1, childBuffer);
        Config.glassesMaxChildrenPerGroup = 1;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(childBuffer));

        Config.glassesMaxChildrenPerGroup = maxChildrenPerGroup;
        GlassesSurface wide = new GlassesSurface(3L);
        wide.addGroup(200, 0);
        ByteBuf wideBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(wide, 1, wideBuffer);
        Config.glassesMaxComposedCoordinate = 100;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(wideBuffer));

        Config.glassesMaxComposedCoordinate = maxComposedCoordinate;
        GlassesSurface groups = new GlassesSurface(4L);
        groups.addGroup(0, 0);
        ByteBuf groupBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(groups, 1, groupBuffer);
        Config.glassesMaxGroups = 0;
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(groupBuffer));
    }

    @Test
    void codecRejectsNonFiniteAndOutOfRangeFields() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.addGroup(10, 10);
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        // Group body starts after the 31-byte header and 24-byte object header.
        buffer.setFloat(31 + 24, Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(buffer));

        GlassesSurface relative = new GlassesSurface(2L);
        ByteBuf relativeBuffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(relative, 1, relativeBuffer);
        relativeBuffer.setInt(19, Config.glassesMaxRelativeDimension + 1);
        assertThrows(IllegalArgumentException.class, () -> GlassesTypedSnapshotCodec.decode(relativeBuffer));
    }

    @Test
    void getChildrenReturnsDirectChildrenInDrawOrder() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);
        BoxObject later = group.addBox(0, 0, 1, 1, null);
        BoxObject earlier = group.addBox(0, 0, 1, 1, null);
        earlier.setZ(-1);
        BoxObject nested = group.addBox(0, 0, 1, 1, null);
        nested.setZ(4);

        assertEquals(
            Arrays.asList(earlier.getId(), later.getId(), nested.getId()),
            group.getChildren()
                .stream()
                .map(GlassesObject::getId)
                .collect(java.util.stream.Collectors.toList()));
    }

    private static Map<Object, Object> points(int count) {
        Map<Object, Object> table = new LinkedHashMap<>();
        for (int i = 1; i <= count; i++) {
            Map<Object, Object> point = new LinkedHashMap<>();
            point.put("x", i);
            point.put("y", i + 1);
            table.put(i, point);
        }
        return table;
    }
}
