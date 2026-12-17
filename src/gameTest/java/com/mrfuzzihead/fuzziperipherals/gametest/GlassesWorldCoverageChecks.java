package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.BoxObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldAnchor;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldBox;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldFrame;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldGroup;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldLine;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldRoot;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * Additional dedicated-server W4b coverage for world APIs, validation, caps, snapshots and reattach/lifecycle paths.
 * All checks are server-side and synchronous; a recording network wrapper observes the real snapshot encoder.
 */
final class GlassesWorldCoverageChecks {

    private static final long TERM_FIXED = 0x4B0C0101L;
    private static final long TERM_FIXED_NEXT = 0x4B0C0102L;
    private static final String TEXTURE = "fuzziperipherals:textures/gui/w3a_test.png";

    private GlassesWorldCoverageChecks() {}

    private interface LuaAction {

        void run() throws Exception;
    }

    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || !(world instanceof WorldServer)) {
            return;
        }
        WorldServer serverWorld = (WorldServer) world;
        ConfigSnapshot saved = new ConfigSnapshot();
        try {
            Config.glassesWorldEnabled = true;
            Config.glassesWidgetsEnabled = true;
            Config.glassesMaxObjects = 256;
            Config.glassesMaxWorldObjects = 64;
            Config.glassesMaxWorldDepth = 4;
            Config.glassesMaxChildrenPerGroup = 64;
            Config.glassesMaxId = 1 << 20;
            Config.glassesMaxWorldExtent = 256;
            Config.glassesMaxWorldFrameSize = 512;
            Config.glassesMaxWorldInterpolationTicks = 20;
            Config.glassesWorldDefaultInterpolationTicks = 2;
            Config.glassesMaxTextLength = 256;
            Config.glassesMaxTextureObjects = 32;
            Config.glassesMaxLines = 64;
            Config.glassesMaxGroups = 64;
            Config.glassesSnapshotChunkBytes = 24576;
            Config.glassesMaxSnapshotChunks = 64;
            GlassesCaptureEvents.drainForTest();

            apiAndValidationChecks();
            codecAndNetworkChecks();
            exclusionChecks();
            reattachAndLifecycleChecks(serverWorld);
        } catch (Throwable t) {
            GameTestChecks.check("glasses w4b coverage completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w4b coverage exception: " + t);
            t.printStackTrace();
        } finally {
            GlassesWearers.reset();
            GlassesSlots.setActive(null);
            GlassesCaptureEvents.drainForTest();
            saved.restore();
        }
    }

    private static void apiAndValidationChecks() throws Exception {
        Config.glassesWorldEnabled = true;
        GlassesSurface surface = new GlassesSurface(4201L);
        WorldRoot root = surface.addWorldRoot(1.0D, 2.0D, 3.0D, 0x112233);
        WorldAnchor anchor = surface.addWorldAnchor(10.0D, 64.0D, 20.0D, -1, 0x445566);
        WorldGroup group = root.addGroup(0.5D, -0.5D, 0.25D);
        WorldBox box = group.addBox(0.1D, 0.2D, 0.3D, 1.0D, 2.0D, 3.0D, 0xFFFFFF, 0.5D);
        WorldLine line = group.addLine(0.0D, 0.0D, 0.0D, 2.0D, 3.0D, 4.0D, 0xAABBCC, 0.25D);
        WorldFrame frame = group.addFrame(0.0D, 0.0D, 0.0D, 160.0D, 90.0D, 0.25D, 0xDDEEFF, 0.75D);
        List<Integer> autoIds = surface.getAllIds();
        boolean autoCreated = autoIds.equals(Arrays.asList(1, 2, 3, 4, 5, 6)) && surface.getWorldById(1) == root
            && surface.getWorldById(2) == anchor
            && surface.getWorldById(3) == group
            && surface.getWorldById(4) == box
            && surface.getWorldById(5) == line
            && surface.getWorldById(6) == frame
            && root.getType() == GlassesWorldEntry.WORLD_ROOT
            && anchor.getType() == GlassesWorldEntry.WORLD_ANCHOR
            && group.getType() == GlassesWorldEntry.WORLD_GROUP
            && box.getType() == GlassesWorldEntry.WORLD_BOX
            && line.getType() == GlassesWorldEntry.WORLD_LINE
            && frame.getType() == GlassesWorldEntry.WORLD_FRAME
            && root.getParentId() == 0
            && anchor.getParentId() == 0
            && group.getParentId() == root.getId()
            && box.getParentId() == group.getId()
            && line.getParentId() == group.getId()
            && frame.getParentId() == group.getId()
            && box.getOpacity() == 0.5F
            && line.getThickness() == 0.25F
            && frame.getScale() == 0.25F;
        GameTestChecks
            .check("glasses w4b coverage auto world creation assigns shared sequential ids and parents", autoCreated);

        frame.setTexture(TEXTURE);
        frame.setText("keep");
        frame.setTextColor(0x123456);
        frame.setBillboardMode(1);
        frame.setAnchor(2, 1, 0);
        frame.setRotation(15.0D, 25.0D, 35.0D);
        frame.setOpacity(0.75D);
        frame.setScale(0.5D);
        frame.setZ(4.0D);
        frame.setDepthTest(false);
        frame.setInterpolation(7);
        frame.setVisible(false);
        frame.setSize(80.0D, 45.0D);

        WorldRoot rootUpdated = surface.addWorldRootWithId(root.getId(), 0.25D, 0.5D, 0.75D, 0x445566);
        WorldAnchor anchorUpdated = surface.addWorldAnchorWithId(anchor.getId(), 100.25D, -20.5D, 30.75D, 2, 0x778899);
        WorldGroup groupUpdated = rootUpdated.addGroupWithId(group.getId(), 1.0D, 2.0D, 3.0D);
        WorldBox boxUpdated = groupUpdated
            .addBoxWithId(box.getId(), 0.75D, 0.75D, 0.75D, 3.0D, 2.0D, 1.5D, 0x336699, 0.25D);
        WorldLine lineUpdated = groupUpdated
            .addLineWithId(line.getId(), 0.25D, 0.5D, 0.75D, 1.5D, 2.5D, 3.5D, 0x010203, 0.5D);
        WorldFrame frameUpdated = groupUpdated
            .addFrameWithId(frame.getId(), 0.5D, 1.5D, 0.25D, 80.0D, 45.0D, 0.25D, 0xDDEEFF, 0.75D);
        boolean withIdUpdated = rootUpdated == root && anchorUpdated == anchor
            && groupUpdated == group
            && boxUpdated == box
            && lineUpdated == line
            && frameUpdated == frame
            && root.getX() == 0.25D
            && root.getColor() == 0x445566
            && anchor.getX() == 100.25D
            && anchor.getDimension() == 2
            && group.getX() == 1.0D
            && box.getWidth() == 3.0F
            && box.getOpacity() == 0.25F
            && line.getX2() == 1.5D
            && line.getThickness() == 0.5F
            && frame.getWidth() == 80.0F
            && frame.getScale() == 0.25F
            && frame.getScale() == frameUpdated.getScale()
            && TEXTURE.equals(frame.getTextureId())
            && "keep".equals(frame.getText())
            && frame.getBillboardMode() == 1
            && frame.getDepthTested() == false
            && frame.getInterpolationTicks() == 7
            && frame.getVisible() == false
            && root.getChildren()
                .size() == 1
            && group.getChildren()
                .size() == 3;
        GameTestChecks.check(
            "glasses w4b coverage WithId updates world objects in place without losing children or fields",
            withIdUpdated);

        root.setPosition(4.0D, 5.0D, 6.0D);
        root.setColor(0x010203);
        root.setBackground(0xABCDEF);
        root.setVisible(true);
        root.setAnchor(1, 2, 0);
        root.setRotation(-90.0D, 180.0D, 360.0D);
        root.setScale(2.5D);
        anchor.setPosition(1.0E7D, -2.0E7D, 3.0E7D);
        anchor.setDimension(127);
        box.setSize(0.0D, 0.0D, 0.0D);
        box.setVisible(false);
        line.setStart(-1.0D, -2.0D, -3.0D);
        line.setEnd(4.0D, 5.0D, 6.0D);
        line.setColor(0xFFFFFF);
        frame.setText(null);
        frame.setTextColor(0);
        frame.setTexture("minecraft:textures/blocks/stone.png");
        frame.setBillboardMode(0);
        boolean setters = root.getX() == 4.0D && root.getY() == 5.0D
            && root.getZ() == 6.0D
            && root.getColor() == 0xABCDEF
            && root.getVisible()
            && root.getAnchorX() == 1
            && root.getAnchorY() == 2
            && root.getAnchorZ() == 0
            && root.getYaw() == -90.0F
            && root.getPitch() == 180.0F
            && root.getRoll() == 360.0F
            && root.getScale() == 2.5F
            && anchor.getX() == 1.0E7D
            && anchor.getY() == -2.0E7D
            && anchor.getZ() == 3.0E7D
            && anchor.getDimension() == 127
            && box.getWidth() == 0.0F
            && box.getHeight() == 0.0F
            && box.getDepth() == 0.0F
            && !box.getVisible()
            && line.getX() == -1.0D
            && line.getY() == -2.0D
            && line.getZ() == -3.0D
            && line.getX2() == 4.0D
            && line.getY2() == 5.0D
            && line.getZ2() == 6.0D
            && line.getColor() == 0xFFFFFF
            && "".equals(frame.getText())
            && frame.getColor2() == 0
            && "minecraft:textures/blocks/stone.png".equals(frame.getTextureId())
            && frame.getBillboardMode() == 0;
        GameTestChecks
            .check("glasses w4b coverage world setters accept boundary values and expose new fields", setters);

        GlassesSurface errors = new GlassesSurface(4202L);
        WorldRoot errRoot = errors.addWorldRootWithId(500, 0.0D, 0.0D, 0.0D, null);
        WorldAnchor errAnchor = errors.addWorldAnchorWithId(501, 0.0D, 0.0D, 0.0D, 0, null);
        WorldGroup errGroup = errRoot.addGroupWithId(502, 0.0D, 0.0D, 0.0D);
        WorldBox errBox = errGroup.addBoxWithId(503, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        WorldLine errLine = errGroup.addLineWithId(504, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        WorldFrame errFrame = errGroup.addFrameWithId(505, 0.0D, 0.0D, 0.0D, 32.0D, 16.0D, null, null, null);
        errFrame.setTexture(TEXTURE);
        errFrame.setText("stable");
        int idsBefore = errors.getAllIds()
            .size();
        boolean addErrors = expectsLua(
            "root extent",
            () -> errors.addWorldRoot(257.0D, 0.0D, 0.0D, null),
            "must not exceed extent")
            && expectsLua("root nan", () -> errors.addWorldRoot(Double.NaN, 0.0D, 0.0D, null), "must be finite")
            && expectsLua(
                "anchor nan",
                () -> errors.addWorldAnchor(0.0D, Double.POSITIVE_INFINITY, 0.0D, 0, null),
                "must be finite")
            && expectsLua(
                "anchor dim low",
                () -> errors.addWorldAnchor(0.0D, 0.0D, 0.0D, -129, null),
                "Dimension must be between -128 and 127")
            && expectsLua(
                "anchor dim high",
                () -> errors.addWorldAnchor(0.0D, 0.0D, 0.0D, 128, null),
                "Dimension must be between -128 and 127")
            && expectsLua(
                "box neg width",
                () -> errGroup.addBox(0.0D, 0.0D, 0.0D, -1.0D, 1.0D, 1.0D, null, null),
                "Width must be finite and non-negative")
            && expectsLua(
                "box nan depth",
                () -> errGroup.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, Double.NaN, null, null),
                "Depth must be finite and non-negative")
            && expectsLua(
                "box depth extent",
                () -> errGroup.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 257.0D, null, null),
                "Depth must not exceed extent 256")
            && expectsLua(
                "line end extent",
                () -> errGroup.addLine(0.0D, 0.0D, 0.0D, 0.0D, 257.0D, 0.0D, null, null),
                "must not exceed extent 256")
            && expectsLua(
                "frame neg",
                () -> errGroup.addFrame(0.0D, 0.0D, 0.0D, -1.0D, 10.0D, null, null, null),
                "Frame size must be finite and non-negative")
            && expectsLua(
                "frame extent",
                () -> errGroup.addFrame(0.0D, 0.0D, 0.0D, 513.0D, 10.0D, null, null, null),
                "Frame size must not exceed 512 pixels")
            && expectsLua(
                "type mismatch group on box",
                () -> errRoot.addGroupWithId(503, 0.0D, 0.0D, 0.0D),
                "different object type")
            && expectsLua(
                "type mismatch anchor on line",
                () -> errors.addWorldAnchorWithId(504, 0.0D, 0.0D, 0.0D, 0, null),
                "different object type");
        boolean setterErrors = expectsLua(
            "root local extent",
            () -> errRoot.setPosition(257.0D, 0.0D, 0.0D),
            "must not exceed extent 256")
            && expectsLua("anchor nan position", () -> errAnchor.setPosition(Double.NaN, 0.0D, 0.0D), "must be finite")
            && expectsLua("dimension low", () -> errAnchor.setDimension(-129), "Dimension must be between -128 and 127")
            && expectsLua("rotation nan", () -> errRoot.setRotation(Double.NaN, 0.0D, 0.0D), "Yaw must be finite")
            && expectsLua("opacity low", () -> errRoot.setOpacity(-0.1D), "Opacity must be between 0 and 1")
            && expectsLua("opacity nan", () -> errRoot.setOpacity(Double.NaN), "Opacity must be between 0 and 1")
            && expectsLua(
                "anchor vertical",
                () -> errRoot.setAnchor(0, 3, 0),
                "Vertical anchor must be between 0 and 2")
            && expectsLua("anchor depth", () -> errRoot.setAnchor(0, 0, 3), "Depth anchor must be between 0 and 2")
            && expectsLua(
                "interp negative",
                () -> errRoot.setInterpolation(-1),
                "Interpolation must be between 0 and 20 ticks")
            && expectsLua("scale extent", () -> errRoot.setScale(257.0D), "Scale must not exceed extent 256")
            && expectsLua("scale nan", () -> errRoot.setScale(Double.NaN), "Scale must be finite and positive")
            && expectsLua("thickness zero", () -> errLine.setThickness(0.0D), "Thickness must be finite and positive")
            && expectsLua(
                "thickness extent",
                () -> errLine.setThickness(257.0D),
                "Thickness must not exceed extent 256")
            && expectsLua("texture null", () -> errFrame.setTexture(null), "Texture id cannot be empty")
            && expectsLua("texture url", () -> errFrame.setTexture("http://example.com/a.png"), "namespace:textures")
            && expectsLua("texture traversal", () -> errFrame.setTexture("minecraft:textures/../a.png"), "..")
            && expectsLua("text long", () -> errFrame.setText(longText(257)), "Text is longer than 256 characters")
            && expectsLua("billboard invalid", () -> errFrame.setBillboardMode(2), "Billboard mode must be 0 or 1")
            && expectsLua(
                "box size neg",
                () -> errBox.setSize(-1.0D, 1.0D, 1.0D),
                "Width must be finite and non-negative")
            && expectsLua(
                "box size nan",
                () -> errBox.setSize(1.0D, Double.NaN, 1.0D),
                "Height must be finite and non-negative")
            && expectsLua("line start extent", () -> errLine.setStart(0.0D, 0.0D, 257.0D), "must not exceed extent 256")
            && expectsLua("line end nan", () -> errLine.setEnd(0.0D, Double.NaN, 0.0D), "Y must be finite")
            && expectsLua(
                "frame size neg",
                () -> errFrame.setSize(-1.0D, 10.0D),
                "Frame size must be finite and non-negative")
            && expectsLua(
                "frame size extent",
                () -> errFrame.setSize(10.0D, 513.0D),
                "Frame size must not exceed 512 pixels");
        boolean unchanged = errors.getAllIds()
            .size() == idsBefore && errors.getWorldById(500) == errRoot
            && errors.getWorldById(501) == errAnchor
            && errors.getWorldById(503) == errBox
            && errors.getWorldById(504) == errLine
            && errors.getWorldById(505) == errFrame
            && errRoot.getX() == 0.0D
            && errAnchor.getDimension() == 0
            && errBox.getWidth() == 1.0F
            && errLine.getThickness() == 1.0F
            && errFrame.getWidth() == 32.0F
            && errFrame.getText()
                .equals("stable")
            && TEXTURE.equals(errFrame.getTextureId());
        GameTestChecks.check(
            "glasses w4b coverage validation errors reject creation and setters without mutation",
            addErrors && setterErrors && unchanged);

        // World object clear/delete/remove and ordered children.
        GlassesSurface ops = new GlassesSurface(4203L);
        WorldRoot opsRoot = ops.addWorldRootWithId(10, 0.0D, 0.0D, 0.0D, null);
        WorldGroup opsGroup = opsRoot.addGroupWithId(20, 0.0D, 0.0D, 0.0D);
        WorldBox nested = opsGroup.addBoxWithId(21, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        WorldBox childA = opsRoot.addBoxWithId(30, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        WorldBox childB = opsRoot.addBoxWithId(31, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        childA.setZ(2.0D);
        childB.setZ(1.0D);
        List<GlassesWorldObject> ordered = opsRoot.getChildren();
        boolean childOrder = ordered.size() == 3 && ordered.get(0) == opsGroup
            && ordered.get(1) == childB
            && ordered.get(2) == childA;
        nested.delete();
        boolean deleteLeaf = ops.getWorldById(21) == null && ops.getWorldById(20) == opsGroup;
        opsGroup.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        opsGroup.clear();
        boolean clearChildren = ops.getWorldById(20) == opsGroup && opsGroup.getChildren()
            .isEmpty() && ops.getWorldById(10) == opsRoot;
        boolean removeResult = ops.remove(childA.getId()) && !ops.remove(childA.getId())
            && ops.getWorldById(childA.getId()) == null
            && ops.getWorldById(31) == childB;
        opsRoot.clear();
        boolean rootClear = ops.getWorldById(10) == opsRoot && opsRoot.getChildren()
            .isEmpty() && ops.getWorldById(20) == null && ops.getWorldById(31) == null;
        ops.addWorldAnchorWithId(40, 0.0D, 0.0D, 0.0D, 0, null);
        BoxObject screen = ops.addBoxWithId(41, 0.0D, 0.0D, 1.0D, 1.0D, null);
        boolean clearElement = ops.clearElement(40) && !ops.clearElement(40) && ops.getById(screen.getId()) == screen;
        ops.clear();
        boolean clearSurface = ops.getAllIds()
            .isEmpty()
            && ops.getObjects()
                .isEmpty()
            && ops.getWorldObjects()
                .isEmpty();
        GameTestChecks.check(
            "glasses w4b coverage world delete clear remove and clearElement cascade correctly",
            childOrder && deleteLeaf && clearChildren && removeResult && rootClear && clearElement && clearSurface);

        // Shared id namespace, cross lookups, reuse, and global/private isolation.
        GlassesSurface shared = new GlassesSurface(4204L);
        BoxObject twoD = shared.addBoxWithId(70, 0.0D, 0.0D, 1.0D, 1.0D, null);
        WorldRoot worldRoot = shared.addWorldRootWithId(71, 0.0D, 0.0D, 0.0D, null);
        boolean crossLookups = shared.getById(71) == null && shared.getWorldById(70) == null
            && shared.getById(70) == twoD
            && shared.getWorldById(71) == worldRoot
            && shared.getAllIds()
                .equals(Arrays.asList(70, 71))
            && expectsLua(
                "2d onto world id",
                () -> shared.addBoxWithId(71, 0.0D, 0.0D, 1.0D, 1.0D, null),
                "different object type")
            && expectsLua(
                "world onto 2d id",
                () -> shared.addWorldRootWithId(70, 0.0D, 0.0D, 0.0D, null),
                "different object type");
        shared.remove(70);
        BoxObject reused = shared.addBoxWithId(70, 1.0D, 1.0D, 2.0D, 2.0D, null);
        GlassesSurface privateSurface = new GlassesSurface(4204L, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
        privateSurface.addWorldRootWithId(71, -9.0D, -8.0D, -7.0D, 0x010203);
        boolean isolation = reused.getId() == 70 && shared.getById(70) == reused
            && shared.getWorldById(71) == worldRoot
            && privateSurface.getWorldById(71) != worldRoot
            && privateSurface.getType() == GlassesSurfaceType.PRIVATE
            && "private".equals(privateSurface.scriptGetType())
            && "global".equals(shared.scriptGetType())
            && privateSurface.getWorldById(71)
                .getX() == -9.0D
            && shared.getWorldById(71)
                .getX() == 0.0D;
        GameTestChecks.check(
            "glasses w4b coverage ids stay shared with cross lookups reuse and private isolation",
            crossLookups && isolation);

        // World object, depth, id and shared caps.
        Config.glassesMaxWorldObjects = 1;
        GlassesSurface capWorld = new GlassesSurface(4205L);
        WorldRoot capRoot = capWorld.addWorldRoot(0.0D, 0.0D, 0.0D, null);
        boolean worldCap = expectsLua(
            "world cap anchor",
            () -> capWorld.addWorldAnchor(0.0D, 0.0D, 0.0D, 0, null),
            "world object limit")
            && expectsLua(
                "world cap child",
                () -> capRoot.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null),
                "world object limit")
            && capWorld.getAllIds()
                .size() == 1;
        Config.glassesMaxWorldObjects = 64;
        Config.glassesMaxWorldDepth = 1;
        GlassesSurface capDepth = new GlassesSurface(4206L);
        WorldRoot shallowRoot = capDepth.addWorldRoot(0.0D, 0.0D, 0.0D, null);
        boolean depthCap = expectsLua(
            "depth child group",
            () -> shallowRoot.addGroup(0.0D, 0.0D, 0.0D),
            "nesting exceeds 1 levels")
            && expectsLua(
                "depth child box",
                () -> shallowRoot.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null),
                "nesting exceeds 1 levels")
            && shallowRoot.getChildren()
                .isEmpty();
        Config.glassesMaxWorldDepth = 4;
        Config.glassesMaxId = 2;
        GlassesSurface capId = new GlassesSurface(4207L);
        WorldRoot idRoot = capId.addWorldRoot(0.0D, 0.0D, 0.0D, null);
        WorldAnchor idAnchor = capId.addWorldAnchor(0.0D, 0.0D, 0.0D, 0, null);
        boolean idCap = idRoot.getId() == 1 && idAnchor.getId() == 2
            && expectsLua("auto id cap", () -> capId.addWorldRoot(0.0D, 0.0D, 0.0D, null), "object id limit")
            && expectsLua(
                "explicit id cap",
                () -> capId.addWorldRootWithId(3, 0.0D, 0.0D, 0.0D, null),
                "must not exceed 2");
        Config.glassesMaxId = 1 << 20;
        Config.glassesMaxObjects = 2;
        GlassesSurface capShared = new GlassesSurface(4208L);
        capShared.addBox(0.0D, 0.0D, 1.0D, 1.0D, null);
        WorldRoot capSharedRoot = capShared.addWorldRoot(0.0D, 0.0D, 0.0D, null);
        boolean sharedCap = expectsLua(
            "shared cap world",
            () -> capSharedRoot.addBox(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null),
            "object limit")
            && expectsLua("shared cap 2d", () -> capShared.addBox(0.0D, 0.0D, 1.0D, 1.0D, null), "object limit")
            && capShared.getAllIds()
                .size() == 2;
        Config.glassesMaxObjects = 256;
        GameTestChecks.check(
            "glasses w4b coverage world depth id and shared surface caps reject without mutation",
            worldCap && depthCap && idCap && sharedCap);
    }

    private static void codecAndNetworkChecks() throws Exception {
        Config.glassesWorldEnabled = true;
        Config.glassesWidgetsEnabled = true;

        GlassesSurface v2Surface = new GlassesSurface(4210L);
        v2Surface.addText(1.0D, 2.0D, "plain", 0x112233);
        v2Surface.addBox(3.0D, 4.0D, 5.0D, 6.0D, 0x445566);
        GlassesTypedSnapshot v2 = encodeDecode(v2Surface, 2);
        boolean v2Ok = snapshotVersion(v2Surface) == GlassesTypedSnapshotCodec.VERSION_2 && v2.revision == 2
            && v2.objects.size() == 2
            && v2.worldObjects.isEmpty()
            && !v2.hasWorldObjects()
            && objectEntry(v2, 1) != null
            && objectEntry(v2, 2) != null;

        GlassesSurface v3Surface = new GlassesSurface(4211L);
        v3Surface.addTextWithId(1, 0.0D, 0.0D, "w3", null);
        v3Surface.addButtonWithId(2, 10.0D, 10.0D, 40.0D, 12.0D, "B", null);
        v3Surface.addTextFieldWithId(3, 60.0D, 10.0D, 40.0D, 12.0D, "field", 16, null);
        GlassesTypedSnapshot v3 = encodeDecode(v3Surface, 3);
        boolean v3Ok = snapshotVersion(v3Surface) == GlassesTypedSnapshotCodec.VERSION_3 && v3.objects.size() == 3
            && v3.worldObjects.isEmpty()
            && objectEntry(v3, 2).type == GlassesObjectEntry.BUTTON
            && objectEntry(v3, 3).type == GlassesObjectEntry.TEXT_FIELD;

        GlassesSurface worldOnly = new GlassesSurface(4212L);
        WorldRoot wr = worldOnly.addWorldRootWithId(10, 0.25D, 0.5D, 0.75D, 0x112233);
        WorldAnchor wa = worldOnly.addWorldAnchorWithId(11, 100.25D, -20.5D, 30.75D, 1, 0x445566);
        WorldGroup wg = wr.addGroupWithId(12, 1.0D, 2.0D, 3.0D);
        wg.setRotation(10.0D, 20.0D, 30.0D);
        wg.setScale(1.25D);
        WorldBox wb = wg.addBoxWithId(13, 0.75D, 0.75D, 0.75D, 3.0D, 2.0D, 1.5D, 0x336699, 0.5D);
        wb.setAnchor(1, 1, 1);
        wb.setRotation(5.0D, 10.0D, 15.0D);
        wb.setScale(1.5D);
        wb.setZ(2.0D);
        wb.setDepthTest(false);
        wb.setInterpolation(5);
        wb.setVisible(false);
        WorldLine wl = wg.addLineWithId(14, 0.25D, 0.5D, 0.75D, 1.5D, 2.5D, 3.5D, 0xAABBCC, 0.5D);
        wl.setAnchor(0, 2, 0);
        wl.setRotation(0.0D, 45.0D, 0.0D);
        wl.setScale(2.0D);
        wl.setZ(-1.0D);
        WorldFrame wf = wg.addFrameWithId(15, 0.5D, 1.5D, 0.25D, 80.0D, 45.0D, 0.25D, 0xDDEEFF, 0.75D);
        wf.setTexture(TEXTURE);
        wf.setText("w4b");
        wf.setTextColor(0x123456);
        wf.setBillboardMode(1);
        wf.setAnchor(2, 1, 0);
        wf.setRotation(15.0D, 25.0D, 35.0D);
        wf.setZ(4.0D);
        wf.setInterpolation(7);
        GlassesTypedSnapshot worldSnapshot = encodeDecode(worldOnly, 4);
        GlassesWorldEntry wrEntry = worldEntry(worldSnapshot, 10);
        GlassesWorldEntry waEntry = worldEntry(worldSnapshot, 11);
        GlassesWorldEntry wbEntry = worldEntry(worldSnapshot, 13);
        GlassesWorldEntry wlEntry = worldEntry(worldSnapshot, 14);
        GlassesWorldEntry wfEntry = worldEntry(worldSnapshot, 15);
        boolean worldOnlyOk = snapshotVersion(worldOnly) == GlassesTypedSnapshotCodec.VERSION_4
            && worldSnapshot.objects.isEmpty()
            && worldSnapshot.worldObjects.size() == 6
            && worldSnapshot.hasWorldObjects()
            && wrEntry != null
            && wrEntry.type == GlassesWorldEntry.WORLD_ROOT
            && wrEntry.x == 0.25D
            && wrEntry.color == 0x112233
            && waEntry != null
            && waEntry.dimension == 1
            && waEntry.x == 100.25D
            && wbEntry != null
            && wbEntry.parentId == 12
            && wbEntry.width == 3.0F
            && wbEntry.depth == 1.5F
            && wbEntry.order == 2.0F
            && !wbEntry.depthTested
            && !wbEntry.visible
            && wbEntry.interpolationTicks == 5
            && wlEntry != null
            && wlEntry.x2 == 1.5D
            && wlEntry.thickness == 0.5F
            && wlEntry.order == -1.0F
            && wfEntry != null
            && wfEntry.width == 80.0F
            && wfEntry.height == 45.0F
            && wfEntry.scale == 0.25F
            && wfEntry.textureId.equals(TEXTURE)
            && wfEntry.text.equals("w4b")
            && wfEntry.color2 == 0x123456
            && wfEntry.billboardMode == 1
            && wfEntry.order == 4.0F
            && wfEntry.interpolationTicks == 7;
        GameTestChecks.check(
            "glasses w4b coverage codecs keep v2 text v3 widgets and v4 world-only snapshots distinct",
            v2Ok && v3Ok && worldOnlyOk);

        GlassesSurface mixed = new GlassesSurface(4213L);
        mixed.addTextWithId(1, 0.0D, 0.0D, "mixed", 0xFFFFFF);
        mixed.addButtonWithId(2, 10.0D, 10.0D, 30.0D, 12.0D, "W3b", null);
        mixed.addTextFieldWithId(3, 50.0D, 10.0D, 30.0D, 12.0D, "edit", 16, null);
        WorldRoot mixedRoot = mixed.addWorldRootWithId(4, 0.0D, 0.0D, 0.0D, null);
        mixedRoot.addBoxWithId(5, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        mixed.addWorldAnchorWithId(6, 1.0D, 2.0D, 3.0D, 2, null);
        GlassesTypedSnapshot mixedSnapshot = encodeDecode(mixed, 9);
        boolean mixedOk = snapshotVersion(mixed) == GlassesTypedSnapshotCodec.VERSION_4
            && mixedSnapshot.objects.size() == 3
            && mixedSnapshot.worldObjects.size() == 3
            && objectEntry(mixedSnapshot, 2).type == GlassesObjectEntry.BUTTON
            && objectEntry(mixedSnapshot, 3).type == GlassesObjectEntry.TEXT_FIELD
            && worldEntry(mixedSnapshot, 4) != null
            && worldEntry(mixedSnapshot, 5) != null
            && worldEntry(mixedSnapshot, 6) != null;

        GlassesSurface privateMixed = new GlassesSurface(4213L, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
        privateMixed.addTextWithId(1, 0.0D, 0.0D, "mixed", 0xFFFFFF);
        privateMixed.addButtonWithId(2, 10.0D, 10.0D, 30.0D, 12.0D, "W3b", null);
        privateMixed.addTextFieldWithId(3, 50.0D, 10.0D, 30.0D, 12.0D, "edit", 16, null);
        WorldRoot privateRoot = privateMixed.addWorldRootWithId(4, 0.0D, 0.0D, 0.0D, null);
        privateRoot.addBoxWithId(5, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        privateMixed.addWorldAnchorWithId(6, 1.0D, 2.0D, 3.0D, 2, null);

        Config.glassesMaxObjects = 256;
        Config.glassesMaxWorldObjects = 1;
        boolean capDecode;
        try {
            encodeDecode(mixed, 9);
            capDecode = false;
        } catch (IllegalArgumentException expected) {
            capDecode = expected.getMessage() != null && expected.getMessage()
                .contains("bad world object count");
        }
        Config.glassesMaxWorldObjects = 64;
        GameTestChecks.check(
            "glasses w4b coverage mixed 2D widget and world v4 snapshot round-trips with cap rejection",
            mixedOk && capDecode);

        FakePlayer player = FakePlayerFactory.getMinecraft(serverWorld());
        try (GlassesNetworkProbe probe = new GlassesNetworkProbe()) {
            Config.glassesSnapshotChunkBytes = 64;
            Config.glassesMaxSnapshotChunks = 64;
            GlassesNetwork.sendTypedSnapshot(player, 4213L, GlassesSurfaceType.GLOBAL, 9, mixed);
            List<GlassesTypedSnapshot> snapshots = probe.typedSnapshots(player, 4213L);
            boolean chunked = probe.messagesTo(player)
                .size() > 1 && snapshots.size() == 1
                && snapshots.get(0).revision == 9
                && snapshots.get(0).surfaceType == GlassesSurfaceType.GLOBAL
                && snapshots.get(0).objects.size() == 3
                && snapshots.get(0).worldObjects.size() == 3
                && worldEntry(snapshots.get(0), 4) != null
                && objectEntry(snapshots.get(0), 2) != null;
            probe.clear();
            GlassesNetwork.sendTypedSnapshot(player, 4213L, GlassesSurfaceType.PRIVATE, 10, privateMixed);
            List<GlassesTypedSnapshot> privateSnapshots = probe.typedSnapshots(player, 4213L);
            boolean privateType = privateSnapshots.size() == 1
                && privateSnapshots.get(0).surfaceType == GlassesSurfaceType.PRIVATE
                && privateSnapshots.get(0).revision == 10;
            probe.clear();
            GlassesNetwork.sendSnapshot(player, 4210L, 11, v2Surface);
            List<GlassesSnapshot> textSnapshots = probe.textSnapshots(player, 4210L);
            boolean textWire = !probe.messagesTo(player)
                .isEmpty() && textSnapshots.size() == 1
                && textSnapshots.get(0).texts.size() == 1
                && "plain".equals(textSnapshots.get(0).texts.get(0).text);
            probe.clear();
            Config.glassesMaxSnapshotChunks = 1;
            GlassesNetwork.sendTypedSnapshot(player, 4213L, GlassesSurfaceType.GLOBAL, 12, mixed);
            boolean overflowClear = probe.typedSnapshots(player, 4213L)
                .isEmpty()
                && !probe.clearsTo(player, 4213L)
                    .isEmpty();
            Config.glassesSnapshotChunkBytes = 24576;
            Config.glassesMaxSnapshotChunks = 64;
            GameTestChecks.check(
                "glasses w4b coverage network sync chunks typed v4 and W0 text snapshots and clears on overflow",
                chunked && privateType && textWire && overflowClear);
        }
    }

    private static void exclusionChecks() throws Exception {
        Config.glassesWorldEnabled = true;
        Config.glassesWidgetsEnabled = true;
        GlassesSurface surface = new GlassesSurface(4220L);
        surface.addButtonWithId(1, 20.0D, 15.0D, 40.0D, 12.0D, "Hit", null);
        surface.addTextWithId(2, 0.0D, 0.0D, "text", null);
        WorldRoot root = surface.addWorldRootWithId(3, 20.0D, 15.0D, 0.0D, null);
        root.addBoxWithId(4, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
        surface.addWorldAnchorWithId(5, 20.0D, 15.0D, 0.0D, 0, null);
        boolean hitExclusion = surface.findHit(30.0F, 20.0F) != null && surface.findHit(30.0F, 20.0F)
            .getId() == 1
            && surface.findHit(300.0F, 200.0F) == null
            && surface.orderedObjects()
                .size() == 2
            && surface.snapshotTexts()
                .size() == 1
            && surface.getById(3) == null
            && surface.getById(4) == null
            && surface.getById(5) == null
            && surface.getWorldById(1) == null
            && surface.getWorldById(2) == null;
        GameTestChecks
            .check("glasses w4b coverage world objects stay out of 2D hit draw-order and text views", hitExclusion);

        int computerId = 4221;
        long terminal = 0x4B0C0201L;
        FakePlayer wearer = fakePlayer(serverWorld(), "W4bCovExclude");
        ItemStack glasses = glassesStack(terminal, computerId);
        wearer.inventory.armorInventory[3] = glasses;
        setOnline(wearer);
        ComputerGlassesHost host = new ComputerGlassesHost(computerId);
        RecordingComputer computer = new RecordingComputer(computerId);
        try {
            host.activate();
            GlassesServerEvents.drainTasksForTest();
            host.addComputer(computer);
            GlassesSurface global = host.getGlobalSurface();
            global.addButtonWithId(10, 20.0D, 15.0D, 40.0D, 12.0D, "Click", null);
            WorldRoot worldRoot = global.addWorldRootWithId(11, 20.0D, 15.0D, 0.0D, null);
            worldRoot.addBoxWithId(12, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null);
            global.addWorldAnchorWithId(13, 300.0D, 300.0D, 0.0D, 0, null);

            GlassesCaptureEvents.enqueue(
                wearer,
                new GlassesCaptureMessage(terminal, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
            GlassesCaptureEvents.drainForTest();
            computer.clear();
            GlassesWidgetEvents.enqueue(
                wearer,
                new GlassesWidgetInputMessage(
                    terminal,
                    GlassesWidgetInputMessage.CLICK,
                    GlassesSurfaceType.GLOBAL,
                    0,
                    300,
                    300,
                    1,
                    ""));
            GlassesWidgetEvents.enqueue(
                wearer,
                new GlassesWidgetInputMessage(
                    terminal,
                    GlassesWidgetInputMessage.FOCUS,
                    GlassesSurfaceType.GLOBAL,
                    11,
                    0,
                    0,
                    0,
                    ""));
            GlassesWidgetEvents.enqueue(
                wearer,
                new GlassesWidgetInputMessage(
                    terminal,
                    GlassesWidgetInputMessage.FOCUS,
                    GlassesSurfaceType.GLOBAL,
                    12,
                    0,
                    0,
                    0,
                    ""));
            GlassesCaptureEvents.drainForTest();
            boolean noWorldWidget = !computer.hasEvent("glasses_widget_click")
                && !computer.hasEvent("glasses_widget_focus")
                && host.getWidgetFocus(wearer) == null;

            computer.clear();
            GlassesWidgetEvents.enqueue(
                wearer,
                new GlassesWidgetInputMessage(
                    terminal,
                    GlassesWidgetInputMessage.CLICK,
                    GlassesSurfaceType.GLOBAL,
                    0,
                    25,
                    20,
                    1,
                    ""));
            GlassesCaptureEvents.drainForTest();
            GlassesWidgetEvents.enqueue(
                wearer,
                new GlassesWidgetInputMessage(
                    terminal,
                    GlassesWidgetInputMessage.FOCUS,
                    GlassesSurfaceType.GLOBAL,
                    11,
                    0,
                    0,
                    0,
                    ""));
            GlassesCaptureEvents.drainForTest();
            boolean clickHits2d = computer.hasEvent("glasses_widget_click")
                && computer.eventArgMatches("glasses_widget_click", 3, 10)
                && !computer.eventArgMatches("glasses_widget_click", 3, 11)
                && host.getWidgetFocus(wearer) == null;

            computer.clear();
            GlassesCaptureEvents.enqueue(
                wearer,
                new GlassesCaptureMessage(terminal, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 300, 300, 0, 1));
            GlassesCaptureEvents.drainForTest();
            boolean rawMouse = computer.hasEvent("glasses_mouse_down")
                && !computer.hasEvent("glasses_component_mouse_down");
            GlassesCaptureEvents.enqueue(
                wearer,
                new GlassesCaptureMessage(terminal, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 25, 20, 0, 1));
            GlassesCaptureEvents.drainForTest();
            boolean component2d = computer.hasEvent("glasses_component_mouse_down")
                && computer.eventArgMatches("glasses_component_mouse_down", 3, 10)
                && !computer.eventArgMatches("glasses_component_mouse_down", 3, 11);
            GlassesCaptureEvents.enqueue(
                wearer,
                new GlassesCaptureMessage(terminal, GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0));
            GlassesCaptureEvents.drainForTest();
            GameTestChecks.check(
                "glasses w4b coverage world objects are excluded from widget input focus and component events",
                noWorldWidget && clickHits2d && rawMouse && component2d);
        } finally {
            host.deactivate();
            GlassesServerEvents.drainTasksForTest();
            GlassesWearers.reset();
        }
    }

    private static void reattachAndLifecycleChecks(WorldServer world) throws Exception {
        Config.glassesWorldEnabled = true;
        Config.glassesWidgetsEnabled = true;
        int computerId = 4231;
        FakePlayer wearer = fakePlayer(world, "W4bCovFixedWearer");
        GlassesNetworkProbe.ensureSendable(wearer);
        ItemStack glasses = glassesStack(TERM_FIXED, computerId);
        wearer.inventory.armorInventory[3] = glasses;
        setOnline(wearer);
        ComputerGlassesHost host = new ComputerGlassesHost(computerId);
        try {
            host.activate();
            GlassesServerEvents.drainTasksForTest();
            GlassesSurface global = host.getGlobalSurface();
            GlassesSurface privateSurface = host.getPrivateSurface(wearer);
            int buttonId = global.addButtonWithId(100, 10.0D, 10.0D, 30.0D, 12.0D, "Keep", null)
                .getId();
            int fieldId = global.addTextFieldWithId(101, 60.0D, 10.0D, 30.0D, 12.0D, "edit", 16, null)
                .getId();
            WorldRoot root = global.addWorldRootWithId(102, 0.0D, 0.0D, 0.0D, 0x112233);
            int boxId = root.addBoxWithId(103, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null)
                .getId();
            int anchorId = global.addWorldAnchorWithId(104, 10.0D, 20.0D, 30.0D, 1, 0x445566)
                .getId();
            int privateAnchorId = privateSurface.addWorldAnchorWithId(105, 5.0D, 6.0D, 7.0D, 2, null)
                .getId();
            int privateButtonId = privateSurface.addButtonWithId(106, 0.0D, 0.0D, 20.0D, 10.0D, "P", null)
                .getId();

            try (GlassesNetworkProbe probe = new GlassesNetworkProbe()) {
                wearer.inventory.mainInventory[0] = glasses;
                wearer.inventory.armorInventory[3] = null;
                host.refresh();
                boolean absentPreserved = host.isSessionActive() && host.getTerminalId() == TERM_FIXED
                    && GlassesHostRegistry.get(TERM_FIXED) == null
                    && ComputerGlassesHosts.get(computerId) == host
                    && host.getUsers()
                        .isEmpty()
                    && !host.acceptsUser(wearer)
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(wearer) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getById(fieldId) != null
                    && global.getWorldById(root.getId()) == root
                    && global.getWorldById(boxId) != null
                    && global.getWorldById(anchorId) != null
                    && privateSurface.getById(privateButtonId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null;
                GameTestChecks.check(
                    "glasses w4b coverage fixed host keeps session surfaces and W3b/W4b objects while registry is absent",
                    absentPreserved);

                wearer.inventory.mainInventory[0] = null;
                wearer.inventory.armorInventory[3] = glasses;
                probe.clear();
                host.refresh();
                host.sync();
                List<GlassesTypedSnapshot> snapshots = probe.typedSnapshots(wearer, TERM_FIXED);
                boolean globalWorld = false;
                boolean privateWorld = false;
                boolean globalWidget = false;
                boolean privateWidget = false;
                for (GlassesTypedSnapshot snapshot : snapshots) {
                    if (snapshot.surfaceType == GlassesSurfaceType.GLOBAL) {
                        globalWorld |= worldEntry(snapshot, root.getId()) != null && worldEntry(snapshot, boxId) != null
                            && worldEntry(snapshot, anchorId) != null;
                        globalWidget |= objectEntry(snapshot, buttonId) != null
                            && objectEntry(snapshot, fieldId) != null;
                    } else if (snapshot.surfaceType == GlassesSurfaceType.PRIVATE) {
                        privateWorld |= worldEntry(snapshot, privateAnchorId) != null;
                        privateWidget |= objectEntry(snapshot, privateButtonId) != null;
                    }
                }
                boolean reattached = host.isSessionActive() && host.getTerminalId() == TERM_FIXED
                    && GlassesHostRegistry.get(TERM_FIXED) == host
                    && host.getUsers()
                        .size() == 1
                    && host.acceptsUser(wearer)
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(wearer) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getWorldById(root.getId()) == root
                    && global.getWorldById(boxId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null
                    && !snapshots.isEmpty()
                    && globalWorld
                    && globalWidget
                    && privateWorld
                    && privateWidget
                    && probe.clearsTo(wearer, TERM_FIXED)
                        .isEmpty();
                GameTestChecks.check(
                    "glasses w4b coverage fixed host reattach resends v4 snapshots with W3b and W4b objects intact",
                    reattached);

                host.addMessage("notice", 0xFFFFFF, 1.0F);
                host.setHudBackground(0x112233, 0.5F);
                host.setHudVisible(true);
                host.onUserDimensionChanged(wearer);
                boolean dimensionChange = host.isSessionActive() && GlassesHostRegistry.get(TERM_FIXED) == host
                    && host.getGlobalSurface() == global
                    && global.getById(buttonId) != null
                    && global.getWorldById(root.getId()) == root
                    && privateSurface.getWorldById(privateAnchorId) != null
                    && host.getMessages()
                        .isEmpty()
                    && !host.isHudVisible()
                    && host.getHudBackground() == 0;
                GameTestChecks.check(
                    "glasses w4b coverage host dimension change resets passive HUD but keeps world and widget surfaces",
                    dimensionChange);

                TerminalId.set(glasses, TERM_FIXED_NEXT);
                host.refresh();
                boolean terminalChange = host.isSessionActive() && host.getTerminalId() == TERM_FIXED_NEXT
                    && GlassesHostRegistry.get(TERM_FIXED) == null
                    && GlassesHostRegistry.get(TERM_FIXED_NEXT) == host
                    && host.getGlobalSurface() != global
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty()
                    && host.getPrivateSurface(wearer)
                        .getAllIds()
                        .isEmpty()
                    && host.acceptsUser(wearer);
                GameTestChecks.check(
                    "glasses w4b coverage terminal change ends the old session and starts empty world and widget state",
                    terminalChange);

                host.getGlobalSurface()
                    .addButtonWithId(200, 0.0D, 0.0D, 20.0D, 10.0D, "Close", null);
                host.getGlobalSurface()
                    .addWorldRootWithId(201, 0.0D, 0.0D, 0.0D, null);
                host.getPrivateSurface(wearer)
                    .addWorldAnchorWithId(202, 0.0D, 0.0D, 0.0D, 0, null);
                host.deactivate();
                boolean deferredShutdown = ComputerGlassesHosts.get(computerId) == host
                    && GlassesHostRegistry.get(TERM_FIXED_NEXT) == host;
                GlassesServerEvents.drainTasksForTest();
                boolean shutdown = deferredShutdown && ComputerGlassesHosts.get(computerId) == null
                    && GlassesHostRegistry.get(TERM_FIXED_NEXT) == null
                    && !host.isSessionActive()
                    && host.getTerminalId() == 0L
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getPrivateSurface(wearer)
                        .getWorldObjects()
                        .isEmpty();
                GameTestChecks.check(
                    "glasses w4b coverage host shutdown clears world widgets registry and private surfaces",
                    shutdown);
            }
        } finally {
            host.deactivate();
            GlassesServerEvents.drainTasksForTest();
            GlassesWearers.reset();
            GlassesNetworkProbe.detach(wearer);
            wearer.inventory.armorInventory[3] = null;
        }

        // Debug host chunk unload/validate/invalidate keeps its terminal and surface model lifecycle explicit.
        TileGlassesDebugHost debug = new TileGlassesDebugHost();
        try {
            debug.validate();
            long debugTerminal = debug.getTerminalId();
            debug.getGlobalSurface()
                .addButtonWithId(300, 0.0D, 0.0D, 20.0D, 10.0D, "D", null);
            debug.getGlobalSurface()
                .addWorldRootWithId(301, 0.0D, 0.0D, 0.0D, null);
            debug.addMessage("debug-message", 0xFFFFFF, 1.0F);
            debug.setHudVisible(true);
            debug.onChunkUnload();
            boolean unloaded = GlassesHostRegistry.get(debugTerminal) == null && debug.getTerminalId() == debugTerminal
                && debug.getGlobalSurface()
                    .getById(300) != null
                && debug.getGlobalSurface()
                    .getWorldById(301) != null
                && debug.getMessages()
                    .isEmpty()
                && !debug.isHudVisible();
            debug.validate();
            boolean revalidated = GlassesHostRegistry.get(debugTerminal) == debug && debug.getGlobalSurface()
                .getWorldById(301) != null;
            debug.invalidate();
            boolean invalidated = GlassesHostRegistry.get(debugTerminal) == null && debug.getGlobalSurface()
                .getWorldById(301) != null;
            GameTestChecks.check(
                "glasses w4b coverage debug host chunk unload and invalidate unregister while preserving world model",
                unloaded && revalidated && invalidated);
        } finally {
            GlassesHostRegistry.unregister(debug);
        }
    }

    private static boolean expectsLua(String name, LuaAction action, String fragment) {
        try {
            action.run();
            return false;
        } catch (LuaException e) {
            return e.getMessage() != null && e.getMessage()
                .contains(fragment);
        } catch (Exception e) {
            return e.getMessage() != null && e.getMessage()
                .contains(fragment);
        }
    }

    private static String longText(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append('x');
        }
        return builder.toString();
    }

    private static WorldServer serverWorld() {
        return MinecraftServer.getServer()
            .worldServerForDimension(0);
    }

    private static FakePlayer fakePlayer(WorldServer world, String name) {
        return FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), name));
    }

    private static ItemStack glassesStack(long terminalId, int computerId) {
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, terminalId);
        ComputerBinding.bind(stack, computerId);
        ((ItemGlasses) stack.getItem()).setTerminalId(stack, terminalId);
        return stack;
    }

    private static void setOnline(EntityPlayerMP... players) {
        final List<EntityPlayerMP> online = Arrays.asList(players);
        GlassesWearers.setSource(new GlassesWearers.Source() {

            @Override
            public List<EntityPlayerMP> online() {
                return online;
            }
        });
    }

    private static int snapshotVersion(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
            return buffer.getUnsignedShort(4);
        } finally {
            buffer.release();
        }
    }

    private static GlassesTypedSnapshot encodeDecode(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
            return GlassesTypedSnapshotCodec.decode(buffer);
        } finally {
            buffer.release();
        }
    }

    private static GlassesWorldEntry worldEntry(GlassesTypedSnapshot snapshot, int id) {
        for (GlassesWorldEntry entry : snapshot.worldObjects) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static GlassesObjectEntry objectEntry(GlassesTypedSnapshot snapshot, int id) {
        for (GlassesObjectEntry entry : snapshot.objects) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static final class ConfigSnapshot {

        private final boolean worldEnabled = Config.glassesWorldEnabled;
        private final boolean widgetsEnabled = Config.glassesWidgetsEnabled;
        private final int maxObjects = Config.glassesMaxObjects;
        private final int maxWorldObjects = Config.glassesMaxWorldObjects;
        private final int maxWorldDepth = Config.glassesMaxWorldDepth;
        private final int maxChildren = Config.glassesMaxChildrenPerGroup;
        private final int maxId = Config.glassesMaxId;
        private final int maxExtent = Config.glassesMaxWorldExtent;
        private final int maxFrameSize = Config.glassesMaxWorldFrameSize;
        private final int maxInterp = Config.glassesMaxWorldInterpolationTicks;
        private final int defaultInterp = Config.glassesWorldDefaultInterpolationTicks;
        private final int maxTextLength = Config.glassesMaxTextLength;
        private final int maxTextureObjects = Config.glassesMaxTextureObjects;
        private final int maxLines = Config.glassesMaxLines;
        private final int maxGroups = Config.glassesMaxGroups;
        private final int chunkBytes = Config.glassesSnapshotChunkBytes;
        private final int maxChunks = Config.glassesMaxSnapshotChunks;

        private void restore() {
            Config.glassesWorldEnabled = worldEnabled;
            Config.glassesWidgetsEnabled = widgetsEnabled;
            Config.glassesMaxObjects = maxObjects;
            Config.glassesMaxWorldObjects = maxWorldObjects;
            Config.glassesMaxWorldDepth = maxWorldDepth;
            Config.glassesMaxChildrenPerGroup = maxChildren;
            Config.glassesMaxId = maxId;
            Config.glassesMaxWorldExtent = maxExtent;
            Config.glassesMaxWorldFrameSize = maxFrameSize;
            Config.glassesMaxWorldInterpolationTicks = maxInterp;
            Config.glassesWorldDefaultInterpolationTicks = defaultInterp;
            Config.glassesMaxTextLength = maxTextLength;
            Config.glassesMaxTextureObjects = maxTextureObjects;
            Config.glassesMaxLines = maxLines;
            Config.glassesMaxGroups = maxGroups;
            Config.glassesSnapshotChunkBytes = chunkBytes;
            Config.glassesMaxSnapshotChunks = maxChunks;
        }
    }

    private static final class RecordingComputer implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();
        private final Map<String, List<Object[]>> argsByEvent = new HashMap<>();

        private RecordingComputer(int id) {
            this.id = id;
        }

        private void clear() {
            events.clear();
            argsByEvent.clear();
        }

        private boolean hasEvent(String event) {
            return events.contains(event);
        }

        private boolean eventArgMatches(String event, int argIndex, Object expected) {
            List<Object[]> list = argsByEvent.get(event);
            if (list == null) {
                return false;
            }
            for (Object[] args : list) {
                if (args.length > argIndex && expected.equals(args[argIndex])) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public String mount(String name, IMount mount) {
            return name;
        }

        @Override
        public String mount(String name, IMount mount, String location) {
            return location;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount) {
            return name;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount, String location) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return id;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            events.add(event);
            argsByEvent.computeIfAbsent(event, key -> new ArrayList<>())
                .add(args == null ? new Object[0] : args.clone());
        }

        @Override
        public String getAttachmentName() {
            return "w4b-coverage";
        }
    }
}
