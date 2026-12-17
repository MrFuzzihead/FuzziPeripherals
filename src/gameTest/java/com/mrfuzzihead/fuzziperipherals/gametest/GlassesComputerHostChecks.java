package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.block.Block;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * W5a game coverage: a real ComputerCraft computer uses the {@code glasses} global API, receives input events and
 * releases its host state on shutdown. No glasses debug host block is placed; the host is resolved from a glasses
 * item bound to the computer id and worn by a fake player.
 */
final class GlassesComputerHostChecks {

    private static final int X = 58;
    private static final int Y = 120;
    private static final int Z = 22;
    private static final int BASELINE_TICKS = 10;
    private static final int EVENT_TIMEOUT_TICKS = 200;
    private static final String RESULT_FILE = "/glasses_host_result";

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static FakePlayer wearer;
    private static ItemStack glassesStack;
    private static long terminalId;
    private static int computerId = -1;
    private static int stage;
    private static int ticks;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static boolean computerHostObserved;
    private static boolean cleanupObserved;
    private static boolean beforeBindingObserved;
    private static boolean bindingClearedObserved;
    private static boolean secondRunObserved;
    private static boolean secondCleanupObserved;
    private static String reason;
    private static String firstResult;
    private static String result;

    private GlassesComputerHostChecks() {}

    static void prepare(WorldServer serverWorld) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.computer == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        computerBlock = ComputerCraft.Blocks.computer;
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

