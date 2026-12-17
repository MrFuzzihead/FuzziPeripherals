package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.PocketComputerGlassesHost;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;

/**
 * W5b game coverage: a real Pocket Computer owns a glasses host, binds/unbinds by holder inventory, and clears when
 * the pocket computer is dropped, copied or shut down. The normal pocket terminal runs the Lua program.
 */
final class GlassesPocketComputerChecks {

    private static final int COMPUTER_ID = 9_721;
    private static final long TERMINAL_ID = 5_005L;
    private static final int EVENT_TIMEOUT_TICKS = 240;
    private static final String RESULT_FILE = "/w5b_pocket_result";

    private static WorldServer world;
    private static ServerComputer pocket;
    private static FakePlayer holder;
    private static FakePlayer copyHolder;
    private static ItemStack pocketStack;
    private static ItemStack glassesStack;
    private static final List<EntityPlayerMP> HOLDERS = new ArrayList<>();
    private static int stage;
    private static int ticks;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static String reason;
    private static String result;

    private static boolean startedObserved;
    private static boolean normalProjectPathObserved;
    private static boolean apiSurfaceObserved;
    private static boolean initiallyUnboundObserved;
    private static boolean bindObserved;
    private static boolean surfaceObserved;
    private static boolean droppedClearedObserved;
    private static boolean reattachedObserved;
    private static boolean unbindObserved;
    private static boolean carriedBindObserved;
    private static boolean carriedNotServingObserved;
    private static boolean wornServingObserved;
    private static boolean ambiguousClearedObserved;
    private static boolean copyRemovedReattachedObserved;
    private static boolean shutdownClearedObserved;

    private GlassesPocketComputerChecks() {}

