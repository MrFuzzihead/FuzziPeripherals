package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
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
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionCache;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GroupObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * W3b dedicated-server coverage: synchronous widget input/state/codec checks against a real debug host, then a real
 * ComputerCraft computer exercising config gating, creation/update/delete and validation errors, typed snapshot v3,
 * host sync, W3a passive state, W2 capture events alongside W3b widget events, private isolation/overlap, removed
 * focus cleanup, config-off input drop and shutdown teardown.
 */
final class GlassesWidgetCoverageChecks {

    private static final int SYNC_X = 84;
    private static final int ASYNC_X = 88;
    private static final int Y = 120;
    private static final int Z = 22;
    private static final int SETTLE_TICKS = 8;
    private static final int EVENT_TIMEOUT_TICKS = 240;
    private static final String ASYNC_RESULT_FILE = "/w3b_cov_result";

    private GlassesWidgetCoverageChecks() {}

    /** Synchronous server-thread coverage included in the main game check pass. */
    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glassesDebugHost == null
            || ContentRegistry.glasses == null
            || !(world instanceof WorldServer)) {
            return;
        }
        WorldServer serverWorld = (WorldServer) world;
        boolean oldEnabled = Config.glassesWidgetsEnabled;
        TileGlassesDebugHost host = null;
        FakePlayer wearer = null;
        FakePlayer stranger = null;
        FakePlayer other = null;
        try {
            Config.glassesWidgetsEnabled = true;
            GlassesCaptureEvents.drainForTest();
            serverWorld.setBlock(SYNC_X, Y - 1, Z, Blocks.stone);
            serverWorld.setBlock(SYNC_X, Y, Z, ContentRegistry.glassesDebugHost, 0, 3);
            TileEntity tile = serverWorld.getTileEntity(SYNC_X, Y, Z);
            if (!(tile instanceof TileGlassesDebugHost)) {
                GameTestChecks.check("glasses w3b coverage sync debug host tile exists", false);
                return;
            }
            host = (TileGlassesDebugHost) tile;
            long terminalId = host.getOrCreateTerminalId();
            if (GlassesHostRegistry.get(terminalId) != host) {
                host.validate();
            }
            GameTestChecks.check(
                "glasses w3b coverage sync debug host is registered by terminal",
                terminalId > 0L && GlassesHostRegistry.get(terminalId) == host);

            wearer = FakePlayerFactory.get(serverWorld, new GameProfile(UUID.randomUUID(), "W3bSyncWearer"));
            stranger = FakePlayerFactory.get(serverWorld, new GameProfile(UUID.randomUUID(), "W3bSyncStranger"));
            other = FakePlayerFactory.get(serverWorld, new GameProfile(UUID.randomUUID(), "W3bSyncOther"));
            ItemStack glasses = new ItemStack(ContentRegistry.glasses);
            TerminalId.set(glasses, terminalId);
            wearer.inventory.armorInventory[3] = glasses;
            ItemStack otherGlasses = new ItemStack(ContentRegistry.glasses);
            TerminalId.set(otherGlasses, terminalId + 1L);
            other.inventory.armorInventory[3] = otherGlasses;

            GlassesSurface global = host.getGlobalSurface();
            GlassesSurface privateSurface = host.getPrivateSurface(wearer);
            ButtonObject button = global.addButtonWithId(101, 10, 10, 40, 12, "OK", 0x112233);
            TextFieldObject field = global.addTextFieldWithId(102, 10, 30, 60, 12, "abc", 8, 0x445566);
            ButtonObject disabledButton = global.addButtonWithId(103, 10, 50, 40, 12, "Off", null);
            disabledButton.setDisabled(true);
            TextFieldObject disabledField = global.addTextFieldWithId(104, 10, 70, 60, 12, "off", 8, null);
            disabledField.setDisabled(true);
            ButtonObject overlapGlobal = global.addButtonWithId(105, 80, 10, 40, 12, "GlobalOverlap", 0x223344);
            TextFieldObject removalField = global.addTextFieldWithId(106, 10, 90, 60, 12, "rm", 8, null);
            ButtonObject overlapPrivate = privateSurface
                .addButtonWithId(201, 80, 10, 40, 12, "PrivateOverlap", 0x665544);
            TextFieldObject privateField = privateSurface.addTextFieldWithId(202, 80, 30, 60, 12, "priv", 8, 0x776655);

            String guid = TerminalId.format(terminalId);
            String name = wearer.getCommandSenderName();
            String uuid = wearer.getUniqueID()
                .toString();
            RecordingComputer recording = new RecordingComputer();
            host.addComputer(recording);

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
            GameTestChecks.check(
                "glasses w3b coverage sync widget click without capture start is dropped",
                recording.eventCount == 0 && host.getActiveWidget(wearer) == null
                    && host.getWidgetFocus(wearer) == null);

            enqueueCapture(wearer, terminalId, GlassesCaptureMessage.CAPTURE_START);
            GlassesCaptureEvents.drainForTest();
            boolean captureStarted = "glasses_capture".equals(recording.lastEvent)
                && host.isWidgetCaptureActive(wearer);
            recording.clear();
            GameTestChecks.check("glasses w3b coverage sync capture start activates widget capture", captureStarted);

            queueClick(wearer, terminalId + 1L, 20, 15);
            GlassesWidgetEvents.enqueue(
                stranger,
                new GlassesWidgetInputMessage(
                    terminalId,
                    GlassesWidgetInputMessage.CLICK,
                    GlassesSurfaceType.GLOBAL,
                    0,
                    20,
                    15,
                    1,
                    ""));
            GlassesWidgetEvents.enqueue(
                other,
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
            queueClick(wearer, terminalId, 20, 55);
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                104,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            GameTestChecks.check(
                "glasses w3b coverage sync wrong terminal, stranger, wrong wearer and disabled widgets are ignored",
                recording.eventCount == 0 && host.getWidgetFocus(wearer) == null
                    && host.getActiveWidget(wearer) == null);

            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean focusExact = matches(
                recording,
                "glasses_widget_focus",
                guid,
                name,
                uuid,
                102,
                "global",
                "text_field");
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "wrong");
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.SUBMIT,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "");
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.BLUR,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean wrongFocusIgnored = recording.eventCount == 0 && host.getWidgetFocus(wearer) != null
                && host.getWidgetFocus(wearer)
                    .getWidgetId() == 102
                && "abc".equals(field.getText());

            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "hello");
            GlassesCaptureEvents.drainForTest();
            boolean textExact = matches(recording, "glasses_widget_text", guid, name, uuid, 102, "global", "hello")
                && "hello".equals(field.getText());
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.SUBMIT,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean submitExact = matches(recording, "glasses_widget_submit", guid, name, uuid, 102, "global", "hello");
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.BLUR,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean blurExact = matches(recording, "glasses_widget_blur", guid, name, uuid, 102, "global", "text_field")
                && host.getWidgetFocus(wearer) == null;
            GameTestChecks.check(
                "glasses w3b coverage sync focus, text, submit and blur exact args with wrong-focus rejection",
                focusExact && wrongFocusIgnored && textExact && submitExact && blurExact);

            recording.clear();
            queueClick(wearer, terminalId, 20, 15);
            GlassesCaptureEvents.drainForTest();
            boolean clickExact = matches(
                recording,
                "glasses_widget_click",
                guid,
                name,
                uuid,
                101,
                "global",
                "button",
                20,
                15,
                1)
                && new GlassesWidgetFocus(terminalId, GlassesSurfaceType.GLOBAL, 101)
                    .equals(host.getActiveWidget(wearer));
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.RELEASE,
                GlassesSurfaceType.GLOBAL,
                101,
                20,
                15,
                1,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean releaseExact = recording.eventCount == 0 && host.getActiveWidget(wearer) == null;
            GameTestChecks.check(
                "glasses w3b coverage sync click and release exact payload and active cleanup",
                clickExact && releaseExact);

            recording.clear();
            queueClick(wearer, terminalId, 90, 15);
            GlassesCaptureEvents.drainForTest();
            boolean privateOverlap = matches(
                recording,
                "glasses_widget_click",
                guid,
                name,
                uuid,
                201,
                "private",
                "button",
                90,
                15,
                1)
                && host.getGlobalSurface()
                    .getById(105) == overlapGlobal
                && host.getPrivateSurface(wearer)
                    .getById(201) == overlapPrivate
                && host.getGlobalSurface()
                    .getById(201) == null;
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.RELEASE,
                GlassesSurfaceType.PRIVATE,
                201,
                90,
                15,
                1,
                "");
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.PRIVATE,
                202,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            boolean privateFocus = matches(
                recording,
                "glasses_widget_focus",
                guid,
                name,
                uuid,
                202,
                "private",
                "text_field")
                && host.getPrivateSurface(wearer)
                    .getById(202) == privateField;
            GameTestChecks.check(
                "glasses w3b coverage sync private widget overlays global and stays isolated",
                privateOverlap && privateFocus);

            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "");
            queueClick(wearer, terminalId, 20, 95);
            GlassesCaptureEvents.drainForTest();
            boolean removalArmed = host.getWidgetFocus(wearer) != null && host.getWidgetFocus(wearer)
                .getWidgetId() == 106
                && host.getActiveWidget(wearer) != null
                && host.getActiveWidget(wearer)
                    .getWidgetId() == 106;
            boolean removed = host.getGlobalSurface()
                .remove(106);
            boolean removedCleared = removed && host.getWidgetFocus(wearer) == null
                && host.getActiveWidget(wearer) == null;
            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "gone");
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.SUBMIT,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "");
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.BLUR,
                GlassesSurfaceType.GLOBAL,
                106,
                0,
                0,
                0,
                "");
            GlassesCaptureEvents.drainForTest();
            GameTestChecks.check(
                "glasses w3b coverage sync removed focused widget clears focus/active and ignores later input",
                removalArmed && removedCleared && recording.eventCount == 0 && removalField.getId() == 106);

            Config.glassesWidgetsEnabled = false;
            recording.clear();
            queueClick(wearer, terminalId, 20, 15);
            GlassesCaptureEvents.drainForTest();
            boolean configOffInputDropped = recording.eventCount == 0;
            GlassesSurface gateSurface = new GlassesSurface(terminalId);
            boolean gateSurfaceRejected = false;
            try {
                gateSurface.addButton(0, 0, 10, 10, "off", null);
            } catch (LuaException e) {
                gateSurfaceRejected = e.getMessage() != null && e.getMessage()
                    .contains("disabled");
            }
            try {
                gateSurface.addTextField(0, 0, 10, 10, "off", 8, null);
            } catch (LuaException e) {
                gateSurfaceRejected = gateSurfaceRejected && e.getMessage() != null
                    && e.getMessage()
                        .contains("disabled");
            }
            ByteBuf gateBuffer = Unpooled.buffer();
            GlassesTypedSnapshotCodec.encode(gateSurface, 1, gateBuffer);
            int gateVersion = gateBuffer.getUnsignedShort(4);
            GlassesTypedSnapshot gateSnapshot = GlassesTypedSnapshotCodec.decode(gateBuffer);
            boolean configOffSnapshotV2 = gateVersion == GlassesTypedSnapshotCodec.VERSION_2
                && gateSnapshot.objects.isEmpty();
            Config.glassesWidgetsEnabled = true;
            GameTestChecks.check(
                "glasses w3b coverage sync config-off drops input and keeps widget-free snapshot v2",
                configOffInputDropped && gateSurfaceRejected && configOffSnapshotV2);

            recording.clear();
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "");
            queueClick(wearer, terminalId, 20, 15);
            GlassesCaptureEvents.drainForTest();
            boolean detachArmed = host.getWidgetFocus(wearer) != null && host.getActiveWidget(wearer) != null
                && host.isWidgetCaptureActive(wearer);
            host.onUserDetached(wearer);
            boolean detachCleared = host.getWidgetFocus(wearer) == null && host.getActiveWidget(wearer) == null
                && !host.isWidgetCaptureActive(wearer);
            enqueueCapture(wearer, terminalId, GlassesCaptureMessage.CAPTURE_START);
            queueWidget(
                wearer,
                terminalId,
                GlassesWidgetInputMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                102,
                0,
                0,
                0,
                "");
            queueClick(wearer, terminalId, 20, 15);
            GlassesCaptureEvents.drainForTest();
            boolean teardownArmed = host.getWidgetFocus(wearer) != null && host.getActiveWidget(wearer) != null
                && host.isWidgetCaptureActive(wearer);
            host.invalidate();
            boolean teardownCleared = GlassesHostRegistry.get(terminalId) == null && host.getWidgetFocus(wearer) == null
                && host.getActiveWidget(wearer) == null
                && !host.isWidgetCaptureActive(wearer);
            GameTestChecks.check(
                "glasses w3b coverage sync detach and host teardown clear focus, active and capture",
                detachArmed && detachCleared && teardownArmed && teardownCleared);
        } catch (Throwable t) {
            GameTestChecks.check("glasses w3b coverage sync checks completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w3b coverage sync exception: " + t);
            t.printStackTrace();
        } finally {
            if (host != null && GlassesHostRegistry.get(host.getTerminalId()) == host) {
                host.invalidate();
            }
            serverWorld.setBlockToAir(SYNC_X, Y, Z);
            if (wearer != null) {
                wearer.inventory.armorInventory[3] = null;
            }
            if (other != null) {
                other.inventory.armorInventory[3] = null;
            }
            GlassesCaptureEvents.drainForTest();
            Config.glassesWidgetsEnabled = oldEnabled;
        }
    }

    private static boolean matches(RecordingComputer recording, String event, Object... expected) {
        if (!event.equals(recording.lastEvent) || recording.lastArgs.length != expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (!expected[i].equals(recording.lastArgs[i])) {
                return false;
            }
        }
        return true;
    }

    private static final class RecordingComputer implements IComputerAccess {

        private String lastEvent;
        private Object[] lastArgs = new Object[0];
        private int eventCount;

        private void clear() {
            lastEvent = null;
            lastArgs = new Object[0];
            eventCount = 0;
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
            return 29;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            lastEvent = event;
            lastArgs = args == null ? new Object[0] : args.clone();
            eventCount++;
        }

        @Override
        public String getAttachmentName() {
            return "w3b-coverage";
        }
    }

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static FakePlayer wearer;
    private static FakePlayer stranger;
    private static FakePlayer other;
    private static ItemStack glassesStack;
    private static ItemStack otherGlassesStack;
    private static long terminalId;
    private static int computerId = -1;
    private static ComputerGlassesHost activeHost;
    private static int stage;
    private static int ticks;
    private static int widgetEventsBaseline;
    private static int captureStartCount;
    private static int focus71Count;
    private static boolean oldWidgetsEnabled;
    private static int oldMaxWidgets;
    private static int oldMaxObjects;
    private static int oldMaxLabel;
    private static int oldMaxText;
    private static int oldMaxInputsPerSecond;
    private static int oldMaxInputBytes;
    private static int oldMaxComposed;
    private static int oldInputEventsPerTick;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static String reason;
    private static String result;
    private static String expectedGuid;
    private static String expectedPlayer;
    private static String expectedUuid;

    private static boolean gateOffObserved;
    private static boolean gateOffSnapshotV2;
    private static boolean capWidgetsObserved;
    private static boolean capObjectsObserved;
    private static boolean buildObserved;
    private static boolean validationErrorsObserved;
    private static boolean snapshotV3Observed;
    private static boolean w3aObserved;
    private static boolean noCaptureRejected;
    private static boolean noCaptureStateClean;
    private static boolean captureStarted;
    private static boolean w2Observed;
    private static boolean duringCaptureRejected;
    private static boolean focusObserved;
    private static boolean wrongFocusRejected;
    private static boolean textObserved;
    private static boolean submitObserved;
    private static boolean blurObserved;
    private static boolean clickObserved;
    private static boolean releaseCleared;
    private static boolean privateObserved;
    private static boolean removeObserved;
    private static boolean configOffInputDropped;
    private static boolean stopCleared;
    private static boolean shutdownArmed;
    private static boolean shutdownCleared;
    private static boolean privateOverlapObserved;
    private static boolean privateOnlyObserved;
    private static boolean privateFieldObserved;

    /** Runs after the earlier shared-wearer fixtures finish so the fake wearer source is not contended. */
    static void prepare(WorldServer serverWorld) {
        oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        oldMaxWidgets = Config.glassesMaxWidgets;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxLabel = Config.glassesMaxWidgetLabelLength;
        oldMaxText = Config.glassesMaxWidgetTextLength;
        oldMaxInputsPerSecond = Config.glassesMaxWidgetInputsPerSecond;
        oldMaxInputBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxComposed = Config.glassesMaxComposedCoordinate;
        oldInputEventsPerTick = Config.glassesInputEventsPerTick;
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.computer == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        computerBlock = ComputerCraft.Blocks.computer;
        Config.glassesWidgetsEnabled = false;
        Config.glassesMaxWidgets = 32;
        Config.glassesMaxObjects = 256;
        Config.glassesMaxWidgetLabelLength = 128;
        Config.glassesMaxWidgetTextLength = 128;
        Config.glassesMaxWidgetInputsPerSecond = 1000;
        Config.glassesMaxWidgetInputBytes = 1024;
        Config.glassesMaxComposedCoordinate = 32768;
        Config.glassesInputEventsPerTick = 64;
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

            wearer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W3bCovWearer"));
            stranger = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W3bCovStranger"));
            other = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W3bCovOther"));
            glassesStack = new ItemStack(ContentRegistry.glasses);
            ComputerBinding.bind(glassesStack, computerId);
            terminalId = TerminalId.get(glassesStack);
            ((ItemGlasses) glassesStack.getItem()).setTerminalId(glassesStack, terminalId);
            wearer.inventory.armorInventory[3] = glassesStack;
            otherGlassesStack = new ItemStack(ContentRegistry.glasses);
            ComputerBinding.bind(otherGlassesStack, computerId);
            TerminalId.set(otherGlassesStack, terminalId + 1L);
            other.inventory.armorInventory[3] = otherGlassesStack;
            GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(wearer));
            expectedGuid = TerminalId.format(terminalId);
            expectedPlayer = wearer.getCommandSenderName();
            expectedUuid = wearer.getUniqueID()
                .toString();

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
            if (!GlassesWidgetChecks.isDone()) {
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
                    && contains("global_result=true")) {
                    activeHost = GlassesHostRegistry.get(terminalId) instanceof ComputerGlassesHost
                        ? (ComputerGlassesHost) GlassesHostRegistry.get(terminalId)
                        : null;
                    queueCommand("gateoff");
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer W3b coverage script to become ready");
                }
                break;
            case 1:
                if (contains("gateoff_done=1")) {
                    gateOffObserved = hasMarkerWith("gateoff_button=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_buttonid=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_field=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_fieldid=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_groupbutton=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_groupfield=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_hostbutton=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_hostfield=false|", "Glasses widgets are disabled")
                        && hasMarkerWith("gateoff_focus=false|", "Glasses widgets are disabled")
                        && contains("gateoff_sync=true")
                        && contains("gateoff_ids=0")
                        && activeHost != null
                        && activeHost.isSessionActive()
                        && activeHost.getTerminalId() == terminalId
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty();
                    gateOffSnapshotV2 = activeHost != null && activeHost.getGlobalSurface() != null
                        && snapshotVersion(activeHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_2
                        && decode(activeHost.getGlobalSurface()).objects.isEmpty();
                    Config.glassesWidgetsEnabled = true;
                    Config.glassesMaxWidgets = 2;
                    Config.glassesMaxObjects = 256;
                    queueCommand("capwidgets");
                    stage = 2;
                    ticks = 0;
                } else {
                    timeout("waiting for config-off widget rejection markers");
                }
                break;
            case 2:
                if (contains("capwidgets_done=1")) {
                    capWidgetsObserved = hasMarkerWith("capw_third=false|", "Surface has reached its widget limit")
                        && hasMarkerWith("capw_group=false|", "Surface has reached its widget limit")
                        && contains("capw_ids=0")
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty();
                    Config.glassesMaxWidgets = 32;
                    Config.glassesMaxObjects = 1;
                    queueCommand("capobjects");
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for widget cap LuaError markers");
                }
                break;
            case 3:
                if (contains("capobjects_done=1")) {
                    capObjectsObserved = hasMarkerWith("capo_second=false|", "Surface has reached its object limit")
                        && contains("capo_ids=0")
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty();
                    Config.glassesMaxWidgets = oldMaxWidgets;
                    Config.glassesMaxObjects = oldMaxObjects;
                    queueCommand("build");
                    stage = 4;
                    ticks = 0;
                } else {
                    timeout("waiting for object cap LuaError markers");
                }
                break;
            case 4:
                if (contains("build=ok")) {
                    observeBuild();
                    queueCommand("w3a");
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for the real computer widget build script");
                }
                break;
            case 5:
                if (contains("w3a_done=1") && contains("w3a_msg=1,1")) {
                    w3aObserved = contains("w3a_msg=1,1") && activeHost.getMessages()
                        .size() == 1
                        && "w3b-cov".equals(
                            activeHost.getMessages()
                                .get(0).text)
                        && activeHost.getMessages()
                            .get(0).color == 0xABCDEF
                        && Math.abs(
                            activeHost.getMessages()
                                .get(0).alpha - 0.5F)
                            < 0.001F
                        && activeHost.getHudBackground() == 0x123456
                        && Math.abs(activeHost.getHudBackgroundAlpha() - 0.75F) < 0.001F
                        && activeHost.isHudVisible();
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    queueClick(wearer, terminalId, 50, 170);
                    queueClick(wearer, terminalId + 1L, 50, 170);
                    queueClick(stranger, terminalId, 50, 170);
                    queueClick(other, terminalId, 50, 170);
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 6;
                    ticks = 0;
                } else {
                    timeout("waiting for W3a message and HUD markers");
                }
                break;
            case 6:
                if (++ticks < SETTLE_TICKS) {
                    break;
                }
                noCaptureRejected = countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline;
                noCaptureStateClean = activeHost.getWidgetFocus(wearer) == null
                    && activeHost.getActiveWidget(wearer) == null
                    && !activeHost.isWidgetCaptureActive(wearer);
                enqueueCapture(wearer, terminalId, GlassesCaptureMessage.CAPTURE_START);
                stage = 7;
                ticks = 0;
                break;
            case 7:
                if (contains(captureStartMarker()) && activeHost.isWidgetCaptureActive(wearer)) {
                    captureStarted = true;
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    enqueueCapture(wearer, terminalId, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0);
                    enqueueCapture(wearer, terminalId, GlassesCaptureMessage.KEY_UP, 30, 0, 0, 0, 0, 0);
                    enqueueCapture(wearer, terminalId, GlassesCaptureMessage.MOUSE_SCROLL, 0, 0, 2, 2, 1, 0);
                    enqueueCapture(wearer, terminalId, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 50, 170, 0, 1);
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.CLICK,
                        GlassesSurfaceType.GLOBAL,
                        0,
                        130,
                        208,
                        1,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        GlassesSurfaceType.GLOBAL,
                        73,
                        0,
                        0,
                        0,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.CLICK,
                        GlassesSurfaceType.GLOBAL,
                        0,
                        130,
                        238,
                        1,
                        "");
                    queueClick(wearer, terminalId + 1L, 50, 170);
                    queueClick(stranger, terminalId, 50, 170);
                    queueClick(other, terminalId, 50, 170);
                    GlassesCaptureEvents.drainForTest();
                    stage = 8;
                    ticks = 0;
                } else {
                    timeout("waiting for capture start on the real computer");
                }
                break;
            case 8:
                if (++ticks < SETTLE_TICKS) {
                    break;
                }
                w2Observed = contains(
                    expected(
                        "glasses_key_down",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "30",
                        "97",
                        "0",
                        "0",
                        "0",
                        "0"))
                    && contains(
                        expected(
                            "glasses_key_up",
                            expectedGuid,
                            expectedPlayer,
                            expectedUuid,
                            "30",
                            "0",
                            "0",
                            "0",
                            "0",
                            "0"))
                    && contains(
                        expected(
                            "glasses_mouse_scroll",
                            expectedGuid,
                            expectedPlayer,
                            expectedUuid,
                            "0",
                            "0",
                            "2",
                            "2",
                            "1",
                            "0"))
                    && contains(
                        expected(
                            "glasses_component_mouse_down",
                            expectedGuid,
                            expectedPlayer,
                            expectedUuid,
                            "70",
                            "global",
                            "50",
                            "170",
                            "1"));
                duringCaptureRejected = countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline
                    && activeHost.getWidgetFocus(wearer) == null
                    && activeHost.getActiveWidget(wearer) == null
                    && activeHost.isWidgetCaptureActive(wearer);
                queueWidget(
                    wearer,
                    terminalId,
                    GlassesWidgetInputMessage.FOCUS,
                    GlassesSurfaceType.GLOBAL,
                    71,
                    0,
                    0,
                    0,
                    "");
                GlassesCaptureEvents.drainForTest();
                stage = 9;
                ticks = 0;
                break;
            case 9:
                if (contains(focusMarker(71, "global", "text_field"))) {
                    focusObserved = new GlassesWidgetFocus(terminalId, GlassesSurfaceType.GLOBAL, 71)
                        .equals(activeHost.getWidgetFocus(wearer));
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.TEXT,
                        GlassesSurfaceType.GLOBAL,
                        2,
                        0,
                        0,
                        0,
                        "wrong");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.SUBMIT,
                        GlassesSurfaceType.GLOBAL,
                        2,
                        0,
                        0,
                        0,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.BLUR,
                        GlassesSurfaceType.GLOBAL,
                        2,
                        0,
                        0,
                        0,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.TEXT,
                        GlassesSurfaceType.GLOBAL,
                        73,
                        0,
                        0,
                        0,
                        "nope");
                    GlassesCaptureEvents.drainForTest();
                    stage = 10;
                    ticks = 0;
                } else {
                    timeout("waiting for the first field focus event");
                }
                break;
            case 10:
                if (++ticks < SETTLE_TICKS) {
                    break;
                }
                Object field71 = activeHost.getGlobalSurface()
                    .getById(71);
                wrongFocusRejected = countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline
                    && activeHost.getWidgetFocus(wearer) != null
                    && activeHost.getWidgetFocus(wearer)
                        .getWidgetId() == 71
                    && field71 instanceof TextFieldObject
                    && "abcd".equals(((TextFieldObject) field71).getText());
                queueWidget(
                    wearer,
                    terminalId,
                    GlassesWidgetInputMessage.TEXT,
                    GlassesSurfaceType.GLOBAL,
                    71,
                    0,
                    0,
                    0,
                    "hello");
                GlassesCaptureEvents.drainForTest();
                stage = 11;
                ticks = 0;
                break;
            case 11:
                if (contains(
                    expected(
                        "glasses_widget_text",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "71",
                        "global",
                        "hello"))) {
                    Object field = activeHost.getGlobalSurface()
                        .getById(71);
                    textObserved = field instanceof TextFieldObject
                        && "hello".equals(((TextFieldObject) field).getText());
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.SUBMIT,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 12;
                    ticks = 0;
                } else {
                    timeout("waiting for the field text event");
                }
                break;
            case 12:
                if (contains(
                    expected(
                        "glasses_widget_submit",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "71",
                        "global",
                        "hello"))) {
                    submitObserved = true;
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.BLUR,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 13;
                    ticks = 0;
                } else {
                    timeout("waiting for the field submit event");
                }
                break;
            case 13:
                if (contains(
                    expected(
                        "glasses_widget_blur",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "71",
                        "global",
                        "text_field"))) {
                    blurObserved = activeHost.getWidgetFocus(wearer) == null;
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    queueClick(wearer, terminalId, 50, 170);
                    GlassesCaptureEvents.drainForTest();
                    stage = 14;
                    ticks = 0;
                } else {
                    timeout("waiting for the field blur event");
                }
                break;
            case 14:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "70",
                        "global",
                        "button",
                        "50",
                        "170",
                        "1"))) {
                    clickObserved = new GlassesWidgetFocus(terminalId, GlassesSurfaceType.GLOBAL, 70)
                        .equals(activeHost.getActiveWidget(wearer));
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.RELEASE,
                        GlassesSurfaceType.GLOBAL,
                        70,
                        50,
                        170,
                        1,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 15;
                    ticks = 0;
                } else {
                    timeout("waiting for the button click event");
                }
                break;
            case 15:
                if (++ticks < 3) {
                    break;
                }
                releaseCleared = activeHost.getActiveWidget(wearer) == null
                    && countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline;
                queueClick(wearer, terminalId, 50, 280);
                GlassesCaptureEvents.drainForTest();
                stage = 16;
                ticks = 0;
                break;
            case 16:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "90",
                        "private",
                        "button",
                        "50",
                        "280",
                        "1"))) {
                    privateOverlapObserved = new GlassesWidgetFocus(terminalId, GlassesSurfaceType.PRIVATE, 90)
                        .equals(activeHost.getActiveWidget(wearer))
                        && activeHost.getGlobalSurface()
                            .getById(74) != null
                        && activeHost.getPrivateSurface(wearer)
                            .getById(90) != null;
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.RELEASE,
                        GlassesSurfaceType.PRIVATE,
                        90,
                        50,
                        280,
                        1,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    boolean released = activeHost.getActiveWidget(wearer) == null;
                    queueClick(wearer, terminalId + 1L, 260, 280);
                    queueClick(wearer, terminalId, 260, 280);
                    GlassesCaptureEvents.drainForTest();
                    privateOverlapObserved = privateOverlapObserved && released;
                    stage = 17;
                    ticks = 0;
                } else {
                    timeout("waiting for the private overlap click event");
                }
                break;
            case 17:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "91",
                        "private",
                        "button",
                        "260",
                        "280",
                        "1"))) {
                    privateOnlyObserved = new GlassesWidgetFocus(terminalId, GlassesSurfaceType.PRIVATE, 91)
                        .equals(activeHost.getActiveWidget(wearer));
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.RELEASE,
                        GlassesSurfaceType.PRIVATE,
                        91,
                        260,
                        280,
                        1,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        GlassesSurfaceType.PRIVATE,
                        92,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 18;
                    ticks = 0;
                } else {
                    timeout("waiting for the private-only click event");
                }
                break;
            case 18:
                if (contains(focusMarker(92, "private", "text_field"))) {
                    privateFieldObserved = new GlassesWidgetFocus(terminalId, GlassesSurfaceType.PRIVATE, 92)
                        .equals(activeHost.getWidgetFocus(wearer));
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.TEXT,
                        GlassesSurfaceType.PRIVATE,
                        92,
                        0,
                        0,
                        0,
                        "pw");
                    GlassesCaptureEvents.drainForTest();
                    stage = 19;
                    ticks = 0;
                } else {
                    timeout("waiting for the private field focus event");
                }
                break;
            case 19:
                if (contains(
                    expected(
                        "glasses_widget_text",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "92",
                        "private",
                        "pw"))) {
                    Object field = activeHost.getPrivateSurface(wearer)
                        .getById(92);
                    privateFieldObserved = privateFieldObserved && field instanceof TextFieldObject
                        && "pw".equals(((TextFieldObject) field).getText());
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.BLUR,
                        GlassesSurfaceType.PRIVATE,
                        92,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 20;
                    ticks = 0;
                } else {
                    timeout("waiting for the private field text event");
                }
                break;
            case 20:
                if (contains(
                    expected(
                        "glasses_widget_blur",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "92",
                        "private",
                        "text_field"))) {
                    privateFieldObserved = privateFieldObserved && activeHost.getWidgetFocus(wearer) == null;
                    focus71Count = countOccurrences(result, focusMarker(71, "global", "text_field"));
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 21;
                    ticks = 0;
                } else {
                    timeout("waiting for the private field blur event");
                }
                break;
            case 21:
                if (countOccurrences(result, focusMarker(71, "global", "text_field")) > focus71Count) {
                    queueClick(wearer, terminalId, 40, 70);
                    GlassesCaptureEvents.drainForTest();
                    stage = 22;
                    ticks = 0;
                } else {
                    timeout("waiting for the second field focus event");
                }
                break;
            case 22:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "71",
                        "global",
                        "text_field",
                        "40",
                        "70",
                        "1"))) {
                    boolean armed = activeHost.getWidgetFocus(wearer) != null && activeHost.getWidgetFocus(wearer)
                        .getWidgetId() == 71
                        && activeHost.getActiveWidget(wearer) != null
                        && activeHost.getActiveWidget(wearer)
                            .getWidgetId() == 71;
                    removeObserved = armed;
                    queueCommand("removefocused");
                    stage = 23;
                    ticks = 0;
                } else {
                    timeout("waiting for the focused field click event");
                }
                break;
            case 23:
                if (contains("removedfocus=true")) {
                    removeObserved = removeObserved && activeHost.getWidgetFocus(wearer) == null
                        && activeHost.getActiveWidget(wearer) == null
                        && activeHost.getGlobalSurface()
                            .getById(71) == null;
                    widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.TEXT,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "gone");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.SUBMIT,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.BLUR,
                        GlassesSurfaceType.GLOBAL,
                        71,
                        0,
                        0,
                        0,
                        "");
                    GlassesCaptureEvents.drainForTest();
                    stage = 24;
                    ticks = 0;
                } else {
                    timeout("waiting for the focused widget removal command");
                }
                break;
            case 24:
                if (++ticks < SETTLE_TICKS) {
                    break;
                }
                removeObserved = removeObserved
                    && countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline;
                Config.glassesWidgetsEnabled = false;
                widgetEventsBaseline = countOccurrences(result, "event=glasses_widget_");
                queueClick(wearer, terminalId, 50, 170);
                GlassesCaptureEvents.drainForTest();
                stage = 25;
                ticks = 0;
                break;
            case 25:
                if (++ticks < SETTLE_TICKS) {
                    break;
                }
                configOffInputDropped = countOccurrences(result, "event=glasses_widget_") == widgetEventsBaseline
                    && activeHost.isWidgetCaptureActive(wearer);
                Config.glassesWidgetsEnabled = true;
                queueWidget(
                    wearer,
                    terminalId,
                    GlassesWidgetInputMessage.FOCUS,
                    GlassesSurfaceType.GLOBAL,
                    70,
                    0,
                    0,
                    0,
                    "");
                queueClick(wearer, terminalId, 50, 170);
                GlassesCaptureEvents.drainForTest();
                boolean stopArmed = activeHost.getWidgetFocus(wearer) != null
                    && activeHost.getActiveWidget(wearer) != null
                    && activeHost.isWidgetCaptureActive(wearer);
                enqueueCapture(wearer, terminalId, GlassesCaptureMessage.CAPTURE_STOP);
                GlassesCaptureEvents.drainForTest();
                stopCleared = stopArmed && activeHost.getWidgetFocus(wearer) == null
                    && activeHost.getActiveWidget(wearer) == null
                    && !activeHost.isWidgetCaptureActive(wearer);
                captureStartCount = countOccurrences(result, captureStartMarker());
                enqueueCapture(wearer, terminalId, GlassesCaptureMessage.CAPTURE_START);
                GlassesCaptureEvents.drainForTest();
                stage = 26;
                ticks = 0;
                break;
            case 26:
                if (contains(
                    expected(
                        "glasses_release",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "0",
                        "0",
                        "0",
                        "0",
                        "0",
                        "0"))
                    && countOccurrences(result, captureStartMarker()) > captureStartCount
                    && activeHost.isWidgetCaptureActive(wearer)) {
                    stopCleared = stopCleared && true;
                    queueWidget(
                        wearer,
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        GlassesSurfaceType.GLOBAL,
                        74,
                        0,
                        0,
                        0,
                        "");
                    queueClick(wearer, terminalId, 50, 170);
                    GlassesCaptureEvents.drainForTest();
                    shutdownArmed = activeHost.getWidgetFocus(wearer) != null && activeHost.getWidgetFocus(wearer)
                        .getWidgetId() == 74
                        && activeHost.getActiveWidget(wearer) != null
                        && activeHost.getActiveWidget(wearer)
                            .getWidgetId() == 70
                        && activeHost.isWidgetCaptureActive(wearer);
                    queueCommand("stop");
                    stage = 27;
                    ticks = 0;
                } else {
                    timeout("waiting for capture stop/restart markers");
                }
                break;
            case 27:
                if (contains("done=1")) {
                    computer.shutdown();
                    stage = 28;
                    ticks = 0;
                } else {
                    timeout("waiting for the W3b coverage script to stop");
                }
                break;
            case 28:
                if (GlassesHostRegistry.get(terminalId) == null && ComputerGlassesHosts.get(computerId) == null) {
                    shutdownCleared = activeHost != null && !activeHost.isSessionActive()
                        && activeHost.getTerminalId() == 0L
                        && activeHost.getWidgetFocus(wearer) == null
                        && activeHost.getActiveWidget(wearer) == null
                        && !activeHost.isWidgetCaptureActive(wearer)
                        && activeHost.getGlobalSurface()
                            .getAllIds()
                            .isEmpty()
                        && !activeHost.hasComputers();
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host or widget state survived the W3b coverage computer shutdown");
                }
                break;
            default:
                break;
        }
    }

    private static void observeBuild() {
        buildObserved = contains("build_auto=true,true") && contains("build_button70=70,true,GlobalHit2,5596791")
            && contains("build_field71=71,true,abcd,10")
            && contains("build_removed=true,false")
            && contains("build_group=80,81,82,80,80")
            && contains("build_private=90,91,92")
            && contains("build_sync=true");
        validationErrorsObserved = hasMarkerWith(
            "err_label_add=false|",
            "Button label exceeds the maximum length of 128")
            && hasMarkerWith("err_label_set=false|", "Button label exceeds the maximum length of 128")
            && hasMarkerWith("err_label_group=false|", "Button label exceeds the maximum length of 128")
            && hasMarkerWith("err_maxlen_add0=false|", "Text field maxLength must be between 1 and 128")
            && hasMarkerWith("err_maxlen_add129=false|", "Text field maxLength must be between 1 and 128")
            && hasMarkerWith("err_maxlen_set0=false|", "Text field maxLength must be between 1 and 128")
            && hasMarkerWith("err_maxlen_set129=false|", "Text field maxLength must be between 1 and 128")
            && hasMarkerWith("err_maxlen_current=false|", "Current text exceeds the new maxLength")
            && hasMarkerWith("err_text_long=false|", "Text field text exceeds the maximum length of 10 characters")
            && hasMarkerWith("err_text_control=false|", "Text field text must not contain control characters")
            && hasMarkerWith("err_pos_nan=false|", "Position must be finite")
            && hasMarkerWith("err_size_neg=false|", "Widget size must be finite and non-negative")
            && hasMarkerWith("err_size_big=false|", "Widget size must not exceed 32768")
            && hasMarkerWith("err_size_inf=false|", "Widget size must be finite and non-negative")
            && hasMarkerWith("err_pos_set_nan=false|", "Position must be finite")
            && hasMarkerWith("err_type_button=false|", "Object id 70 is already used by a different object type")
            && hasMarkerWith("err_type_field=false|", "Object id 71 is already used by a different object type");
        boolean hostState = activeHost != null && activeHost.isSessionActive()
            && activeHost.getTerminalId() == terminalId
            && activeHost.getGlobalSurface()
                .getById(70) instanceof ButtonObject
            && "GlobalHit2".equals(
                ((ButtonObject) activeHost.getGlobalSurface()
                    .getById(70)).getLabel())
            && ((ButtonObject) activeHost.getGlobalSurface()
                .getById(70)).getBackground() == 0x556677
            && activeHost.getGlobalSurface()
                .getById(71) instanceof TextFieldObject
            && "abcd".equals(
                ((TextFieldObject) activeHost.getGlobalSurface()
                    .getById(71)).getText())
            && ((TextFieldObject) activeHost.getGlobalSurface()
                .getById(71)).getMaxLength() == 10
            && ((ButtonObject) activeHost.getGlobalSurface()
                .getById(72)).isDisabled()
            && ((TextFieldObject) activeHost.getGlobalSurface()
                .getById(73)).isDisabled()
            && activeHost.getGlobalSurface()
                .getById(74) instanceof ButtonObject
            && activeHost.getGlobalSurface()
                .getById(75) == null
            && activeHost.getGlobalSurface()
                .getById(80) instanceof GroupObject
            && activeHost.getGlobalSurface()
                .getById(81) instanceof ButtonObject
            && activeHost.getGlobalSurface()
                .getById(81)
                .getParentId() == 80
            && activeHost.getGlobalSurface()
                .getById(82) instanceof TextFieldObject
            && activeHost.getGlobalSurface()
                .getById(82)
                .getParentId() == 80
            && activeHost.getPrivateSurface(wearer)
                .getById(90) instanceof ButtonObject
            && activeHost.getPrivateSurface(wearer)
                .getById(91) instanceof ButtonObject
            && activeHost.getPrivateSurface(wearer)
                .getById(92) instanceof TextFieldObject;
        buildObserved = buildObserved && hostState;
        snapshotV3Observed = snapshotVersion(activeHost.getGlobalSurface()) == GlassesTypedSnapshotCodec.VERSION_3
            && snapshotVersion(activeHost.getPrivateSurface(wearer)) == GlassesTypedSnapshotCodec.VERSION_3;
        if (snapshotV3Observed) {
            GlassesTypedSnapshot global = decode(activeHost.getGlobalSurface());
            GlassesTypedSnapshot privateSnapshot = decode(activeHost.getPrivateSurface(wearer));
            GlassesObjectEntry button70 = findEntry(global, 70);
            GlassesObjectEntry field71 = findEntry(global, 71);
            GlassesObjectEntry disabledButton = findEntry(global, 72);
            GlassesObjectEntry disabledField = findEntry(global, 73);
            GlassesObjectEntry groupField = findEntry(global, 82);
            snapshotV3Observed = button70 != null && button70.type == GlassesObjectEntry.BUTTON
                && "GlobalHit2".equals(button70.text)
                && button70.color == 0x556677
                && !button70.disabled
                && field71 != null
                && field71.type == GlassesObjectEntry.TEXT_FIELD
                && "abcd".equals(field71.text)
                && field71.maxLength == 10
                && field71.color == 0x8899AA
                && disabledButton != null
                && disabledButton.type == GlassesObjectEntry.BUTTON
                && disabledButton.disabled
                && disabledField != null
                && disabledField.type == GlassesObjectEntry.TEXT_FIELD
                && disabledField.disabled
                && groupField != null
                && groupField.parentId == 80
                && findEntry(privateSnapshot, 90) != null
                && findEntry(privateSnapshot, 90).type == GlassesObjectEntry.BUTTON
                && findEntry(privateSnapshot, 92) != null
                && findEntry(privateSnapshot, 92).type == GlassesObjectEntry.TEXT_FIELD;
        }
    }

    private static GlassesObjectEntry findEntry(GlassesTypedSnapshot snapshot, int id) {
        for (GlassesObjectEntry entry : snapshot.objects) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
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

    private static GlassesTypedSnapshot decode(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
            return GlassesTypedSnapshotCodec.decode(buffer);
        } finally {
            buffer.release();
        }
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
            GameTestChecks.check("glasses w3b coverage real computer fixture failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W3b coverage setup: " + reason);
            }
            return;
        }
        GameTestChecks.check("glasses w3b coverage real computer fixture prepared", !failed);
        GameTestChecks.check(
            "glasses w3b coverage real computer rejects all widget creation while the flag is off",
            gateOffObserved);
        GameTestChecks.check(
            "glasses w3b coverage config-off real host emits a widget-free version 2 snapshot",
            gateOffSnapshotV2);
        GameTestChecks.check(
            "glasses w3b coverage real computer surfaces widget and object cap errors as LuaErrors",
            capWidgetsObserved && capObjectsObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer creates updates deletes and syncs root group and explicit-id widgets",
            buildObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer surfaces label maxLength geometry and type errors as LuaErrors",
            validationErrorsObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer widget surface snapshots encode as version 3",
            snapshotV3Observed);
        GameTestChecks.check("glasses w3b coverage real computer keeps W3a messages and HUD state green", w3aObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer drops widget input before capture start",
            noCaptureRejected && noCaptureStateClean);
        GameTestChecks.check(
            "glasses w3b coverage real computer accepts capture start and activates widget capture",
            captureStarted);
        GameTestChecks.check(
            "glasses w3b coverage real computer receives W2 capture events alongside W3b widget events",
            w2Observed && focusObserved && textObserved && submitObserved && blurObserved && clickObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer rejects disabled wrong-terminal stranger and wrong-wearer input",
            duringCaptureRejected);
        GameTestChecks.check(
            "glasses w3b coverage real computer focus exact args and wrong-focus/disabled input rejection",
            focusObserved && wrongFocusRejected);
        GameTestChecks.check(
            "glasses w3b coverage real computer text event exact args update authoritative field state",
            textObserved);
        GameTestChecks.check("glasses w3b coverage real computer submit event carries exact args", submitObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer blur event exact args clear focus",
            blurObserved && activeHost != null);
        GameTestChecks.check(
            "glasses w3b coverage real computer click and release exact payloads clear active widget",
            clickObserved && releaseCleared);
        GameTestChecks.check(
            "glasses w3b coverage real computer isolates private widgets and prioritizes private overlap",
            privateOverlapObserved && privateOnlyObserved && privateFieldObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer removed focused widget clears focus/active and later input",
            removeObserved);
        GameTestChecks.check(
            "glasses w3b coverage real computer config-off drops widget input during active capture",
            configOffInputDropped);
        GameTestChecks
            .check("glasses w3b coverage real computer capture stop clears focus active and capture", stopCleared);
        GameTestChecks.check(
            "glasses w3b coverage real computer shutdown clears focus active capture host and surfaces",
            shutdownArmed && shutdownCleared);
        boolean finished = done && !failed
            && gateOffObserved
            && gateOffSnapshotV2
            && capWidgetsObserved
            && capObjectsObserved
            && buildObserved
            && validationErrorsObserved
            && snapshotV3Observed
            && w3aObserved
            && noCaptureRejected
            && noCaptureStateClean
            && captureStarted
            && w2Observed
            && duringCaptureRejected
            && focusObserved
            && wrongFocusRejected
            && textObserved
            && submitObserved
            && blurObserved
            && clickObserved
            && releaseCleared
            && privateOverlapObserved
            && privateOnlyObserved
            && privateFieldObserved
            && removeObserved
            && configOffInputDropped
            && stopCleared
            && shutdownArmed
            && shutdownCleared;
        GameTestChecks.check("glasses w3b coverage real computer test completed without timeout", finished);
        if (failed || !done || !finished) {
            System.out
                .println(GameTestMod.PREFIX + " FAIL glasses w3b coverage: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " glasses w3b coverage result: " + result);
            }
        }
    }

    private static void queueCommand(String command) {
        if (computer == null) {
            fail("computer was not created");
            return;
        }
        computer.queueEvent("w3b_cmd", new Object[] { command });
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

    private static String focusMarker(int widgetId, String surface, String widgetType) {
        return expected(
            "glasses_widget_focus",
            expectedGuid,
            expectedPlayer,
            expectedUuid,
            String.valueOf(widgetId),
            surface,
            widgetType);
    }

    private static String captureStartMarker() {
        return expected("glasses_capture", expectedGuid, expectedPlayer, expectedUuid, "0", "0", "0", "0", "0", "0");
    }

    private static String expected(String event, String... args) {
        StringBuilder builder = new StringBuilder("event=").append(event);
        for (String arg : args) {
            builder.append('|')
                .append(arg);
        }
        return builder.toString();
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

    private static void queueClick(EntityPlayerMP player, long targetTerminal, int mouseX, int mouseY) {
        queueWidget(
            player,
            targetTerminal,
            GlassesWidgetInputMessage.CLICK,
            GlassesSurfaceType.GLOBAL,
            0,
            mouseX,
            mouseY,
            1,
            "");
    }

    private static void queueWidget(EntityPlayerMP player, long targetTerminal, int action,
        GlassesSurfaceType surfaceType, int widgetId, int mouseX, int mouseY, int button, String text) {
        GlassesWidgetEvents.enqueue(
            player,
            new GlassesWidgetInputMessage(targetTerminal, action, surfaceType, widgetId, mouseX, mouseY, button, text));
    }

    private static void enqueueCapture(EntityPlayerMP player, long targetTerminal, int type) {
        enqueueCapture(player, targetTerminal, type, 0, 0, 0, 0, 0, 0);
    }

    private static void enqueueCapture(EntityPlayerMP player, long targetTerminal, int type, int key, int character,
        int mouseX, int mouseY, int wheel, int button) {
        GlassesCaptureEvents.enqueue(
            player,
            new GlassesCaptureMessage(targetTerminal, type, key, character, mouseX, mouseY, wheel, button));
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + ASYNC_RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end", "local function logEvent(t)",
            "  local parts = {}", "  for i = 2, #t do parts[#parts + 1] = tostring(t[i]) end",
            "  w(\"event=\" .. tostring(t[1]) .. \"|\" .. table.concat(parts, \"|\"))", "end", "w(\"started=1\")",
            "w(\"glasses=\" .. tostring(glasses ~= nil))", "local guid = \"0\"", "for i = 1, 100 do",
            "  local ok, value = pcall(function() return glasses.getGuid() end)",
            "  if ok and value ~= \"0\" then guid = value break end", "  sleep(0.05)", "end", "w(\"guid=\" .. guid)",
            "local ready = false", "for i = 1, 100 do",
            "  local ok, users = pcall(function() return glasses.getUsers() end)",
            "  if ok and type(users) == \"table\" and #users > 0 then ready = true break end", "  sleep(0.05)", "end",
            "w(\"users_ready=\" .. tostring(ready))", "w(\"ready=1\")", "w(\"pre_global=1\")",
            "local okGlobal, globalOrErr = pcall(function() return glasses.getGlobalSurface() end)",
            "if okGlobal then w(\"global_result=true\") else w(\"global_error=\" .. tostring(globalOrErr)) end",
            "if not okGlobal then out.close() return end", "local global = globalOrErr", "local private = nil",
            "while true do", "  local t = { os.pullEvent() }", "  local e = t[1]", "  if e == \"w3b_cmd\" then",
            "    local cmd = tostring(t[2])", "    w(\"cmd=\" .. cmd)", "    if cmd == \"gateoff\" then",
            "      local ok, err = pcall(function() return global.addButton(0, 0, 20, 10, \"off\", nil) end)",
            "      w(\"gateoff_button=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return global.addButtonWithId(70, 0, 0, 20, 10, \"off\", nil) end)",
            "      w(\"gateoff_buttonid=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return global.addTextField(0, 20, 20, 10, \"off\", 8, nil) end)",
            "      w(\"gateoff_field=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return global.addTextFieldWithId(71, 0, 20, 20, 10, \"off\", 8, nil) end)",
            "      w(\"gateoff_fieldid=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      local group = global.addGroup(0, 0)",
            "      ok, err = pcall(function() return group.addButton(0, 0, 20, 10, \"off\", nil) end)",
            "      w(\"gateoff_groupbutton=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return group.addTextField(0, 20, 20, 10, \"off\", 8, nil) end)",
            "      w(\"gateoff_groupfield=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return glasses.addButton(0, 0, 20, 10, \"off\", nil) end)",
            "      w(\"gateoff_hostbutton=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return glasses.addTextField(0, 20, 20, 10, \"off\", 8, nil) end)",
            "      w(\"gateoff_hostfield=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() return glasses.setWidgetFocus(\"W3bCovWearer\", 1) end)",
            "      w(\"gateoff_focus=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      local okSync = pcall(function() glasses.sync() end)",
            "      w(\"gateoff_sync=\" .. tostring(okSync))", "      global.clear()",
            "      w(\"gateoff_ids=\" .. tostring(#global.getAllIds()))", "      w(\"gateoff_done=1\")",
            "    elseif cmd == \"capwidgets\" then", "      global.clear()",
            "      global.addButton(0, 0, 20, 10, \"one\", nil)",
            "      global.addTextField(0, 10, 20, 10, \"two\", 8, nil)",
            "      local ok, err = pcall(function() return global.addButtonWithId(80, 0, 20, 20, 10, \"three\", nil) end)",
            "      w(\"capw_third=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      local group = global.addGroup(0, 40)",
            "      ok, err = pcall(function() return group.addButton(0, 0, 20, 10, \"group\", nil) end)",
            "      w(\"capw_group=\" .. tostring(ok) .. \"|\" .. tostring(err))", "      global.clear()",
            "      w(\"capw_ids=\" .. tostring(#global.getAllIds()))", "      w(\"capwidgets_done=1\")",
            "    elseif cmd == \"capobjects\" then", "      global.clear()",
            "      global.addButton(0, 0, 20, 10, \"one\", nil)",
            "      local ok, err = pcall(function() return global.addTextField(0, 10, 20, 10, \"two\", 8, nil) end)",
            "      w(\"capo_second=\" .. tostring(ok) .. \"|\" .. tostring(err))", "      global.clear()",
            "      w(\"capo_ids=\" .. tostring(#global.getAllIds()))", "      w(\"capobjects_done=1\")",
            "    elseif cmd == \"build\" then", "      local okBuild, buildErr = pcall(function()",
            "      global.clear()", "      local autoBtn = global.addButton(5, 5, 40, 12, \"Auto\", nil)",
            "      local autoField = global.addTextField(5, 20, 60, 12, \"auto\", 8, nil)",
            "      local autoId = autoBtn.getId()", "      local autoFieldId = autoField.getId()",
            "      local autoBtn2 = global.addButtonWithId(autoId, 6, 6, 44, 14, \"Auto2\", 0x111111)",
            "      local autoField2 = global.addTextFieldWithId(autoFieldId, 6, 22, 64, 14, \"auto2\", 10, 0x222222)",
            "      w(\"build_auto=\" .. tostring(autoId == autoBtn2.getId()) .. \",\" .. tostring(autoFieldId == autoField2.getId()))",
            "      local b70 = global.addButtonWithId(70, 20, 150, 80, 20, \"GlobalHit\", 0x334455)",
            "      local b70u = global.addButtonWithId(70, 30, 160, 90, 22, \"GlobalHit2\", 0x556677)",
            "      w(\"build_button70=\" .. tostring(b70.getId()) .. \",\" .. tostring(b70.getId() == b70u.getId()) .. \",\" .. tostring(b70.getLabel()) .. \",\" .. tostring(b70.getBackground()))",
            "      local f71 = global.addTextFieldWithId(71, 10, 60, 100, 14, \"abc\", 8, 0x778899)",
            "      local f71u = global.addTextFieldWithId(71, 12, 62, 110, 16, \"abcd\", 10, 0x8899AA)",
            "      w(\"build_field71=\" .. tostring(f71.getId()) .. \",\" .. tostring(f71.getId() == f71u.getId()) .. \",\" .. tostring(f71.getText()) .. \",\" .. tostring(f71.getMaxLength()))",
            "      local b72 = global.addButtonWithId(72, 120, 200, 60, 18, \"Disabled\", nil)",
            "      b72.setDisabled(true)",
            "      local f73 = global.addTextFieldWithId(73, 120, 230, 80, 16, \"dis\", 8, nil)",
            "      f73.setDisabled(true)",
            "      local b74 = global.addButtonWithId(74, 20, 270, 100, 24, \"GlobalUnder\", 0x123456)",
            "      local group = global.addGroupWithId(80, 180, 100)",
            "      local gb = group.addButton(0, 0, 50, 16, \"GroupBtn\", nil)",
            "      local gf = group.addTextField(0, 20, 70, 16, \"gf\", 8, nil)",
            "      local temp = global.addButtonWithId(75, 0, 320, 20, 10, \"Temp\", nil)",
            "      local removed = global.clearElement(75)", "      local removedAgain = global.clearElement(75)",
            "      w(\"build_removed=\" .. tostring(removed) .. \",\" .. tostring(removedAgain))",
            "      w(\"build_group=\" .. tostring(group.getId()) .. \",\" .. tostring(gb.getId()) .. \",\" .. tostring(gf.getId()) .. \",\" .. tostring(gb.getParentId()) .. \",\" .. tostring(gf.getParentId()))",
            "      private = glasses.getPrivateSurface(\"W3bCovWearer\")", "      private.clear()",
            "      local p90 = private.addButtonWithId(90, 20, 270, 100, 24, \"PrivateOver\", 0x654321)",
            "      local p91 = private.addButtonWithId(91, 250, 270, 60, 18, \"PrivateOnly\", nil)",
            "      local p92 = private.addTextFieldWithId(92, 250, 300, 80, 16, \"pf\", 8, nil)",
            "      w(\"build_private=\" .. tostring(p90.getId()) .. \",\" .. tostring(p91.getId()) .. \",\" .. tostring(p92.getId()))",
            "      local longLabel = string.rep(\"L\", 129)",
            "      local ok, err = pcall(function() global.addButtonWithId(76, 0, 0, 20, 10, longLabel, nil) end)",
            "      w(\"err_label_add=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() b70.setLabel(longLabel) end)",
            "      w(\"err_label_set=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() group.addButton(0, 40, 20, 10, longLabel, nil) end)",
            "      w(\"err_label_group=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addTextFieldWithId(77, 0, 0, 30, 10, \"x\", 0, nil) end)",
            "      w(\"err_maxlen_add0=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addTextFieldWithId(77, 0, 0, 30, 10, \"x\", 129, nil) end)",
            "      w(\"err_maxlen_add129=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setMaxLength(0) end)",
            "      w(\"err_maxlen_set0=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setMaxLength(129) end)",
            "      w(\"err_maxlen_set129=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setMaxLength(2) end)",
            "      w(\"err_maxlen_current=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setText(\"12345678901\") end)",
            "      w(\"err_text_long=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setText(\"bad\\nline\") end)",
            "      w(\"err_text_control=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addButton(0/0, 0, 20, 10, \"nan\", nil) end)",
            "      w(\"err_pos_nan=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addButton(0, 0, -1, 10, \"neg\", nil) end)",
            "      w(\"err_size_neg=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addButton(0, 0, 32769, 10, \"big\", nil) end)",
            "      w(\"err_size_big=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setSize(math.huge, 10) end)",
            "      w(\"err_size_inf=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() f71.setPosition(0/0, 0) end)",
            "      w(\"err_pos_set_nan=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addTextFieldWithId(70, 0, 0, 20, 10, \"wrong\", 8, nil) end)",
            "      w(\"err_type_button=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      ok, err = pcall(function() global.addButtonWithId(71, 0, 0, 20, 10, \"wrong\", nil) end)",
            "      w(\"err_type_field=\" .. tostring(ok) .. \"|\" .. tostring(err))",
            "      local okSync = pcall(function() glasses.sync() end)", "      w(\"build_sync=\" .. tostring(okSync))",
            "      end)", "      if okBuild then w(\"build=ok\") else w(\"build_error=\" .. tostring(buildErr)) end",
            "    elseif cmd == \"w3a\" then", "      local msgId = glasses.addMessage(\"w3b-cov\", 0xABCDEF, 0.5)",
            "      local msgs = glasses.getMessages()",
            "      w(\"w3a_msg=\" .. tostring(msgId) .. \",\" .. tostring(#msgs))",
            "      glasses.setHudBackground(0x123456, 0.75)", "      glasses.setHudVisible(true)",
            "      w(\"w3a_done=1\")", "    elseif cmd == \"removefocused\" then",
            "      local removed = global.clearElement(71)", "      w(\"removedfocus=\" .. tostring(removed))",
            "    elseif cmd == \"stop\" then", "      w(\"done=1\")", "      out.close()", "      return", "    end",
            "  elseif type(e) == \"string\" and e:sub(1, 8) == \"glasses_\" then", "    logEvent(t)", "  end", "end" };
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
        GlassesWearers.reset();
        if (world != null) {
            GlassesSlots.setActive(null);
            world.setBlockToAir(ASYNC_X, Y, Z);
        }
        if (wearer != null) {
            wearer.inventory.armorInventory[3] = null;
            wearer = null;
        }
        if (other != null) {
            other.inventory.armorInventory[3] = null;
            other = null;
        }
        stranger = null;
        GlassesResolutionCache.clearAll();
        Config.glassesWidgetsEnabled = oldWidgetsEnabled;
        Config.glassesMaxWidgets = oldMaxWidgets;
        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWidgetLabelLength = oldMaxLabel;
        Config.glassesMaxWidgetTextLength = oldMaxText;
        Config.glassesMaxWidgetInputsPerSecond = oldMaxInputsPerSecond;
        Config.glassesMaxWidgetInputBytes = oldMaxInputBytes;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
        Config.glassesInputEventsPerTick = oldInputEventsPerTick;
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
