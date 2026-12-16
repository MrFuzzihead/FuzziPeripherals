package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesBindingService;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionCache;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.PocketComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldRoot;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import dan200.computercraft.shared.turtle.core.TurtleBrain;
import dan200.computercraft.shared.turtle.items.ItemTurtleBase;

/**
 * W5c dedicated-server coverage: real Turtle tiles, binding state, labeled versus unlabeled drop/re-place identity,
 * the per-computer glasses API surface, teleport identity, chunk unload/reload, break/destroy/re-place, duplicate and
 * copied-item takeover, shutdown cleanup, no Backhand dependency and the W5a/W5b regressions. Runs synchronously on
 * the server thread without a client, so every assertion is an observable server-side state rather than a chat line.
 */
final class GlassesTurtleCoverageChecks {

    private static final int Y = 120;
    private static final int Z = 150;
    private static final int X = 700;

    private static final int BIND_A_ID = 32001;
    private static final int BIND_B_ID = 32002;
    private static final int LABELED_ID = 32003;
    private static final int UNLABELED_ID = 32004;
    private static final int API_ID = 32005;
    private static final int TP_ID = 32006;
    private static final int BREAK_ID = 32007;
    private static final int DUP_ID = 32008;
    private static final int COPY_ID = 32009;
    private static final int UNLOAD_ID = 32010;
    private static final int FIXED_REGRESSION_ID = 32100;

    private static final long TERM_API = 0x5C0A0001L;
    private static final long TERM_TP = 0x5C0A0002L;
    private static final long TERM_BREAK = 0x5C0A0003L;
    private static final long TERM_DUP = 0x5C0A0004L;
    private static final long TERM_UNLOAD = 0x5C0A0005L;
    private static final long TERM_FIXED = 0x5C0A0006L;

    private static final String API_WEARER = "W5cCovApiWearer";
    private static final String TP_WEARER = "W5cCovTpWearer";
    private static final String BREAK_WEARER = "W5cCovBreakWearer";
    private static final String DUP_WEARER = "W5cCovDupWearer";
    private static final String COPY_WEARER = "W5cCovCopyWearer";
    private static final String UNLOAD_WEARER = "W5cCovUnloadWearer";
    private static final String FIXED_WEARER = "W5cCovFixedWearer";

    private static final String[] SHARED_API_METHODS = new String[] { "sync", "getGuid", "getUsers", "getSurface",
        "getGlobalSurface", "getPrivateSurface", "getSurfaceByName", "getResolution", "waitForResolution", "addText",
        "clear", "getCaptureControl", "addMessage", "getMessages", "clearMessages", "setHudBackground",
        "setHudVisible" };

    private static final String[] FORBIDDEN_API_METHODS = new String[] { "getHost", "getComputerId", "isSessionActive",
        "hasComputers", "computerCount", "activateNow", "deactivateNow", "clearState", "resetPassiveHud", "setSource",
        "reset", "drainTasksForTest", "markRequestForTest", "hasSeenPocketHolder" };

    private static final List<ServerComputer> COMPUTERS = new ArrayList<>();
    private static boolean failed;

    private GlassesTurtleCoverageChecks() {}

