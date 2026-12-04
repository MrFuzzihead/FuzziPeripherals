package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * Drives the sensor enter/leave events through two real ComputerCraft computers sharing one sensor.
 *
 * <p>
 * The unit tests prove the tracker logic with mocks. This check proves the part mocks cannot: the adapter's
 * attach/detach hooks, the tile {@code updateEntity()} scan, ComputerCraft's event queue and the Lua startup
 * script all agree, and one event is delivered to both attached computers.
 * </p>
 */
final class SensorEventChecks {

    private static final int X = 52;
    private static final int Y = 120;
    private static final int Z = 16;
    private static final int BASELINE_TICKS = 10;
    private static final int EVENT_TIMEOUT_TICKS = 200;
    private static final String RESULT_FILE = "/sensor_event_result";
    private static final String PIG_NAME = "FuzziEventPig";

    private static WorldServer world;
    private static final ServerComputer[] computers = new ServerComputer[2];
    private static EntityPig pig;
    private static int pigId = -1;
    private static int stage;
    private static int ticks;
    private static boolean prepared;
    private static boolean failed;
    private static boolean attachedObserved;
    private static boolean startedObserved;
    private static boolean done;
    private static boolean oldEntityEvents;
    private static String reason;
    private static final String[] results = new String[2];

    private SensorEventChecks() {}