            wearer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W5aWearer"));
            glassesStack = new ItemStack(ContentRegistry.glasses);
            ComputerBinding.bind(glassesStack, computerId);
            terminalId = TerminalId.get(glassesStack);
            ((ItemGlasses) glassesStack.getItem()).setTerminalId(glassesStack, terminalId);
            wearer.inventory.armorInventory[3] = glassesStack;
            GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(wearer));

            writeStartup(computer, false);
            computer.turnOn();
            prepared = true;
        } catch (Throwable t) {
            fail("setup: " + t);
        }
    }

    static void tick() {
        if (!prepared || done || world == null) {
            return;
        }
        refreshResult();
        switch (stage) {
            case 0:
                if (contains("guid=" + TerminalId.format(terminalId)) && contains("surface=1,text=true")
                    && contains("messages=true,1")
                    && contains("hud=1")) {
                    computerHostObserved = GlassesHostRegistry.get(terminalId) instanceof ComputerGlassesHost;
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the glasses global API and host resolution");
                }
                break;
            case 1:
                if (++ticks < BASELINE_TICKS) {
                    break;
                }
                enqueue(GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0);
                stage = 2;
                ticks = 0;
                break;
            case 2:
                if (contains("capture=1")) {
                    enqueue(GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0);
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_capture");
                }
                break;
            case 3:
                if (contains("keydown=30,97")) {
                    enqueue(GlassesCaptureMessage.KEY_UP, 30, 0, 0, 0, 0, 0);
                    stage = 4;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_key_down");
                }
                break;
            case 4:
                if (contains("keyup=30")) {
                    enqueue(GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0);
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_key_up");
                }
                break;
            case 5:
                if (contains("release=1") && contains("done=1")) {
                    stage = 6;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_release");
                }
                break;
            case 6:
                computer.shutdown();
                stage = 7;
                ticks = 0;
                break;
            case 7:
                if (GlassesHostRegistry.get(terminalId) == null && ComputerGlassesHosts.get(computerId) == null) {
                    cleanupObserved = true;
                    firstResult = result;
                    stage = 8;
                    ticks = 0;
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host state survived computer shutdown");
                }
                break;
            case 8:
                if (++ticks < BASELINE_TICKS) {
                    break;
                }
                ((ItemGlasses) glassesStack.getItem()).clearComputerBinding(glassesStack);
                bindingClearedObserved = !ComputerBinding.isBound(glassesStack)
                    && TerminalId.get(glassesStack) == terminalId;
                result = null;
                try {
                    writeStartup(computer, true);
                } catch (Exception e) {
                    fail("setup second startup: " + e);
                    break;
                }
                computer.turnOn();
                stage = 9;
                ticks = 0;
                break;
            case 9:
                if (contains("second=1") && contains("started=1")) {
                    ComputerGlassesHost beforeHost = ComputerGlassesHosts.get(computerId);
                    System.out.println(
                        GameTestMod.PREFIX + " beforeBinding host="
                            + beforeHost
                            + " active="
                            + (beforeHost != null && beforeHost.isSessionActive())
                            + " registry="
                            + GlassesHostRegistry.get(terminalId)
                            + " bound="
                            + ComputerBinding.isBound(glassesStack));
                    System.out.println(
                        GameTestMod.PREFIX + " beforeBinding host="
                            + beforeHost
                            + " active="
                            + (beforeHost != null && beforeHost.isSessionActive())
                            + " registry="
                            + GlassesHostRegistry.get(terminalId)
                            + " bound="
                            + ComputerBinding.isBound(glassesStack));
                    System.out.println(
                        GameTestMod.PREFIX + " beforeBinding host="
                            + beforeHost
                            + " active="
                            + (beforeHost != null && beforeHost.isSessionActive())
                            + " registry="
                            + GlassesHostRegistry.get(terminalId)
                            + " registryClass="
                            + (GlassesHostRegistry.get(terminalId) == null ? "null"
                                : GlassesHostRegistry.get(terminalId)
                                    .getClass()
                                    .getName())
                            + " bound="
                            + ComputerBinding.isBound(glassesStack));
                    beforeBindingObserved = beforeHost != null && !beforeHost.isSessionActive()
                        && GlassesHostRegistry.get(terminalId) == null
                        && !ComputerBinding.isBound(glassesStack);
                    ComputerBinding.bind(glassesStack, computerId);
                    stage = 10;
                    ticks = 0;
                } else {
                    timeout("waiting for second startup before binding");
                }
                break;
            case 10:
                if (contains("second=1") && contains("guid=" + TerminalId.format(terminalId))
                    && contains("users=true,1")
                    && contains("surfacealias=true,true")
                    && contains("surface=1,text=true")
                    && contains("messages=true,1")
                    && contains("hud=1")
                    && contains("private=true,true")
                    && contains("capturecontrol=true,true")) {
                    secondRunObserved = true;
                    stage = 11;
                    ticks = 0;
                } else {
                    timeout("waiting for API calls after binding the second startup");
                }
                break;
            case 11:
                computer.shutdown();
                stage = 12;
                ticks = 0;
                break;
            case 12:
                if (GlassesHostRegistry.get(terminalId) == null && ComputerGlassesHosts.get(computerId) == null) {
                    secondCleanupObserved = true;
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host state survived the second computer shutdown");
                }
                break;
            default:
                break;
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
            GameTestChecks.check("W5a glasses computer host failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W5a computer host setup: " + reason);
            }
            return;
        }

        GameTestChecks.check("W5a glasses computer host prepared", !failed);
        GameTestChecks.check(
            "W5a real computer resolved the glasses global API",
            firstContains("guid=" + TerminalId.format(terminalId)));
        GameTestChecks.check("W5a host is the computer-bound host, not the debug tile", computerHostObserved);
        GameTestChecks.check("W5a real computer created a global surface object", firstContains("surface=1,text=true"));
        GameTestChecks.check("W5a real computer queued a passive HUD message", firstContains("messages=true,1"));
        GameTestChecks.check("W5a real computer configured the passive HUD", firstContains("hud=1"));
        GameTestChecks.check(
            "W5a real computer exposed getUsers and the getSurface alias",
            firstContains("users=true,1") && firstContains("surfacealias=true,true"));
        GameTestChecks
            .check("W5a computer getPrivateSurface resolves the game-test wearer", firstContains("private=true,true"));
        GameTestChecks.check(
            "W5a computer getCaptureControl resolves the game-test wearer",
            firstContains("capturecontrol=true,true"));
        GameTestChecks.check("W5a real computer received glasses_capture", firstContains("capture=1"));
        GameTestChecks.check(
            "W5a real computer received glasses_key_down with key and character",
            firstContains("keydown=30,97"));
        GameTestChecks.check("W5a real computer received glasses_key_up", firstContains("keyup=30"));
        GameTestChecks.check("W5a real computer received glasses_release", firstContains("release=1"));
        GameTestChecks.check("W5a computer shutdown cleared host and terminal state", cleanupObserved);
        GameTestChecks
            .check("W5a real computer cleared binding after shutdown preserving terminal", bindingClearedObserved);
        GameTestChecks
            .check("W5a real computer API started before binding without a host session", beforeBindingObserved);
        GameTestChecks.check(
            "W5a real computer bound after startup and resolved the terminal",
            secondRunObserved && contains("second=1") && contains("guid=" + TerminalId.format(terminalId)));
        GameTestChecks.check(
            "W5a real computer startup-before-binding exposed users, surfaces, messages, HUD and capture control",
            contains("users=true,1") && contains("surfacealias=true,true")
                && contains("surface=1,text=true")
                && contains("messages=true,1")
                && contains("hud=1")
                && contains("private=true,true")
                && contains("capturecontrol=true,true"));
        GameTestChecks
            .check("W5a real computer shutdown after startup-before-binding cleared host state", secondCleanupObserved);
        GameTestChecks.check(
            "W5a glasses computer host test completed without timeout",
            done && !failed && cleanupObserved && secondCleanupObserved);
        if (failed || !done || !cleanupObserved) {
            System.out.println(
                GameTestMod.PREFIX + " FAIL glasses computer host: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " glasses computer host result: " + result);
            }
        }
    }

    private static boolean contains(String marker) {
        refreshResult();
        return result != null && result.contains(marker);
    }

    private static boolean firstContains(String marker) {
        return firstResult != null && firstResult.contains(marker);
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

    private static void enqueue(int type, int key, int character, int mouseX, int mouseY, int wheel, int button) {
        if (wearer == null) {
            fail("wearer was not created");
            return;
        }
        GlassesCaptureEvents.enqueue(
            wearer,
            new GlassesCaptureMessage(terminalId, type, key, character, mouseX, mouseY, wheel, button));
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer, boolean second) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end",
            "if " + (second ? "true" : "false") + " then w(\"second=1\") end", "w(\"started=1\")",
            "w(\"glasses=\" .. tostring(glasses))", "local guid = \"0\"", "for i = 1, 100 do",
            "  local okGuid, value = pcall(function() return glasses.getGuid() end)",
            "  if okGuid and value ~= \"0\" then guid = value break end", "  sleep(0.05)", "end",
            "w(\"guid=\" .. guid)", "local okUsers, users = pcall(function() return glasses.getUsers() end)",
            "w(\"users=\" .. tostring(okUsers) .. \",\" .. tostring(okUsers and #users or -1))",
            "local okAlias, surfaceAlias = pcall(function() return glasses.getSurface() end)",
            "w(\"surfacealias=\" .. tostring(okAlias) .. \",\" .. tostring(surfaceAlias ~= nil))",
            "local okPrivate, privateSurface = pcall(function() return glasses.getPrivateSurface(\"W5aWearer\") end)",
            "w(\"private=\" .. tostring(okPrivate) .. \",\" .. tostring(privateSurface ~= nil))",
            "local okCapture, captureControl = pcall(function() return glasses.getCaptureControl(\"W5aWearer\") end)",
            "w(\"capturecontrol=\" .. tostring(okCapture) .. \",\" .. tostring(captureControl ~= nil))",
            "local okSurface, surface = pcall(function() return glasses.getGlobalSurface() end)", "if okSurface then",
            "  local okText = pcall(function() surface.addText(4, 4, \"w5a\") end)",
            "  w(\"surface=\" .. tostring(#surface.getAllIds()) .. \",text=\" .. tostring(okText))",
            "else w(\"surfaceerror=\" .. tostring(surface)) end",
            "local okMessage = pcall(function() glasses.addMessage(\"w5a\", 0xFFFFFF, 1.0) end)",
            "w(\"messages=\" .. tostring(okMessage) .. \",\" .. tostring(#glasses.getMessages()))",
            "glasses.setHudBackground(0x112233, 0.5)", "glasses.setHudVisible(true)", "w(\"hud=1\")", "while true do",
            "  local t = { os.pullEvent() }", "  local e = t[1]", "  if e == \"glasses_capture\" then",
            "    w(\"capture=1\")", "  elseif e == \"glasses_key_down\" then",
            "    w(\"keydown=\" .. tostring(t[5]) .. \",\" .. tostring(t[6]))", "  elseif e == \"glasses_key_up\" then",
            "    w(\"keyup=\" .. tostring(t[5]))", "  elseif e == \"glasses_release\" then", "    w(\"release=1\")",
            "    break", "  end", "end", "w(\"done=1\")", "out.close()" };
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