    static void run(WorldServer world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.turtle == null) {
            return;
        }
        failed = false;
        int failuresBefore = GameTestChecks.failureCount();
        try {
            GlassesServerEvents.drainTasksForTest();
            GlassesCaptureEvents.drainForTest();
            GlassesResolutionCache.clearAll();

            bindingStateChecks(world);
            labeledDropReplaceChecks(world);
            unlabeledDropReplaceChecks(world);
            apiSurfaceChecks(world);
            teleportIdentityChecks(world);
            breakReplayChecks(world);
            duplicateAndCopyChecks(world);
            chunkUnloadChecks(world);
            worldReattachChecks(world);
            dependencyChecks();
            regressionChecks(world);
            GameTestChecks.check(
                "W5c coverage all Turtle scenarios completed without a failure marker",
                !failed && GameTestChecks.failureCount() == failuresBefore);
        } catch (Throwable t) {
            failed = true;
            GameTestChecks.check("W5c coverage completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL W5c coverage exception: " + t);
            t.printStackTrace();
        } finally {
            for (ServerComputer computer : COMPUTERS) {
                try {
                    computer.shutdown();
                } catch (RuntimeException ignored) {
                    // Best-effort teardown for a failed assertion path.
                }
            }
            COMPUTERS.clear();
            if (world != null) {
                for (int x = X; x <= X + 64; x += 4) {
                    world.setBlockToAir(x, Y, Z);
                    world.setBlockToAir(x, Y - 1, Z);
                }
                for (int x = X; x <= X + 64; x += 4) {
                    world.theChunkProviderServer.unloadChunksIfNotNearSpawn(x >> 4, Z >> 4);
                }
                for (int attempt = 0; attempt < 3; attempt++) {
                    world.theChunkProviderServer.unloadQueuedChunks();
                }
            }
            GlassesServerEvents.drainTasksForTest();
            GlassesCaptureEvents.drainForTest();
            GlassesWearers.reset();
            GlassesSlots.setActive(null);
            GlassesResolutionCache.clearAll();
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Binding rules on real Turtle tiles. Assertions read NBT and host state only, never chat.
    // ---------------------------------------------------------------------------------------------------------

    private static void bindingStateChecks(WorldServer world) {
        TurtleFixture turtleA = placeTurtle(world, X, BIND_A_ID, "W5cCovBindA");
        TurtleFixture turtleB = placeTurtle(world, X + 4, BIND_B_ID, "W5cCovBindB");
        GameTestChecks.check(
            "W5c coverage real Turtle tiles provide distinct computer ids",
            turtleA != null && turtleB != null && computerId(turtleA) == BIND_A_ID && computerId(turtleB) == BIND_B_ID);

        FakePlayer player = wearer(world, "W5cCovBindWearer");
        ItemGlasses item = (ItemGlasses) ContentRegistry.glasses;
        ItemStack stack = new ItemStack(item);

        GameTestChecks.check(
            "W5c coverage new glasses are unbound with no terminal",
            !ComputerBinding.isBound(stack) && TerminalId.get(stack) == 0L);

        boolean bound = item.onItemUse(stack, player, world, X, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        long terminalId = TerminalId.get(stack);
        GameTestChecks.check(
            "W5c coverage unbound glasses right-click bind stores the Turtle computer id and terminal",
            bound && ComputerBinding.getComputerId(stack) == BIND_A_ID && terminalId > 0L);

        boolean sameId = item.onItemUse(stack, player, world, X, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage Turtle same-id right-click is a state no-op",
            sameId && ComputerBinding.getComputerId(stack) == BIND_A_ID && TerminalId.get(stack) == terminalId);

        player.setSneaking(false);
        boolean notSneaking = item.onItemUse(stack, player, world, X + 4, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage Turtle non-sneak right-click keeps the existing binding",
            notSneaking && ComputerBinding.getComputerId(stack) == BIND_A_ID && TerminalId.get(stack) == terminalId);

        player.setSneaking(true);
        boolean sneaking = item.onItemUse(stack, player, world, X + 4, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage Turtle sneak right-click replaces the binding and preserves the terminal",
            sneaking && ComputerBinding.getComputerId(stack) == BIND_B_ID && TerminalId.get(stack) == terminalId);
        player.setSneaking(false);

        int invalidX = X + 8;
        world.getChunkFromBlockCoords(invalidX, Z);
        world.setBlock(invalidX, Y - 1, Z, Blocks.stone);
        world.setBlock(invalidX, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        boolean invalidTile = world.getTileEntity(invalidX, Y, Z) instanceof TileTurtle;
        ItemStack invalidStack = new ItemStack(item);
        boolean invalidClick = item.onItemUse(invalidStack, player, world, invalidX, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage Turtle binding to an id-less tile is rejected without mutating state",
            invalidTile && invalidClick
                && !ComputerBinding.isBound(invalidStack)
                && TerminalId.get(invalidStack) == 0L);

        TileGlassesDebugHost debugHost = new TileGlassesDebugHost();
        debugHost.validate();
        long debugTerminal = debugHost.getTerminalId();
        ItemStack debugStack = new ItemStack(item);
        TerminalId.set(debugStack, debugTerminal);
        boolean debugBound = item.onItemUse(debugStack, player, world, X, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage Turtle binding replaces a debug-host terminal",
            debugBound && ComputerBinding.getComputerId(debugStack) == BIND_A_ID
                && TerminalId.get(debugStack) > 0L
                && TerminalId.get(debugStack) != debugTerminal);
        debugHost.invalidate();

        ItemStack cleared = new ItemStack(item);
        item.bindToComputer(cleared, BIND_A_ID);
        long clearedTerminal = TerminalId.get(cleared);
        item.clearComputerBinding(cleared);
        GameTestChecks.check(
            "W5c coverage clearing the Turtle binding preserves the terminal",
            !ComputerBinding.isBound(cleared) && TerminalId.get(cleared) == clearedTerminal);

        boolean rebound = item.onItemUse(cleared, player, world, X, Y, Z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5c coverage cleared glasses rebind to the Turtle with the same terminal",
            rebound && ComputerBinding.getComputerId(cleared) == BIND_A_ID
                && TerminalId.get(cleared) == clearedTerminal);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Base ComputerCraft identity: a labeled Turtle keeps its id; an unlabeled Turtle gets a new id and therefore
    // no longer matches the glasses binding. The checks observe base behavior and never change it.
    // ---------------------------------------------------------------------------------------------------------

    private static void labeledDropReplaceChecks(WorldServer world) {
        int x = X + 12;
        TurtleFixture fixture = placeTurtle(world, x, LABELED_ID, "W5cCovLabeled");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage labeled Turtle fixture exists", false);
            return;
        }
        List<ItemStack> drops = new ArrayList<>();
        fixture.tile.getDroppedItems(drops, 0, false, false);
        ItemStack dropped = drops.isEmpty() ? null : drops.get(0);
        boolean droppedLabeled = dropped != null && dropped.getItem() instanceof ItemTurtleBase
            && ((ItemTurtleBase) dropped.getItem()).getComputerID(dropped) == LABELED_ID
            && "W5cCovLabeled".equals(((ItemTurtleBase) dropped.getItem()).getLabel(dropped));
        GameTestChecks.check("W5c coverage labeled Turtle drop preserves its computer id and label", droppedLabeled);

        fixture.tile.destroy();
        world.setBlockToAir(x, Y, Z);
        preloadSpot(world, x);
        boolean placed = dropped != null && ((ItemTurtleBase) dropped.getItem())
            .placeBlockAt(dropped, wearer(world, "W5cCovLabeledPlacer"), world, x, Y, Z, 1, 0.5F, 0.5F, 0.5F, 0);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!placed || !(tile instanceof TileTurtle)) {
            GameTestChecks.check("W5c coverage labeled Turtle re-place creates a tile", false);
            return;
        }
        TileTurtle restored = (TileTurtle) tile;
        ServerComputer restoredComputer = track(restored.createServerComputer());
        GameTestChecks.check(
            "W5c coverage labeled Turtle re-place restores the same computer id and label",
            restoredComputer != null && restoredComputer.getID() == LABELED_ID
                && "W5cCovLabeled".equals(restoredComputer.getLabel()));

        FakePlayer labeledWearer = wearer(world, "W5cCovLabeledWearer");
        ItemStack labeledGlasses = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(labeledGlasses, TERM_API + 100L);
        ComputerBinding.bind(labeledGlasses, LABELED_ID);
        labeledWearer.inventory.armorInventory[3] = labeledGlasses;
        setOnline(labeledWearer);
        ComputerGlassesHost labeledHost = new ComputerGlassesHost(LABELED_ID);
        labeledHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage labeled Turtle glasses binding still matches after drop and re-place",
            labeledHost.isSessionActive() && labeledHost.getTerminalId() == TERM_API + 100L
                && GlassesHostRegistry.get(TERM_API + 100L) == labeledHost
                && labeledHost.acceptsUser(labeledWearer));
        labeledHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();
    }

    private static void unlabeledDropReplaceChecks(WorldServer world) {
        int x = X + 16;
        int replaceX = X + 20;
        TurtleFixture fixture = placeTurtle(world, x, UNLABELED_ID, null);
        if (fixture == null) {
            GameTestChecks.check("W5c coverage unlabeled Turtle fixture exists", false);
            return;
        }
        GameTestChecks.check(
            "W5c coverage unlabeled Turtle fixture has a computer id but no label",
            computerId(fixture) == UNLABELED_ID && fixture.computer.getLabel() == null);

        List<ItemStack> drops = new ArrayList<>();
        fixture.tile.getDroppedItems(drops, 0, false, false);
        ItemStack dropped = drops.isEmpty() ? null : drops.get(0);
        boolean lostId = dropped != null && dropped.getItem() instanceof ItemTurtleBase
            && ((ItemTurtleBase) dropped.getItem()).getComputerID(dropped) == -1
            && ((ItemTurtleBase) dropped.getItem()).getLabel(dropped) == null;
        GameTestChecks.check("W5c coverage unlabeled Turtle drop loses the computer id and label", lostId);

        fixture.tile.destroy();
        world.setBlockToAir(x, Y, Z);
        preloadSpot(world, replaceX);
        boolean placed = dropped != null && ((ItemTurtleBase) dropped.getItem()).placeBlockAt(
            dropped,
            wearer(world, "W5cCovUnlabeledPlacer"),
            world,
            replaceX,
            Y,
            Z,
            1,
            0.5F,
            0.5F,
            0.5F,
            0);
        TileEntity tile = world.getTileEntity(replaceX, Y, Z);
        if (!placed || !(tile instanceof TileTurtle)) {
            GameTestChecks.check("W5c coverage unlabeled Turtle re-place creates a tile", false);
            return;
        }
        TileTurtle restored = (TileTurtle) tile;
        ServerComputer restoredComputer = track(restored.createServerComputer());
        int replacedId = restoredComputer == null ? -1
            : restoredComputer.getComputer()
                .assignID();
        GameTestChecks.check(
            "W5c coverage unlabeled Turtle re-place assigns a new computer id",
            replacedId > 0 && replacedId != UNLABELED_ID);

        FakePlayer player = wearer(world, "W5cCovUnlabeledWearer");
        ItemStack glasses = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(glasses, TERM_API + 200L);
        ComputerBinding.bind(glasses, UNLABELED_ID);
        player.inventory.armorInventory[3] = glasses;
        setOnline(player);

        ComputerGlassesHost newIdHost = new ComputerGlassesHost(replacedId);
        newIdHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage unlabeled Turtle re-place leaves the old glasses binding unmatched",
            !newIdHost.isSessionActive() && newIdHost.getUsers()
                .isEmpty()
                && !newIdHost.acceptsUser(player)
                && GlassesHostRegistry.get(TERM_API + 200L) == null
                && ComputerGlassesHosts.get(UNLABELED_ID) == null);
        newIdHost.deactivate();
        GlassesServerEvents.drainTasksForTest();

        ComputerBinding.bind(glasses, replacedId);
        ComputerGlassesHost reboundHost = new ComputerGlassesHost(replacedId);
        reboundHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage rebinding to the re-placed unlabeled Turtle reattaches the same terminal",
            reboundHost.isSessionActive() && reboundHost.getTerminalId() == TERM_API + 200L
                && GlassesHostRegistry.get(TERM_API + 200L) == reboundHost
                && reboundHost.acceptsUser(player));
        reboundHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Per-computer glasses API on the Turtle computer id.
    // ---------------------------------------------------------------------------------------------------------

