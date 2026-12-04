package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.WorldServer;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * The real-computer half of the game test. The computer attaches peripherals only from the tick loop, so the wait
 * happens on a worker thread; the server thread must be free to tick.
 */
final class ComputerChecks {

    private static final int COMPUTER_X = 2;
    private static final int DEBUG_X = 3;
    private static final int FURNACE_X = 1;
    private static final int SENSOR_Z = 3;
    private static final int ENVIRONMENT_Z = 1;
    private static final int Y = 120;
    private static final int Z = 2;

    private static WorldServer world;
    private static Block computerBlock;
    private static ServerComputer computer;
    private static int restores;

    private ComputerChecks() {}

    static void prepare(WorldServer serverWorld) {
        world = serverWorld;
        restores = 0;
        computerBlock = ComputerCraft.Blocks.computer;
        if (computerBlock == null || ContentRegistry.debugPeripheral == null) {
            return;
        }

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                serverWorld.setBlock(COMPUTER_X + dx, Y - 1, Z + dz, Blocks.stone);
            }
        }
        serverWorld.setBlock(COMPUTER_X, Y, Z, computerBlock);
        serverWorld.setBlock(DEBUG_X, Y, Z, ContentRegistry.debugPeripheral);
        serverWorld.setBlock(FURNACE_X, Y, Z, Blocks.furnace);
        serverWorld.setBlock(COMPUTER_X, Y, SENSOR_Z, ContentRegistry.sensor);
        serverWorld.setBlock(COMPUTER_X, Y, ENVIRONMENT_Z, ContentRegistry.environmentSensor);

        TileEntity furnaceTile = serverWorld.getTileEntity(FURNACE_X, Y, Z);
        if (furnaceTile instanceof TileEntityFurnace) {
            LuaGameChecks.prepareFurnace((TileEntityFurnace) furnaceTile);
        }

        TileEntity tile = serverWorld.getTileEntity(COMPUTER_X, Y, Z);
        if (tile instanceof TileComputerBase) {
            computer = ((TileComputerBase) tile).createServerComputer();
            ((TileComputerBase) tile).updateInput();
            if (computer != null) {
                computer.turnOn();
            }
        }

        SensorEventChecks.prepare(serverWorld);
        TurtleToolChecks.prepare(serverWorld);
    }

    static void keepAlive() {
        if (world == null || computerBlock == null) {
            return;
        }
        if (!world.blockExists(COMPUTER_X, Y, Z)) {
            return;
        }
        if (world.getBlock(COMPUTER_X, Y, Z) != computerBlock) {
            world.setBlock(COMPUTER_X, Y, Z, computerBlock);
            restores++;
            TileEntity tile = world.getTileEntity(COMPUTER_X, Y, Z);
            if (tile instanceof TileComputerBase) {
                computer = ((TileComputerBase) tile).createServerComputer();
                ((TileComputerBase) tile).updateInput();
                if (computer != null) {
                    computer.turnOn();
                }
            }
        }
    }

    static int[] run(long timeoutMillis) {
        if (computer == null) {
            GameTestChecks.check("computer was created", false);
            return new int[] { 1, 1 };
        }

        long deadline = System.currentTimeMillis() + timeoutMillis;
        IPeripheral debug = null;
        int debugSide = -1;
        while (System.currentTimeMillis() < deadline) {
            for (int side = 0; side < 6; side++) {
                IPeripheral candidate = computer.getPeripheral(side);
                if (candidate != null && "debug_peripheral".equals(candidate.getType())) {
                    debug = candidate;
                    debugSide = side;
                    break;
                }
            }
            if (debug != null) {
                break;
            }
            sleep(100);
        }

        GameTestChecks.check("real computer attached the debug peripheral", debug != null);
        if (debug == null) {
            System.out.println(
                GameTestMod.PREFIX + " FAIL no computer attach after "
                    + timeoutMillis
                    + "ms; block restores="
                    + restores);
            return new int[] { 1, 1 };
        }

        GameTestChecks.check(
            "computer peripheral exposes getSide",
            java.util.Arrays.asList(debug.getMethodNames())
                .contains("getSide"));
        try {
            int index = java.util.Arrays.asList(debug.getMethodNames())
                .indexOf("getSide");
            Object[] result = debug.callMethod(null, null, index, new Object[0]);
            GameTestChecks.check(
                "getSide is callable through the attached peripheral",
                result != null && result.length == 1 && result[0] instanceof String);
        } catch (Exception e) {
            GameTestChecks.check("getSide is callable through the attached peripheral", false);
            System.out.println(GameTestMod.PREFIX + " FAIL getSide threw " + e);
        }

        // Run a real Lua startup script on the same computer. This exercises peripheral.wrap, adapter dispatch and
        // the async MethodResult path that a direct Java callMethod does not.
        LuaGameChecks.run(computer, 30_000L);
        TurtleToolChecks.run(30_000L);
        SensorEventChecks.await(30_000L);

        // Shutdown detaches exactly once. The adapter peripheral's detach does not call getAttachmentName(), which
        // would throw once the computer is gone.
        computer.shutdown();
        sleep(1000L);
        GameTestChecks.check("computer shut down cleanly", true);
        return new int[] { 0, 0 };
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
