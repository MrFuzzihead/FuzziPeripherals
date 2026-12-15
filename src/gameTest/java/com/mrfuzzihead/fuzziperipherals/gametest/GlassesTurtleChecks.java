package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import dan200.computercraft.shared.turtle.core.TurtleBrain;
import dan200.computercraft.shared.turtle.items.ItemTurtleBase;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;

/**
 * W5c game coverage: a real Turtle with computer id 32 binds glasses by right-click, serves the glasses API, keeps
 * the host across teleport, clears and reattaches across chunk unload/reload and break/drop/re-place, uses the
 * last-registered takeover rule for a duplicate labeled Turtle and rejects copied glasses on another Turtle.
 */
final class GlassesTurtleChecks {

    private static final int TURTLE_ID = 32;
    private static final int COPY_TURTLE_ID = 33;
    private static final int Y = 120;
    private static final int Z = 120;
    private static final int START_X = 600;
    private static final int TELEPORT_X = 604;
    private static final int DUPLICATE_X = 616;
    private static final int COPY_X = 632;
    private static final int EVENT_TIMEOUT_TICKS = 240;
    private static final String RESULT_FILE = "/w5c_result";
    private static final String TURTLE_LABEL = "W5cTurtle";

    private static WorldServer world;
    private static FakePlayer wearer;
    private static FakePlayer copier;
    private static ItemStack glassesStack;
    private static ItemStack droppedTurtle;
    private static TileTurtle turtle;
    private static ServerComputer computer;
    private static long terminalId;
    private static int currentX = START_X;
    private static ComputerGlassesHost oldHost;
    private static ComputerGlassesHost duplicateHost;
    private static ComputerGlassesHost copyHost;

    private static int stage;
    private static int ticks;
    private static int settleTicks;
    private static int captureCountBefore;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static String reason;
    private static String result;

    private static boolean bindObserved;
    private static boolean apiServesObserved;
    private static boolean surfaceMessagesHudObserved;
    private static boolean captureObserved;
    private static boolean teleportObserved;
    private static boolean unloadClearedObserved;
    private static boolean reloadReattachedObserved;
    private static boolean breakClearedObserved;
    private static boolean replaceReattachedObserved;
    private static boolean duplicateTakeoverObserved;
    private static boolean oldHostDeniedObserved;
    private static boolean copiedGlassesDeniedObserved;
    private static boolean ownerCaptureDeliveredObserved;
    private static boolean shutdownObserved;

    private GlassesTurtleChecks() {}