    static void prepare(WorldServer serverWorld) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Items.pocketComputer == null) {
            skipped = true;
            done = true;
            return;
        }
        world = serverWorld;
        try {
            holder = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W5bPocketHolder"));
            pocketStack = PocketComputerItemFactory.create(COMPUTER_ID, "W5bPocket", ComputerFamily.Normal, false);
            if (pocketStack == null || !(pocketStack.getItem() instanceof ItemPocketComputer)) {
                throw new IllegalStateException("real pocket computer item missing");
            }
            holder.inventory.mainInventory[0] = pocketStack;
            HOLDERS.clear();
            HOLDERS.add(holder);
            GlassesWearers.setSource(() -> new ArrayList<>(HOLDERS));

            glassesStack = new ItemStack(ContentRegistry.glasses);
            TerminalId.set(glassesStack, TERMINAL_ID);
            holder.inventory.armorInventory[3] = glassesStack;

            pocket = ((ItemPocketComputer) pocketStack.getItem())
                .createServerComputer(world, holder.inventory, pocketStack);
            if (pocket == null) {
                throw new IllegalStateException("real pocket computer was not created");
            }
            if (pocket.getID() != COMPUTER_ID) {
                throw new IllegalStateException("pocket computer id mismatch: " + pocket.getID());
            }
            writeStartup(pocket);
            pocket.turnOn();
            prepared = true;
        } catch (Throwable t) {
            fail("setup: " + t);
        }
    }

    static boolean isDone() {
        return done;
    }

    static void tick() {
        if (done) {
            return;
        }
        if (!prepared) {
            // The shared wearer source is per-check: wait for W5a to finish before replacing it.
            if (!GlassesComputerHostChecks.isDone()) {
                return;
            }
            prepare(
                MinecraftServer.getServer()
                    .worldServerForDimension(0));
        }
        if (done || world == null) {
            return;
        }
        pocket.keepAlive();
        pocket.setWorld(world);
        refreshResult();
        PocketComputerGlassesHost host = host();
        switch (stage) {
            case 0:
                if (contains("started=1") && contains("project=1")) {
                    startedObserved = true;
                    normalProjectPathObserved = true;
                    queue("status1");
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for the pocket glasses API");
                }
                break;
            case 1:
                if (contains("status1_bound=false")) {
                    initiallyUnboundObserved = true;
                    queue("bind1");
                    stage = 2;
                    ticks = 0;
                } else {
                    timeout("waiting for the initial isBound()");
                }
                break;
            case 2:
                if (contains("bind1_ok=true,guid=" + TerminalId.format(TERMINAL_ID))) {
                    bindObserved = true;
                    queue("surface1");
                    stage = 3;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses.bind()");
                }
                break;
            case 3:
                if (contains("surface1=1,text=true")
                    && contains("api1=users=1,private=true,capture=true,messages=1,hud=true")) {
                    surfaceObserved = true;
                    apiSurfaceObserved = true;
                    holder.inventory.mainInventory[0] = null;
                    stage = 4;
                    ticks = 0;
                } else {
                    timeout("waiting for the bound pocket surface");
                }
                break;
            case 4:
                if (host != null && !host.isSessionActive() && GlassesHostRegistry.get(TERMINAL_ID) == null) {
                    droppedClearedObserved = true;
                    holder.inventory.mainInventory[0] = pocketStack;
                    queue("status2");
                    stage = 5;
                    ticks = 0;
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host state survived dropping the pocket computer");
                }
                break;
            case 5:
                if (contains("status2_bound=true") && host != null
                    && host.isSessionActive()
                    && GlassesHostRegistry.get(TERMINAL_ID) == host) {
                    reattachedObserved = true;
                    queue("unbind1");
                    stage = 6;
                    ticks = 0;
                } else {
                    timeout("waiting for holder reattachment");
                }
                break;
            case 6:
                if (contains("unbind1_ok=true,cleared=true")) {
                    unbindObserved = true;
                    if (ComputerBinding.getComputerId(glassesStack) != 0
                        || TerminalId.get(glassesStack) != TERMINAL_ID) {
                        fail("unbind did not preserve the terminal identity");
                        break;
                    }
                    holder.inventory.armorInventory[3] = null;
                    holder.inventory.mainInventory[1] = glassesStack;
                    queue("bind2");
                    stage = 7;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses.unbind()");
                }
                break;
            case 7:
                if (contains("bind2_ok=true,guid=" + TerminalId.format(TERMINAL_ID))) {
                    carriedBindObserved = true;
                    if (host == null || !host.isSessionActive()
                        || !host.getUsers()
                            .isEmpty()
                        || GlassesHostRegistry.get(TERMINAL_ID) != null) {
                        fail("carried glasses must not serve as a wearer");
                        break;
                    }
                    carriedNotServingObserved = true;
                    holder.inventory.mainInventory[1] = null;
                    holder.inventory.armorInventory[3] = glassesStack;
                    queue("status3");
                    stage = 8;
                    ticks = 0;
                } else {
                    timeout("waiting for carried glasses bind");
                }
                break;
            case 8:
                if (contains("status3_bound=true") && host != null && GlassesHostRegistry.get(TERMINAL_ID) == host) {
                    wornServingObserved = true;
                    copyHolder = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "W5bPocketCopy"));
                    ItemStack copiedPocket = pocketStack.copy();
                    copyHolder.inventory.mainInventory[0] = copiedPocket;
                    HOLDERS.add(copyHolder);
                    stage = 9;
                    ticks = 0;
                } else {
                    timeout("waiting for worn glasses to serve again");
                }
                break;
            case 9:
                if (host != null && !host.isSessionActive() && GlassesHostRegistry.get(TERMINAL_ID) == null) {
                    ambiguousClearedObserved = true;
                    HOLDERS.remove(copyHolder);
                    copyHolder.inventory.mainInventory[0] = null;
                    stage = 10;
                    ticks = 0;
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("copied pocket computer was not rejected");
                }
                break;
            case 10:
                if (host != null && host.isSessionActive() && GlassesHostRegistry.get(TERMINAL_ID) == host) {
                    copyRemovedReattachedObserved = true;
                    queue("quit");
                    stage = 11;
                    ticks = 0;
                } else {
                    timeout("waiting for reattachment after removing the copy");
                }
                break;
            case 11:
                if (contains("done=1")) {
                    pocket.shutdown();
                    stage = 12;
                    ticks = 0;
                } else {
                    timeout("waiting for the pocket script to finish");
                }
                break;
            case 12:
                if (ComputerGlassesHosts.get(COMPUTER_ID) == null && GlassesHostRegistry.get(TERMINAL_ID) == null) {
                    shutdownClearedObserved = true;
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("host state survived the pocket computer shutdown");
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
            GameTestChecks.check("W5b pocket computer host failed to prepare", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL W5b pocket host setup: " + reason);
            }
            return;
        }
        GameTestChecks.check("W5b pocket computer host prepared", !failed);
        GameTestChecks.check("W5b real pocket computer started the glasses global API", startedObserved);
        GameTestChecks.check(
            "W5b real pocket computer ran a normal program file through the shell path",
            normalProjectPathObserved);
        GameTestChecks.check("W5b glasses.isBound() is false before bind()", initiallyUnboundObserved);
        GameTestChecks.check("W5b glasses.bind() bound the worn glasses and preserved the terminal", bindObserved);
        GameTestChecks.check("W5b bound pocket computer drives the glasses surface", surfaceObserved);
        GameTestChecks.check(
            "W5b bound pocket API exposed messages, HUD, private surface and capture control",
            apiSurfaceObserved);
        GameTestChecks.check("W5b dropping the pocket computer ended and cleared the session", droppedClearedObserved);
        GameTestChecks.check("W5b returning the pocket computer reattached the session", reattachedObserved);
        GameTestChecks.check("W5b glasses.unbind() cleared the binding and preserved the terminal", unbindObserved);
        GameTestChecks.check("W5b carried glasses bind deterministically", carriedBindObserved);
        GameTestChecks.check("W5b carried glasses do not serve as a wearer", carriedNotServingObserved);
        GameTestChecks.check("W5b worn glasses serve after the carried bind", wornServingObserved);
        GameTestChecks.check("W5b copied pocket computers are rejected as ambiguous", ambiguousClearedObserved);
        GameTestChecks
            .check("W5b removing the copy reattached the original pocket host", copyRemovedReattachedObserved);
        GameTestChecks.check("W5b pocket computer shutdown cleared host and terminal state", shutdownClearedObserved);
        GameTestChecks.check(
            "W5b pocket computer host test completed without timeout",
            done && !failed && shutdownClearedObserved);
        if (failed || !done) {
            System.out
                .println(GameTestMod.PREFIX + " FAIL pocket computer host: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " pocket host result: " + result);
            }
        }
    }

    private static PocketComputerGlassesHost host() {
        ComputerGlassesHost host = ComputerGlassesHosts.get(COMPUTER_ID);
        return host instanceof PocketComputerGlassesHost ? (PocketComputerGlassesHost) host : null;
    }

    private static boolean contains(String marker) {
        refreshResult();
        return result != null && result.contains(marker);
    }

    private static void refreshResult() {
        if (pocket == null) {
            return;
        }
        try {
            dan200.computercraft.core.filesystem.FileSystem fileSystem = pocket.getAPIEnvironment()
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

    private static void queue(String command) {
        if (pocket == null) {
            fail("pocket computer was not created");
            return;
        }
        pocket.queueEvent("w5b", new Object[] { command });
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "local function w(s) out.write(s .. \"\\n\") out.flush() end", "w(\"started=1\")", "w(\"project=1\")",
            "while true do", "  local _, cmd = os.pullEvent(\"w5b\")",
            "  if cmd == \"status1\" or cmd == \"status2\" or cmd == \"status3\" then",
            "    w(cmd .. \"_bound=\" .. tostring(glasses.isBound()))",
            "  elseif cmd == \"bind1\" or cmd == \"bind2\" then",
            "    local ok, value = pcall(function() return glasses.bind() end)",
            "    w(cmd .. \"_ok=\" .. tostring(ok) .. \",guid=\" .. tostring(value))",
            "  elseif cmd == \"unbind1\" then", "    local ok, value = pcall(function() return glasses.unbind() end)",
            "    w(\"unbind1_ok=\" .. tostring(ok) .. \",cleared=\" .. tostring(value))",
            "  elseif cmd == \"surface1\" then",
            "    local ok, surface = pcall(function() return glasses.getGlobalSurface() end)", "    if ok then",
            "      local textOk = pcall(function() surface.addText(1, 1, \"w5b\") end)",
            "      w(\"surface1=\" .. tostring(#surface.getAllIds()) .. \",text=\" .. tostring(textOk))",
            "      glasses.sync()", "    else w(\"surfaceerror=\" .. tostring(surface)) end",
            "    local okUsers, users = pcall(function() return glasses.getUsers() end)",
            "    local okPrivate, privateSurface = pcall(function() return glasses.getPrivateSurface(\"W5bPocketHolder\") end)",
            "    local okCapture, captureControl = pcall(function() return glasses.getCaptureControl(\"W5bPocketHolder\") end)",
            "    local okMessage = pcall(function() return glasses.addMessage(\"w5b\", 0xFFFFFF, 1.0) end)",
            "    local okMessages, messages = pcall(function() return glasses.getMessages() end)",
            "    local okHud = pcall(function() glasses.setHudBackground(0x112233, 0.5) glasses.setHudVisible(true) end)",
            "    w(\"api1=users=\" .. tostring(okUsers and #users or -1) .. \",private=\" .. tostring(okPrivate and privateSurface ~= nil) .. \",capture=\" .. tostring(okCapture and captureControl ~= nil) .. \",messages=\" .. tostring(okMessage and okMessages and #messages or -1) .. \",hud=\" .. tostring(okHud))",
            "  elseif cmd == \"quit\" then", "    break", "  end", "end", "w(\"done=1\")", "out.close()" };
        writeRootFile(serverComputer, "w5b_project.lua", String.join("\n", lines));
        writeRootFile(serverComputer, "startup.lua", "shell.run(\"w5b_project\")");
    }

    private static void writeRootFile(ServerComputer serverComputer, String name, String contents) throws Exception {
        OutputStream file = serverComputer.getRootMount()
            .openForWrite(name);
        if (file == null) {
            throw new IllegalStateException("could not open " + name);
        }
        file.write(contents.getBytes(StandardCharsets.UTF_8));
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
        HOLDERS.clear();
        if (holder != null && holder.inventory != null) {
            holder.inventory.armorInventory[3] = null;
            holder.inventory.mainInventory[0] = null;
        }
        if (copyHolder != null && copyHolder.inventory != null) {
            copyHolder.inventory.mainInventory[0] = null;
        }
        pocket = null;
        copyHolder = null;
        holder = null;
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
