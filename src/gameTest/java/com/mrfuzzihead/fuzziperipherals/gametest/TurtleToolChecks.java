package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import com.mrfuzzihead.fuzziperipherals.content.tool.TurtleUpgradeToolManipulator;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/** Real turtle + real Lua coroutine coverage for the Manipulator. */
final class TurtleToolChecks {

    private static final int X = 6;
    private static final int Y = 120;
    private static final int Z = 2;

    private static WorldServer world;
    private static ServerComputer computer;

    private TurtleToolChecks() {}

    static void prepare(WorldServer serverWorld) {
        world = serverWorld;
        serverWorld.setBlock(X, Y, Z, ComputerCraft.Blocks.turtle, 0, 3);
        serverWorld.setBlock(X, Y, Z - 1, Blocks.stone, 0, 3);
        GameTestChecks.check("tool turtle front block prepared", serverWorld.getBlock(X, Y, Z - 1) == Blocks.stone);

        TileEntity tile = serverWorld.getTileEntity(X, Y, Z);
        if (!(tile instanceof TileTurtle)) {
            return;
        }

        TileTurtle turtle = (TileTurtle) tile;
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
        if (computer != null) {
            computer.turnOn();
        }
    }

    static void run(long timeoutMillis) {
        if (computer == null) {
            GameTestChecks.check("tool turtle computer was created", false);
            return;
        }
        LuaGameChecks.runTool(computer, timeoutMillis);
    }
}
