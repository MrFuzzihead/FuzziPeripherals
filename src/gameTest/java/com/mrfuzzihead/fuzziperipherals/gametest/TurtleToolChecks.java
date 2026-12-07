package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.tool.TurtleUpgradeToolManipulator;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.IComputer;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/** Real turtle + real Lua coroutine coverage for the Manipulator. */
final class TurtleToolChecks {

    private static int X = 6;
    private static final int Y = 120;
    private static int Z = 2;

    private static WorldServer world;
    private static ServerComputer computer;
    private static ForgeChunkManager.Ticket chunkTicket;

    private TurtleToolChecks() {}

    static void prepare(WorldServer serverWorld) {
        world = serverWorld;
        // Stop and replace any turtle left by a previous run so its old ServerComputer/startup script cannot boot and
        // dig.
        TileEntity previous = serverWorld.getTileEntity(X, Y, Z);
        if (previous instanceof TileComputerBase) {
            IComputer oldComputer = ((TileComputerBase) previous).getComputer();
            if (oldComputer != null) {
                oldComputer.shutdown();
            }
        }
        if (chunkTicket != null) {
            ForgeChunkManager.releaseTicket(chunkTicket);
        }
        chunkTicket = ForgeChunkManager
            .requestTicket(FuzziPeripherals.instance, serverWorld, ForgeChunkManager.Type.NORMAL);
        if (chunkTicket != null) {
            ForgeChunkManager.forceChunk(chunkTicket, new ChunkCoordIntPair(X >> 4, Z >> 4));
        }
        serverWorld.setBlockToAir(X, Y, Z);
        serverWorld.getChunkFromBlockCoords(X, Z);
        serverWorld.setBlock(X, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        // Put stone on every side. The Lua fixture then works regardless of how a dedicated server has
        // restored the turtle's facing direction.
        placeStoneSides(serverWorld, X, Y, Z);
        GameTestChecks.check("tool turtle front block prepared", serverWorld.getBlock(X, Y, Z - 1) == Blocks.stone);

        TileEntity tile = serverWorld.getTileEntity(X, Y, Z);
        if (!(tile instanceof TileTurtle)) {
            return;
        }

        TileTurtle turtle = (TileTurtle) tile;
        // Use a fresh ID so a prior test run's startup.lua cannot boot and dig the fixture.
        turtle.setComputerID(
            30000 + java.util.concurrent.ThreadLocalRandom.current()
                .nextInt(50000));
        dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
        access.setDirection(2);
        access.setSelectedSlot(0);
        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(Items.cooked_chicken, 2));
        access.getInventory()
            .setInventorySlotContents(1, new ItemStack(Items.diamond_pickaxe));
        access.setUpgrade(TurtleSide.Left, new TurtleUpgradeToolManipulator());
        computer = turtle.createServerComputer();
        turtle.updateEntity();
        GameTestChecks
            .check("tool turtle front block survives update", serverWorld.getBlock(X, Y, Z - 1) == Blocks.stone);
        if (computer != null) {
            LuaGameChecks.prepareToolStartup(computer);
        }
    }

    static void run(long timeoutMillis) {
        if (computer == null) {
            GameTestChecks.check("tool turtle computer was created", false);
            return;
        }
        LuaGameChecks.runTool(computer, timeoutMillis);
    }

    private static void placeStoneSides(WorldServer world, int x, int y, int z) {
        world.setBlock(x, y, z - 1, Blocks.stone, 0, 3);
        world.setBlock(x, y, z + 1, Blocks.stone, 0, 3);
        world.setBlock(x - 1, y, z, Blocks.stone, 0, 3);
        world.setBlock(x + 1, y, z, Blocks.stone, 0, 3);
        world.setBlock(x, y - 1, z, Blocks.stone, 0, 3);
        world.setBlock(x, y + 1, z, Blocks.stone, 0, 3);
    }
}
