package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * Proves that a real ComputerCraft computer receives the W2 keyboard and component events from the glasses host.
 * The computer tick and event delivery happen on the server thread, so the assertions wait on the worker thread.
 */
final class GlassesComputerChecks {

    private static final int HOST_X = 56;
    private static final int Y = 120;
    private static final int Z = 20;
    private static final int COMPUTER_X = 57;
    private static final int BASELINE_TICKS = 10;
    private static final int EVENT_TIMEOUT_TICKS = 200;
    private static final String RESULT_FILE = "/glasses_input_result";

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static TileGlassesDebugHost host;
    private static FakePlayer wearer;
    private static long terminalId;
    private static int clickId;
    private static int stage;
    private static int ticks;
    private static boolean prepared;
    private static boolean skipped;
    private static boolean failed;
    private static boolean done;
    private static boolean attachedObserved;
    private static boolean startedObserved;
    private static boolean resolutionObserved;
    private static String reason;
    private static String result;

    private GlassesComputerChecks() {}

    /** Called on the server thread before the worker starts. */
    static void prepare(WorldServer serverWorld) {
        if (!Config.glassesEnabled || ContentRegistry.glassesDebugHost == null
            || ContentRegistry.glasses == null
            || ComputerCraft.Blocks.computer == null) {
            skipped = true;
            done = true;
            return;
        }

        world = serverWorld;
        computerBlock = ComputerCraft.Blocks.computer;
        try {
            for (int x = HOST_X; x <= COMPUTER_X; x++) {
                world.setBlock(x, Y - 1, Z, Blocks.stone);
                world.setBlockToAir(x, Y, Z);
            }
            world.setBlock(HOST_X, Y, Z, ContentRegistry.glassesDebugHost, 0, 3);
            world.setBlock(COMPUTER_X, Y, Z, computerBlock, 0, 3);

            TileEntity hostTile = world.getTileEntity(HOST_X, Y, Z);
            if (!(hostTile instanceof TileGlassesDebugHost)) {
                throw new IllegalStateException("glasses debug host tile missing");
            }
            host = (TileGlassesDebugHost) hostTile;
            terminalId = host.getOrCreateTerminalId();
            GlassesHostRegistry.register(host);
            host.getGlobalSurface()
                .clear();
            clickId = host.getGlobalSurface()
                .addText(10, 10, "hit", 0xFFFFFF)
                .getId();

            TileEntity computerTile = world.getTileEntity(COMPUTER_X, Y, Z);
            if (!(computerTile instanceof TileComputerBase)) {
                throw new IllegalStateException("real computer tile missing");
            }
            computer = ((TileComputerBase) computerTile).createServerComputer();
            if (computer == null) {
                throw new IllegalStateException("real computer was not created");
            }
            ((TileComputerBase) computerTile).updateInput();
            writeStartup(computer);
            computer.turnOn();

            wearer = FakePlayerFactory.getMinecraft(world);
            ItemStack glasses = new ItemStack(ContentRegistry.glasses);
            ((ItemGlasses) glasses.getItem()).setTerminalId(glasses, terminalId);
            wearer.inventory.armorInventory[3] = glasses;
            prepared = true;
        } catch (Throwable t) {
            fail("setup: " + t);
        }
    }

    /** Called on the server thread while the worker waits for the Lua result. */
    static void tick() {
        if (!prepared || done || world == null) {
            return;
        }
        if (world.getBlock(COMPUTER_X, Y, Z) != computerBlock) {
            world.setBlock(COMPUTER_X, Y, Z, computerBlock, 0, 3);
            TileEntity tile = world.getTileEntity(COMPUTER_X, Y, Z);
            if (tile instanceof TileComputerBase) {
                computer = ((TileComputerBase) tile).createServerComputer();
                ((TileComputerBase) tile).updateInput();
                if (computer != null) {
                    computer.turnOn();
                }
            }
        }

        refreshResult();
        switch (stage) {
            case 0:
                if (attached() && contains("started=1") && contains("messages=1") && contains("texture=2")) {
                    attachedObserved = true;
                    startedObserved = true;
                    stage = 11;
                    ticks = 0;
                } else {
                    timeout("waiting for real computer startup and glasses_debug attachment");
                }
                break;
            case 11:
                if (++ticks < BASELINE_TICKS) {
                    break;
                }
                GlassesResolutionEvents.enqueue(wearer, new GlassesResolutionReplyMessage(terminalId, 0, 427, 240));
                stage = 10;
                ticks = 0;
                break;
            case 10:
                if (contains("resolution=427,240")) {
                    resolutionObserved = true;
                    stage = 1;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_resolution");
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
                    enqueue(GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 12, 12, 0, 0);
                    stage = 5;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_key_up");
                }
                break;
            case 5:
                if (contains(componentMarker())) {
                    enqueue(GlassesCaptureMessage.MOUSE_UP, 0, 0, 200, 200, 0, 0);
                    stage = 6;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_component_mouse_down");
                }
                break;
            case 6:
                if (contains("mouseup=args=10")) {
                    enqueue(GlassesCaptureMessage.MOUSE_SCROLL, 0, 0, 200, 200, 1, 0);
                    stage = 7;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_mouse_up");
                }
                break;
            case 7:
                if (contains("scroll=args=10")) {
                    enqueue(GlassesCaptureMessage.MOUSE_DRAG, 0, 0, 1, 1, 0, 0);
                    stage = 8;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_mouse_scroll");
                }
                break;
            case 8:
                if (contains("drag=args=10")) {
                    enqueue(GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0);
                    stage = 9;
                    ticks = 0;
                } else {
                    timeout("waiting for glasses_mouse_drag");
                }
                break;
            case 9:
                if (contains("release=1") && contains("done=1")) {
                    done = true;
                    cleanup();
                } else {
                    timeout("waiting for glasses_release");
                }
                break;
            default:
                break;
        }
    }

