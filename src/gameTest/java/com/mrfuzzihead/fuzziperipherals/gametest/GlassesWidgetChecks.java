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
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * W3b interactive widget checks. The synchronous pass proves the config gate on a real surface; the fixture then
 * runs a real ComputerCraft computer with a fixed host, a fake wearer, global and private surfaces, and authenticated
 * capture/widget input, verifying the exact {@code glasses_widget_*} events before shutdown cleanup.
 */
final class GlassesWidgetChecks {

    private static final int X = 72;
    private static final int Y = 120;
    private static final int Z = 22;
    private static final int BASELINE_TICKS = 10;
    private static final int EVENT_TIMEOUT_TICKS = 200;
    private static final String RESULT_FILE = "/w3b_widget_result";

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static FakePlayer wearer;
    private static FakePlayer stranger;
    private static ItemStack glassesStack;
    private static long terminalId;
    private static int computerId = -1;
    private static int stage;
    private static int ticks;
    private static int eventsBeforeGate;
    private static boolean oldWidgetsEnabled;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static boolean hostObserved;
    private static boolean cleanupObserved;
    private static boolean gateOffObserved;
    private static boolean unauthorizedIgnored;
    private static boolean disabledIgnored;
    private static boolean privateIsolationObserved;
    private static boolean textStateObserved;
    private static String reason;
    private static String result;
    private static String expectedGuid;
    private static String expectedPlayer;
    private static String expectedUuid;
    private static ComputerGlassesHost activeHost;

    private GlassesWidgetChecks() {}

    /** Synchronous gate check included in {@link GameTestChecks#runAll(World)}. */
    static void run(World world) {
        if (!Config.glassesEnabled) {
            return;
        }
        boolean previous = Config.glassesWidgetsEnabled;
        try {
            Config.glassesWidgetsEnabled = false;
            GlassesSurface surface = new GlassesSurface(1L);
            boolean buttonRejected = false;
            boolean fieldRejected = false;
            boolean groupRejected = false;
            try {
                surface.addButton(0, 0, 10, 10, "off", null);
            } catch (LuaException e) {
                buttonRejected = e.getMessage() != null && e.getMessage()
                    .contains("disabled");
            }
            try {
                surface.addTextField(0, 0, 10, 10, "off", null, null);
            } catch (LuaException e) {
                fieldRejected = e.getMessage() != null && e.getMessage()
                    .contains("disabled");
            }
            GameTestChecks.check(
                "glasses w3b config gate off rejects button and text field creation",
                buttonRejected && fieldRejected
                    && surface.getAllIds()
                        .isEmpty());
            try {
                surface.addGroup(0, 0)
                    .addButton(0, 0, 10, 10, "off", null);
            } catch (LuaException e) {
                groupRejected = e.getMessage() != null && e.getMessage()
                    .contains("disabled");
            }
            GameTestChecks.check("glasses w3b config gate off rejects group-scoped widget creation", groupRejected);
        } finally {
            Config.glassesWidgetsEnabled = previous;
        }
    }