    /** Called from the server-started event so the fixture chunks load before any later server tick. */
    static void prepareFixtures(WorldServer serverWorld) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.turtle == null) {
            return;
        }
        for (int x : new int[] { START_X, TELEPORT_X, DUPLICATE_X, COPY_X }) {
            serverWorld.getChunkFromBlockCoords(x, Z);
            serverWorld.setBlock(x, Y - 1, Z, Blocks.stone);
            serverWorld.setBlockToAir(x, Y, Z);
        }
    }

    static boolean isDone() {
        return done;
    }

    static void prepare(WorldServer serverWorld) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.turtle == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        try {
            for (int x : new int[] { START_X, TELEPORT_X, DUPLICATE_X, COPY_X }) {
                world.getChunkFromBlockCoords(x, Z);
                world.setBlock(x, Y - 1, Z, Blocks.stone);
                world.setBlockToAir(x, Y, Z);
            }
            turtle = placeTurtle(START_X, TURTLE_ID, TURTLE_LABEL);
            if (turtle == null) {
                throw new IllegalStateException("real turtle tile missing");
            }
            computer = turtle.createServerComputer();
            if (computer == null || computer.getID() != TURTLE_ID) {
                throw new IllegalStateException(
                    "real turtle computer id mismatch: " + (computer == null ? "null" : computer.getID()));
            }
            turtle.updateEntity();
            wearer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W5cWearer"));
            glassesStack = new ItemStack(ContentRegistry.glasses);
            boolean bound = ((ItemGlasses) glassesStack.getItem())
                .onItemUse(glassesStack, wearer, world, START_X, Y, Z, 1, 0.5F, 0.5F, 0.5F);
            terminalId = TerminalId.get(glassesStack);
            bindObserved = bound && ComputerBinding.getComputerId(glassesStack) == TURTLE_ID && terminalId > 0L;
            wearer.inventory.armorInventory[3] = glassesStack;
            installWearers(wearer);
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
            if (!GlassesPocketComputerChecks.isDone()) {
                return;
            }
            prepare(
                MinecraftServer.getServer()
                    .worldServerForDimension(0));
        }
        if (done || world == null) {
            return;
        }
        refreshResult();
        ComputerGlassesHost host = ComputerGlassesHosts.get(TURTLE_ID);
        switch (stage) {
            case 0:
                if (contains("started=1") && host != null
                    && host.isSessionActive()
                    && GlassesHostRegistry.get(terminalId) == host
                    && host.getUsers()
                        .size() == 1) {
                    queue("status:base");
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the Turtle glasses API and wearer resolution");
                }
                break;
            case 1:
                if (contains("base_ok=true,guid=" + TerminalId.format(terminalId)) && contains("base_users=1")
                    && contains("base_api=true,true")) {
                    apiServesObserved = true;
                    queue("surface:base");
                    stage = 2;
                    ticks = 0;
                } else {
                    timeout("waiting for Turtle glasses status, users and private/capture APIs");
                }
                break;
            case 2:
                if (contains("base_surface=2,text=true,box=true") && contains("base_messages=1")
                    && contains("base_hud=true")
                    && host != null
                    && host.getGlobalSurface()
                        .getAllIds()
                        .size() == 2
                    && host.getMessages()
                        .size() == 1
                    && host.isHudVisible()
                    && host.getHudBackground() == 0x112233) {
                    surfaceMessagesHudObserved = true;
                    enqueueCapture(GlassesCaptureMessage.CAPTURE_START, 0, 0);
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for Turtle surface, messages and HUD");
                }
                break;
            case 3:
                if (contains("capture=1")) {
                    enqueueCapture(GlassesCaptureMessage.KEY_DOWN, 30, 97);
                    stage = 4;
                    ticks = 0;
                } else {
                    timeout("waiting for Turtle glasses_capture");
                }
                break;
            case 4:
                if (contains("keydown=30,97")) {
                    enqueueCapture(GlassesCaptureMessage.CAPTURE_STOP, 0, 0);
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for Turtle glasses_key_down");
                }
                break;
            case 5:
                if (contains("release=1")) {
                    captureObserved = true;
                    if (teleportTurtle()) {
                        stage = 6;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for Turtle glasses_release");
                }
                break;
            case 6:
                if (contains("tp_ok=true,guid=" + TerminalId.format(terminalId)) && contains("tp_users=1")
                    && contains("tp_api=true,true")
                    && ComputerGlassesHosts.get(TURTLE_ID) == oldHost
                    && GlassesHostRegistry.get(terminalId) == oldHost
                    && oldHost != null
                    && oldHost.isSessionActive()
                    && oldHost.getTerminalId() == terminalId
                    && oldHost.acceptsUser(wearer)) {
                    teleportObserved = true;
                    if (unloadTurtleChunk()) {
                        stage = 7;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for station keeping after Turtle teleport");
                }
                break;
            case 7:
                if (!world.theChunkProviderServer.chunkExists(currentX >> 4, Z >> 4) && oldHost != null
                    && !oldHost.isSessionActive()
                    && oldHost.getTerminalId() == 0L
                    && GlassesHostRegistry.get(terminalId) == null
                    && ComputerGlassesHosts.get(TURTLE_ID) == null) {
                    unloadClearedObserved = true;
                    if (reloadTurtleChunk()) {
                        stage = 8;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for chunk unload to clear the Turtle host");
                }
                break;
            case 8:
                if (contains("started=1") && ComputerGlassesHosts.get(TURTLE_ID) != null
                    && ComputerGlassesHosts.get(TURTLE_ID) != oldHost
                    && ComputerGlassesHosts.get(TURTLE_ID)
                        .isSessionActive()
                    && GlassesHostRegistry.get(terminalId) == ComputerGlassesHosts.get(TURTLE_ID)) {
                    queue("status:reload");
                    stage = 81;
                    ticks = 0;
                } else {
                    timeout("waiting for the reloaded Turtle chunk to reattach");
                }
                break;
            case 81:
                if (contains("reload_ok=true,guid=" + TerminalId.format(terminalId)) && contains("reload_users=1")
                    && contains("reload_api=true,true")) {
                    reloadReattachedObserved = true;
                    queue("surface:reload");
                    stage = 9;
                    ticks = 0;
                } else {
                    timeout("waiting for reloaded Turtle status after chunk reload");
                }
                break;
            case 9:
                if (contains("reload_surface=2,text=true,box=true") && contains("reload_messages=1")
                    && contains("reload_hud=true")) {
                    if (breakAndDropTurtle()) {
                        stage = 10;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for the reloaded Turtle to serve the glasses surface");
                }
                break;
            case 10:
                if (world.isAirBlock(currentX, Y, Z) && droppedTurtle != null
                    && GlassesHostRegistry.get(terminalId) == null
                    && ComputerGlassesHosts.get(TURTLE_ID) == null) {
                    breakClearedObserved = true;
                    if (replaceTurtle()) {
                        stage = 11;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for breaking the Turtle to clear the host");
                }
                break;
            case 11:
                if (contains("started=1") && ComputerGlassesHosts.get(TURTLE_ID) != null
                    && ComputerGlassesHosts.get(TURTLE_ID) != oldHost
                    && ComputerGlassesHosts.get(TURTLE_ID)
                        .isSessionActive()
                    && GlassesHostRegistry.get(terminalId) == ComputerGlassesHosts.get(TURTLE_ID)) {
                    queue("status:replace");
                    stage = 111;
                    ticks = 0;
                } else {
                    timeout("waiting for the replaced Turtle to reattach");
                }
                break;
            case 111:
                if (contains("replace_ok=true,guid=" + TerminalId.format(terminalId)) && contains("replace_users=1")
                    && contains("replace_api=true,true")) {
                    replaceReattachedObserved = true;
                    oldHost = ComputerGlassesHosts.get(TURTLE_ID);
                    queue("quit");
                    stage = 12;
                    ticks = 0;
                } else {
                    timeout("waiting for replaced Turtle status after re-place");
                }
                break;
            case 12:
                if (contains("quit=1")) {
                    if (placeDuplicateTurtle()) {
                        stage = 13;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for the replaced Turtle script to stop before duplicate placement");
                }
                break;
            case 13:
                if (contains("started=1") && ComputerGlassesHosts.get(TURTLE_ID) != null
                    && ComputerGlassesHosts.get(TURTLE_ID) != oldHost
                    && GlassesHostRegistry.get(terminalId) == ComputerGlassesHosts.get(TURTLE_ID)
                    && ComputerGlassesHosts.get(TURTLE_ID)
                        .isSessionActive()) {
                    queue("status:dup");
                    stage = 131;
                    ticks = 0;
                } else {
                    timeout("waiting for duplicate Turtle last-registered takeover");
                }
                break;
            case 131:
                duplicateHost = ComputerGlassesHosts.get(TURTLE_ID);
                if (contains("dup_ok=true,guid=" + TerminalId.format(terminalId)) && contains("dup_users=1")
                    && duplicateHost != null
                    && duplicateHost != oldHost
                    && GlassesHostRegistry.get(terminalId) == duplicateHost
                    && duplicateHost.isSessionActive()
                    && duplicateHost.getTerminalId() == terminalId
                    && duplicateHost.acceptsUser(wearer)) {
                    duplicateTakeoverObserved = true;
                    oldHostDeniedObserved = oldHost != null && !oldHost.isSessionActive()
                        && oldHost.getTerminalId() == 0L
                        && !oldHost.hasComputers()
                        && !oldHost.acceptsUser(wearer)
                        && oldHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty()
                        && oldHost.getMessages()
                            .isEmpty()
                        && !oldHost.isHudVisible();
                    if (placeCopyGlassesScenario()) {
                        stage = 14;
                        ticks = 0;
                    }
                } else {
                    timeout("waiting for duplicate Turtle status and takeover");
                }
                break;
            case 14:
                copyHost = ComputerGlassesHosts.get(COPY_TURTLE_ID);
                if (copyHost != null && !copyHost.isSessionActive()
                    && duplicateHost != null
                    && duplicateHost.isSessionActive()
                    && duplicateHost.getTerminalId() == terminalId
                    && duplicateHost.acceptsUser(wearer)
                    && !duplicateHost.acceptsUser(copier)
                    && !copyHost.acceptsUser(copier)
                    && duplicateHost.getUsers()
                        .size() == 1) {
                    copiedGlassesDeniedObserved = true;
                    captureCountBefore = countOccurrences(result, "capture=1");
                    enqueueFor(copier, GlassesCaptureMessage.CAPTURE_START, 0, 0);
                    GlassesCaptureEvents.drainForTest();
                    settleTicks = 3;
                    stage = 15;
                    ticks = 0;
                } else {
                    timeout("waiting for copied glasses to be denied terminal access");
                }
                break;
            case 15:
                if (++ticks >= settleTicks) {
                    if (countOccurrences(result, "capture=1") == captureCountBefore) {
                        enqueueFor(wearer, GlassesCaptureMessage.CAPTURE_START, 0, 0);
                        GlassesCaptureEvents.drainForTest();
                        stage = 16;
                        ticks = 0;
                    } else {
                        fail("copied glasses produced a capture event");
                    }
                }
                break;
            case 16:
                if (countOccurrences(result, "capture=1") > captureCountBefore) {
                    ownerCaptureDeliveredObserved = true;
                    shutdownTurtles();
                    stage = 17;
                    ticks = 0;
                } else {
                    timeout("waiting for the owner's Turtle capture event");
                }
                break;
            case 17:
                if (ComputerGlassesHosts.get(TURTLE_ID) == null && ComputerGlassesHosts.get(COPY_TURTLE_ID) == null
                    && GlassesHostRegistry.get(terminalId) == null
                    && (oldHost == null || !oldHost.isSessionActive())
                    && (duplicateHost == null || !duplicateHost.isSessionActive())
                    && (copyHost == null || !copyHost.isSessionActive())) {
                    shutdownObserved = true;
                    done = true;
                    cleanup();
                } else {
                    timeout("waiting for Turtle shutdown cleanup");
                }
                break;
            default:
                break;
        }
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
            GameTestChecks.check("W5c Turtle glasses host failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W5c Turtle setup: " + reason);
            }
            return;
        }
        GameTestChecks.check("W5c real Turtle prepared with computer id 32", !failed);
        GameTestChecks.check("W5c right-click bound glasses to the Turtle with a terminal", bindObserved);
        GameTestChecks
            .check("W5c Turtle glasses API serves the wearer, private surface and capture control", apiServesObserved);
        GameTestChecks.check("W5c Turtle glasses API serves surface, messages and HUD", surfaceMessagesHudObserved);
        GameTestChecks.check("W5c Turtle glasses API received capture, key and release input", captureObserved);
        GameTestChecks.check("W5c teleport kept the same Turtle host identity, session and terminal", teleportObserved);
        GameTestChecks
            .check("W5c chunk unload cleared the Turtle host, terminal and client state", unloadClearedObserved);
        GameTestChecks.check(
            "W5c chunk reload reattached a fresh Turtle host and preserved the terminal",
            reloadReattachedObserved);
        GameTestChecks.check("W5c breaking the Turtle cleared the stale host", breakClearedObserved);
        GameTestChecks.check(
            "W5c drop/re-place reattached the labeled Turtle with the same computer and terminal",
            replaceReattachedObserved);
        GameTestChecks
            .check("W5c duplicate labeled Turtle item used last-registered takeover", duplicateTakeoverObserved);
        GameTestChecks
            .check("W5c old Turtle host cannot retain terminal or client access after takeover", oldHostDeniedObserved);
        GameTestChecks.check("W5c copied glasses do not duplicate Turtle terminal access", copiedGlassesDeniedObserved);
        GameTestChecks
            .check("W5c owning Turtle wearer capture still reaches the active host", ownerCaptureDeliveredObserved);
        GameTestChecks.check("W5c Turtle shutdown cleared all hosts and terminal state", shutdownObserved);
        GameTestChecks
            .check("W5c Turtle glasses host test completed without timeout", done && !failed && shutdownObserved);
        if (failed || !done || !shutdownObserved) {
            System.out.println(
                GameTestMod.PREFIX + " FAIL W5c Turtle glasses host: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " W5c Turtle result: " + result);
            }
        }
    }

    private static TileTurtle placeTurtle(int x, int computerId, String label) {
        world.getChunkFromBlockCoords(x, Z);
        world.setBlock(x, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, Y, Z);
        if (!(tile instanceof TileTurtle)) {
            return null;
        }
        TileTurtle turtleTile = (TileTurtle) tile;
        turtleTile.setComputerID(computerId);
        turtleTile.setLabel(label);
        turtleTile.getAccess()
            .setDirection(2);
        turtleTile.getAccess()
            .setSelectedSlot(0);
        return turtleTile;
    }

    private static boolean teleportTurtle() {
        if (!(turtle.getAccess() instanceof TurtleBrain)) {
            fail("real Turtle did not expose a TurtleBrain");
            return false;
        }
        ComputerGlassesHost hostBefore = ComputerGlassesHosts.get(TURTLE_ID);
        boolean moved = turtle.getAccess()
            .teleportTo(world, TELEPORT_X, Y, Z);
        TileEntity movedTile = world.getTileEntity(TELEPORT_X, Y, Z);
        if (!moved || !(movedTile instanceof TileTurtle)) {
            fail("Turtle teleport did not move the real tile");
            return false;
        }
        if (world.getBlock(START_X, Y, Z) != Blocks.air) {
            fail("Turtle teleport left the old tile in place");
            return false;
        }
        TileTurtle movedTurtle = (TileTurtle) movedTile;
        ServerComputer movedComputer = movedTurtle.getServerComputer();
        if (hostBefore == null || movedComputer == null
            || ComputerGlassesHosts.get(TURTLE_ID) != hostBefore
            || GlassesHostRegistry.get(terminalId) != hostBefore
            || hostBefore.getTerminalId() != terminalId
            || movedTurtle.getComputer()
                .getID() != TURTLE_ID) {
            fail("Turtle teleport changed host identity or computer id");
            return false;
        }
        oldHost = hostBefore;
        turtle = movedTurtle;
        computer = movedComputer;
        currentX = TELEPORT_X;
        result = null;
        queue("status:tp");
        return true;
    }

    private static boolean unloadTurtleChunk() {
        int chunkX = currentX >> 4;
        int chunkZ = Z >> 4;
        world.getChunkFromChunkCoords(chunkX, chunkZ)
            .setChunkModified();
        world.theChunkProviderServer.unloadAllChunks();
        world.theChunkProviderServer.unloadQueuedChunks();
        return true;
    }

    private static boolean reloadTurtleChunk() {
        int chunkX = currentX >> 4;
        int chunkZ = Z >> 4;
        world.getChunkFromChunkCoords(chunkX, chunkZ);
        TileEntity reloaded = world.getTileEntity(currentX, Y, Z);
        if (!(reloaded instanceof TileTurtle)) {
            fail("reloaded chunk did not restore the Turtle tile");
            return false;
        }
        turtle = (TileTurtle) reloaded;
        ServerComputer reloadedComputer = turtle.getServerComputer();
        if (reloadedComputer == null) {
            reloadedComputer = turtle.createServerComputer();
        }
        if (reloadedComputer == null) {
            fail("reloaded Turtle did not create a ServerComputer");
            return false;
        }
        if (reloadedComputer.getID() != TURTLE_ID) {
            fail("reloaded Turtle lost computer id 32: " + reloadedComputer.getID());
            return false;
        }
        turtle.updateEntity();
        computer = reloadedComputer;
        result = null;
        if (!"W5cTurtle".equals(
            turtle.getComputer()
                .getLabel())) {
            fail(
                "reloaded Turtle lost its label: " + turtle.getComputer()
                    .getLabel());
            return false;
        }
        return true;
    }

    private static boolean breakAndDropTurtle() {
        List<ItemStack> drops = new ArrayList<>();
        turtle.getDroppedItems(drops, 0, false, false);
        if (drops.isEmpty()) {
            fail("breaking the labeled Turtle produced no drop");
            return false;
        }
        droppedTurtle = drops.get(0);
        if (!(droppedTurtle.getItem() instanceof ItemTurtleBase)
            || ((ItemTurtleBase) droppedTurtle.getItem()).getComputerID(droppedTurtle) != TURTLE_ID
            || !TURTLE_LABEL.equals(((ItemTurtleBase) droppedTurtle.getItem()).getLabel(droppedTurtle))) {
            fail("dropped Turtle did not keep its label and computer id 32");
            return false;
        }
        world.setBlockToAir(currentX, Y, Z);
        result = null;
        return true;
    }

    private static boolean replaceTurtle() {
        if (!(droppedTurtle.getItem() instanceof ItemTurtleBase)) {
            fail("dropped Turtle item is not an ItemTurtleBase");
            return false;
        }
        ItemTurtleBase item = (ItemTurtleBase) droppedTurtle.getItem();
        boolean placed = item.placeBlockAt(droppedTurtle, wearer, world, currentX, Y, Z, 1, 0.5F, 0.5F, 0.5F, 0);
        TileEntity placedTile = world.getTileEntity(currentX, Y, Z);
        if (!placed || !(placedTile instanceof TileTurtle)) {
            fail("could not re-place the dropped Turtle");
            return false;
        }
        TileTurtle placedTurtle = (TileTurtle) placedTile;
        ServerComputer placedComputer = placedTurtle.createServerComputer();
        if (placedComputer == null || placedComputer.getID() != TURTLE_ID) {
            fail("re-placed Turtle did not restore computer id 32");
            return false;
        }
        if (!TURTLE_LABEL.equals(placedComputer.getLabel())) {
            fail("re-placed Turtle did not restore its label: " + placedComputer.getLabel());
            return false;
        }
        placedTurtle.updateEntity();
        writeStartup(placedComputer);
        computer = placedComputer;
        turtle = placedTurtle;
        result = null;
        computer.turnOn();
        return true;
    }

    private static boolean placeDuplicateTurtle() {
        ItemStack duplicate = droppedTurtle.copy();
        if (!(duplicate.getItem() instanceof ItemTurtleBase)) {
            fail("duplicate Turtle item missing");
            return false;
        }
        ItemTurtleBase item = (ItemTurtleBase) duplicate.getItem();
        boolean placed = item.placeBlockAt(duplicate, wearer, world, DUPLICATE_X, Y, Z, 1, 0.5F, 0.5F, 0.5F, 0);
        TileEntity tile = world.getTileEntity(DUPLICATE_X, Y, Z);
        if (!placed || !(tile instanceof TileTurtle)) {
            fail("could not place the duplicate Turtle");
            return false;
        }
        TileTurtle duplicateTurtle = (TileTurtle) tile;
        ServerComputer duplicateComputer = duplicateTurtle.createServerComputer();
        if (duplicateComputer == null || duplicateComputer.getID() != TURTLE_ID) {
            fail("duplicate Turtle did not restore computer id 32");
            return false;
        }
        duplicateTurtle.updateEntity();
        writeStartup(duplicateComputer);
        computer = duplicateComputer;
        result = null;
        duplicateComputer.turnOn();
        return true;
    }

    private static boolean placeCopyGlassesScenario() {
        ItemStack copyItem = TurtleItemFactory
            .create(COPY_TURTLE_ID, "W5cTurtleCopy", null, ComputerFamily.Normal, null, null, 0, null, null);
        if (copyItem == null || !(copyItem.getItem() instanceof ItemTurtleBase)) {
            fail("could not create the copied Turtle item");
            return false;
        }
        ItemTurtleBase item = (ItemTurtleBase) copyItem.getItem();
        boolean placed = item.placeBlockAt(copyItem, wearer, world, COPY_X, Y, Z, 1, 0.5F, 0.5F, 0.5F, 0);
        TileEntity tile = world.getTileEntity(COPY_X, Y, Z);
        if (!placed || !(tile instanceof TileTurtle)) {
            fail("could not place the copied-glasses Turtle");
            return false;
        }
        TileTurtle copyTurtle = (TileTurtle) tile;
        ServerComputer copyComputer = copyTurtle.createServerComputer();
        if (copyComputer == null || copyComputer.getID() != COPY_TURTLE_ID) {
            fail("copied Turtle did not get computer id 33");
            return false;
        }
        copyTurtle.updateEntity();
        writeStartup(copyComputer);
        copyComputer.turnOn();
        copier = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W5cCopier"));
        ItemStack copiedGlasses = glassesStack.copy();
        ComputerBinding.bind(copiedGlasses, COPY_TURTLE_ID);
        if (TerminalId.get(copiedGlasses) != terminalId) {
            fail("copied glasses did not preserve the terminal id");
            return false;
        }
        copier.inventory.armorInventory[3] = copiedGlasses;
        installWearers(wearer, copier);
        copyHost = null;
        return true;
    }

    private static void shutdownTurtles() {
        world.setBlockToAir(TELEPORT_X, Y, Z);
        world.setBlockToAir(DUPLICATE_X, Y, Z);
        world.setBlockToAir(COPY_X, Y, Z);
        world.setBlockToAir(START_X, Y, Z);
        computer = null;
        result = null;
    }

    private static void enqueueCapture(int type, int key, int character) {
        enqueueFor(wearer, type, key, character);
    }

    private static void enqueueFor(EntityPlayerMP player, int type, int key, int character) {
        GlassesCaptureEvents.enqueue(player, new GlassesCaptureMessage(terminalId, type, key, character, 0, 0, 0, 0));
    }

    private static void installWearers(EntityPlayerMP... players) {
        final List<EntityPlayerMP> online = Arrays.asList(players);
        GlassesWearers.setSource(new GlassesWearers.Source() {

            @Override
            public List<EntityPlayerMP> online() {
                return online;
            }
        });
    }

    private static void queue(String command) {
        ServerComputer target = computer;
        if (target == null) {
            fail("Turtle ServerComputer is missing");
            return;
        }
        target.queueEvent("w5c", new Object[] { command });
    }

    private static boolean contains(String marker) {
        return result != null && result.contains(marker);
    }

    private static int countOccurrences(String text, String needle) {
        if (text == null || needle == null || needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static void refreshResult() {
        ServerComputer target = computer;
        if (target == null) {
            return;
        }
        try {
            dan200.computercraft.core.filesystem.FileSystem fileSystem = target.getAPIEnvironment()
                .getFileSystem();
            if (fileSystem == null || !fileSystem.exists(RESULT_FILE)) {
                return;
            }
            dan200.computercraft.core.filesystem.IMountedFileNormal file = fileSystem.openForRead(RESULT_FILE);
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

    private static void writeStartup(ServerComputer serverComputer) {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end", "w(\"started=1\")",
            "local function reportStatus(tag)", "  local ok, guid = pcall(function() return glasses.getGuid() end)",
            "  w(tag .. \"_ok=\" .. tostring(ok) .. \",guid=\" .. tostring(ok and guid or \"error\"))",
            "  local okUsers, users = pcall(function() return glasses.getUsers() end)",
            "  w(tag .. \"_users=\" .. tostring(okUsers and #users or -1))",
            "  local okPrivate, privateSurface = pcall(function() return glasses.getPrivateSurface(\"W5cWearer\") end)",
            "  local okCapture, captureControl = pcall(function() return glasses.getCaptureControl(\"W5cWearer\") end)",
            "  w(tag .. \"_api=\" .. tostring(okPrivate and privateSurface ~= nil) .. \",\" .. tostring(okCapture and captureControl ~= nil))",
            "end", "local function reportSurface(tag)",
            "  local ok, surface = pcall(function() return glasses.getGlobalSurface() end)", "  if ok then",
            "    local okText = pcall(function() surface.addText(4, 4, \"w5c\") end)",
            "    local okBox = pcall(function() surface.addBox(8, 8, 20, 10, 0x336699) end)",
            "    w(tag .. \"_surface=\" .. tostring(#surface.getAllIds()) .. \",text=\" .. tostring(okText) .. \",box=\" .. tostring(okBox))",
            "    glasses.sync()", "  else w(tag .. \"_surfaceerror=\" .. tostring(surface)) end",
            "  local okMessage = pcall(function() return glasses.addMessage(\"w5c\", 0xFFFFFF, 1.0) end)",
            "  local okMessages, messages = pcall(function() return glasses.getMessages() end)",
            "  w(tag .. \"_messages=\" .. tostring(okMessage and okMessages and #messages or -1))",
            "  local okHud = pcall(function() glasses.setHudBackground(0x112233, 0.5) glasses.setHudVisible(true) end)",
            "  w(tag .. \"_hud=\" .. tostring(okHud))", "end", "while true do", "  local t = { os.pullEvent() }",
            "  local e = t[1]", "  if e == \"w5c\" then", "    local cmd = t[2]",
            "    if cmd == \"status:base\" then reportStatus(\"base\")",
            "    elseif cmd == \"status:tp\" then reportStatus(\"tp\")",
            "    elseif cmd == \"status:reload\" then reportStatus(\"reload\")",
            "    elseif cmd == \"status:replace\" then reportStatus(\"replace\")",
            "    elseif cmd == \"status:dup\" then reportStatus(\"dup\")",
            "    elseif cmd == \"surface:base\" then reportSurface(\"base\")",
            "    elseif cmd == \"surface:reload\" then reportSurface(\"reload\")",
            "    elseif cmd == \"quit\" then w(\"quit=1\") out.close() return end",
            "  elseif e == \"glasses_capture\" then w(\"capture=1\")",
            "  elseif e == \"glasses_key_down\" then w(\"keydown=\" .. tostring(t[5]) .. \",\" .. tostring(t[6]))",
            "  elseif e == \"glasses_release\" then w(\"release=1\")", "  end", "end" };
        String script = String.join("\n", lines);
        try {
            OutputStream file = serverComputer.getRootMount()
                .openForWrite("startup.lua");
            if (file == null) {
                throw new IllegalStateException("could not open startup.lua");
            }
            file.write(script.getBytes(StandardCharsets.UTF_8));
            file.flush();
            file.close();
        } catch (Exception e) {
            fail("startup script: " + e);
        }
    }

    private static void fail(String message) {
        reason = message;
        failed = true;
        done = true;
        cleanup();
    }

    private static void cleanup() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        world.setBlockToAir(TELEPORT_X, Y, Z);
        world.setBlockToAir(DUPLICATE_X, Y, Z);
        world.setBlockToAir(COPY_X, Y, Z);
        world.setBlockToAir(START_X, Y, Z);
        if (wearer != null && wearer.inventory != null) {
            wearer.inventory.armorInventory[3] = null;
            wearer.inventory.mainInventory[0] = null;
        }
        if (copier != null && copier.inventory != null) {
            copier.inventory.armorInventory[3] = null;
            copier.inventory.mainInventory[0] = null;
        }
        GlassesCaptureEvents.drainForTest();
        wearer = null;
        copier = null;
        turtle = null;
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