    /** Called on the server thread before the worker starts. */
    static void prepare(WorldServer serverWorld) {
        if (ContentRegistry.sensor == null || ComputerCraft.Blocks.computer == null) {
            failed = true;
            reason = "sensor or computer block is not registered";
            done = true;
            return;
        }

        world = serverWorld;
        oldEntityEvents = Config.sensorEntityEvents;
        Config.sensorEntityEvents = true;
        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlock(X + dx, Y - 1, Z + dz, Blocks.stone);
                }
            }
            for (int dx = -1; dx <= 1; dx++) {
                world.setBlockToAir(X + dx, Y, Z);
            }
            world.setBlock(X, Y, Z, ContentRegistry.sensor);

            for (int i = 0; i < computers.length; i++) {
                int cx = X + (i == 0 ? -1 : 1);
                world.setBlock(cx, Y, Z, ComputerCraft.Blocks.computer, 0, 3);
                TileEntity tile = world.getTileEntity(cx, Y, Z);
                if (!(tile instanceof TileComputerBase)) {
                    throw new IllegalStateException("computer tile missing at " + cx);
                }
                ServerComputer computer = ((TileComputerBase) tile).createServerComputer();
                if (computer == null) {
                    throw new IllegalStateException("computer was not created at " + cx);
                }
                ((TileComputerBase) tile).updateInput();
                writeStartup(computer);
                computer.turnOn();
                computers[i] = computer;
            }
            prepared = true;
        } catch (Throwable t) {
            failed = true;
            reason = t.toString();
            done = true;
            cleanup();
        }
    }

    /** Called from the server tick while the worker waits for the Lua result. */
    static void tick() {
        if (!prepared || done || world == null) {
            return;
        }

        switch (stage) {
            case 0:
                if (bothAttached() && bothContain("started=1")) {
                    attachedObserved = bothAttached();
                    startedObserved = true;
                    stage = 1;
                    ticks = 0;
                }
                break;
            case 1:
                ticks++;
                if (ticks >= BASELINE_TICKS) {
                    spawnPig();
                    stage = 2;
                    ticks = 0;
                }
                break;
            case 2:
                refreshResults();
                if (bothContain("enter=" + pigId)) {
                    pig.setDead();
                    stage = 3;
                    ticks = 0;
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("timed out waiting for entity_enter on both computers");
                }
                break;
            case 3:
                refreshResults();
                if (bothContain("leave=" + pigId) && bothContain("done=1")) {
                    done = true;
                    cleanup();
                } else if (++ticks > EVENT_TIMEOUT_TICKS) {
                    fail("timed out waiting for entity_leave on both computers");
                }
                break;
            default:
                break;
        }
    }

    /** Called on the worker thread after the normal Lua checks. */
    static void await(long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (!done && System.currentTimeMillis() < deadline) {
            sleep(100);
        }

        if (!prepared) {
            GameTestChecks.check("two-computer sensor event test prepared", false);
            if (reason != null) {
                System.out.println(GameTestMod.PREFIX + " FAIL sensor event setup: " + reason);
            }
            return;
        }

        GameTestChecks.check("two-computer sensor event setup completed", !failed);
        GameTestChecks.check("two real computers attached to one sensor", attachedObserved);
        GameTestChecks.check("both sensor event computers started their scripts", startedObserved);
        GameTestChecks.check(
            "both real computers received entity_enter for the spawned pig",
            pigId >= 0 && results[0] != null
                && results[1] != null
                && results[0].contains("enter=" + pigId)
                && results[1].contains("enter=" + pigId));
        GameTestChecks.check(
            "both real computers received entity_leave for the spawned pig",
            pigId >= 0 && results[0] != null
                && results[1] != null
                && results[0].contains("leave=" + pigId)
                && results[1].contains("leave=" + pigId));
        if (failed || !done) {
            System.out
                .println(GameTestMod.PREFIX + " FAIL sensor event test: " + (reason == null ? "timed out" : reason));
            System.out.println(GameTestMod.PREFIX + " sensor event results: " + results[0] + " | " + results[1]);
        }
    }

    private static void spawnPig() {
        pig = new EntityPig(world);
        pig.setCustomNameTag(PIG_NAME);
        pig.setPosition(X + 2.5D, Y + 0.5D, Z + 0.5D);
        world.spawnEntityInWorld(pig);
        pigId = pig.getEntityId();
    }

    private static boolean bothAttached() {
        return hasSensor(computers[0]) && hasSensor(computers[1]);
    }

    private static boolean hasSensor(ServerComputer computer) {
        if (computer == null) {
            return false;
        }
        for (int side = 0; side < 6; side++) {
            IPeripheral peripheral = computer.getPeripheral(side);
            if (peripheral != null && "sensor".equals(peripheral.getType())) {
                return true;
            }
        }
        return false;
    }

    private static boolean bothContain(String marker) {
        refreshResults();
        return results[0] != null && results[1] != null && results[0].contains(marker) && results[1].contains(marker);
    }

    private static void refreshResults() {
        for (int i = 0; i < computers.length; i++) {
            results[i] = readResult(computers[i]);
        }
    }

    private static String readResult(ServerComputer computer) {
        if (computer == null) {
            return null;
        }
        try {
            dan200.computercraft.core.filesystem.FileSystem fileSystem = computer.getAPIEnvironment()
                .getFileSystem();
            if (fileSystem == null || !fileSystem.exists(RESULT_FILE)) {
                return null;
            }
            dan200.computercraft.core.filesystem.IMountedFileNormal file = fileSystem.openForRead(RESULT_FILE);
            if (file == null) {
                return null;
            }
            byte[] data = file.readAll();
            file.close();
            return data == null || data.length == 0 ? null : new String(data, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void writeStartup(ServerComputer computer) throws Exception {
        String[] lines = new String[] { "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")",
            "out.write(\"started=1\\n\")", "out.flush()", "local expected = nil", "while true do",
            "  local event, id, kind, name = os.pullEvent()",
            "  if event == \"entity_enter\" and name == \"" + PIG_NAME + "\" then", "    expected = id",
            "    out.write(\"enter=\" .. tostring(id) .. \"\\n\")", "    out.flush()",
            "  elseif event == \"entity_leave\" and expected == id then",
            "    out.write(\"leave=\" .. tostring(id) .. \"\\n\")", "    out.flush()", "    break", "  end", "end",
            "out.write(\"done=1\\n\")", "out.close()" };
        String script = String.join("\n", lines);
        OutputStream file = computer.getRootMount()
            .openForWrite("startup.lua");
        if (file == null) {
            throw new IllegalStateException("could not open startup.lua");
        }
        byte[] data = script.getBytes(StandardCharsets.UTF_8);
        file.write(data);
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
        if (pig != null) {
            pig.setDead();
            pig = null;
        }
        for (ServerComputer computer : computers) {
            if (computer != null) {
                computer.shutdown();
            }
        }
        Config.sensorEntityEvents = oldEntityEvents;
        if (world != null) {
            for (int i = 0; i < computers.length; i++) {
                int cx = X + (i == 0 ? -1 : 1);
                world.setBlockToAir(cx, Y, Z);
                computers[i] = null;
            }
            world.setBlockToAir(X, Y, Z);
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
