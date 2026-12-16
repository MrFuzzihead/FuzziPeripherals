package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.client.glasses.ClientGlassesWorldState;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldBox;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldGroup;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldRoot;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * W4b dedicated-server coverage. The synchronous pass checks the server-side model, codec v4, caps, 2D/widget/component
 * isolation, host lifecycle and client world-state clearing. The asynchronous pass runs a real ComputerCraft computer
 * through the per-computer {@code glasses} API and exercises gate-off rejection, all world object types, WithId
 * updates, validation errors, caps, remove/cascade, snapshots and shutdown cleanup.
 */
final class GlassesWorldChecks {

    private static final int SYNC_X = 94;
    private static final int ASYNC_X = 92;
    private static final int Y = 120;
    private static final int Z = 22;
    private static final int SETTLE_TICKS = 8;
    private static final int EVENT_TIMEOUT_TICKS = 260;
    private static final String ASYNC_RESULT_FILE = "/w4b_world_result";
    private static final String TEXTURE = "fuzziperipherals:textures/gui/w3a_test.png";

    private GlassesWorldChecks() {}

    private interface LuaAction {

        void run() throws Exception;
    }

    /** Synchronous dedicated-server checks included in the main game check pass. */
    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glassesDebugHost == null
            || ContentRegistry.glasses == null
            || !(world instanceof WorldServer)) {
            return;
        }
        WorldServer serverWorld = (WorldServer) world;
        boolean oldWorldEnabled = Config.glassesWorldEnabled;
        boolean oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        int oldMaxObjects = Config.glassesMaxObjects;
        int oldMaxWorldObjects = Config.glassesMaxWorldObjects;
        int oldMaxWorldDepth = Config.glassesMaxWorldDepth;
        int oldMaxChildren = Config.glassesMaxChildrenPerGroup;
        int oldMaxId = Config.glassesMaxId;
        int oldMaxExtent = Config.glassesMaxWorldExtent;
        int oldMaxFrameSize = Config.glassesMaxWorldFrameSize;
        int oldMaxInterp = Config.glassesMaxWorldInterpolationTicks;
        int oldDefaultInterp = Config.glassesWorldDefaultInterpolationTicks;
        int oldMaxTextLength = Config.glassesMaxTextLength;
        TileGlassesDebugHost host = null;
        FakePlayer wearer = null;
        try {
            gateChecks();
            capsIdsAndCascadeChecks();

            Config.glassesWorldEnabled = true;
            Config.glassesWidgetsEnabled = true;
            Config.glassesMaxObjects = oldMaxObjects;
            Config.glassesMaxWorldObjects = oldMaxWorldObjects;
            Config.glassesMaxWorldDepth = oldMaxWorldDepth;
            Config.glassesMaxChildrenPerGroup = oldMaxChildren;
            Config.glassesMaxId = oldMaxId;
            Config.glassesMaxWorldExtent = oldMaxExtent;
            Config.glassesMaxWorldFrameSize = oldMaxFrameSize;
            Config.glassesMaxWorldInterpolationTicks = oldMaxInterp;
            Config.glassesWorldDefaultInterpolationTicks = oldDefaultInterp;
            Config.glassesMaxTextLength = oldMaxTextLength;

            GlassesCaptureEvents.drainForTest();
            serverWorld.getChunkFromBlockCoords(SYNC_X, Z);
            serverWorld.setBlock(SYNC_X, Y - 1, Z, Blocks.stone);
            serverWorld.setBlockToAir(SYNC_X, Y, Z);
            serverWorld.setBlock(SYNC_X, Y, Z, ContentRegistry.glassesDebugHost, 0, 3);
            TileEntity tile = serverWorld.getTileEntity(SYNC_X, Y, Z);
            if (!(tile instanceof TileGlassesDebugHost)) {
                GameTestChecks.check("glasses w4b sync debug host tile exists", false);
                return;
            }
            host = (TileGlassesDebugHost) tile;
            long terminalId = host.getOrCreateTerminalId();
            if (GlassesHostRegistry.get(terminalId) != host) {
                host.validate();
            }
            wearer = FakePlayerFactory.get(serverWorld, new GameProfile(UUID.randomUUID(), "W4bSyncWearer"));
            ItemStack glasses = new ItemStack(ContentRegistry.glasses);
            TerminalId.set(glasses, terminalId);
            wearer.inventory.armorInventory[3] = glasses;

            IPeripheral peripheral = IntegrationTestSupport.resolve(serverWorld, SYNC_X, Y, Z);
            ILuaObject globalLua = luaObject(IntegrationTestSupport.call(peripheral, "getGlobalSurface"));
            GameTestChecks
                .check("glasses w4b sync debug host exposes global surface", peripheral != null && globalLua != null);
            if (globalLua != null) {
                hostCoverage(serverWorld, host, wearer, peripheral, globalLua, terminalId);
            }
        } catch (Throwable t) {
            GameTestChecks.check("glasses w4b sync checks completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w4b sync exception: " + t);
            t.printStackTrace();
        } finally {
            GlassesWearers.reset();
            if (host != null) {
                if (GlassesHostRegistry.get(host.getTerminalId()) == host) {
                    host.invalidate();
                }
                host = null;
            }
            serverWorld.setBlockToAir(SYNC_X, Y, Z);
            if (wearer != null) {
                wearer.inventory.armorInventory[3] = null;
            }
            ClientGlassesWorldState.resetClock();
            ClientGlassesWorldState.clearAll();
            Config.glassesWorldEnabled = oldWorldEnabled;
            Config.glassesWidgetsEnabled = oldWidgetsEnabled;
            Config.glassesMaxObjects = oldMaxObjects;
            Config.glassesMaxWorldObjects = oldMaxWorldObjects;
            Config.glassesMaxWorldDepth = oldMaxWorldDepth;
            Config.glassesMaxChildrenPerGroup = oldMaxChildren;
            Config.glassesMaxId = oldMaxId;
            Config.glassesMaxWorldExtent = oldMaxExtent;
            Config.glassesMaxWorldFrameSize = oldMaxFrameSize;
            Config.glassesMaxWorldInterpolationTicks = oldMaxInterp;
            Config.glassesWorldDefaultInterpolationTicks = oldDefaultInterp;
            Config.glassesMaxTextLength = oldMaxTextLength;
        }
    }

    private static void gateChecks() {
        Config.glassesWorldEnabled = false;
        GlassesSurface empty = new GlassesSurface(1L);
        boolean emptyRejected = expectsLua("world root", () -> empty.addWorldRoot(0, 0, 0, null), "disabled")
            && expectsLua("world root id", () -> empty.addWorldRootWithId(4, 0, 0, 0, null), "disabled")
            && expectsLua("world anchor", () -> empty.addWorldAnchor(0, 0, 0, 0, null), "disabled")
            && expectsLua("world anchor id", () -> empty.addWorldAnchorWithId(5, 0, 0, 0, 0, null), "disabled")
            && empty.getAllIds()
                .isEmpty()
            && empty.getWorldObjects()
                .isEmpty();
        GameTestChecks.check("glasses w4b gate off rejects roots and anchors without mutating surface", emptyRejected);

        Config.glassesWorldEnabled = true;
        GlassesSurface surface = new GlassesSurface(2L);
        WorldRoot root;
        try {
            root = surface.addWorldRoot(1.5D, 2.5D, 3.5D, 0x112233);
        } catch (LuaException e) {
            GameTestChecks.check("glasses w4b gate off child setup root", false);
            return;
        }
        Config.glassesWorldEnabled = false;
        boolean childrenRejected = expectsLua("child group", () -> root.addGroup(0, 0, 0), "disabled")
            && expectsLua("child group id", () -> root.addGroupWithId(8, 0, 0, 0), "disabled")
            && expectsLua("child box", () -> root.addBox(0, 0, 0, 1, 1, 1, null, null), "disabled")
            && expectsLua("child box id", () -> root.addBoxWithId(9, 0, 0, 0, 1, 1, 1, null, null), "disabled")
            && expectsLua("child line", () -> root.addLine(0, 0, 0, 1, 1, 1, null, null), "disabled")
            && expectsLua("child line id", () -> root.addLineWithId(10, 0, 0, 0, 1, 1, 1, null, null), "disabled")
            && expectsLua("child frame", () -> root.addFrame(0, 0, 0, 10, 10, null, null, null), "disabled")
            && expectsLua(
                "child frame id",
                () -> root.addFrameWithId(11, 0, 0, 0, 10, 10, null, null, null),
                "disabled")
            && surface.getAllIds()
                .equals(Collections.singletonList(root.getId()))
            && surface.getWorldById(root.getId()) == root
            && root.getChildren()
                .isEmpty()
            && Math.abs(root.getX() - 1.5D) < 0.000001D;
        GameTestChecks.check(
            "glasses w4b gate off rejects every child creation path without mutating the root",
            childrenRejected);
        Config.glassesWorldEnabled = true;
    }

    private static void capsIdsAndCascadeChecks() throws Exception {
        Config.glassesWorldEnabled = true;
        Config.glassesMaxWorldObjects = 2;
        Config.glassesMaxObjects = 256;
        Config.glassesMaxWorldDepth = 4;
        Config.glassesMaxChildrenPerGroup = 64;
        Config.glassesMaxId = 1 << 20;
        Config.glassesMaxWorldExtent = 256;
        Config.glassesMaxWorldFrameSize = 512;
        Config.glassesMaxWorldInterpolationTicks = 20;
        Config.glassesWorldDefaultInterpolationTicks = 2;
        Config.glassesMaxTextLength = 256;

        GlassesSurface surface = new GlassesSurface(3L);
        WorldRoot root = surface.addWorldRoot(0, 0, 0, null);
        WorldBox box = root.addBox(0, 0, 0, 1, 1, 1, null, null);
        boolean worldCap = expectsLua(
            "world cap",
            () -> root.addBox(0, 0, 0, 1, 1, 1, null, null),
            "world object limit")
            && surface.getAllIds()
                .size() == 2
            && surface.getWorldById(box.getId()) == box;
        GameTestChecks.check("glasses w4b world object cap rejects creation and keeps existing objects", worldCap);

        Config.glassesMaxWorldObjects = 64;
        Config.glassesMaxObjects = 2;
        GlassesSurface shared = new GlassesSurface(4L);
        BoxObject screen = shared.addBox(0, 0, 1, 1, null);
        WorldRoot sharedRoot = shared.addWorldRoot(0, 0, 0, null);
        boolean sharedCap = expectsLua(
            "shared world cap",
            () -> sharedRoot.addBox(0, 0, 0, 1, 1, 1, null, null),
            "object limit") && expectsLua("shared 2d cap", () -> shared.addBox(0, 0, 1, 1, null), "object limit")
            && shared.getById(screen.getId()) == screen
            && shared.getWorldById(sharedRoot.getId()) == sharedRoot
            && shared.getAllIds()
                .size() == 2;
        GameTestChecks.check("glasses w4b world and 2D objects share the surface object cap", sharedCap);

        Config.glassesMaxObjects = 256;
        Config.glassesMaxWorldDepth = 2;
        GlassesSurface depth = new GlassesSurface(5L);
        WorldRoot depthRoot = depth.addWorldRoot(0, 0, 0, null);
        WorldGroup first = depthRoot.addGroup(0, 0, 0);
        boolean depthCap = expectsLua("depth cap", () -> first.addGroup(0, 0, 0), "nesting exceeds 2 levels")
            && expectsLua(
                "depth child cap",
                () -> first.addBox(0, 0, 0, 1, 1, 1, null, null),
                "nesting exceeds 2 levels")
            && depth.getWorldById(depthRoot.getId()) == depthRoot
            && depth.getWorldById(first.getId()) == first;
        GameTestChecks.check("glasses w4b world depth cap rejects deeper groups and drawables", depthCap);

        Config.glassesMaxWorldDepth = 4;
        Config.glassesMaxChildrenPerGroup = 1;
        GlassesSurface children = new GlassesSurface(6L);
        WorldRoot childRoot = children.addWorldRoot(0, 0, 0, null);
        childRoot.addBox(0, 0, 0, 1, 1, 1, null, null);
        boolean childCap = expectsLua("child cap", () -> childRoot.addLine(0, 0, 0, 1, 1, 1, null, null), "child limit")
            && childRoot.getChildren()
                .size() == 1;
        GameTestChecks.check("glasses w4b world child cap rejects a second direct child", childCap);

        Config.glassesMaxChildrenPerGroup = 64;
        GlassesSurface ids = new GlassesSurface(7L);
        BoxObject twoD = ids.addBoxWithId(700, 0, 0, 1, 1, null);
        WorldRoot worldRoot = ids.addWorldRootWithId(701, 0, 0, 0, null);
        WorldGroup group = worldRoot.addGroupWithId(702, 0, 0, 0);
        WorldBox child = group.addBoxWithId(703, 0, 0, 0, 1, 1, 1, null, null);
        WorldRoot auto = ids.addWorldRoot(0, 0, 0, null);
        boolean idsShared = twoD.getId() == 700 && worldRoot.getId() == 701
            && group.getId() == 702
            && child.getId() == 703
            && auto.getId() == 704
            && expectsLua("2d->world id", () -> ids.addWorldRootWithId(700, 0, 0, 0, null), "different object type")
            && expectsLua("world->2d id", () -> ids.addBoxWithId(701, 0, 0, 1, 1, null), "different object type")
            && expectsLua("zero id", () -> ids.addWorldRootWithId(0, 0, 0, 0, null), "positive")
            && expectsLua("negative id", () -> ids.addWorldRootWithId(-1, 0, 0, 0, null), "positive")
            && expectsLua(
                "too large id",
                () -> ids.addWorldRootWithId(Config.glassesMaxId + 1, 0, 0, 0, null),
                "must not exceed")
            && ids.getAllIds()
                .size() == 5;
        GameTestChecks.check("glasses w4b IDs share one namespace and type mismatches do not mutate", idsShared);

        boolean removed = ids.remove(group.getId());
        boolean removedAgain = ids.remove(group.getId());
        boolean cascade = removed && !removedAgain
            && ids.getWorldById(group.getId()) == null
            && ids.getWorldById(child.getId()) == null
            && ids.getWorldById(worldRoot.getId()) == worldRoot
            && ids.getById(twoD.getId()) == twoD;
        WorldGroup cascadeGroup = worldRoot.addGroup(0, 0, 0);
        WorldBox cascadeBox = cascadeGroup.addBox(0, 0, 0, 1, 1, 1, null, null);
        boolean clearElement = ids.clearElement(cascadeGroup.getId()) && !ids.clearElement(cascadeGroup.getId())
            && ids.getWorldById(cascadeBox.getId()) == null;
        ids.clear();
        boolean clearAll = ids.getAllIds()
            .isEmpty()
            && ids.getWorldObjects()
                .isEmpty()
            && ids.getObjects()
                .isEmpty();
        GameTestChecks.check(
            "glasses w4b remove clearElement and clear cascade world state",
            cascade && clearElement && clearAll);
    }

    private static void hostCoverage(WorldServer serverWorld, TileGlassesDebugHost host, FakePlayer wearer,
        IPeripheral peripheral, ILuaObject globalLua, long terminalId) throws Exception {
        GlassesSurface global = host.getGlobalSurface();
        GlassesSurface privateSurface = host.getPrivateSurface(wearer);

        // Build through the real debug-host Lua surface wrapper, including explicit-id updates and setters.
        IntegrationTestSupport.callObject(globalLua, "clear");
        ILuaObject rootLua = luaObject(
            IntegrationTestSupport.callObject(globalLua, "addWorldRootWithId", 500, 0.5D, 1.5D, 2.5D, 0x112233));
        ILuaObject rootUpdated = luaObject(
            IntegrationTestSupport.callObject(globalLua, "addWorldRootWithId", 500, 0.25D, 0.5D, 0.75D, 0x445566));
        ILuaObject anchorLua = luaObject(
            IntegrationTestSupport
                .callObject(globalLua, "addWorldAnchorWithId", 501, 100.25D, -20.5D, 30.75D, 2, 0x445566));
        ILuaObject anchorUpdated = luaObject(
            IntegrationTestSupport
                .callObject(globalLua, "addWorldAnchorWithId", 501, 101.5D, -21.5D, 31.5D, 1, 0x445566));
        GameTestChecks.check(
            "glasses w4b Lua creates and updates roots and absolute anchors in place",
            rootLua != null && rootUpdated != null
                && anchorLua != null
                && anchorUpdated != null
                && idOf(rootUpdated) == 500
                && idOf(anchorUpdated) == 501);

        ILuaObject groupLua = luaObject(
            IntegrationTestSupport.callObject(rootUpdated, "addGroupWithId", 502, 1.0D, 0.5D, 0.25D));
        if (groupLua == null) {
            GameTestChecks.check("glasses w4b Lua group creation", false);
            return;
        }
        IntegrationTestSupport.callObject(groupLua, "setRotation", 10.0D, 20.0D, 30.0D);
        IntegrationTestSupport.callObject(groupLua, "setScale", 1.25D);

        ILuaObject boxLua = luaObject(
            IntegrationTestSupport
                .callObject(groupLua, "addBoxWithId", 503, 0.5D, 0.5D, 0.5D, 2.0D, 1.5D, 1.0D, 0x336699, 0.75D));
        ILuaObject boxUpdated = luaObject(
            IntegrationTestSupport
                .callObject(groupLua, "addBoxWithId", 503, 0.75D, 0.75D, 0.75D, 3.0D, 2.0D, 1.5D, 0x336699, 0.5D));
        if (boxUpdated != null) {
            IntegrationTestSupport.callObject(boxUpdated, "setAnchor", 1, 1, 1);
            IntegrationTestSupport.callObject(boxUpdated, "setRotation", 5.0D, 10.0D, 15.0D);
            IntegrationTestSupport.callObject(boxUpdated, "setScale", 1.5D);
            IntegrationTestSupport.callObject(boxUpdated, "setZ", 2.0D);
            IntegrationTestSupport.callObject(boxUpdated, "setDepthTest", false);
            IntegrationTestSupport.callObject(boxUpdated, "setInterpolation", 5);
        }

        ILuaObject lineLua = luaObject(
            IntegrationTestSupport
                .callObject(groupLua, "addLineWithId", 504, 0.0D, 0.0D, 0.0D, 2.0D, 3.0D, 4.0D, 0xAABBCC, 0.25D));
        if (lineLua != null) {
            IntegrationTestSupport.callObject(lineLua, "setStart", 0.25D, 0.5D, 0.75D);
            IntegrationTestSupport.callObject(lineLua, "setEnd", 1.5D, 2.5D, 3.5D);
            IntegrationTestSupport.callObject(lineLua, "setAnchor", 0, 2, 0);
            IntegrationTestSupport.callObject(lineLua, "setRotation", 0.0D, 45.0D, 0.0D);
            IntegrationTestSupport.callObject(lineLua, "setScale", 2.0D);
            IntegrationTestSupport.callObject(lineLua, "setThickness", 0.5D);
            IntegrationTestSupport.callObject(lineLua, "setZ", -1.0D);
        }

        ILuaObject frameLua = luaObject(
            IntegrationTestSupport
                .callObject(groupLua, "addFrameWithId", 505, 0.0D, 1.0D, 0.0D, 160.0D, 90.0D, 0.25D, 0xDDEEFF, 0.5D));
        if (frameLua != null) {
            IntegrationTestSupport.callObject(frameLua, "setTexture", TEXTURE);
            IntegrationTestSupport.callObject(frameLua, "setText", "w4b");
            IntegrationTestSupport.callObject(frameLua, "setTextColor", 0x123456);
            IntegrationTestSupport.callObject(frameLua, "setBillboardMode", 1);
            IntegrationTestSupport.callObject(frameLua, "setAnchor", 2, 1, 0);
            IntegrationTestSupport.callObject(frameLua, "setRotation", 15.0D, 25.0D, 35.0D);
            IntegrationTestSupport.callObject(frameLua, "setScale", 0.25D);
            IntegrationTestSupport.callObject(frameLua, "setZ", 4.0D);
            IntegrationTestSupport.callObject(frameLua, "setInterpolation", 7);
            IntegrationTestSupport.callObject(frameLua, "setSize", 80.0D, 45.0D);
            IntegrationTestSupport.callObject(frameLua, "setOpacity", 0.75D);
        }
        ILuaObject frameUpdated = luaObject(
            IntegrationTestSupport
                .callObject(groupLua, "addFrameWithId", 505, 0.5D, 1.5D, 0.25D, 80.0D, 45.0D, 0.25D, 0xDDEEFF, 0.75D));
        boolean frameIdentity = frameLua != null && frameUpdated != null
            && idOf(frameUpdated) == 505
            && valueEquals("w4b", IntegrationTestSupport.callObject(frameUpdated, "getText"))
            && valueEquals(TEXTURE, IntegrationTestSupport.callObject(frameUpdated, "getTextureId"))
            && valueEquals(80, IntegrationTestSupport.callObject(frameUpdated, "getWidth"));

        ILuaObject buttonLua = luaObject(
            IntegrationTestSupport
                .callObject(globalLua, "addButtonWithId", 506, 10.0D, 10.0D, 40.0D, 12.0D, "W4b", 0x334455));
        ILuaObject autoRootLua = luaObject(
            IntegrationTestSupport.callObject(globalLua, "addWorldRoot", 0.0D, 0.0D, 0.0D));
        Object[] autoClear = IntegrationTestSupport.callObject(globalLua, "clearElement", 507);
        boolean autoRoot = autoRootLua != null && idOf(autoRootLua) == 507
            && autoClear != null
            && Boolean.TRUE.equals(autoClear[0]);
        ILuaObject cascadeLua = luaObject(IntegrationTestSupport.callObject(groupLua, "addGroupWithId", 508, 0, 0, 0));
        ILuaObject cascadeBoxLua = cascadeLua == null ? null
            : luaObject(
                IntegrationTestSupport.callObject(cascadeLua, "addBoxWithId", 509, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));
        Object[] cascadeClear = IntegrationTestSupport.callObject(globalLua, "clearElement", 508);
        boolean cascade = cascadeLua != null && cascadeBoxLua != null
            && cascadeClear != null
            && Boolean.TRUE.equals(cascadeClear[0])
            && global.getWorldById(508) == null
            && global.getWorldById(509) == null;

        boolean errors = expectsObjectLua(
            groupLua,
            "addBoxWithId",
            "Width must be finite and non-negative",
            510,
            0.0D,
            0.0D,
            0.0D,
            -1.0D,
            1.0D,
            1.0D)
            && expectsObjectLua(
                groupLua,
                "addBoxWithId",
                "Width must not exceed extent 256",
                510,
                0.0D,
                0.0D,
                0.0D,
                257.0D,
                1.0D,
                1.0D)
            && expectsObjectLua(frameUpdated, "setTexture", "namespace:textures", "http://example.com/a.png")
            && expectsObjectLua(frameUpdated, "setTexture", "..", "minecraft:textures/../a.png")
            && expectsObjectLua(frameUpdated, "setSize", "Frame size must not exceed 512 pixels", 513.0D, 10.0D)
            && expectsObjectLua(frameUpdated, "setBillboardMode", "Billboard mode must be 0 or 1", 2)
            && expectsObjectLua(
                frameUpdated,
                "setText",
                "Text is longer than 256 characters",
                longText(Config.glassesMaxTextLength + 1))
            && expectsObjectLua(rootUpdated, "setAnchor", "Horizontal anchor must be between 0 and 2", 3, 0, 0)
            && expectsObjectLua(rootUpdated, "setOpacity", "Opacity must be between 0 and 1", 1.5D)
            && expectsObjectLua(rootUpdated, "setInterpolation", "Interpolation must be between 0 and 20 ticks", 21)
            && expectsObjectLua(rootUpdated, "setScale", "Scale must be finite and positive", 0.0D)
            && expectsObjectLua(rootUpdated, "setZ", "Order must be finite", Double.NaN)
            && expectsObjectLua(
                globalLua,
                "addWorldRootWithId",
                "Object id 501 is already used by a different object type",
                501,
                0.0D,
                0.0D,
                0.0D)
            && expectsObjectLua(globalLua, "addWorldRootWithId", "positive", 0, 0.0D, 0.0D, 0.0D)
            && expectsObjectLua(globalLua, "addBoxWithId", "different object type", 500, 0.0D, 0.0D, 1.0D, 1.0D);
        boolean fields = false;
        if (frameUpdated != null && groupLua != null && boxUpdated != null && lineLua != null) {
            fields = valueEquals("w4b", IntegrationTestSupport.callObject(frameUpdated, "getText"))
                && valueEquals(TEXTURE, IntegrationTestSupport.callObject(frameUpdated, "getTextureId"))
                && valueEquals(80, IntegrationTestSupport.callObject(frameUpdated, "getWidth"))
                && valueEquals(45, IntegrationTestSupport.callObject(frameUpdated, "getHeight"))
                && valueEquals(0.25D, IntegrationTestSupport.callObject(frameUpdated, "getScale"))
                && valueEquals(1, IntegrationTestSupport.callObject(frameUpdated, "getBillboardMode"))
                && valueEquals(15, IntegrationTestSupport.callObject(frameUpdated, "getYaw"))
                && valueEquals(2, IntegrationTestSupport.callObject(frameUpdated, "getAnchorX"))
                && valueEquals(3, IntegrationTestSupport.callObject(boxUpdated, "getWidth"))
                && valueEquals(1, IntegrationTestSupport.callObject(boxUpdated, "getAnchorY"))
                && valueEquals(false, IntegrationTestSupport.callObject(boxUpdated, "getDepthTested"))
                && valueEquals(5, IntegrationTestSupport.callObject(boxUpdated, "getInterpolationTicks"))
                && valueEquals(0.5D, IntegrationTestSupport.callObject(lineLua, "getThickness"))
                && valueEquals(1.5D, IntegrationTestSupport.callObject(lineLua, "getX2"));
        }
        GameTestChecks.check(
            "glasses w4b Lua creates updates group box line frame and widget",
            rootLua != null && rootUpdated != null
                && anchorLua != null
                && anchorUpdated != null
                && groupLua != null
                && boxLua != null
                && boxUpdated != null
                && lineLua != null
                && frameLua != null
                && frameIdentity
                && buttonLua != null
                && global.getAllIds()
                    .size() == 7);
        GameTestChecks.check("glasses w4b Lua automatic ids and clearElement cascade world state", autoRoot && cascade);
        GameTestChecks.check("glasses w4b Lua validation errors reject without mutating", errors);
        GameTestChecks.check("glasses w4b Lua world object setters expose expected values", fields);

        // Private surface with the same root id as global to prove namespace isolation.
        privateSurface.clear();
        privateSurface.addWorldRootWithId(500, -9.0D, -8.0D, -7.0D, 0x010203);
        privateSurface.addWorldAnchorWithId(601, -10.0D, 70.0D, 20.0D, 2, 0x445566);

        // Validation errors must leave the surface unchanged.
        GameTestChecks.check(
            "glasses w4b validation failures never mutate ids or frame fields",
            global.getWorldById(501) != null && global.getWorldById(503) != null
                && global.getWorldById(505) != null
                && global.getWorldById(510) == null
                && privateSurface.getWorldById(500) != null
                && privateSurface.getWorldById(601) != null);

        GlassesTypedSnapshot globalSnapshot = encodeDecode(global, 11);
        GlassesTypedSnapshot privateSnapshot = encodeDecode(privateSurface, 3);
        int globalVersion = snapshotVersion(global);
        int privateVersion = snapshotVersion(privateSurface);
        GlassesTypedSnapshot widgetOnly = encodeDecode(widgetOnlySurface(), 1);
        boolean widgetOnlyV3 = snapshotVersion(widgetOnlySurface()) == GlassesTypedSnapshotCodec.VERSION_3
            && widgetOnly.worldObjects.isEmpty()
            && widgetOnly.objects.size() == 1;
        GlassesTypedSnapshot plainDecoded = encodeDecode(plainSurface(), 1);
        boolean plainV2 = snapshotVersion(plainSurface()) == GlassesTypedSnapshotCodec.VERSION_2
            && plainDecoded.objects.size() == 1
            && plainDecoded.worldObjects.isEmpty();

        GlassesWorldEntry rootEntry = worldEntry(globalSnapshot, 500);
        GlassesWorldEntry anchorEntry = worldEntry(globalSnapshot, 501);
        GlassesWorldEntry groupEntry = worldEntry(globalSnapshot, 502);
        GlassesWorldEntry boxEntry = worldEntry(globalSnapshot, 503);
        GlassesWorldEntry lineEntry = worldEntry(globalSnapshot, 504);
        GlassesWorldEntry frameEntry = worldEntry(globalSnapshot, 505);
        GlassesObjectEntry buttonEntry = objectEntry(globalSnapshot, 506);
        boolean globalCodec = globalVersion == GlassesTypedSnapshotCodec.VERSION_4 && rootEntry != null
            && rootEntry.type == GlassesWorldEntry.WORLD_ROOT
            && rootEntry.parentId == 0
            && rootEntry.x == 0.25D
            && rootEntry.y == 0.5D
            && rootEntry.z == 0.75D
            && rootEntry.color == 0x445566
            && anchorEntry != null
            && anchorEntry.type == GlassesWorldEntry.WORLD_ANCHOR
            && anchorEntry.dimension == 1
            && anchorEntry.x == 101.5D
            && anchorEntry.y == -21.5D
            && anchorEntry.z == 31.5D
            && groupEntry != null
            && groupEntry.type == GlassesWorldEntry.WORLD_GROUP
            && groupEntry.parentId == 500
            && groupEntry.yaw == 10.0F
            && groupEntry.pitch == 20.0F
            && groupEntry.roll == 30.0F
            && groupEntry.scale == 1.25F
            && boxEntry != null
            && boxEntry.type == GlassesWorldEntry.WORLD_BOX
            && boxEntry.parentId == 502
            && boxEntry.x == 0.75D
            && boxEntry.width == 3.0F
            && boxEntry.height == 2.0F
            && boxEntry.depth == 1.5F
            && boxEntry.opacity == 0.5F
            && boxEntry.anchorX == 1
            && boxEntry.anchorY == 1
            && boxEntry.anchorZ == 1
            && boxEntry.yaw == 5.0F
            && boxEntry.pitch == 10.0F
            && boxEntry.roll == 15.0F
            && boxEntry.scale == 1.5F
            && boxEntry.order == 2.0F
            && !boxEntry.depthTested
            && boxEntry.interpolationTicks == 5
            && lineEntry != null
            && lineEntry.type == GlassesWorldEntry.WORLD_LINE
            && lineEntry.parentId == 502
            && lineEntry.x == 0.25D
            && lineEntry.z == 0.75D
            && lineEntry.x2 == 1.5D
            && lineEntry.y2 == 2.5D
            && lineEntry.z2 == 3.5D
            && lineEntry.thickness == 0.5F
            && lineEntry.color == 0xAABBCC
            && lineEntry.anchorY == 2
            && lineEntry.pitch == 45.0F
            && lineEntry.scale == 2.0F
            && lineEntry.order == -1.0F
            && frameEntry != null
            && frameEntry.type == GlassesWorldEntry.WORLD_FRAME
            && frameEntry.parentId == 502
            && frameEntry.x == 0.5D
            && frameEntry.y == 1.5D
            && frameEntry.z == 0.25D
            && frameEntry.width == 80.0F
            && frameEntry.height == 45.0F
            && frameEntry.scale == 0.25F
            && frameEntry.color == 0xDDEEFF
            && frameEntry.color2 == 0x123456
            && frameEntry.opacity == 0.75F
            && TEXTURE.equals(frameEntry.textureId)
            && "w4b".equals(frameEntry.text)
            && frameEntry.billboardMode == 1
            && frameEntry.anchorX == 2
            && frameEntry.anchorY == 1
            && frameEntry.yaw == 15.0F
            && frameEntry.pitch == 25.0F
            && frameEntry.roll == 35.0F
            && frameEntry.order == 4.0F
            && frameEntry.interpolationTicks == 7
            && buttonEntry != null
            && buttonEntry.type == GlassesObjectEntry.BUTTON
            && "W4b".equals(buttonEntry.text);
        GlassesWorldEntry privateRootEntry = worldEntry(privateSnapshot, 500);
        GlassesWorldEntry privateAnchorEntry = worldEntry(privateSnapshot, 601);
        boolean privateCodec = privateVersion == GlassesTypedSnapshotCodec.VERSION_4 && privateRootEntry != null
            && privateRootEntry.x == -9.0D
            && privateRootEntry.color == 0x010203
            && privateAnchorEntry != null
            && privateAnchorEntry.dimension == 2
            && worldEntry(globalSnapshot, 601) == null
            && worldEntry(privateSnapshot, 503) == null
            && objectEntry(privateSnapshot, 506) == null
            && global.getWorldById(500)
                .getX() == 0.25D
            && privateSurface.getWorldById(500)
                .getX() == -9.0D;
        GameTestChecks.check(
            "glasses w4b snapshot v4 round-trips every world type global and private with widget entries",
            globalCodec && privateCodec);
        GameTestChecks
            .check("glasses w4b widget-only v3 and plain v2 snapshot behavior is unchanged", widgetOnlyV3 && plainV2);

        // Host sync must complete and preserve global/private world state.
        boolean syncOk;
        try {
            host.sync();
            IntegrationTestSupport.call(peripheral, "sync");
            syncOk = true;
        } catch (RuntimeException e) {
            syncOk = false;
        }
        GlassesTypedSnapshot afterSyncGlobal = encodeDecode(global, 12);
        GlassesTypedSnapshot afterSyncPrivate = encodeDecode(privateSurface, 4);
        GameTestChecks.check(
            "glasses w4b host sync keeps global and private world snapshots intact",
            syncOk && worldEntry(afterSyncGlobal, 505) != null && worldEntry(afterSyncPrivate, 601) != null);

        // Client world state accepts both surfaces, isolates them, and clears on teardown/config off.
        Config.glassesWorldEnabled = true;
        ClientGlassesWorldState.clearAll();
        final long clock = 1000L;
        ClientGlassesWorldState.setClock(() -> clock);
        ClientGlassesWorldState.acceptSnapshot(globalSnapshot);
        ClientGlassesWorldState.acceptSnapshot(privateSnapshot);
        boolean clientIsolation = ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.GLOBAL)
            .containsKey(503)
            && !ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.GLOBAL)
                .containsKey(601)
            && ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.PRIVATE)
                .containsKey(601)
            && !ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.PRIVATE)
                .containsKey(503);
        ClientGlassesWorldState.clear(terminalId);
        boolean clientClear = ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.GLOBAL)
            .isEmpty()
            && ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.PRIVATE)
                .isEmpty();
        ClientGlassesWorldState.acceptSnapshot(globalSnapshot);
        Config.glassesWorldEnabled = false;
        boolean configOffClear = ClientGlassesWorldState.getInterpolated(terminalId, GlassesSurfaceType.GLOBAL)
            .isEmpty()
            && ClientGlassesWorldState.getCurrent(terminalId, GlassesSurfaceType.GLOBAL)
                .isEmpty();
        Config.glassesWorldEnabled = true;
        ClientGlassesWorldState.acceptSnapshot(globalSnapshot);
        ClientGlassesWorldState.clearAll();
        boolean clearAll = ClientGlassesWorldState.getInterpolated(terminalId, GlassesSurfaceType.GLOBAL)
            .isEmpty();
        ClientGlassesWorldState.resetClock();
        GameTestChecks.check(
            "glasses w4b client world state isolates surfaces and clears on clear/config-off/teardown",
            clientIsolation && clientClear && configOffClear && clearAll);

        // Hit-testing, component events and widget events ignore world objects.
        boolean hit2d = global.findHit(20.0F, 15.0F) != null && global.findHit(20.0F, 15.0F)
            .getId() == 506 && global.findHit(300.0F, 300.0F) == null;
        RecordingComputer recording = new RecordingComputer();
        host.addComputer(recording);
        GlassesCaptureEvents.enqueue(
            wearer,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        recording.clear();
        GlassesWidgetEvents.enqueue(
            wearer,
            new GlassesWidgetInputMessage(
                terminalId,
                GlassesWidgetInputMessage.CLICK,
                GlassesSurfaceType.GLOBAL,
                0,
                20,
                15,
                1,
                ""));
        GlassesCaptureEvents.drainForTest();
        boolean widgetClick = recording.hasEvent("glasses_widget_click")
            && recording.eventArgMatches("glasses_widget_click", 3, 506);
        recording.clear();
        GlassesCaptureEvents.enqueue(
            wearer,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 300, 300, 0, 1));
        GlassesCaptureEvents.drainForTest();
        boolean rawMouse = recording.hasEvent("glasses_mouse_down")
            && !recording.hasEvent("glasses_component_mouse_down");
        GlassesCaptureEvents.enqueue(
            wearer,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "glasses w4b world objects are excluded from 2D hit-testing component and widget events",
            hit2d && widgetClick && rawMouse);

        lifecycleChecks(serverWorld);
    }

    private static void lifecycleChecks(WorldServer world) throws Exception {
        long terminal = TerminalId.random();
        int oldComputerId = 55101;
        int newComputerId = 55102;
        FakePlayer player = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W4bLifeWearer"));
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, terminal);
        ComputerBinding.bind(stack, oldComputerId);
        ((ItemGlasses) stack.getItem()).setTerminalId(stack, terminal);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        ComputerGlassesHost oldHost = new ComputerGlassesHost(oldComputerId);
        ComputerGlassesHost newHost = new ComputerGlassesHost(newComputerId);
        try {
            oldHost.activate();
            GlassesServerEvents.drainTasksForTest();
            boolean active = GlassesHostRegistry.get(terminal) == oldHost && oldHost.isSessionActive();
            oldHost.getGlobalSurface()
                .addWorldRootWithId(1, 0, 0, 0, 0x112233)
                .addBox(0, 0, 0, 1, 1, 1, null, null);
            oldHost.getPrivateSurface(player)
                .addWorldAnchorWithId(2, 10, 20, 30, 0, 0x445566);
            oldHost.sendSnapshot(player);
            boolean snapshots = snapshotVersion(oldHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_4
                && snapshotVersion(oldHost.getPrivateSurface(player)) == GlassesTypedSnapshotCodec.VERSION_4;

            // Detach unregisters the live terminal for client clear but keeps server state for reattach.
            GlassesWearers.setSource(Collections::<EntityPlayerMP>emptyList);
            oldHost.refresh();
            boolean detached = active && GlassesHostRegistry.get(terminal) == null
                && oldHost.isSessionActive()
                && oldHost.getGlobalSurface()
                    .getWorldById(1) != null
                && oldHost.getPrivateSurface(player)
                    .getWorldById(2) != null;
            GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
            oldHost.refresh();
            boolean reattached = GlassesHostRegistry.get(terminal) == oldHost && oldHost.getGlobalSurface()
                .getWorldById(1) != null
                && snapshotVersion(oldHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_4;

            // Rebind moves the terminal; old host reset drops all world state, new host starts empty.
            ComputerBinding.bind(stack, newComputerId);
            oldHost.refresh();
            newHost.activate();
            GlassesServerEvents.drainTasksForTest();
            boolean rebound = GlassesHostRegistry.get(terminal) == newHost && newHost.isSessionActive()
                && !oldHost.isSessionActive()
                && oldHost.getGlobalSurface()
                    .getAllIds()
                    .isEmpty()
                && newHost.getGlobalSurface()
                    .getAllIds()
                    .isEmpty();
            newHost.getGlobalSurface()
                .addWorldRootWithId(3, 1, 2, 3, 0x778899)
                .addFrame(0, 0, 0, 64, 32, 0.5D, null, null);
            newHost.sendSnapshot(player);
            boolean newWorld = snapshotVersion(newHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_4
                && newHost.getGlobalSurface()
                    .getWorldById(3) != null;

            // Shutdown/deactivate clears session, registry, host map and world state.
            newHost.deactivate();
            GlassesServerEvents.drainTasksForTest();
            boolean shutdown = GlassesHostRegistry.get(terminal) == null
                && ComputerGlassesHosts.get(newComputerId) == null
                && !newHost.isSessionActive()
                && newHost.getTerminalId() == 0L
                && newHost.getGlobalSurface()
                    .getAllIds()
                    .isEmpty();
            GameTestChecks.check(
                "glasses w4b detach reattach rebind and host shutdown clear world state properly",
                active && snapshots && detached && reattached && rebound && newWorld && shutdown);
        } finally {
            oldHost.deactivate();
            newHost.deactivate();
            GlassesServerEvents.drainTasksForTest();
            GlassesWearers.reset();
            player.inventory.armorInventory[3] = null;
        }
    }

    private static GlassesSurface widgetOnlySurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(9001L);
        surface.addButtonWithId(1, 0, 0, 10, 10, "OK", null);
        return surface;
    }

    private static GlassesSurface plainSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(9002L);
        surface.addText(0, 0, "plain", null);
        return surface;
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

    private static boolean expectsObjectLua(ILuaObject object, String method, String fragment, Object... args) {
        String error = IntegrationTestSupport.callObjectError(object, method, args);
        return error != null && error.contains(fragment);
    }

    private static boolean valueEquals(Object expected, Object[] result) {
        if (result == null || result.length == 0 || result[0] == null) {
            return false;
        }
        if (expected instanceof Number && result[0] instanceof Number) {
            return Math.abs(((Number) expected).doubleValue() - ((Number) result[0]).doubleValue()) < 0.0001D;
        }
        return expected.equals(result[0]);
    }

    private static String longText(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append('x');
        }
        return builder.toString();
    }

    private static ILuaObject luaObject(Object[] result) {
        return result != null && result.length > 0 && result[0] instanceof ILuaObject ? (ILuaObject) result[0] : null;
    }

    private static Integer idOf(ILuaObject object) {
        Object[] result = IntegrationTestSupport.callObject(object, "getId");
        return IntegrationTestSupport.number(result, 0);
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

    private static final class RecordingComputer implements IComputerAccess {

        private final List<String> events = new ArrayList<>();
        private final Map<String, List<Object[]>> argsByEvent = new HashMap<>();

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
            return 94;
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

    // --- Async real ComputerCraft computer fixture ---

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static FakePlayer wearer;
    private static ItemStack glassesStack;
    private static long terminalId;
    private static int computerId = -1;
    private static int stage;
    private static int ticks;
    private static boolean oldWorldEnabled;
    private static boolean oldWidgetsEnabled;
    private static int oldMaxObjects;
    private static int oldMaxWorldObjects;
    private static int oldMaxWorldDepth;
    private static int oldMaxChildren;
    private static int oldMaxId;
    private static int oldMaxExtent;
    private static int oldMaxFrameSize;
    private static int oldMaxInterp;
    private static int oldDefaultInterp;
    private static int oldMaxTextLength;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static String reason;
    private static String result;
    private static String expectedGuid;
    private static ComputerGlassesHost activeHost;
    private static boolean gateOffObserved;
    private static boolean capWorldObserved;
    private static boolean capObjectsObserved;
    private static boolean buildObserved;
    private static boolean validationObserved;
    private static boolean removeObserved;
    private static boolean snapshotV4Observed;
    private static boolean syncObserved;
    private static boolean shutdownObserved;
    private static boolean reattachAbsentObserved;
    private static boolean reattachObserved;
    private static GlassesNetworkProbe reattachProbe;
    private static GlassesSurface reattachGlobal;
    private static GlassesSurface reattachPrivate;

    static void prepare(WorldServer serverWorld) {
        oldWorldEnabled = Config.glassesWorldEnabled;
        oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxWorldObjects = Config.glassesMaxWorldObjects;
        oldMaxWorldDepth = Config.glassesMaxWorldDepth;
        oldMaxChildren = Config.glassesMaxChildrenPerGroup;
        oldMaxId = Config.glassesMaxId;
        oldMaxExtent = Config.glassesMaxWorldExtent;
        oldMaxFrameSize = Config.glassesMaxWorldFrameSize;
        oldMaxInterp = Config.glassesMaxWorldInterpolationTicks;
        oldDefaultInterp = Config.glassesWorldDefaultInterpolationTicks;
        oldMaxTextLength = Config.glassesMaxTextLength;
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.computer == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        reattachAbsentObserved = false;
        reattachObserved = false;
        reattachProbe = null;
        reattachGlobal = null;
        reattachPrivate = null;
        computerBlock = ComputerCraft.Blocks.computer;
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
        try {
            world.getChunkFromBlockCoords(ASYNC_X, Z);
            for (int x = ASYNC_X - 1; x <= ASYNC_X + 1; x++) {
                world.setBlock(x, Y - 1, Z, Blocks.stone);
                world.setBlockToAir(x, Y, Z);
            }
            world.setBlock(ASYNC_X, Y, Z, computerBlock, 0, 3);
            TileEntity tile = world.getTileEntity(ASYNC_X, Y, Z);
            if (!(tile instanceof TileComputerBase)) {
                throw new IllegalStateException("real computer tile missing");
            }
            computer = ((TileComputerBase) tile).createServerComputer();
            if (computer == null) {
                throw new IllegalStateException("real computer was not created");
            }
            computerId = computer.getID();
            if (computerId <= 0) {
                throw new IllegalStateException("real computer has no id");
            }
            ((TileComputerBase) tile).updateInput();

            wearer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W4bWorldWearer"));
            glassesStack = new ItemStack(ContentRegistry.glasses);
            ComputerBinding.bind(glassesStack, computerId);
            terminalId = TerminalId.get(glassesStack);
            ((ItemGlasses) glassesStack.getItem()).setTerminalId(glassesStack, terminalId);
            wearer.inventory.armorInventory[3] = glassesStack;
            GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(wearer));
            expectedGuid = TerminalId.format(terminalId);
            writeStartup(computer);
            computer.turnOn();
            prepared = true;
        } catch (Throwable t) {
            fail("setup: " + t);
        }
    }

    static void tick() {
        if (done) {
            return;
        }
        if (!prepared) {
            if (!GlassesWidgetCoverageChecks.isDone()) {
                return;
            }
            prepare(
                MinecraftServer.getServer()
                    .worldServerForDimension(0));
        }
        if (!prepared || done || world == null) {
            return;
        }
        refreshResult();
        switch (stage) {
            case 0:
                if (contains("ready=1") && contains("guid=" + expectedGuid)
                    && contains("users_ready=true")
                    && contains("surfaces_ready=true")) {
                    queueCommand("probe");
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer W4b script");
                }
                break;
            case 1:
                if (contains("probe_done=1")) {
                    Config.glassesWorldEnabled = false;
                    queueCommand("gateoff");
                    stage = 2;
                    ticks = 0;
                } else {
                    timeout("waiting for the W4b probe root");
                }
                break;
            case 2:
                if (contains("gateoff_done=1")) {
                    activeHost = GlassesHostRegistry.get(terminalId) instanceof ComputerGlassesHost
                        ? (ComputerGlassesHost) GlassesHostRegistry.get(terminalId)
                        : null;
                    gateOffObserved = activeHost != null
                        && hasMarkerWith("go_root=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_rootid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_anchor=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_anchorid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_group=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_groupid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_box=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_boxid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_line=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_lineid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_frame=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_frameid=false|", "Glasses world objects are disabled")
                        && hasMarkerWith("go_private=false|", "Glasses world objects are disabled")
                        && contains("go_ids=1")
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .size() == 1
                        && activeHost.getGlobalSurface()
                            .getWorldById(99) != null
                        && activeHost.getGlobalSurface()
                            .getWorldById(99)
                            .getChildren()
                            .isEmpty()
                        && Math.abs(
                            activeHost.getGlobalSurface()
                                .getWorldById(99)
                                .getX() - 1.5D)
                            < 0.0001D;
                    Config.glassesWorldEnabled = true;
                    Config.glassesMaxWorldObjects = 2;
                    queueCommand("clear");
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for W4b config-off markers");
                }
                break;
            case 3:
                if (contains("clear_done=1")) {
                    queueCommand("capworld");
                    stage = 4;
                    ticks = 0;
                } else {
                    timeout("waiting for W4b clear");
                }
                break;
            case 4:
                if (contains("capworld_done=1")) {
                    capWorldObserved = hasMarkerWith("capw=false|", "world object limit") && contains("capw_count=2")
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .size() == 2;
                    Config.glassesMaxWorldObjects = 64;
                    Config.glassesMaxObjects = 2;
                    queueCommand("capobjs");
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for W4b world cap markers");
                }
                break;
            case 5:
                if (contains("capobjs_done=1")) {
                    capObjectsObserved = hasMarkerWith("capo_world=false|", "object limit")
                        && hasMarkerWith("capo_2d=false|", "object limit")
                        && contains("capo_count=2")
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .size() == 2;
                    Config.glassesMaxWorldObjects = 64;
                    Config.glassesMaxObjects = 256;
                    queueCommand("build");
                    stage = 6;
                    ticks = 0;
                } else {
                    timeout("waiting for W4b shared object cap markers");
                }
                break;
            case 6:
                if (contains("build=ok")) {
                    observeBuild();
                    reattachGlobal = activeHost == null ? null : activeHost.getGlobalSurface();
                    reattachPrivate = activeHost == null || wearer == null ? null
                        : activeHost.getPrivateSurface(wearer);
                    reattachProbe = new GlassesNetworkProbe();
                    if (wearer != null) {
                        GlassesNetworkProbe.ensureSendable(wearer);
                    }
                    if (wearer != null && glassesStack != null) {
                        wearer.inventory.armorInventory[3] = null;
                        wearer.inventory.mainInventory[0] = glassesStack;
                    }
                    queueCommand("detach");
                    stage = 10;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer W4b build script");
                }
                break;
            case 7:
                if (contains("remove_done=1")) {
                    removeObserved = contains("rm=true,true,true") && contains("rm_again=false")
                        && activeHost != null
                        && activeHost.getGlobalSurface()
                            .getWorldById(102) == null
                        && activeHost.getGlobalSurface()
                            .getWorldById(103) == null
                        && activeHost.getGlobalSurface()
                            .getWorldById(104) == null
                        && activeHost.getGlobalSurface()
                            .getWorldById(105) == null
                        && activeHost.getGlobalSurface()
                            .getWorldById(100) != null
                        && activeHost.getGlobalSurface()
                            .getWorldById(101) != null
                        && activeHost.getGlobalSurface()
                            .getById(106) != null;
                    queueCommand("stop");
                    stage = 8;
                    ticks = 0;
                } else {
                    timeout("waiting for W4b remove/cascade markers");
                }
                break;
            case 8:
                if (contains("done=1")) {
                    computer.shutdown();
                    stage = 9;
                    ticks = 0;
                } else {
                    timeout("waiting for the W4b stop command");
                }
                break;
            case 9:
                if (GlassesHostRegistry.get(terminalId) == null && ComputerGlassesHosts.get(computerId) == null) {
                    shutdownObserved = activeHost != null && !activeHost.isSessionActive()
                        && activeHost.getTerminalId() == 0L
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty()
                        && activeHost.getGlobalSurface()
                            .getWorldObjects()
                            .isEmpty()
                        && activeHost.getPrivateSurface(wearer)
                            .getWorldObjects()
                            .isEmpty();
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("W4b world host state survived computer shutdown");
                }
                break;
            case 10:
                if (contains("detach_done=1")) {
                    GlassesSurface global = activeHost == null ? null : activeHost.getGlobalSurface();
                    GlassesSurface priv = activeHost == null || wearer == null ? null
                        : activeHost.getPrivateSurface(wearer);
                    reattachAbsentObserved = activeHost != null && reattachGlobal == global
                        && reattachPrivate == priv
                        && activeHost.isSessionActive()
                        && activeHost.getTerminalId() == terminalId
                        && GlassesHostRegistry.get(terminalId) == null
                        && activeHost.getUsers()
                            .isEmpty()
                        && global != null
                        && global.getById(106) != null
                        && worldEntry(encodeDecode(global, 1), 100) != null
                        && worldEntry(encodeDecode(global, 1), 101) != null
                        && worldEntry(encodeDecode(global, 1), 102) != null
                        && worldEntry(encodeDecode(global, 1), 103) != null
                        && worldEntry(encodeDecode(global, 1), 104) != null
                        && worldEntry(encodeDecode(global, 1), 105) != null
                        && priv != null
                        && priv.getWorldById(201) != null;
                    if (wearer != null && glassesStack != null) {
                        wearer.inventory.mainInventory[0] = null;
                        wearer.inventory.armorInventory[3] = glassesStack;
                    }
                    if (reattachProbe != null) {
                        reattachProbe.clear();
                    }
                    queueCommand("reattach");
                    stage = 11;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer W4b detach marker");
                }
                break;
            case 11:
                if (contains("reattach_done=1")) {
                    GlassesSurface global = activeHost == null ? null : activeHost.getGlobalSurface();
                    GlassesSurface priv = activeHost == null || wearer == null ? null
                        : activeHost.getPrivateSurface(wearer);
                    boolean globalSnapshot = false;
                    boolean privateSnapshot = false;
                    if (reattachProbe != null && wearer != null) {
                        for (GlassesTypedSnapshot snapshot : reattachProbe.typedSnapshots(wearer, terminalId)) {
                            if (snapshot.surfaceType == GlassesSurfaceType.GLOBAL) {
                                globalSnapshot |= objectEntry(snapshot, 106) != null
                                    && worldEntry(snapshot, 100) != null
                                    && worldEntry(snapshot, 101) != null
                                    && worldEntry(snapshot, 102) != null
                                    && worldEntry(snapshot, 103) != null
                                    && worldEntry(snapshot, 104) != null
                                    && worldEntry(snapshot, 105) != null;
                            } else if (snapshot.surfaceType == GlassesSurfaceType.PRIVATE) {
                                privateSnapshot |= worldEntry(snapshot, 201) != null;
                            }
                        }
                    }
                    reattachObserved = reattachAbsentObserved && activeHost != null
                        && global == reattachGlobal
                        && priv == reattachPrivate
                        && activeHost.isSessionActive()
                        && activeHost.getTerminalId() == terminalId
                        && GlassesHostRegistry.get(terminalId) == activeHost
                        && activeHost.getUsers()
                            .size() == 1
                        && activeHost.acceptsUser(wearer)
                        && global != null
                        && global.getById(106) != null
                        && worldEntry(encodeDecode(global, 1), 100) != null
                        && worldEntry(encodeDecode(global, 1), 105) != null
                        && priv != null
                        && priv.getWorldById(201) != null
                        && globalSnapshot
                        && privateSnapshot
                        && contains("build=ok")
                        && contains("reattach_ok=true,true|nil|nil")
                        && contains("detach_done=1")
                        && contains("reattach_done=1");
                    if (reattachProbe != null) {
                        try {
                            reattachProbe.close();
                        } catch (RuntimeException ignored) {
                            // Best-effort probe restore on failure path.
                        }
                        reattachProbe = null;
                    }
                    if (wearer != null) {
                        GlassesNetworkProbe.detach(wearer);
                    }
                    queueCommand("remove");
                    stage = 7;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer W4b reattach marker");
                }
                break;
            default:
                break;
        }
    }

    private static void observeBuild() {
        boolean buildMarkers = contains("b_root=true") && contains("b_anchor=true")
            && contains("b_group=true")
            && contains("b_box=true")
            && contains("b_line=true")
            && contains("b_frame=true")
            && contains("b_widget=true")
            && contains("b_auto=true")
            && contains("b_cascade=true")
            && contains("b_private=true")
            && contains("build_sync=true");
        validationObserved = hasMarkerWith("err_box_neg=false|", "Width must be finite and non-negative")
            && hasMarkerWith("err_box_big=false|", "Width must not exceed extent 256")
            && hasMarkerWith("err_tex_url=false|", "namespace:textures")
            && hasMarkerWith("err_tex_dots=false|", "..")
            && hasMarkerWith("err_frame_big=false|", "Frame size must not exceed 512 pixels")
            && hasMarkerWith("err_billboard=false|", "Billboard mode must be 0 or 1")
            && hasMarkerWith("err_text_long=false|", "Text is longer than 256 characters")
            && hasMarkerWith("err_anchor=false|", "Horizontal anchor must be between 0 and 2")
            && hasMarkerWith("err_opacity=false|", "Opacity must be between 0 and 1")
            && hasMarkerWith("err_interp=false|", "Interpolation must be between 0 and 20 ticks")
            && hasMarkerWith("err_scale=false|", "Scale must be finite and positive")
            && hasMarkerWith("err_order=false|", "Order must be finite")
            && hasMarkerWith("err_type_anchor=false|", "Object id 101 is already used by a different object type")
            && hasMarkerWith("err_type_box=false|", "Object id 103 is already used by a different object type")
            && hasMarkerWith("err_id_zero=false|", "Object id must be positive")
            && hasMarkerWith("err_id_neg=false|", "Object id must be positive")
            && hasMarkerWith("err_id_big=false|", "Object id must not exceed 1048576")
            && hasMarkerWith("err_cross_type=false|", "Object id 100 is already used by a different object type")
            && contains("err_ids=7")
            && contains("err_frame_kept=true");
        boolean hostState = activeHost != null && activeHost.isSessionActive()
            && activeHost.getTerminalId() == terminalId
            && activeHost.getGlobalSurface()
                .getWorldById(100) != null
            && activeHost.getGlobalSurface()
                .getWorldById(101) != null
            && activeHost.getGlobalSurface()
                .getWorldById(102) != null
            && activeHost.getGlobalSurface()
                .getWorldById(103) != null
            && activeHost.getGlobalSurface()
                .getWorldById(104) != null
            && activeHost.getGlobalSurface()
                .getWorldById(105) != null
            && activeHost.getGlobalSurface()
                .getById(106) != null
            && activeHost.getPrivateSurface(wearer)
                .getWorldById(100) != null
            && activeHost.getPrivateSurface(wearer)
                .getWorldById(201) != null;

        GlassesTypedSnapshot globalSnapshot = activeHost == null ? null
            : encodeDecode(activeHost.getGlobalSurface(), 5);
        GlassesTypedSnapshot privateSnapshot = activeHost == null ? null
            : encodeDecode(activeHost.getPrivateSurface(wearer), 6);
        int globalVersion = activeHost == null ? 0 : snapshotVersion(activeHost.getGlobalSurface());
        int privateVersion = activeHost == null ? 0 : snapshotVersion(activeHost.getPrivateSurface(wearer));
        GlassesWorldEntry root = globalSnapshot == null ? null : worldEntry(globalSnapshot, 100);
        GlassesWorldEntry anchor = globalSnapshot == null ? null : worldEntry(globalSnapshot, 101);
        GlassesWorldEntry group = globalSnapshot == null ? null : worldEntry(globalSnapshot, 102);
        GlassesWorldEntry box = globalSnapshot == null ? null : worldEntry(globalSnapshot, 103);
        GlassesWorldEntry line = globalSnapshot == null ? null : worldEntry(globalSnapshot, 104);
        GlassesWorldEntry frame = globalSnapshot == null ? null : worldEntry(globalSnapshot, 105);
        GlassesWorldEntry privateRoot = privateSnapshot == null ? null : worldEntry(privateSnapshot, 100);
        GlassesWorldEntry privateAnchor = privateSnapshot == null ? null : worldEntry(privateSnapshot, 201);
        boolean codec = globalVersion == GlassesTypedSnapshotCodec.VERSION_4
            && privateVersion == GlassesTypedSnapshotCodec.VERSION_4
            && root != null
            && root.x == 0.25D
            && root.color == 0x445566
            && anchor != null
            && anchor.dimension == 1
            && anchor.x == 13.5D
            && group != null
            && group.parentId == 100
            && group.scale == 1.25F
            && box != null
            && box.parentId == 102
            && box.width == 3.0F
            && box.anchorX == 1
            && box.opacity == 0.5F
            && box.yaw == 5.0F
            && box.scale == 1.5F
            && box.order == 2.0F
            && !box.depthTested
            && box.interpolationTicks == 5
            && line != null
            && line.parentId == 102
            && line.x2 == 1.5D
            && line.thickness == 0.5F
            && line.anchorY == 2
            && line.scale == 2.0F
            && frame != null
            && frame.parentId == 102
            && frame.width == 80.0F
            && frame.height == 45.0F
            && frame.scale == 0.25F
            && frame.color2 == 0x123456
            && frame.opacity == 0.75F
            && TEXTURE.equals(frame.textureId)
            && "w4b".equals(frame.text)
            && frame.billboardMode == 1
            && frame.anchorX == 2
            && frame.yaw == 15.0F
            && frame.order == 4.0F
            && frame.interpolationTicks == 7
            && objectEntry(globalSnapshot, 106) != null
            && privateRoot != null
            && privateRoot.x == -0.5D
            && privateAnchor != null
            && privateAnchor.dimension == 2
            && worldEntry(globalSnapshot, 201) == null
            && worldEntry(privateSnapshot, 103) == null
            && objectEntry(privateSnapshot, 106) == null;
        syncObserved = contains("build_sync=true") && activeHost != null
            && activeHost.getGlobalSurface()
                .getWorldById(100) != null
            && activeHost.getPrivateSurface(wearer)
                .getWorldById(201) != null
            && snapshotVersion(activeHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_4;
        buildObserved = buildMarkers && hostState;
        snapshotV4Observed = codec;
    }

    static boolean isDone() {
        return done;
    }

    static void await(long timeoutMillis) {
        if (skipped) {
            return;
        }
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (!done && System.currentTimeMillis() < deadline) {
            sleep(100);
        }
        if (!prepared) {
            GameTestChecks.check("glasses w4b real computer fixture failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W4b world setup: " + reason);
            }
            return;
        }
        GameTestChecks.check("glasses w4b real computer fixture prepared", !failed);
        GameTestChecks
            .check("glasses w4b real computer rejects roots anchors and children while config is off", gateOffObserved);
        GameTestChecks.check(
            "glasses w4b real computer enforces world object and shared object caps",
            capWorldObserved && capObjectsObserved);
        GameTestChecks
            .check("glasses w4b real computer creates updates and deletes all world object types", buildObserved);
        GameTestChecks.check(
            "glasses w4b real computer reports validation and type errors without mutating state",
            validationObserved);
        GameTestChecks
            .check("glasses w4b real computer remove and clearElement cascade through world groups", removeObserved);
        GameTestChecks.check(
            "glasses w4b real computer encodes v4 snapshots with global private and widget entries",
            snapshotV4Observed);
        GameTestChecks.check("glasses w4b real computer host sync keeps world surfaces", syncObserved);
        GameTestChecks.check(
            "glasses w4b real computer reattach keeps W3b/W4b surfaces and resends snapshots without rerun",
            reattachObserved);
        GameTestChecks.check("glasses w4b real computer shutdown clears host and world state", shutdownObserved);
        boolean finished = done && !failed
            && gateOffObserved
            && capWorldObserved
            && capObjectsObserved
            && buildObserved
            && validationObserved
            && removeObserved
            && snapshotV4Observed
            && syncObserved
            && reattachObserved
            && shutdownObserved;
        GameTestChecks.check("glasses w4b real computer test completed without timeout", finished);
        if (failed || !done || !finished) {
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w4b: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " glasses w4b result: " + result);
            }
        }
    }

    private static void queueCommand(String command) {
        if (computer == null) {
            fail("computer was not created");
            return;
        }
        computer.queueEvent("w4b_cmd", new Object[] { command });
    }

    private static boolean contains(String marker) {
        refreshResult();
        return result != null && result.contains(marker);
    }

    private static boolean hasMarkerWith(String markerPrefix, String message) {
        if (result == null) {
            return false;
        }
        for (String line : result.split("\\r?\\n")) {
            if (line.startsWith(markerPrefix) && line.contains(message)) {
                return true;
            }
        }
        return false;
    }

    private static void refreshResult() {
        if (computer == null) {
            return;
        }
        try {
            dan200.computercraft.core.filesystem.FileSystem fileSystem = computer.getAPIEnvironment()
                .getFileSystem();
            if (fileSystem == null || !fileSystem.exists(ASYNC_RESULT_FILE)) {
                return;
            }
            dan200.computercraft.core.filesystem.IMountedFileNormal file = fileSystem.openForRead(ASYNC_RESULT_FILE);
            if (file == null) {
                return;
            }
            byte[] data = file.readAll();
            file.close();
            if (data != null && data.length > 0) {
                result = new String(data, StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
            // The script may be between writes; the next tick retries.
        }
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + ASYNC_RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end", "local function attempt(name, fn)",
            "  local ok, err = pcall(fn)", "  w(name .. \"=\" .. tostring(ok) .. \"|\" .. tostring(err))", "end",
            "w(\"started=1\")", "w(\"glasses=\" .. tostring(glasses ~= nil))", "local guid = \"0\"",
            "for i = 1, 100 do", "  local ok, value = pcall(function() return glasses.getGuid() end)",
            "  if ok and value ~= \"0\" then guid = value break end", "  sleep(0.05)", "end", "w(\"guid=\" .. guid)",
            "local usersReady = false", "for i = 1, 100 do",
            "  local ok, users = pcall(function() return glasses.getUsers() end)",
            "  if ok and type(users) == \"table\" and #users > 0 then usersReady = true break end", "  sleep(0.05)",
            "end", "w(\"users_ready=\" .. tostring(usersReady))",
            "local okGlobal, globalOrErr = pcall(function() return glasses.getGlobalSurface() end)",
            "local okPrivate, privateOrErr = pcall(function() return glasses.getPrivateSurface(\"W4bWorldWearer\") end)",
            "w(\"surfaces_ready=\" .. tostring(okGlobal and okPrivate))", "if not (okGlobal and okPrivate) then",
            "  w(\"surface_error=\" .. tostring(globalOrErr) .. \",\" .. tostring(privateOrErr))", "  out.close()",
            "  return", "end", "local global = globalOrErr", "local private = privateOrErr", "w(\"ready=1\")",
            "while true do", "  local t = { os.pullEvent() }", "  local e = t[1]", "  if e == \"w4b_cmd\" then",
            "    local cmd = tostring(t[2])", "    if cmd == \"probe\" then", "      global.clear()",
            "      private.clear()", "      local r = global.addWorldRootWithId(99, 0.0, 0.0, 0.0, 0x010203)",
            "      r.setPosition(1.5, 2.5, 3.5)",
            "      w(\"probe_root=\" .. tostring(r.getId()) .. \",\" .. tostring(r.getX()))",
            "      w(\"probe_done=1\")", "    elseif cmd == \"gateoff\" then",
            "      local probe = global.getWorldById(99)",
            "      attempt(\"go_root\", function() return global.addWorldRoot(0, 0, 0) end)",
            "      attempt(\"go_rootid\", function() return global.addWorldRootWithId(100, 0, 0, 0) end)",
            "      attempt(\"go_anchor\", function() return global.addWorldAnchor(0, 0, 0, 0) end)",
            "      attempt(\"go_anchorid\", function() return global.addWorldAnchorWithId(101, 0, 0, 0, 0) end)",
            "      attempt(\"go_group\", function() return probe.addGroup(0, 0, 0) end)",
            "      attempt(\"go_groupid\", function() return probe.addGroupWithId(110, 0, 0, 0) end)",
            "      attempt(\"go_box\", function() return probe.addBox(0, 0, 0, 1, 1, 1) end)",
            "      attempt(\"go_boxid\", function() return probe.addBoxWithId(111, 0, 0, 0, 1, 1, 1) end)",
            "      attempt(\"go_line\", function() return probe.addLine(0, 0, 0, 1, 1, 1) end)",
            "      attempt(\"go_lineid\", function() return probe.addLineWithId(112, 0, 0, 0, 1, 1, 1) end)",
            "      attempt(\"go_frame\", function() return probe.addFrame(0, 0, 0, 10, 10) end)",
            "      attempt(\"go_frameid\", function() return probe.addFrameWithId(113, 0, 0, 0, 10, 10) end)",
            "      attempt(\"go_private\", function() return private.addWorldRoot(0, 0, 0) end)",
            "      w(\"go_ids=\" .. tostring(#global.getAllIds()))", "      w(\"gateoff_done=1\")",
            "    elseif cmd == \"clear\" then", "      global.clear()", "      private.clear()",
            "      w(\"clear_ids=\" .. tostring(#global.getAllIds()) .. \",\" .. tostring(#private.getAllIds()))",
            "      w(\"clear_done=1\")", "    elseif cmd == \"capworld\" then", "      global.clear()",
            "      local r = global.addWorldRoot(0, 0, 0)", "      r.addBox(0, 0, 0, 1, 1, 1)",
            "      attempt(\"capw\", function() return r.addBox(0, 0, 0, 1, 1, 1) end)",
            "      w(\"capw_count=\" .. tostring(#global.getAllIds()))", "      w(\"capworld_done=1\")",
            "    elseif cmd == \"capobjs\" then", "      global.clear()", "      global.addBox(0, 0, 1, 1)",
            "      local r = global.addWorldRoot(0, 0, 0)",
            "      attempt(\"capo_world\", function() return r.addBox(0, 0, 0, 1, 1, 1) end)",
            "      attempt(\"capo_2d\", function() return global.addBox(0, 0, 1, 1) end)",
            "      w(\"capo_count=\" .. tostring(#global.getAllIds()))", "      w(\"capobjs_done=1\")",
            "    elseif cmd == \"build\" then", "      local okBuild, buildErr = pcall(function()",
            "      global.clear()", "      private.clear()",
            "      local root = global.addWorldRootWithId(100, 0.5, 1.5, 2.5, 0x112233)",
            "      local rootU = global.addWorldRootWithId(100, 0.25, 0.5, 0.75, 0x445566)",
            "      w(\"b_root=\" .. tostring(root.getId() == rootU.getId() and root.getId() == 100 and root.getX() == 0.25 and root.getColor() == 0x445566))",
            "      local anchor = global.addWorldAnchorWithId(101, 12.5, 64.25, -3.5, 0, 0xABCDEF)",
            "      local anchorU = global.addWorldAnchorWithId(101, 13.5, 65.25, -2.5, 1, 0xABCDEF)",
            "      w(\"b_anchor=\" .. tostring(anchor.getId() == anchorU.getId() and anchor.getId() == 101 and anchor.getX() == 13.5 and anchor.getDimension() == 1))",
            "      local group = root.addGroupWithId(102, 1.0, 0.5, 0.25)", "      group.setRotation(10, 20, 30)",
            "      group.setScale(1.25)",
            "      w(\"b_group=\" .. tostring(group.getId() == 102 and group.getScale() == 1.25))",
            "      local box = group.addBoxWithId(103, 0.5, 0.5, 0.5, 2.0, 1.5, 1.0, 0x336699, 0.75)",
            "      local boxU = group.addBoxWithId(103, 0.75, 0.75, 0.75, 3.0, 2.0, 1.5, 0x336699, 0.5)",
            "      box.setAnchor(1, 1, 1)", "      box.setRotation(5, 10, 15)", "      box.setScale(1.5)",
            "      box.setZ(2)", "      box.setDepthTest(false)", "      box.setInterpolation(5)",
            "      w(\"b_box=\" .. tostring(box.getId() == boxU.getId() and box.getId() == 103 and box.getX() == 0.75 and box.getWidth() == 3.0 and box.getAnchorX() == 1 and box.getOpacity() == 0.5 and box.getInterpolationTicks() == 5 and box.getDepthTested() == false))",
            "      local line = group.addLineWithId(104, 0, 0, 0, 2, 3, 4, 0xAABBCC, 0.25)",
            "      line.setStart(0.25, 0.5, 0.75)", "      line.setEnd(1.5, 2.5, 3.5)", "      line.setAnchor(0, 2, 0)",
            "      line.setRotation(0, 45, 0)", "      line.setScale(2)", "      line.setThickness(0.5)",
            "      line.setZ(-1)",
            "      w(\"b_line=\" .. tostring(line.getId() == 104 and line.getX2() == 1.5 and line.getThickness() == 0.5 and line.getScale() == 2.0))",
            "      local frame = group.addFrameWithId(105, 0, 1, 0, 160, 90, 0.25, 0xDDEEFF, 0.5)",
            "      frame.setTexture(\"" + TEXTURE + "\")", "      frame.setText(\"w4b\")",
            "      frame.setTextColor(0x123456)", "      frame.setBillboardMode(1)", "      frame.setAnchor(2, 1, 0)",
            "      frame.setRotation(15, 25, 35)", "      frame.setScale(0.25)", "      frame.setZ(4)",
            "      frame.setInterpolation(7)", "      frame.setOpacity(0.75)", "      frame.setSize(80, 45)",
            "      local frameU = group.addFrameWithId(105, 0.5, 1.5, 0.25, 80, 45, 0.25, 0xDDEEFF, 0.75)",
            "      w(\"b_frame=\" .. tostring(frame.getId() == frameU.getId() and frame.getId() == 105 and frame.getText() == \"w4b\" and frame.getTextureId() == \""
                + TEXTURE
                + "\" and frame.getBillboardMode() == 1 and frame.getWidth() == 80.0 and frame.getScale() == 0.25 and frame.getAnchorX() == 2 and frame.getYaw() == 15))",
            "      local btn = global.addButtonWithId(106, 10, 10, 40, 12, \"W\", 0x334455)",
            "      w(\"b_widget=\" .. tostring(btn.getId() == 106))", "      local auto = global.addWorldRoot(0, 0, 0)",
            "      w(\"b_auto=\" .. tostring(auto.getId() == 107 and global.clearElement(107) == true and global.getWorldById(107) == nil))",
            "      local temp = root.addGroupWithId(108, 9, 9, 9)", "      temp.addBoxWithId(109, 9, 9, 9, 1, 1, 1)",
            "      w(\"b_cascade=\" .. tostring(global.clearElement(108) == true and global.getWorldById(108) == nil and global.getWorldById(109) == nil))",
            "      local proot = private.addWorldRootWithId(100, -0.5, 1.0, 2.0, 0x223344)",
            "      local panchor = private.addWorldAnchorWithId(201, -10, 70, 20, 2, 0x010203)",
            "      w(\"b_private=\" .. tostring(proot.getId() == 100 and panchor.getId() == 201 and proot.getX() == -0.5))",
            "      local idsBefore = #global.getAllIds()",
            "      attempt(\"err_box_neg\", function() return group.addBoxWithId(110, 0, 0, 0, -1, 1, 1) end)",
            "      attempt(\"err_box_big\", function() return group.addBoxWithId(110, 0, 0, 0, 257, 1, 1) end)",
            "      attempt(\"err_tex_url\", function() return frame.setTexture(\"http://example.com/a.png\") end)",
            "      attempt(\"err_tex_dots\", function() return frame.setTexture(\"minecraft:textures/../a.png\") end)",
            "      attempt(\"err_frame_big\", function() return frame.setSize(513, 10) end)",
            "      attempt(\"err_billboard\", function() return frame.setBillboardMode(2) end)",
            "      attempt(\"err_text_long\", function() return frame.setText(string.rep(\"x\", 257)) end)",
            "      attempt(\"err_anchor\", function() return root.setAnchor(3, 0, 0) end)",
            "      attempt(\"err_opacity\", function() return root.setOpacity(1.5) end)",
            "      attempt(\"err_interp\", function() return root.setInterpolation(21) end)",
            "      attempt(\"err_scale\", function() return root.setScale(0) end)",
            "      attempt(\"err_order\", function() return root.setZ(0/0) end)",
            "      attempt(\"err_type_anchor\", function() return global.addWorldRootWithId(101, 0, 0, 0) end)",
            "      attempt(\"err_type_box\", function() return global.addWorldRootWithId(103, 0, 0, 0) end)",
            "      attempt(\"err_id_zero\", function() return global.addWorldRootWithId(0, 0, 0, 0) end)",
            "      attempt(\"err_id_neg\", function() return global.addWorldRootWithId(-1, 0, 0, 0) end)",
            "      attempt(\"err_id_big\", function() return global.addWorldRootWithId(1048577, 0, 0, 0) end)",
            "      attempt(\"err_cross_type\", function() return global.addBoxWithId(100, 0, 0, 1, 1) end)",
            "      w(\"err_ids=\" .. tostring(#global.getAllIds()))",
            "      w(\"err_frame_kept=\" .. tostring(frame.getTextureId() == \"" + TEXTURE
                + "\" and frame.getText() == \"w4b\" and frame.getWidth() == 80.0))",
            "      local okSync = pcall(function() glasses.sync() end)", "      w(\"build_sync=\" .. tostring(okSync))",
            "      end) if okBuild then w(\"build=ok\") else w(\"build_error=\" .. tostring(buildErr)) end",
            "    elseif cmd == \"detach\" then",
            "      local okDetach, detachErr = pcall(function() glasses.getGlobalSurface() end)", "      sleep(0.2)",
            "      w(\"detach_ok=\" .. tostring(okDetach) .. \"|\" .. tostring(detachErr))",
            "      w(\"detach_done=1\")", "    elseif cmd == \"reattach\" then",
            "      local okReattach, reattachErr = pcall(function() glasses.getGlobalSurface() end)",
            "      sleep(0.2)", "      local okSync, syncErr = pcall(function() glasses.sync() end)",
            "      sleep(0.2)",
            "      w(\"reattach_ok=\" .. tostring(okReattach) .. \",\" .. tostring(okSync) .. \"|\" .. tostring(reattachErr) .. \"|\" .. tostring(syncErr))",
            "      w(\"reattach_done=1\")", "    elseif cmd == \"remove\" then",
            "      local removed = global.clearElement(102)", "      local again = global.clearElement(102)",
            "      w(\"rm=\" .. tostring(removed) .. \",\" .. tostring(global.getWorldById(103) == nil) .. \",\" .. tostring(global.getWorldById(100) ~= nil))",
            "      w(\"rm_again=\" .. tostring(again))", "      w(\"remove_done=1\")",
            "    elseif cmd == \"stop\" then", "      w(\"done=1\")", "      out.close()", "      return", "    end",
            "  end", "end" };
        String script = String.join("\n", lines);
        OutputStream file = serverComputer.getRootMount()
            .openForWrite("startup.lua");
        if (file == null) {
            throw new IllegalStateException("could not open startup.lua");
        }
        file.write(script.getBytes(StandardCharsets.UTF_8));
        file.flush();
        file.close();
    }

    private static void fail(String message) {
        reason = message;
        failed = true;
        done = true;
        cleanup();
    }

    private static void cleanup() {
        if (reattachProbe != null) {
            try {
                reattachProbe.close();
            } catch (RuntimeException ignored) {
                // Best-effort probe restore on teardown.
            }
            reattachProbe = null;
        }
        GlassesWearers.reset();
        if (world != null) {
            GlassesSlots.setActive(null);
            world.setBlockToAir(ASYNC_X, Y, Z);
        }
        if (wearer != null) {
            GlassesNetworkProbe.detach(wearer);
            wearer.inventory.armorInventory[3] = null;
            wearer = null;
        }
        ClientGlassesWorldState.resetClock();
        ClientGlassesWorldState.clearAll();
        Config.glassesWorldEnabled = oldWorldEnabled;
        Config.glassesWidgetsEnabled = oldWidgetsEnabled;
        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWorldObjects = oldMaxWorldObjects;
        Config.glassesMaxWorldDepth = oldMaxWorldDepth;
        Config.glassesMaxChildrenPerGroup = oldMaxChildren;
        Config.glassesMaxId = oldMaxId;
        Config.glassesMaxWorldExtent = oldMaxExtent;
        Config.glassesMaxWorldFrameSize = oldMaxFrameSize;
        Config.glassesMaxWorldInterpolationTicks = oldMaxInterp;
        Config.glassesWorldDefaultInterpolationTicks = oldDefaultInterp;
        Config.glassesMaxTextLength = oldMaxTextLength;
        computer = null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
        }
    }
}