    /** Called on the worker thread after the normal Lua checks. */
    static void await(long timeoutMillis) {
        if (skipped) {
            return;
        }
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (!done && System.currentTimeMillis() < deadline) {
            sleep(100);
        }
        if (!prepared) {
            GameTestChecks.check("real glasses keyboard test prepared", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL glasses keyboard setup: " + reason);
            }
            return;
        }

        GameTestChecks.check("real glasses keyboard test prepared", !failed);
        GameTestChecks.check("real computer attached the glasses host", attachedObserved);
        GameTestChecks.check("real computer started its glasses Lua script", startedObserved);
        GameTestChecks.check("real computer used the W3a message API", contains("messages=1"));
        GameTestChecks.check("real computer used the W3a texture API", contains("texture=2"));
        GameTestChecks.check("real computer received glasses_resolution", resolutionObserved);
        GameTestChecks.check("real computer received glasses_capture", contains("capture=1"));
        GameTestChecks
            .check("real computer received glasses_key_down with key and character", contains("keydown=30,97"));
        GameTestChecks.check("real computer received glasses_key_up", contains("keyup=30"));
        GameTestChecks.check(
            "real computer received glasses_component_mouse_down for the clicked object",
            contains(componentMarker()));
        GameTestChecks.check("real computer received glasses_mouse_up outside the object", contains("mouseup=args=10"));
        GameTestChecks.check("real computer received glasses_mouse_scroll", contains("scroll=args=10"));
        GameTestChecks.check("real computer received glasses_mouse_drag", contains("drag=args=10"));
        GameTestChecks
            .check("real computer received glasses_release and completed", contains("release=1") && contains("done=1"));
        GameTestChecks.check("real glasses keyboard test completed without timeout", done && !failed);
        if (failed || !done) {
            System.out
                .println(GameTestMod.PREFIX + " FAIL glasses keyboard: " + (reason == null ? "timed out" : reason));
            if (result != null) {
                System.out.println(GameTestMod.PREFIX + " glasses keyboard result: " + result);
            }
        }
    }

    private static String componentMarker() {
        return "component=" + clickId + ",global,12,12";
    }

    private static boolean attached() {
        if (computer == null) {
            return false;
        }
        for (int side = 0; side < 6; side++) {
            IPeripheral peripheral = computer.getPeripheral(side);
            if (peripheral != null && "glasses_debug".equals(peripheral.getType())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String marker) {
        refreshResult();
        return result != null && result.contains(marker);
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
        EntityPlayerMP player = wearer;
        if (player == null) {
            fail("wearer was not created");
            return;
        }
        GlassesCaptureEvents.enqueue(
            player,
            new GlassesCaptureMessage(terminalId, type, key, character, mouseX, mouseY, wheel, button));
    }

    private static void timeout(String message) {
        if (++ticks > EVENT_TIMEOUT_TICKS) {
            fail(message);
        }
    }

    private static void writeStartup(ServerComputer serverComputer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "out.write(\"started=1\\n\")", "local host = peripheral.find(\"glasses_debug\")", "if host then",
            "  host.addMessage(\"real-computer\", 0xFFFFFF, 1.0)", "  local surface = host.getGlobalSurface()",
            "  surface.addTexture(10, 10, 16, 16, \"fuzziperipherals:textures/gui/test.png\").setClickable(false)",
            "  host.sync()", "  out.write(\"messages=\" .. #host.getMessages() .. \"\\n\")",
            "  out.write(\"texture=\" .. #surface.getAllIds() .. \"\\n\")", "end", "out.flush()", "while true do",
            "  local t = { os.pullEvent() }", "  local e = t[1]", "  if e == \"glasses_resolution\" then",
            "    out.write(\"resolution=\" .. tostring(t[5]) .. \",\" .. tostring(t[6]) .. \"\\n\")",
            "  elseif e == \"glasses_capture\" then", "    out.write(\"capture=1\\n\")",
            "  elseif e == \"glasses_key_down\" then",
            "    out.write(\"keydown=\" .. tostring(t[5]) .. \",\" .. tostring(t[6]) .. \"\\n\")",
            "  elseif e == \"glasses_key_up\" then", "    out.write(\"keyup=\" .. tostring(t[5]) .. \"\\n\")",
            "  elseif e == \"glasses_component_mouse_down\" then",
            "    out.write(\"component=\" .. tostring(t[5]) .. \",\" .. tostring(t[6]) .. \",\" .. tostring(t[7]) .. \",\" .. tostring(t[8]) .. \"\\n\")",
            "  elseif e == \"glasses_mouse_up\" then", "    out.write(\"mouseup=args=\" .. #t .. \"\\n\")",
            "  elseif e == \"glasses_mouse_scroll\" then", "    out.write(\"scroll=args=\" .. #t .. \"\\n\")",
            "  elseif e == \"glasses_mouse_drag\" then", "    out.write(\"drag=args=\" .. #t .. \"\\n\")",
            "  elseif e == \"glasses_release\" then", "    out.write(\"release=1\\n\")", "    out.flush()", "    break",
            "  end", "  if e:sub(1, 8) == \"glasses_\" then out.flush() end", "end", "out.write(\"done=1\\n\")",
            "out.close()" };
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
        if (computer != null) {
            computer.shutdown();
            computer = null;
        }
        if (host != null) {
            host.invalidate();
            host = null;
        }
        if (world != null) {
            world.setBlockToAir(COMPUTER_X, Y, Z);
            world.setBlockToAir(HOST_X, Y, Z);
        }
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
