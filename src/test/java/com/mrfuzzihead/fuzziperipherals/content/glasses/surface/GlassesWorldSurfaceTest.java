package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ScriptObjectWrapper;

import dan200.computercraft.api.lua.LuaException;

/** W4b world object model, surface APIs, validation, caps, WithId and 2D isolation. */
class GlassesWorldSurfaceTest {

    private boolean oldEnabled;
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
    private boolean oldWidgetsEnabled;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWorldEnabled;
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
        oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        Config.glassesWorldEnabled = true;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWorldEnabled = oldEnabled;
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
        Config.glassesWidgetsEnabled = oldWidgetsEnabled;
    }

    @Test
    void featureGateBlocksEveryWorldCreationPath() throws Exception {
        Config.glassesWorldEnabled = false;
        GlassesSurface surface = new GlassesSurface(1L);
        assertThrows(LuaException.class, () -> surface.addWorldRoot(0, 0, 0, null));
        assertThrows(LuaException.class, () -> surface.addWorldRootWithId(1, 0, 0, 0, null));
        assertThrows(LuaException.class, () -> surface.addWorldAnchor(0, 0, 0, 0, null));
        assertThrows(LuaException.class, () -> surface.addWorldAnchorWithId(2, 0, 0, 0, 0, null));
        assertTrue(
            surface.getAllIds()
                .isEmpty());

        Config.glassesWorldEnabled = true;
        WorldRoot root = surface.addWorldRoot(1, 2, 3, 0x112233);
        assertNotNullRoot(root);
        assertEquals(0x112233, root.getColor());
    }

    private static void assertNotNullRoot(WorldRoot root) {
        assertTrue(root != null);
    }

    @Test
    void createsAllWorldObjectTypesWithDefaultsAndParentage() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(1, 2, 3, 0x112233);
        WorldAnchor anchor = surface.addWorldAnchor(100000.5D, -20.25D, 500.125D, 2, 0x445566);
        WorldGroup group = root.addGroup(1, 2, 3);
        WorldGroup nested = group.addGroup(0.5D, -0.5D, 1.5D);
        WorldBox box = nested.addBox(1, 2, 3, 4, 5, 6, 0x778899, 0.75D);
        WorldLine line = anchor.addLine(1, 2, 3, 4.5D, 5.5D, 6.5D, 0xAABBCC, 2.5D);
        WorldFrame frame = group.addFrame(1, 2, 3, 64, 32, 0.5D, 0xDDEEFF, 0.5D);

        assertEquals(GlassesWorldEntry.WORLD_ROOT, root.getType());
        assertEquals(GlassesWorldEntry.WORLD_ANCHOR, anchor.getType());
        assertEquals(GlassesWorldEntry.WORLD_GROUP, group.getType());
        assertEquals(GlassesWorldEntry.WORLD_BOX, box.getType());
        assertEquals(GlassesWorldEntry.WORLD_LINE, line.getType());
        assertEquals(GlassesWorldEntry.WORLD_FRAME, frame.getType());
        assertEquals(0, root.getParentId());
        assertEquals(0, anchor.getParentId());
        assertEquals(root.getId(), group.getParentId());
        assertEquals(group.getId(), nested.getParentId());
        assertEquals(nested.getId(), box.getParentId());
        assertEquals(anchor.getId(), line.getParentId());
        assertEquals(group.getId(), frame.getParentId());

        assertEquals(1.0D, root.getX(), 0.000001D);
        assertEquals(0x112233, root.getColor());
        assertEquals(100000.5D, anchor.getX(), 0.000001D);
        assertEquals(2, anchor.getDimension());
        assertEquals(0.75F, box.getOpacity(), 0.0001F);
        assertEquals(6.0F, box.getDepth(), 0.0001F);
        assertEquals(2.5F, line.getThickness(), 0.0001F);
        assertEquals(4.5D, line.getX2(), 0.000001D);
        assertEquals(0.5F, frame.getScale(), 0.0001F);
        assertEquals("", frame.getText());
        assertNull(frame.getTextureId());
        assertEquals(0, frame.getBillboardMode());
        assertEquals(0xFFFFFF, frame.getColor2());

        for (GlassesWorldObject object : Arrays.asList(root, anchor, group, nested, box, line, frame)) {
            assertEquals(0.0F, object.getOrder(), 0.0001F);
            assertTrue(object.getVisible());
            assertTrue(object.getDepthTested());
            assertEquals(2, object.getInterpolationTicks());
        }
        assertEquals(1.0F, root.getOpacity(), 0.0001F);
        assertEquals(0.75F, box.getOpacity(), 0.0001F);
        assertEquals(0.5F, frame.getOpacity(), 0.0001F);

        assertSame(root, surface.getWorldById(root.getId()));
        assertNull(surface.getById(root.getId()));
        assertEquals(
            Arrays.asList(
                root.getId(),
                anchor.getId(),
                group.getId(),
                nested.getId(),
                box.getId(),
                line.getId(),
                frame.getId()),
            surface.getAllIds());
        assertEquals(
            7,
            surface.snapshotWorldEntries()
                .size());
        assertTrue(
            surface.snapshotObjects()
                .isEmpty());
        assertEquals(
            Arrays.asList(group.getId()),
            root.getChildren()
                .stream()
                .map(GlassesWorldObject::getId)
                .collect(java.util.stream.Collectors.toList()));
        assertEquals(
            Arrays.asList(nested.getId()),
            group.getChildren()
                .stream()
                .map(GlassesWorldObject::getId)
                .collect(java.util.stream.Collectors.toList())
                .subList(0, 1));
    }

    @Test
    void settersMutateAndRejectInvalidValuesWithoutMutation() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        root.setZ(5);
        root.setVisible(false);
        root.setDepthTest(false);
        root.setInterpolation(4);
        root.setColor(0xFF010203);
        root.setBackground(0xFF030201);
        root.setTextColor(0xFF102030);
        root.setOpacity(0.5D);
        root.setAnchor(1, 2, 0);
        root.setPosition(10, 20, 30);
        root.setRotation(15, 30, 45);
        root.setScale(2.0D);
        root.setThickness(0.5D);
        assertEquals(5.0F, root.getOrder(), 0.0001F);
        assertFalse(root.getVisible());
        assertFalse(root.getDepthTested());
        assertEquals(4, root.getInterpolationTicks());
        assertEquals(0x030201, root.getColor());
        assertEquals(0x102030, root.getColor2());
        assertEquals(0.5F, root.getOpacity(), 0.0001F);
        assertEquals(1, root.getAnchorX());
        assertEquals(2, root.getAnchorY());
        assertEquals(0, root.getAnchorZ());
        assertEquals(10.0D, root.getX(), 0.000001D);
        assertEquals(15.0F, root.getYaw(), 0.0001F);
        assertEquals(30.0F, root.getPitch(), 0.0001F);
        assertEquals(45.0F, root.getRoll(), 0.0001F);
        assertEquals(2.0F, root.getScale(), 0.0001F);
        assertEquals(0.5F, root.getThickness(), 0.0001F);

        assertThrows(LuaException.class, () -> root.setZ(Double.NaN));
        assertThrows(LuaException.class, () -> root.setInterpolation(-1));
        assertThrows(LuaException.class, () -> root.setInterpolation(Config.glassesMaxWorldInterpolationTicks + 1));
        root.setColor(-1);
        assertEquals(0xFFFFFF, root.getColor());
        root.setTextColor(0xFF102030);
        assertEquals(0x102030, root.getColor2());
        assertThrows(LuaException.class, () -> root.setOpacity(1.5D));
        assertThrows(LuaException.class, () -> root.setAnchor(3, 0, 0));
        assertThrows(LuaException.class, () -> root.setPosition(Config.glassesMaxWorldExtent + 1, 0, 0));
        assertThrows(LuaException.class, () -> root.setRotation(Double.NaN, 0, 0));
        assertThrows(LuaException.class, () -> root.setScale(0));
        assertThrows(LuaException.class, () -> root.setThickness(0));
        assertEquals(5.0F, root.getOrder(), 0.0001F);
        assertEquals(0xFFFFFF, root.getColor());
        assertEquals(10.0D, root.getX(), 0.000001D);

        WorldAnchor anchor = surface.addWorldAnchor(0, 0, 0, 0, null);
        anchor.setPosition(100000, -100000, 200000);
        anchor.setDimension(2);
        assertEquals(100000.0D, anchor.getX(), 0.000001D);
        assertEquals(2, anchor.getDimension());
        anchor.setDimension(-1);
        assertEquals(-1, anchor.getDimension());
        anchor.setDimension(2);
        assertThrows(LuaException.class, () -> anchor.setDimension(128));

        WorldBox box = root.addBox(1, 2, 3, 4, 5, 6, null, null);
        box.setSize(7, 8, 9);
        assertEquals(7.0F, box.getWidth(), 0.0001F);
        assertEquals(9.0F, box.getDepth(), 0.0001F);
        assertThrows(LuaException.class, () -> box.setSize(-1, 1, 1));
        assertThrows(LuaException.class, () -> box.setSize(Config.glassesMaxWorldExtent + 1, 1, 1));

        WorldLine line = root.addLine(0, 0, 0, 1, 1, 1, null, null);
        line.setStart(1, 2, 3);
        line.setEnd(4, 5, 6);
        line.setThickness(0.25D);
        assertEquals(6.0D, line.getZ2(), 0.000001D);
        assertEquals(0.25F, line.getThickness(), 0.0001F);
        assertThrows(LuaException.class, () -> line.setStart(Double.POSITIVE_INFINITY, 0, 0));
        assertThrows(LuaException.class, () -> line.setEnd(Config.glassesMaxWorldExtent + 1, 0, 0));
        assertThrows(LuaException.class, () -> line.setThickness(-1));

        WorldFrame frame = root.addFrame(0, 0, 0, 10, 20, null, null, null);
        frame.setSize(32, 48);
        frame.setTexture("fuzziperipherals:textures/gui/test.png");
        frame.setText("hello");
        frame.setTextColor(0x123456);
        frame.setBillboardMode(1);
        assertEquals(32.0F, frame.getWidth(), 0.0001F);
        assertEquals("fuzziperipherals:textures/gui/test.png", frame.getTextureId());
        assertEquals("hello", frame.getText());
        assertEquals(0x123456, frame.getColor2());
        assertEquals(1, frame.getBillboardMode());
        assertThrows(LuaException.class, () -> frame.setSize(Config.glassesMaxWorldFrameSize + 1, 10));
        assertThrows(LuaException.class, () -> frame.setSize(10, -1));
        assertThrows(LuaException.class, () -> frame.setTexture("http://example.com/a.png"));
        assertThrows(LuaException.class, () -> frame.setTexture(null));
        assertThrows(LuaException.class, () -> frame.setBillboardMode(2));
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i <= Config.glassesMaxTextLength; i++) {
            longText.append('x');
        }
        assertThrows(LuaException.class, () -> frame.setText(longText.toString()));
        Config.glassesMaxTextLength = 2;
        assertThrows(LuaException.class, () -> frame.setText("abc"));
        assertEquals("hello", frame.getText());
    }

    @Test
    void withIdUpdatesInPlaceAndTypeMismatchFailsWithoutMutation() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRootWithId(10, 0, 0, 0, 0xFFFFFF);
        WorldBox box = root.addBoxWithId(11, 1, 2, 3, 4, 5, 6, null, null);

        assertSame(root, surface.addWorldRootWithId(10, 5, 6, 7, 0x112233));
        assertEquals(5.0D, root.getX(), 0.000001D);
        assertEquals(0x112233, root.getColor());
        assertSame(box, root.addBoxWithId(11, 7, 8, 9, 10, 11, 12, 0x223344, 0.5D));
        assertEquals(7.0D, box.getX(), 0.000001D);
        assertEquals(12.0F, box.getDepth(), 0.0001F);
        assertEquals(0.5F, box.getOpacity(), 0.0001F);

        WorldAnchor anchor = surface.addWorldAnchorWithId(13, 0, 0, 0, 0, null);
        assertSame(anchor, surface.addWorldAnchorWithId(13, 100, 200, 300, 1, 0x010101));
        assertEquals(1, anchor.getDimension());

        WorldGroup group = root.addGroupWithId(14, 1, 1, 1);
        assertSame(group, root.addGroupWithId(14, 2, 2, 2));
        WorldLine line = root.addLineWithId(15, 0, 0, 0, 1, 1, 1, null, null);
        assertSame(line, root.addLineWithId(15, 2, 2, 2, 3, 3, 3, 0xFFFFFF, 2.0D));
        WorldFrame frame = root.addFrameWithId(16, 0, 0, 0, 10, 10, null, null, null);
        frame.setTexture("fuzziperipherals:textures/gui/a.png");
        frame.setText("keep");
        assertSame(frame, root.addFrameWithId(16, 1, 2, 3, 20, 30, 2.0D, 0x010203, 0.25D));
        assertEquals(20.0F, frame.getWidth(), 0.0001F);
        assertEquals("keep", frame.getText());
        assertEquals("fuzziperipherals:textures/gui/a.png", frame.getTextureId());

        List<Integer> idsBefore = surface.getAllIds();
        assertThrows(LuaException.class, () -> surface.addWorldRootWithId(11, 0, 0, 0, null));
        assertThrows(LuaException.class, () -> root.addBoxWithId(10, 0, 0, 0, 1, 1, 1, null, null));
        assertThrows(LuaException.class, () -> surface.addBoxWithId(11, 0, 0, 1, 1, null));
        assertEquals(idsBefore, surface.getAllIds());
        assertEquals(GlassesWorldEntry.WORLD_ROOT, root.getType());
        assertEquals(GlassesWorldEntry.WORLD_BOX, box.getType());

        assertThrows(LuaException.class, () -> surface.addWorldRootWithId(0, 0, 0, 0, null));
        assertThrows(LuaException.class, () -> surface.addWorldRootWithId(-1, 0, 0, 0, null));
        assertThrows(LuaException.class, () -> surface.addWorldRootWithId(Config.glassesMaxId + 1, 0, 0, 0, null));
        assertEquals(
            17,
            root.addBox(0, 0, 0, 1, 1, 1, null, null)
                .getId(),
            "rejected explicit ids never advance automatic ids");
    }

    @Test
    void capsShareObjectBudgetAndEnforceWorldSpecificCaps() throws Exception {
        Config.glassesMaxWorldObjects = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldBox box = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        assertThrows(LuaException.class, () -> root.addBox(0, 0, 0, 1, 1, 1, null, null));
        assertEquals(
            2,
            surface.getAllIds()
                .size());
        assertTrue(surface.getWorldById(box.getId()) != null);

        Config.glassesMaxWorldObjects = oldMaxWorldObjects;
        Config.glassesMaxObjects = 3;
        GlassesSurface shared = new GlassesSurface(2L);
        shared.addBox(0, 0, 1, 1, null);
        WorldRoot sharedRoot = shared.addWorldRoot(0, 0, 0, null);
        sharedRoot.addBox(0, 0, 0, 1, 1, 1, null, null);
        assertThrows(LuaException.class, () -> shared.addBox(0, 0, 1, 1, null));
        assertThrows(LuaException.class, () -> sharedRoot.addBox(0, 0, 0, 1, 1, 1, null, null));

        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWorldDepth = 2;
        GlassesSurface depth = new GlassesSurface(3L);
        WorldRoot depthRoot = depth.addWorldRoot(0, 0, 0, null);
        WorldGroup first = depthRoot.addGroup(0, 0, 0);
        assertThrows(LuaException.class, () -> first.addGroup(0, 0, 0));
        assertThrows(LuaException.class, () -> first.addBox(0, 0, 0, 1, 1, 1, null, null));
        assertEquals(
            GlassesWorldEntry.WORLD_ROOT,
            depth.addWorldRoot(0, 0, 0, null)
                .getType());

        Config.glassesMaxWorldDepth = oldMaxWorldDepth;
        Config.glassesMaxChildrenPerGroup = 1;
        GlassesSurface children = new GlassesSurface(4L);
        WorldRoot childRoot = children.addWorldRoot(0, 0, 0, null);
        childRoot.addBox(0, 0, 0, 1, 1, 1, null, null);
        assertThrows(LuaException.class, () -> childRoot.addBox(0, 0, 0, 1, 1, 1, null, null));
    }

    @Test
    void removeClearElementAndClearCascadeAcrossBothNamespaces() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box2d = surface.addBox(0, 0, 1, 1, null);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldGroup group = root.addGroup(0, 0, 0);
        WorldBox child = group.addBox(0, 0, 0, 1, 1, 1, null, null);
        WorldGroup nested = group.addGroup(1, 1, 1);
        WorldLine line = nested.addLine(0, 0, 0, 1, 1, 1, null, null);

        assertTrue(surface.remove(group.getId()));
        assertNull(surface.getWorldById(group.getId()));
        assertNull(surface.getWorldById(child.getId()));
        assertNull(surface.getWorldById(nested.getId()));
        assertNull(surface.getWorldById(line.getId()));
        assertSame(box2d, surface.getById(box2d.getId()));
        assertFalse(surface.remove(group.getId()));

        WorldFrame frame = root.addFrame(0, 0, 0, 10, 10, null, null, null);
        assertTrue(surface.clearElement(frame.getId()));
        assertNull(surface.getWorldById(frame.getId()));
        assertFalse(surface.clearElement(frame.getId()));
        assertFalse(surface.clearElement(999));

        surface.clear();
        assertTrue(
            surface.getAllIds()
                .isEmpty());
        assertTrue(
            surface.getWorldObjects()
                .isEmpty());
        assertTrue(
            surface.getObjects()
                .isEmpty());
    }

    @Test
    void snapshotOrderingAndHitTestingRemain2DOnly() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(0, 0, 50, 50, null);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldBox worldBox = root.addBox(0, 0, 0, 50, 50, 50, null, null);
        root.setZ(100);

        assertEquals(
            1,
            surface.snapshotObjects()
                .size());
        assertEquals(
            1,
            surface.orderedObjects()
                .size());
        assertSame(box, surface.getById(box.getId()));
        assertNull(surface.getById(worldBox.getId()));
        assertSame(worldBox, surface.getWorldById(worldBox.getId()));
        assertEquals(
            2,
            surface.snapshotWorldEntries()
                .size());
        assertEquals(
            box.getId(),
            surface.findHit(25, 25)
                .getId());
        assertSame(box, surface.findHit(25, 25));
    }

    @Test
    void validatesEveryWorldFieldBoundaryAndClampsDefaults() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldAnchor anchor = surface.addWorldAnchor(100000, -100000, 200000, -128, null);
        WorldBox box = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        WorldLine line = root.addLine(0, 0, 0, 1, 1, 1, null, null);
        WorldFrame frame = root.addFrame(0, 0, 0, 10, 10, null, null, null);

        assertThrows(LuaException.class, () -> root.setZ(Double.POSITIVE_INFINITY));
        assertThrows(LuaException.class, () -> root.setZ(Double.MAX_VALUE));
        root.setZ(-3.5D);
        assertEquals(-3.5F, root.getOrder(), 0.0001F);
        assertEquals(-3.5F, root.getZOrder(), 0.0001F);
        assertThrows(LuaException.class, () -> root.setOpacity(-0.01D));
        assertThrows(LuaException.class, () -> root.setOpacity(Double.NaN));
        assertThrows(LuaException.class, () -> root.setOpacity(Double.POSITIVE_INFINITY));
        root.setOpacity(0.0D);
        assertEquals(0.0F, root.getOpacity(), 0.0F);
        root.setOpacity(1.0D);
        assertEquals(1.0F, root.getOpacity(), 0.0F);
        assertThrows(LuaException.class, () -> root.setAnchor(0, -1, 0));
        assertThrows(LuaException.class, () -> root.setAnchor(0, 0, 3));
        assertThrows(LuaException.class, () -> root.setPosition(Double.NaN, 0, 0));
        assertThrows(LuaException.class, () -> root.setPosition(0, Double.POSITIVE_INFINITY, 0));
        assertThrows(LuaException.class, () -> root.setPosition(0, 0, Double.NEGATIVE_INFINITY));
        for (double bad : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
            Double.MAX_VALUE }) {
            assertThrows(LuaException.class, () -> root.setRotation(bad, 0, 0));
            assertThrows(LuaException.class, () -> root.setRotation(0, bad, 0));
            assertThrows(LuaException.class, () -> root.setRotation(0, 0, bad));
            assertThrows(LuaException.class, () -> root.setScale(bad));
            assertThrows(LuaException.class, () -> root.setThickness(bad));
        }
        assertThrows(LuaException.class, () -> root.setScale(-1));
        assertThrows(LuaException.class, () -> root.setScale(Config.glassesMaxWorldExtent + 1.0D));
        assertThrows(LuaException.class, () -> root.setThickness(Config.glassesMaxWorldExtent + 1.0D));
        assertThrows(LuaException.class, () -> root.setInterpolation(Config.glassesMaxWorldInterpolationTicks + 1));
        root.setInterpolation(Config.glassesMaxWorldInterpolationTicks);
        assertEquals(Config.glassesMaxWorldInterpolationTicks, root.getInterpolationTicks());

        assertThrows(LuaException.class, () -> anchor.setPosition(Double.NaN, 0, 0));
        assertThrows(LuaException.class, () -> anchor.setPosition(0, Double.POSITIVE_INFINITY, 0));
        assertThrows(LuaException.class, () -> anchor.setPosition(0, 0, Double.NEGATIVE_INFINITY));
        anchor.setDimension(127);
        assertEquals(127, anchor.getDimension());
        anchor.setDimension(-128);
        assertEquals(-128, anchor.getDimension());
        assertThrows(LuaException.class, () -> anchor.setDimension(-129));
        assertThrows(LuaException.class, () -> anchor.setDimension(128));
        anchor.setDimension(0);

        box.setSize(0, 0, 0);
        assertEquals(0.0F, box.getWidth(), 0.0F);
        box.setSize(Config.glassesMaxWorldExtent, Config.glassesMaxWorldExtent, Config.glassesMaxWorldExtent);
        assertEquals(Config.glassesMaxWorldExtent, box.getDepth(), 0.0F);
        assertThrows(LuaException.class, () -> box.setSize(Double.NaN, 1, 1));
        assertThrows(LuaException.class, () -> box.setSize(1, Double.POSITIVE_INFINITY, 1));
        assertThrows(LuaException.class, () -> box.setSize(1, 1, -0.5D));
        assertThrows(LuaException.class, () -> box.setSize(1, 1, Config.glassesMaxWorldExtent + 1.0D));

        line.setStart(-Config.glassesMaxWorldExtent, 0, 0);
        line.setEnd(Config.glassesMaxWorldExtent, 0, 0);
        assertEquals(-Config.glassesMaxWorldExtent, line.getX(), 0.0D);
        assertEquals(Config.glassesMaxWorldExtent, line.getX2(), 0.0D);
        assertThrows(LuaException.class, () -> line.setStart(0, Double.NaN, 0));
        assertThrows(LuaException.class, () -> line.setStart(0, 0, Double.POSITIVE_INFINITY));
        assertThrows(LuaException.class, () -> line.setEnd(0, Double.NEGATIVE_INFINITY, 0));
        assertThrows(LuaException.class, () -> line.setEnd(0, 0, Config.glassesMaxWorldExtent + 1.0D));

        frame.setSize(0, 0);
        assertEquals(0.0F, frame.getWidth(), 0.0F);
        frame.setSize(Config.glassesMaxWorldFrameSize, Config.glassesMaxWorldFrameSize);
        assertEquals(Config.glassesMaxWorldFrameSize, frame.getHeight(), 0.0F);
        frame.setScale(0.25D);
        assertEquals(0.25F, frame.getScale(), 0.0001F);
        assertThrows(LuaException.class, () -> frame.setSize(Double.NaN, 1));
        assertThrows(LuaException.class, () -> frame.setSize(1, Double.POSITIVE_INFINITY));
        assertThrows(LuaException.class, () -> frame.setSize(1, Config.glassesMaxWorldFrameSize + 1.0D));
        assertThrows(LuaException.class, () -> frame.setScale(0));
        assertThrows(LuaException.class, () -> frame.setBillboardMode(-1));
        frame.setBillboardMode(0);
        frame.setBillboardMode(1);
        assertEquals(1, frame.getBillboardMode());
        frame.setText(null);
        assertEquals("", frame.getText());
        StringBuilder maxText = new StringBuilder();
        for (int i = 0; i < Config.glassesMaxTextLength; i++) {
            maxText.append('a');
        }
        frame.setText(maxText.toString());
        assertEquals(
            Config.glassesMaxTextLength,
            frame.getText()
                .length());
        frame.setTexture("  fuzziperipherals:textures/gui/a.png  ");
        assertEquals("fuzziperipherals:textures/gui/a.png", frame.getTextureId());
        assertThrows(LuaException.class, () -> frame.setTexture("   "));
        StringBuilder longTexture = new StringBuilder("fuzziperipherals:textures/");
        for (int i = 0; i <= Config.glassesMaxTexturePathLength; i++) {
            longTexture.append('a');
        }
        longTexture.append(".png");
        assertThrows(LuaException.class, () -> frame.setTexture(longTexture.toString()));

        Config.glassesMaxWorldInterpolationTicks = 5;
        Config.glassesWorldDefaultInterpolationTicks = 10;
        assertEquals(
            5,
            surface.addWorldRoot(0, 0, 0, null)
                .getInterpolationTicks());
        Config.glassesWorldDefaultInterpolationTicks = -3;
        assertEquals(
            0,
            surface.addWorldRoot(0, 0, 0, null)
                .getInterpolationTicks());
        Config.glassesMaxWorldInterpolationTicks = 0;
        Config.glassesWorldDefaultInterpolationTicks = 10;
        assertEquals(
            0,
            surface.addWorldRoot(0, 0, 0, null)
                .getInterpolationTicks());
    }

    @Test
    void parentDepthOrderingAndRemovalRulesAreEnforced() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldBox first = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        first.setZ(2.0D);
        WorldBox second = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        second.setZ(1.0D);
        WorldBox tieLow = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        tieLow.setZ(2.0D);
        List<Integer> orderedChildren = new java.util.ArrayList<>();
        for (GlassesWorldObject child : root.getChildren()) {
            orderedChildren.add(child.getId());
        }
        assertEquals(Arrays.asList(second.getId(), first.getId(), tieLow.getId()), orderedChildren);
        assertFalse(GlassesObject.class.isAssignableFrom(WorldRoot.class));
        assertFalse(GlassesObject.class.isAssignableFrom(WorldBox.class));
        assertTrue(
            root.toEntry()
                .isContainer());
        assertEquals(root.getId(), second.toEntry().parentId);
        assertFalse(
            second.toEntry()
                .isContainer());

        GroupObject group2d = surface.addGroup(0, 0);
        assertThrows(LuaException.class, () -> surface.addWorldGroupInParent(0, 0, 0, 0));
        assertThrows(LuaException.class, () -> surface.addWorldGroupInParent(999, 0, 0, 0));
        assertThrows(LuaException.class, () -> surface.addWorldGroupInParent(group2d.getId(), 0, 0, 0));
        assertThrows(
            LuaException.class,
            () -> surface.addWorldBoxInParent(first.getId(), 0, 0, 0, 1, 1, 1, null, null));
        WorldGroup group = root.addGroup(0, 0, 0);
        assertTrue(
            surface.getWorldChildren(group.getId())
                .isEmpty());

        Config.glassesMaxWorldDepth = 0;
        GlassesSurface disabledDepth = new GlassesSurface(2L);
        assertThrows(LuaException.class, () -> disabledDepth.addWorldRoot(0, 0, 0, null));
        assertThrows(LuaException.class, () -> disabledDepth.addWorldAnchor(0, 0, 0, 0, null));
        Config.glassesMaxWorldDepth = 1;
        GlassesSurface oneLevel = new GlassesSurface(3L);
        WorldRoot oneRoot = oneLevel.addWorldRoot(0, 0, 0, null);
        assertThrows(LuaException.class, () -> oneRoot.addGroup(0, 0, 0));
        Config.glassesMaxWorldDepth = 2;
        GlassesSurface exactDepth = new GlassesSurface(4L);
        WorldRoot exactRoot = exactDepth.addWorldRoot(0, 0, 0, null);
        WorldGroup exactGroup = exactRoot.addGroup(0, 0, 0);
        assertThrows(LuaException.class, () -> exactGroup.addBox(0, 0, 0, 1, 1, 1, null, null));
        Config.glassesMaxWorldDepth = 3;
        WorldBox exactBox = exactGroup.addBox(0, 0, 0, 1, 1, 1, null, null);
        assertEquals(GlassesWorldEntry.WORLD_BOX, exactBox.getType());

        Config.glassesMaxWorldDepth = oldMaxWorldDepth;
        Config.glassesMaxWorldObjects = 5;
        GlassesSurface cascade = new GlassesSurface(5L);
        BoxObject screenBox = cascade.addBox(0, 0, 1, 1, null);
        WorldRoot cascadeRoot = cascade.addWorldRoot(0, 0, 0, null);
        WorldGroup cascadeGroup = cascadeRoot.addGroup(0, 0, 0);
        WorldBox cascadeBox = cascadeGroup.addBox(0, 0, 0, 1, 1, 1, null, null);
        WorldGroup cascadeNested = cascadeGroup.addGroup(0, 0, 0);
        assertTrue(cascade.remove(cascadeRoot.getId()));
        assertNull(cascade.getWorldById(cascadeRoot.getId()));
        assertNull(cascade.getWorldById(cascadeGroup.getId()));
        assertNull(cascade.getWorldById(cascadeBox.getId()));
        assertNull(cascade.getWorldById(cascadeNested.getId()));
        assertSame(screenBox, cascade.getById(screenBox.getId()));

        Config.glassesMaxWorldObjects = oldMaxWorldObjects;
        GlassesSurface clearListener = new GlassesSurface(6L);
        AtomicInteger removedWidgets = new AtomicInteger();
        clearListener.setRemovalListener(id -> removedWidgets.incrementAndGet());
        clearListener.addButton(0, 0, 10, 10, "OK", null);
        clearListener.addWorldRoot(0, 0, 0, null);
        clearListener.clear();
        assertEquals(1, removedWidgets.get());
        assertTrue(
            clearListener.getAllIds()
                .isEmpty());
        assertTrue(
            clearListener.getWorldObjects()
                .isEmpty());

        Config.glassesMaxWorldObjects = 10;
        GlassesSurface withId = new GlassesSurface(7L);
        BoxObject conflicting2d = withId.addBox(0, 0, 1, 1, null);
        WorldRoot updatedRoot = withId.addWorldRootWithId(20, 0, 0, 0, null);
        WorldGroup updatedGroup = updatedRoot.addGroupWithId(21, 1, 0, 0);
        WorldBox updatedBox = updatedGroup.addBoxWithId(22, 0, 0, 0, 1, 1, 1, null, null);
        assertSame(updatedRoot, withId.addWorldRootWithId(20, 2, 3, 4, 0x123456));
        assertSame(updatedBox, updatedRoot.addBoxWithId(22, 5, 6, 7, 2, 3, 4, 0xABCDEF, 0.25D));
        assertEquals(updatedGroup.getId(), updatedBox.getParentId());
        assertEquals(5.0D, updatedBox.getX(), 0.0D);
        assertThrows(LuaException.class, () -> updatedRoot.addBoxWithId(22, 0, 0, 0, -1, 1, 1, null, null));
        assertEquals(5.0D, updatedBox.getX(), 0.0D);
        assertThrows(LuaException.class, () -> withId.addWorldRootWithId(conflicting2d.getId(), 0, 0, 0, null));
        assertEquals(
            23,
            withId.addBox(0, 0, 1, 1, null)
                .getId());
    }

    @Test
    void worldObjectsScriptMethodsWrapWithoutLeaking2DMethods() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldBox box = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        WorldFrame frame = root.addFrame(0, 0, 0, 10, 10, null, null, null);

        java.util.Set<String> rootMethods = new java.util.HashSet<>(
            Arrays.asList(
                ScriptObjectWrapper.wrap(root)
                    .getMethodNames()));
        assertTrue(rootMethods.contains("addBox"));
        assertTrue(rootMethods.contains("addBoxWithId"));
        assertTrue(rootMethods.contains("addFrame"));
        assertTrue(rootMethods.contains("setPosition"));
        assertTrue(rootMethods.contains("setRotation"));
        assertTrue(rootMethods.contains("setDepthTest"));
        assertTrue(rootMethods.contains("setInterpolation"));
        assertFalse(rootMethods.contains("setClickable"));
        assertFalse(rootMethods.contains("setUserdata"));

        java.util.Set<String> boxMethods = new java.util.HashSet<>(
            Arrays.asList(
                ScriptObjectWrapper.wrap(box)
                    .getMethodNames()));
        assertTrue(boxMethods.contains("setSize"));
        assertFalse(boxMethods.contains("addBox"));

        java.util.Set<String> frameMethods = new java.util.HashSet<>(
            Arrays.asList(
                ScriptObjectWrapper.wrap(frame)
                    .getMethodNames()));
        assertTrue(frameMethods.contains("setTexture"));
        assertTrue(frameMethods.contains("setText"));
        assertTrue(frameMethods.contains("setBillboardMode"));
    }
}