    private static void apiSurfaceChecks(WorldServer world) {
        TurtleFixture fixture = placeTurtle(world, X + 24, API_ID, "W5cCovApi");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage Turtle API fixture exists", false);
            return;
        }
        FakePlayer player = wearer(world, API_WEARER);
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_API);
        ComputerBinding.bind(stack, API_ID);
        player.inventory.armorInventory[3] = stack;
        setOnline(player);

        GameTestChecks.check(
            "W5c coverage Turtle API factory still publishes only the glasses global",
            Arrays.equals(new String[] { "glasses" }, new GlassesComputerApiFactory().getNames()));

        StubComputerAccess access = new StubComputerAccess(API_ID);
        GlassesComputerApi api = new GlassesComputerApi(access);
        GameTestChecks.check(
            "W5c coverage Turtle API host is a fixed-computer host, not a pocket host",
            api.getHost() instanceof ComputerGlassesHost && !(api.getHost() instanceof PocketComputerGlassesHost));

        api.startup();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage Turtle API startup registers the host and resolves the wearer",
            ComputerGlassesHosts.get(API_ID) == api.getHost() && api.getHost()
                .isSessionActive()
                && api.getHost()
                    .getTerminalId() == TERM_API
                && GlassesHostRegistry.get(TERM_API) == api.getHost()
                && api.getHost()
                    .getUsers()
                    .size() == 1
                && api.getHost()
                    .getUsers()
                    .get(0) == player);

        String[] methods = api.getMethodNames();
        boolean shared = true;
        for (String expected : SHARED_API_METHODS) {
            if (!Arrays.asList(methods)
                .contains(expected)) {
                shared = false;
            }
        }
        GameTestChecks.check("W5c coverage Turtle API exposes the shared method surface", shared);

        boolean noPocket = !Arrays.asList(methods)
            .contains("bind")
            && !Arrays.asList(methods)
                .contains("unbind")
            && !Arrays.asList(methods)
                .contains("isBound");
        boolean noLeak = true;
        for (String forbidden : FORBIDDEN_API_METHODS) {
            if (Arrays.asList(methods)
                .contains(forbidden)) {
                noLeak = false;
            }
        }
        GameTestChecks
            .check("W5c coverage Turtle API does not expose pocket ownership or internal seams", noPocket && noLeak);

        GameTestChecks.check(
            "W5c coverage Turtle API getGuid and getUsers resolve the wearer",
            TerminalId.format(TERM_API)
                .equals(invokeApiFirst(api, "getGuid")) && hasOneUserTable(invokeApi(api, "getUsers")));

        Object[] surface = invokeApi(api, "getSurface");
        Object[] global = invokeApi(api, "getGlobalSurface");
        Object[] privateSurface = invokeApi(api, "getPrivateSurface", API_WEARER);
        Object[] captureControl = invokeApi(api, "getCaptureControl", API_WEARER);
        GameTestChecks.check(
            "W5c coverage Turtle API exposes global, alias, private and capture-control objects",
            surface != null && surface.length > 0
                && surface[0] != null
                && global != null
                && global.length > 0
                && global[0] != null
                && privateSurface != null
                && privateSurface.length > 0
                && privateSurface[0] != null
                && captureControl != null
                && captureControl.length > 0
                && captureControl[0] != null);
        Object[] byName = invokeApi(api, "getSurfaceByName", API_WEARER);
        GameTestChecks.check(
            "W5c coverage Turtle API getSurfaceByName resolves the wearer surface",
            byName != null && byName.length > 0 && byName[0] != null);
        Object[] resolution = invokeApi(api, "getResolution", API_WEARER);
        GameTestChecks.check(
            "W5c coverage Turtle API getResolution is safe without a client",
            resolution != null && resolution.length > 0 && resolution[0] == null);

        Object[] added = invokeApi(api, "addText", 3.0D, 4.0D, "w5c-cov", 0xFFFFFF);
        GameTestChecks.check(
            "W5c coverage Turtle API addText updates the global surface",
            added != null && added.length > 0
                && added[0] != null
                && api.getHost()
                    .getGlobalSurface()
                    .snapshotTexts()
                    .size() == 1);
        invokeApi(api, "clear");
        GameTestChecks.check(
            "W5c coverage Turtle API clear empties the global surface",
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());

        Object[] messageId = invokeApi(api, "addMessage", "w5c-cov-passive", 0xABCDEF, 0.75D);
        Object[] messages = invokeApi(api, "getMessages");
        GameTestChecks.check(
            "W5c coverage Turtle API addMessage and getMessages manage the passive queue",
            messageId != null && messageId.length > 0
                && messageId[0] instanceof Number
                && ((Number) messageId[0]).intValue() > 0
                && api.getHost()
                    .getMessages()
                    .size() == 1
                && messages != null
                && messages.length > 0
                && messages[0] instanceof Map
                && ((Map<?, ?>) messages[0]).size() == 1);
        invokeApi(api, "setHudBackground", 0x123456, 0.5D);
        invokeApi(api, "setHudVisible", true);
        GameTestChecks.check(
            "W5c coverage Turtle API setHudBackground and setHudVisible update the host HUD",
            api.getHost()
                .getHudBackground() == 0x123456
                && Math.abs(
                    api.getHost()
                        .getHudBackgroundAlpha() - 0.5F)
                    < 0.001F
                && api.getHost()
                    .isHudVisible());
        invokeApi(api, "clearMessages");
        GameTestChecks.check(
            "W5c coverage Turtle API clearMessages empties the passive queue",
            api.getHost()
                .getMessages()
                .isEmpty());

        access.clearEvents();
        enqueueCapture(player, TERM_API, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        enqueueCapture(player, TERM_API, GlassesCaptureMessage.KEY_DOWN, 30, 97);
        enqueueCapture(player, TERM_API, GlassesCaptureMessage.CAPTURE_STOP, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5c coverage Turtle API dispatches capture, key and release input",
            access.hasEvent("glasses_capture") && access.hasEvent("glasses_key_down")
                && access.hasEvent("glasses_release"));

        GameTestChecks.check(
            "W5c coverage Turtle API users stay bound to the resolved wearer",
            api.getHost()
                .getUsers()
                .size() == 1 && api.getHost()
                    .acceptsUser(player));

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage Turtle API shutdown clears host, terminal and computer handles",
            ComputerGlassesHosts.get(API_ID) == null && GlassesHostRegistry.get(TERM_API) == null
                && !api.getHost()
                    .isSessionActive()
                && api.getHost()
                    .getTerminalId() == 0L
                && !api.getHost()
                    .hasComputers());
        GlassesWearers.reset();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Movement and break/re-place identity of a real Turtle host.
    // ---------------------------------------------------------------------------------------------------------

    private static void teleportIdentityChecks(WorldServer world) {
        int fromX = X + 28;
        int toX = X + 32;
        TurtleFixture fixture = placeTurtle(world, fromX, TP_ID, "W5cCovTp");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage teleport fixture exists", false);
            return;
        }
        FakePlayer player = wearer(world, TP_WEARER);
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_TP);
        ComputerBinding.bind(stack, TP_ID);
        player.inventory.armorInventory[3] = stack;
        setOnline(player);
        ComputerGlassesHost host = new ComputerGlassesHost(TP_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage teleport fixture host is active before moving",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_TP) == host);

        preloadSpot(world, toX);
        boolean moved = fixture.tile.getAccess() instanceof TurtleBrain
            && ((TurtleBrain) fixture.tile.getAccess()).teleportTo(world, toX, Y, Z);
        TileEntity movedTile = world.getTileEntity(toX, Y, Z);
        GameTestChecks.check(
            "W5c coverage Turtle teleport moves the real tile and keeps the computer id",
            moved && movedTile instanceof TileTurtle
                && world.getBlock(fromX, Y, Z) == Blocks.air
                && ((TileTurtle) movedTile).getServerComputer() != null
                && ((TileTurtle) movedTile).getComputer()
                    .getID() == TP_ID);
        GameTestChecks.check(
            "W5c coverage Turtle teleport keeps the same host identity, session and terminal",
            ComputerGlassesHosts.get(TP_ID) == host && GlassesHostRegistry.get(TERM_TP) == host
                && host.isSessionActive()
                && host.getTerminalId() == TERM_TP
                && host.acceptsUser(player));
        host.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();
    }

    private static void breakReplayChecks(WorldServer world) {
        int x = X + 36;
        int replaceX = X + 40;
        TurtleFixture fixture = placeTurtle(world, x, BREAK_ID, "W5cCovBreak");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage break fixture exists", false);
            return;
        }
        FakePlayer player = wearer(world, BREAK_WEARER);
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_BREAK);
        ComputerBinding.bind(stack, BREAK_ID);
        player.inventory.armorInventory[3] = stack;
        setOnline(player);
        ComputerGlassesHost host = new ComputerGlassesHost(BREAK_ID);
        host.activate();
        host.addComputer(new StubComputerAccess(BREAK_ID));
        addText(host, 1, 1, "w5c-break", 0xFFFFFF);
        host.addMessage("w5c-break", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage break fixture host is active before removal",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_BREAK) == host);

        List<ItemStack> drops = new ArrayList<>();
        fixture.tile.getDroppedItems(drops, 0, false, false);
        ItemStack dropped = drops.isEmpty() ? null : drops.get(0);
        GameTestChecks.check(
            "W5c coverage breaking a labeled Turtle drops an item with the same id and label",
            dropped != null && dropped.getItem() instanceof ItemTurtleBase
                && ((ItemTurtleBase) dropped.getItem()).getComputerID(dropped) == BREAK_ID
                && "W5cCovBreak".equals(((ItemTurtleBase) dropped.getItem()).getLabel(dropped)));

        fixture.tile.destroy();
        GameTestChecks.check(
            "W5c coverage destroying a Turtle unloads its server computer",
            fixture.tile.getServerComputer() == null);
        world.setBlockToAir(x, Y, Z);
        preloadSpot(world, replaceX);
        host.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage break plus API shutdown clears the Turtle host and terminal",
            ComputerGlassesHosts.get(BREAK_ID) == null && GlassesHostRegistry.get(TERM_BREAK) == null
                && !host.isSessionActive()
                && host.getTerminalId() == 0L
                && !host.hasComputers()
                && host.getGlobalSurface()
                    .getAllIds()
                    .isEmpty()
                && host.getMessages()
                    .isEmpty()
                && !host.isHudVisible());

        boolean placed = dropped != null && ((ItemTurtleBase) dropped.getItem())
            .placeBlockAt(dropped, player, world, replaceX, Y, Z, 1, 0.5F, 0.5F, 0.5F, 0);
        TileEntity tile = world.getTileEntity(replaceX, Y, Z);
        if (!placed || !(tile instanceof TileTurtle)) {
            GameTestChecks.check("W5c coverage re-placed Turtle creates a tile", false);
            return;
        }
        ServerComputer replacedComputer = track(((TileTurtle) tile).createServerComputer());
        ComputerGlassesHost replacedHost = new ComputerGlassesHost(BREAK_ID);
        replacedHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage re-place reattaches a fresh host with the same computer and terminal",
            replacedComputer != null && replacedComputer.getID() == BREAK_ID
                && ComputerGlassesHosts.get(BREAK_ID) == replacedHost
                && replacedHost.isSessionActive()
                && replacedHost.getTerminalId() == TERM_BREAK
                && GlassesHostRegistry.get(TERM_BREAK) == replacedHost
                && replacedHost.acceptsUser(player));
        replacedHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Duplicate and copied item rules.
    // ---------------------------------------------------------------------------------------------------------

    private static void duplicateAndCopyChecks(WorldServer world) {
        FakePlayer owner = wearer(world, DUP_WEARER);
        ItemStack ownerGlasses = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(ownerGlasses, TERM_DUP);
        ComputerBinding.bind(ownerGlasses, DUP_ID);
        owner.inventory.armorInventory[3] = ownerGlasses;
        FakePlayer copier = wearer(world, COPY_WEARER);
        ItemStack copiedGlasses = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(copiedGlasses, TERM_DUP);
        ComputerBinding.bind(copiedGlasses, COPY_ID);
        copier.inventory.armorInventory[3] = copiedGlasses;
        setOnline(owner, copier);

        ComputerGlassesHost oldHost = new ComputerGlassesHost(DUP_ID);
        oldHost.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess ownerAccess = new StubComputerAccess(DUP_ID);
        oldHost.addComputer(ownerAccess);
        addText(oldHost, 1, 1, "w5c-old", 0xFFFFFF);
        oldHost.addMessage("w5c-old", 0xFFFFFF, 1.0F);
        oldHost.setHudBackground(0x112233, 0.5F);
        oldHost.setHudVisible(true);
        GameTestChecks.check(
            "W5c coverage duplicate fixture starts with the first host owning the terminal",
            oldHost.isSessionActive() && GlassesHostRegistry.get(TERM_DUP) == oldHost);

        ComputerGlassesHost duplicateHost = new ComputerGlassesHost(DUP_ID);
        ComputerGlassesHosts.register(duplicateHost);
        duplicateHost.activate();
        GlassesServerEvents.drainTasksForTest();
        duplicateHost.addComputer(ownerAccess);
        GameTestChecks.check(
            "W5c coverage duplicate Turtle host uses last-registered takeover",
            ComputerGlassesHosts.get(DUP_ID) == duplicateHost && duplicateHost.isSessionActive()
                && duplicateHost.getTerminalId() == TERM_DUP
                && GlassesHostRegistry.get(TERM_DUP) == duplicateHost);
        GameTestChecks.check(
            "W5c coverage takeover clears the old host terminal, clients and passive state",
            !oldHost.isSessionActive() && oldHost.getTerminalId() == 0L
                && !oldHost.hasComputers()
                && !oldHost.acceptsUser(owner)
                && oldHost.getGlobalSurface()
                    .getAllIds()
                    .isEmpty()
                && oldHost.getMessages()
                    .isEmpty()
                && oldHost.getHudBackground() == 0
                && !oldHost.isHudVisible());

        ComputerGlassesHost stale = new ComputerGlassesHost(DUP_ID);
        stale.refresh();
        GameTestChecks.check(
            "W5c coverage stale Turtle host cannot reclaim after replacement",
            !stale.isSessionActive() && stale.getTerminalId() == 0L
                && stale.getUsers()
                    .isEmpty()
                && !stale.acceptsUser(owner)
                && ComputerGlassesHosts.get(DUP_ID) == duplicateHost
                && GlassesHostRegistry.get(TERM_DUP) == duplicateHost);

        ComputerGlassesHost copyHost = new ComputerGlassesHost(COPY_ID);
        copyHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage copied Turtle glasses do not duplicate terminal access",
            duplicateHost.isSessionActive() && GlassesHostRegistry.get(TERM_DUP) == duplicateHost
                && !copyHost.isSessionActive()
                && copyHost.getUsers()
                    .isEmpty()
                && duplicateHost.acceptsUser(owner)
                && !duplicateHost.acceptsUser(copier)
                && !copyHost.acceptsUser(copier));

        ownerAccess.clearEvents();
        boolean copierAuthorized = GlassesCaptureEvents.isAuthorized(copier, TERM_DUP);
        enqueueCapture(copier, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5c coverage copied Turtle wearer capture is dropped",
            copierAuthorized && !ownerAccess.hasEvent("glasses_capture"));
        enqueueCapture(owner, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        enqueueCapture(owner, TERM_DUP, GlassesCaptureMessage.KEY_DOWN, 30, 97);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5c coverage owning Turtle wearer capture still reaches the active host",
            ownerAccess.hasEvent("glasses_capture") && ownerAccess.hasEvent("glasses_key_down"));

        setOnline(copier);
        duplicateHost.refresh();
        copyHost.refresh();
        GameTestChecks.check(
            "W5c coverage copied glasses take over only after the original wearer is gone",
            GlassesHostRegistry.get(TERM_DUP) == copyHost && copyHost.isSessionActive()
                && copyHost.acceptsUser(copier)
                && !duplicateHost.isSessionActive());

        duplicateHost.deactivate();
        copyHost.deactivate();
        oldHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage duplicate host shutdown clears all registries",
            ComputerGlassesHosts.get(DUP_ID) == null && ComputerGlassesHosts.get(COPY_ID) == null
                && GlassesHostRegistry.get(TERM_DUP) == null);
        GlassesWearers.reset();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Chunk unload/reload on a real Turtle tile.
    // ---------------------------------------------------------------------------------------------------------

    private static void chunkUnloadChecks(WorldServer world) {
        int x = X + 44;
        TurtleFixture fixture = placeTurtle(world, x, UNLOAD_ID, "W5cCovUnload");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage chunk unload fixture exists", false);
            return;
        }
        FakePlayer player = wearer(world, UNLOAD_WEARER);
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_UNLOAD);
        ComputerBinding.bind(stack, UNLOAD_ID);
        player.inventory.armorInventory[3] = stack;
        setOnline(player);
        ComputerGlassesHost host = new ComputerGlassesHost(UNLOAD_ID);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage chunk unload fixture host is active before unloading",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_UNLOAD) == host);

        boolean unloaded;
        try {
            int chunkX = x >> 4;
            int chunkZ = Z >> 4;
            world.getChunkFromChunkCoords(chunkX, chunkZ)
                .setChunkModified();
            // Target only this fixture chunk so the later chunk-lifecycle checks keep their own queue empty.
            world.theChunkProviderServer.unloadChunksIfNotNearSpawn(chunkX, chunkZ);
            for (int attempt = 0; attempt < 200
                && world.theChunkProviderServer.chunkExists(chunkX, chunkZ); attempt++) {
                world.theChunkProviderServer.unloadQueuedChunks();
            }
            unloaded = !world.theChunkProviderServer.chunkExists(chunkX, chunkZ);
            host.deactivate();
            GlassesServerEvents.drainTasksForTest();
        } catch (Throwable t) {
            GameTestChecks.check("W5c coverage Turtle chunk unload is supported", false);
            System.out.println(GameTestMod.PREFIX + " FAIL W5c chunk unload: " + t);
            return;
        }
        System.out.println(
            GameTestMod.PREFIX + " DEBUG W5c chunk unload unloaded="
                + unloaded
                + " comp="
                + ComputerGlassesHosts.get(UNLOAD_ID)
                + " reg="
                + GlassesHostRegistry.get(TERM_UNLOAD)
                + " session="
                + host.isSessionActive());
        GameTestChecks.check(
            "W5c coverage Turtle chunk unload removes the tile and clears the host",
            unloaded && ComputerGlassesHosts.get(UNLOAD_ID) == null
                && GlassesHostRegistry.get(TERM_UNLOAD) == null
                && !host.isSessionActive());

        world.getChunkFromBlockCoords(x, Z);
        TileEntity reloaded = world.getTileEntity(x, Y, Z);
        if (!(reloaded instanceof TileTurtle)) {
            GameTestChecks.check("W5c coverage Turtle chunk reload restores the tile", false);
            return;
        }
        TileTurtle reloadedTurtle = (TileTurtle) reloaded;
        ServerComputer reloadedComputer = track(reloadedTurtle.createServerComputer());
        GameTestChecks.check(
            "W5c coverage Turtle chunk reload restores the labeled tile and computer id",
            reloadedComputer != null && reloadedComputer.getID() == UNLOAD_ID
                && "W5cCovUnload".equals(reloadedComputer.getLabel()));

        ComputerGlassesHost reloadedHost = new ComputerGlassesHost(UNLOAD_ID);
        reloadedHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage Turtle chunk reload reattaches a fresh host with the terminal",
            ComputerGlassesHosts.get(UNLOAD_ID) == reloadedHost && reloadedHost.isSessionActive()
                && reloadedHost.getTerminalId() == TERM_UNLOAD
                && GlassesHostRegistry.get(TERM_UNLOAD) == reloadedHost
                && reloadedHost.acceptsUser(player));
        reloadedHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();
    }

    private static void worldReattachChecks(WorldServer world) throws Exception {
        int x = X + 52;
        int computerId = 32011;
        long terminalId = 0x5C0A0007L;
        TurtleFixture fixture = placeTurtle(world, x, computerId, "W5cCovWorld");
        if (fixture == null) {
            GameTestChecks.check("W5c coverage Turtle world fixture exists", false);
            return;
        }
        FakePlayer player = wearer(world, "W5cCovWorldWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, terminalId);
        ComputerBinding.bind(stack, computerId);
        player.inventory.armorInventory[3] = stack;
        setOnline(player);
        GlassesNetworkProbe.ensureSendable(player);
        ComputerGlassesHost host = new ComputerGlassesHost(computerId);
        try {
            host.activate();
            GlassesServerEvents.drainTasksForTest();
            GlassesSurface global = host.getGlobalSurface();
            GlassesSurface privateSurface = host.getPrivateSurface(player);
            int buttonId = global.addButtonWithId(30, 0.0D, 0.0D, 30.0D, 12.0D, "Turtle", null)
                .getId();
            WorldRoot root = global.addWorldRootWithId(31, 0.0D, 0.0D, 0.0D, 0x112233);
            int frameId = root.addFrameWithId(32, 0.0D, 0.0D, 0.0D, 80.0D, 45.0D, 0.25D, null, null)
                .getId();
            int privateAnchorId = privateSurface.addWorldAnchorWithId(33, 1.0D, 2.0D, 3.0D, 0, null)
                .getId();
            int privateButtonId = privateSurface.addButtonWithId(34, 0.0D, 0.0D, 20.0D, 10.0D, "PrivT", null)
                .getId();

            try (GlassesNetworkProbe probe = new GlassesNetworkProbe()) {
                player.inventory.armorInventory[3] = null;
                player.inventory.mainInventory[1] = stack;
                host.refresh();
                boolean absent = host.isSessionActive() && host.getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == null
                    && host.getUsers()
                        .isEmpty()
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(player) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getWorldById(root.getId()) == root
                    && global.getWorldById(frameId) != null
                    && privateSurface.getById(privateButtonId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null;
                GameTestChecks.check(
                    "W5c coverage Turtle temporary glasses absence preserves W3b/W4b surface while unregistering terminal",
                    absent);

                player.inventory.mainInventory[1] = null;
                player.inventory.armorInventory[3] = stack;
                probe.clear();
                host.refresh();
                host.sync();
                boolean globalWorld = false;
                boolean privateWorld = false;
                boolean globalWidget = false;
                boolean privateWidget = false;
                for (GlassesTypedSnapshot snapshot : probe.typedSnapshots(player, terminalId)) {
                    if (snapshot.surfaceType == GlassesSurfaceType.GLOBAL) {
                        globalWorld |= worldEntry(snapshot, root.getId()) != null
                            && worldEntry(snapshot, frameId) != null;
                        globalWidget |= objectEntry(snapshot, buttonId) != null;
                    } else if (snapshot.surfaceType == GlassesSurfaceType.PRIVATE) {
                        privateWorld |= worldEntry(snapshot, privateAnchorId) != null;
                        privateWidget |= objectEntry(snapshot, privateButtonId) != null;
                    }
                }
                boolean reattached = host.isSessionActive() && host.getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == host
                    && host.getUsers()
                        .size() == 1
                    && host.acceptsUser(player)
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(player) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getWorldById(frameId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null
                    && globalWorld
                    && privateWorld
                    && globalWidget
                    && privateWidget;
                GameTestChecks
                    .check("W5c coverage Turtle reattach resends v4 snapshots with W3b and W4b objects", reattached);

                host.addMessage("turtle-notice", 0xFFFFFF, 1.0F);
                host.setHudVisible(true);
                host.onUserDimensionChanged(player);
                boolean dimension = host.isSessionActive() && GlassesHostRegistry.get(terminalId) == host
                    && host.getGlobalSurface() == global
                    && global.getWorldById(frameId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null
                    && host.getMessages()
                        .isEmpty()
                    && !host.isHudVisible();
                GameTestChecks.check(
                    "W5c coverage Turtle dimension change keeps world/widget surfaces while resetting passive HUD",
                    dimension);

                fixture.tile.destroy();
                world.setBlockToAir(x, Y, Z);
                host.deactivate();
                GlassesServerEvents.drainTasksForTest();
                boolean breakCleared = ComputerGlassesHosts.get(computerId) == null
                    && GlassesHostRegistry.get(terminalId) == null
                    && !host.isSessionActive()
                    && host.getTerminalId() == 0L
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty()
                    && host.getPrivateSurface(player)
                        .getWorldObjects()
                        .isEmpty();
                GameTestChecks.check(
                    "W5c coverage Turtle break and host shutdown clear W4b world and W3b widget state",
                    breakCleared);
            }
        } finally {
            host.deactivate();
            GlassesServerEvents.drainTasksForTest();
            GlassesWearers.reset();
            GlassesNetworkProbe.detach(player);
            player.inventory.armorInventory[3] = null;
            player.inventory.mainInventory[1] = null;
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

    // ---------------------------------------------------------------------------------------------------------
    // No Backhand dependency and no test-only class leakage in the Turtle host path.
    // ---------------------------------------------------------------------------------------------------------

    private static void dependencyChecks() {
        boolean clean = true;
        for (Class<?> type : new Class<?>[] { ComputerGlassesHost.class, ComputerGlassesHosts.class,
            GlassesComputerApi.class, GlassesComputerApiFactory.class, GlassesBindingService.class, ItemGlasses.class,
            GlassesServerEvents.class, GlassesHostAdapter.class, GlassesSlots.class }) {
            try {
                String bytecode = classResourceText(type);
                String lower = bytecode.toLowerCase(java.util.Locale.ROOT);
                if (lower.contains("backhand") || lower.contains("org/junit")
                    || lower.contains("org/mockito")
                    || lower.contains("gametest")) {
                    clean = false;
                    System.out.println(GameTestMod.PREFIX + " FAIL W5c dependency check: " + type.getSimpleName());
                }
            } catch (IOException e) {
                clean = false;
            }
        }
        GameTestChecks.check("W5c coverage Turtle host classes have no Backhand or test dependency in bytecode", clean);
    }

    private static String classResourceText(Class<?> type) throws IOException {
        String resource = type.getSimpleName() + ".class";
        InputStream stream = type.getResourceAsStream(resource);
        if (stream == null) {
            return "";
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
        } finally {
            stream.close();
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // W5a fixed-Computer and W5b Pocket regressions.
    // ---------------------------------------------------------------------------------------------------------

    private static void regressionChecks(WorldServer world) {
        FakePlayer fixedWearer = wearer(world, FIXED_WEARER);
        ItemStack fixedGlasses = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(fixedGlasses, TERM_FIXED);
        ComputerBinding.bind(fixedGlasses, FIXED_REGRESSION_ID);
        fixedWearer.inventory.armorInventory[3] = fixedGlasses;
        setOnline(fixedWearer);
        ComputerGlassesHost fixedHost = new ComputerGlassesHost(FIXED_REGRESSION_ID);
        fixedHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5c coverage fixed-Computer host still resolves and registers its terminal",
            fixedHost.isSessionActive() && GlassesHostRegistry.get(TERM_FIXED) == fixedHost
                && fixedHost.acceptsUser(fixedWearer));

        GlassesComputerApi fixedApi = new GlassesComputerApi(new StubComputerAccess(FIXED_REGRESSION_ID), false);
        List<String> fixedMethods = Arrays.asList(fixedApi.getMethodNames());
        GameTestChecks.check(
            "W5c coverage fixed-Computer API keeps the W5a surface without pocket calls",
            !(fixedApi.getHost() instanceof PocketComputerGlassesHost) && !fixedMethods.contains("bind")
                && !fixedMethods.contains("unbind")
                && !fixedMethods.contains("isBound")
                && fixedMethods.contains("getGuid")
                && fixedMethods.contains("getCaptureControl"));
        fixedApi.shutdown();
        fixedHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GlassesWearers.reset();

        int pocketId = 32101;
        FakePlayer pocketHolder = wearer(world, "W5cCovPocketHolder");
        ItemStack pocket = PocketComputerItemFactory.create(pocketId, "W5cCovPocket", ComputerFamily.Normal, false);
        pocketHolder.inventory.mainInventory[0] = pocket;
        setOnline(pocketHolder);
        GlassesComputerApi pocketApi = new GlassesComputerApi(new StubComputerAccess(pocketId));
        GameTestChecks.check(
            "W5c coverage pocket API auto-detection still selects the W5b host",
            pocketApi.getHost() instanceof PocketComputerGlassesHost && Arrays.asList(pocketApi.getMethodNames())
                .contains("bind"));
        GlassesWearers.reset();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------------------

    private static void preloadSpot(WorldServer world, int x) {
        world.getChunkFromBlockCoords(x, Z);
        world.setBlock(x, Y - 1, Z, Blocks.stone);
        world.setBlockToAir(x, Y, Z);
    }

    private static TurtleFixture placeTurtle(WorldServer world, int x, int computerId, String label) {
        preloadSpot(world, x);
        world.setBlock(x, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof TileTurtle)) {
            return null;
        }
        TileTurtle turtle = (TileTurtle) tile;
        if (computerId > 0) {
            turtle.setComputerID(computerId);
        }
        if (label != null) {
            turtle.setLabel(label);
        }
        turtle.getAccess()
            .setDirection(2);
        turtle.getAccess()
            .setSelectedSlot(0);
        turtle.updateEntity();
        ServerComputer computer = track(turtle.getServerComputer());
        if (computer == null) {
            computer = track(turtle.createServerComputer());
        }
        return new TurtleFixture(turtle, computer);
    }

    private static ServerComputer track(ServerComputer computer) {
        if (computer != null) {
            COMPUTERS.add(computer);
        }
        return computer;
    }

    private static int computerId(TurtleFixture fixture) {
        return fixture == null || fixture.computer == null ? -1 : fixture.computer.getID();
    }

    private static FakePlayer wearer(WorldServer world, String name) {
        return FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), name));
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

    private static int addText(ComputerGlassesHost host, double x, double y, String text, int color) {
        try {
            return host.getGlobalSurface()
                .addText(x, y, text, color)
                .getId();
        } catch (dan200.computercraft.api.lua.LuaException e) {
            throw new RuntimeException(e);
        }
    }

    private static void enqueueCapture(EntityPlayerMP player, long terminalId, int type, int key, int character) {
        GlassesCaptureEvents.enqueue(player, new GlassesCaptureMessage(terminalId, type, key, character, 0, 0, 0, 0));
    }

    private static boolean hasOneUserTable(Object[] result) {
        return result != null && result.length > 0 && result[0] instanceof Map && ((Map<?, ?>) result[0]).size() == 1;
    }

    private static Object[] invokeApi(GlassesComputerApi api, String method, Object... args) {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            Object result = api.callMethod(null, index, args);
            if (result instanceof Object[]) {
                return (Object[]) result;
            }
            return new Object[] { result };
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL W5c API call " + method + " threw " + e);
            return null;
        }
    }

    private static Object invokeApiFirst(GlassesComputerApi api, String method, Object... args) {
        Object[] result = invokeApi(api, method, args);
        return result == null || result.length == 0 ? null : result[0];
    }

    private static final class TurtleFixture {

        private final TileTurtle tile;
        private final ServerComputer computer;

        private TurtleFixture(TileTurtle tile, ServerComputer computer) {
            this.tile = tile;
            this.computer = computer;
        }
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();

        private StubComputerAccess(int id) {
            this.id = id;
        }

        private void clearEvents() {
            events.clear();
        }

        private boolean hasEvent(String name) {
            return events.contains(name);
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
        }

        @Override
        public String getAttachmentName() {
            return "w5c-coverage";
        }
    }
}