    static void prepare(WorldServer serverWorld) {
        oldWidgetsEnabled = Config.glassesWidgetsEnabled;
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.computer == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        computerBlock = ComputerCraft.Blocks.computer;
        Config.glassesWidgetsEnabled = true;
        try {
            for (int x = X - 1; x <= X + 1; x++) {
                world.setBlock(x, Y - 1, Z, Blocks.stone);
                world.setBlockToAir(x, Y, Z);
            }
            world.setBlock(X, Y, Z, computerBlock, 0, 3);
            TileEntity tile = world.getTileEntity(X, Y, Z);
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

            wearer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W3bWearer"));
            stranger = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W3bStranger"));
            glassesStack = new ItemStack(ContentRegistry.glasses);
            ComputerBinding.bind(glassesStack, computerId);
            terminalId = TerminalId.get(glassesStack);
            ((ItemGlasses) glassesStack.getItem()).setTerminalId(glassesStack, terminalId);
            wearer.inventory.armorInventory[3] = glassesStack;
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
            // The shared fake wearer source is per-fixture: run after W5a/W5b/W5c finish.
            if (!GlassesTurtleChecks.isDone()) {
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
                if (contains("ready=1") && contains("setup=true")
                    && contains("guid=" + expectedGuid)
                    && contains("button=50")
                    && contains("field=51")
                    && contains("group=52")
                    && contains("groupbutton=53")
                    && contains("groupfield=54")
                    && contains("disabled=61")
                    && contains("privatebutton=1")
                    && contains("privatefield=2")
                    && contains("removed=true")
                    && contains("sync=1")) {
                    observeHostState();
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the real ComputerCraft widget script to prepare surfaces");
                }
                break;
            case 1:
                enqueueCapture(GlassesCaptureMessage.CAPTURE_START);
                stage = 2;
                ticks = 0;
                break;
            case 2:
                if (contains(
                    expected(
                        "glasses_capture",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "0",
                        "0",
                        "0",
                        "0",
                        "0",
                        "0"))) {
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_capture");
                }
                break;
            case 3:
                enqueueWidget(GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.GLOBAL, 0, 15, 15, 1, "");
                enqueueWidget(GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.GLOBAL, 50, 15, 15, 1, "");
                stage = 4;
                ticks = 0;
                break;
            case 4:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "50",
                        "global",
                        "button",
                        "15",
                        "15",
                        "1"))) {
                    GameTestChecks.check(
                        "glasses w3b release cleared the active widget",
                        activeHost.getActiveWidget(wearer) == null);
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for the root button glasses_widget_click");
                }
                break;
            case 5:
                enqueueWidget(GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.GLOBAL, 0, 105, 105, 1, "");
                enqueueWidget(GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.GLOBAL, 53, 105, 105, 1, "");
                stage = 6;
                ticks = 0;
                break;
            case 6:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "53",
                        "global",
                        "button",
                        "105",
                        "105",
                        "1"))) {
                    stage = 7;
                    ticks = 0;
                } else {
                    timeout("waiting for the group button glasses_widget_click");
                }
                break;
            case 7:
                enqueueWidget(GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.GLOBAL, 0, 10, 55, 1, "");
                GlassesWidgetEvents.enqueue(
                    stranger,
                    new GlassesWidgetInputMessage(
                        terminalId,
                        GlassesWidgetInputMessage.CLICK,
                        GlassesSurfaceType.GLOBAL,
                        0,
                        15,
                        15,
                        1,
                        ""));
                GlassesWidgetEvents.enqueue(
                    wearer,
                    new GlassesWidgetInputMessage(
                        terminalId + 1L,
                        GlassesWidgetInputMessage.CLICK,
                        GlassesSurfaceType.GLOBAL,
                        0,
                        15,
                        15,
                        1,
                        ""));
                GlassesCaptureEvents.drainForTest();
                eventsBeforeGate = countOccurrences(result, "event=glasses_widget_click|");
                stage = 8;
                ticks = 0;
                break;
            case 8:
                if (++ticks < BASELINE_TICKS) {
                    break;
                }
                disabledIgnored = countOccurrences(result, "event=glasses_widget_click|") == eventsBeforeGate
                    && !contains("|61|");
                unauthorizedIgnored = !contains("W3bStranger") && countOccurrences(
                    result,
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "50",
                        "global",
                        "button",
                        "15",
                        "15",
                        "1"))
                    == 1;
                GameTestChecks.check("glasses w3b disabled widget click is ignored", disabledIgnored);
                GameTestChecks.check(
                    "glasses w3b unauthorized stranger and wrong-terminal input is ignored",
                    unauthorizedIgnored);
                stage = 9;
                ticks = 0;
                break;
            case 9:
                enqueueWidget(GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.PRIVATE, 0, 210, 15, 1, "");
                enqueueWidget(GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.PRIVATE, 1, 210, 15, 1, "");
                stage = 10;
                ticks = 0;
                break;
            case 10:
                if (contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "1",
                        "private",
                        "button",
                        "210",
                        "15",
                        "1"))) {
                    privateIsolationObserved = true;
                    stage = 11;
                    ticks = 0;
                } else {
                    timeout("waiting for the private button glasses_widget_click");
                }
                break;
            case 11:
                enqueueWidget(GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, 51, 0, 0, 0, "");
                stage = 12;
                ticks = 0;
                break;
            case 12:
                if (contains(
                    expected(
                        "glasses_widget_focus",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "text_field"))) {
                    stage = 13;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_widget_focus");
                }
                break;
            case 13:
                enqueueWidget(GlassesWidgetInputMessage.TEXT, GlassesSurfaceType.GLOBAL, 51, 0, 0, 0, "hello");
                stage = 14;
                ticks = 0;
                break;
            case 14:
                if (contains(
                    expected(
                        "glasses_widget_text",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "hello"))) {
                    Object field = activeHost.getGlobalSurface()
                        .getById(51);
                    textStateObserved = field instanceof TextFieldObject
                        && "hello".equals(((TextFieldObject) field).getText());
                    stage = 15;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_widget_text");
                }
                break;
            case 15:
                enqueueWidget(GlassesWidgetInputMessage.SUBMIT, GlassesSurfaceType.GLOBAL, 51, 0, 0, 0, "");
                stage = 16;
                ticks = 0;
                break;
            case 16:
                if (contains(
                    expected(
                        "glasses_widget_submit",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "hello"))) {
                    stage = 17;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_widget_submit");
                }
                break;
            case 17:
                enqueueWidget(GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, 51, 0, 0, 0, "");
                stage = 18;
                ticks = 0;
                break;
            case 18:
                if (contains(
                    expected(
                        "glasses_widget_blur",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "text_field"))) {
                    stage = 19;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_widget_blur");
                }
                break;
            case 19:
                eventsBeforeGate = countOccurrences(result, "event=glasses_widget_");
                Config.glassesWidgetsEnabled = false;
                enqueueWidget(GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.GLOBAL, 0, 15, 15, 1, "");
                stage = 20;
                ticks = 0;
                break;
            case 20:
                if (++ticks < BASELINE_TICKS) {
                    break;
                }
                gateOffObserved = countOccurrences(result, "event=glasses_widget_") == eventsBeforeGate;
                Config.glassesWidgetsEnabled = true;
                GameTestChecks.check("glasses w3b config gate off drops widget input", gateOffObserved);
                stage = 21;
                ticks = 0;
                break;
            case 21:
                if (computer != null) {
                    computer.queueEvent("w3b_stop", new Object[0]);
                }
                stage = 22;
                ticks = 0;
                break;
            case 22:
                if (contains("done=1")) {
                    computer.shutdown();
                    stage = 23;
                    ticks = 0;
                } else {
                    timeout("waiting for the W3b widget script to stop");
                }
                break;
            case 23:
                if (GlassesHostRegistry.get(terminalId) == null && ComputerGlassesHosts.get(computerId) == null) {
                    cleanupObserved = activeHost != null && !activeHost.isSessionActive()
                        && activeHost.getWidgetFocus(wearer) == null;
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host or widget state survived computer shutdown");
                }
                break;
            default:
                break;
        }
    }

    private static void observeHostState() {
        activeHost = GlassesHostRegistry.get(terminalId) instanceof ComputerGlassesHost
            ? (ComputerGlassesHost) GlassesHostRegistry.get(terminalId)
            : null;
        hostObserved = activeHost != null && activeHost.isSessionActive()
            && activeHost.getGlobalSurface()
                .getById(50) instanceof ButtonObject
            && activeHost.getGlobalSurface()
                .getById(51) instanceof TextFieldObject
            && activeHost.getGlobalSurface()
                .getById(52) != null
            && activeHost.getGlobalSurface()
                .getById(53) instanceof ButtonObject
            && activeHost.getGlobalSurface()
                .getById(54) instanceof TextFieldObject
            && activeHost.getGlobalSurface()
                .getById(60) == null
            && ((ButtonObject) activeHost.getGlobalSurface()
                .getById(50)).getLabel()
                    .equals("Updated")
            && ((ButtonObject) activeHost.getGlobalSurface()
                .getById(50)).getBackground() == 0x223344
            && ((ButtonObject) activeHost.getGlobalSurface()
                .getById(61)).isDisabled()
            && ((TextFieldObject) activeHost.getGlobalSurface()
                .getById(51)).getText()
                    .equals("abc")
            && activeHost.getGlobalSurface()
                .getById(53)
                .getParentId() == 52
            && activeHost.getGlobalSurface()
                .getById(54)
                .getParentId() == 52
            && activeHost.getPrivateSurface(wearer)
                .getById(1) instanceof ButtonObject
            && activeHost.getPrivateSurface(wearer)
                .getById(2) instanceof TextFieldObject
            && ((TextFieldObject) activeHost.getPrivateSurface(wearer)
                .getById(2)).isDisabled();
        GameTestChecks.check(
            "glasses w3b real computer created and updated root/group/private widgets on the host",
            hostObserved);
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
            GameTestChecks.check("glasses w3b real computer fixture failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W3b widget setup: " + reason);
            }
            return;
        }
        GameTestChecks.check("glasses w3b real computer fixture prepared", !failed);
        GameTestChecks.check(
            "glasses w3b real computer resolved the glasses global API script",
            result != null && result.contains("glasses=true") && result.contains("started=1"));
        GameTestChecks.check("glasses w3b host observed widgets, update, delete and private surfaces", hostObserved);
        GameTestChecks.check(
            "glasses w3b captured root button event with exact args",
            result != null && result.contains(
                expected(
                    "glasses_widget_click",
                    expectedGuid,
                    expectedPlayer,
                    expectedUuid,
                    "50",
                    "global",
                    "button",
                    "15",
                    "15",
                    "1")));
        GameTestChecks.check(
            "glasses w3b captured group button event with exact args",
            result != null && result.contains(
                expected(
                    "glasses_widget_click",
                    expectedGuid,
                    expectedPlayer,
                    expectedUuid,
                    "53",
                    "global",
                    "button",
                    "105",
                    "105",
                    "1")));
        GameTestChecks.check(
            "glasses w3b captured private button event with exact args",
            privateIsolationObserved && result != null
                && result.contains(
                    expected(
                        "glasses_widget_click",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "1",
                        "private",
                        "button",
                        "210",
                        "15",
                        "1")));
        GameTestChecks.check(
            "glasses w3b captured focus, text, submit and blur events with exact args",
            result != null
                && result.contains(
                    expected(
                        "glasses_widget_focus",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "text_field"))
                && result.contains(
                    expected(
                        "glasses_widget_text",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "hello"))
                && result.contains(
                    expected(
                        "glasses_widget_submit",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "hello"))
                && result.contains(
                    expected(
                        "glasses_widget_blur",
                        expectedGuid,
                        expectedPlayer,
                        expectedUuid,
                        "51",
                        "global",
                        "text_field")));
        GameTestChecks.check("glasses w3b text field host state updated to hello", textStateObserved);
        GameTestChecks.check(
            "glasses w3b disabled, unauthorized and config-off input produced no widget events",
            disabledIgnored && unauthorizedIgnored && gateOffObserved);
        GameTestChecks.check("glasses w3b computer shutdown cleared host and widget state", cleanupObserved);
        GameTestChecks.check(
            "glasses w3b real computer test completed without timeout",
            done && !failed && cleanupObserved && gateOffObserved);
        if (failed || !done || !cleanupObserved) {
            System.out
                .println(GameTestMod.PREFIX + " FAIL glasses w3b widget: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " glasses w3b widget result: " + result);
            }
        }
    }

    private static boolean contains(String marker) {
        refreshResult();
        return result != null && result.contains(marker);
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

    private static void enqueueCapture(int type) {
        if (wearer == null) {
            fail("wearer was not created");
            return;
        }
        GlassesCaptureEvents.enqueue(wearer, new GlassesCaptureMessage(terminalId, type, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
    }

    private static void enqueueWidget(int action, GlassesSurfaceType surfaceType, int widgetId, int mouseX, int mouseY,
        int button, String text) {
        if (wearer == null) {
            fail("wearer was not created");
            return;
        }
        GlassesWidgetEvents.enqueue(
            wearer,
            new GlassesWidgetInputMessage(terminalId, action, surfaceType, widgetId, mouseX, mouseY, button, text));
        GlassesCaptureEvents.drainForTest();
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end", "local function logEvent(t)",
            "  local parts = {}", "  for i = 2, #t do parts[#parts + 1] = tostring(t[i]) end",
            "  w(\"event=\" .. t[1] .. \"|\" .. table.concat(parts, \"|\"))", "end", "w(\"started=1\")",
            "w(\"glasses=\" .. tostring(glasses ~= nil))", "local guid = \"0\"", "for i = 1, 100 do",
            "  local ok, value = pcall(function() return glasses.getGuid() end)",
            "  if ok and value ~= \"0\" then guid = value break end", "  sleep(0.05)", "end", "w(\"guid=\" .. guid)",
            "if guid ~= \"0\" then", "  local ready = false", "  for i = 1, 100 do",
            "    local oku, users = pcall(function() return glasses.getUsers() end)",
            "    if oku and type(users) == \"table\" and #users > 0 then ready = true break end", "    sleep(0.05)",
            "  end", "  if ready then", "    local surface, privateSurface", "    local button, field, group",
            "    local groupButton, groupField, disabled, privateButton, privateField",
            "    local okSetup, setupErr = pcall(function()", "      surface = glasses.getGlobalSurface()",
            "      surface.clear()", "      button = surface.addButtonWithId(50, 10, 10, 40, 12, \"Root\", 0x112233)",
            "      field = surface.addTextFieldWithId(51, 10, 30, 80, 12, \"abc\", 8, 0x445566)",
            "      group = surface.addGroup(100, 100)",
            "      groupButton = group.addButton(0, 0, 40, 12, \"Group\", 0x334455)",
            "      groupField = group.addTextField(0, 20, 60, 12, \"child\", 10, 0x556677)",
            "      local temp = surface.addButtonWithId(60, 180, 10, 40, 12, \"Temp\", nil)", "      temp.delete()",
            "      button = surface.addButtonWithId(50, 10, 10, 40, 12, \"Updated\", 0x223344)",
            "      disabled = surface.addButtonWithId(61, 10, 50, 40, 12, \"Disabled\", nil)",
            "      disabled.setDisabled(true)", "      privateSurface = glasses.getPrivateSurface(\"W3bWearer\")",
            "      privateButton = privateSurface.addButtonWithId(1, 200, 10, 40, 12, \"Private\", 0x665544)",
            "      privateField = privateSurface.addTextFieldWithId(2, 200, 30, 60, 12, \"priv\", 8, 0x776655)",
            "      privateField.setDisabled(true)", "      glasses.sync()", "    end)",
            "    w(\"setup=\" .. tostring(okSetup))",
            "    if not okSetup then w(\"seterror=\" .. tostring(setupErr)) end", "    if okSetup then",
            "      w(\"removed=\" .. tostring(surface.clearElement(60) == false))",
            "      w(\"button=\" .. tostring(button.getId()))", "      w(\"field=\" .. tostring(field.getId()))",
            "      w(\"group=\" .. tostring(group.getId()))",
            "      w(\"groupbutton=\" .. tostring(groupButton.getId()))",
            "      w(\"groupfield=\" .. tostring(groupField.getId()))",
            "      w(\"disabled=\" .. tostring(disabled.getId()))",
            "      w(\"privatebutton=\" .. tostring(privateButton.getId()))",
            "      w(\"privatefield=\" .. tostring(privateField.getId()))", "      w(\"sync=1\")",
            "      w(\"ready=1\")", "      while true do", "        local t = { os.pullEvent() }",
            "        local e = t[1]", "        if e == \"w3b_stop\" then break end",
            "        if type(e) == \"string\" then",
            "          if e == \"glasses_capture\" or e == \"glasses_release\" or e:sub(1, 15) == \"glasses_widget_\" then",
            "            logEvent(t)", "          end", "        end", "      end", "      w(\"done=1\")", "    end",
            "  end", "end", "out.close()" };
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
            world.setBlockToAir(X, Y, Z);
        }
        if (wearer != null) {
            wearer.inventory.armorInventory[3] = null;
            wearer = null;
        }
        stranger = null;
        GlassesResolutionCache.clearAll();
        Config.glassesWidgetsEnabled = oldWidgetsEnabled;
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
