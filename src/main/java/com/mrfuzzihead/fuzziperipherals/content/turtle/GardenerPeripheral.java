package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.IGrowable;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.util.MainThread;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;

/** Growth inspection and bonemeal application for the gardener turtle. */
public final class GardenerPeripheral implements IPeripheral {

    private static final String[] METHODS = new String[] { "getGrowth", "getGrowthUp", "getGrowthDown", "fertilize",
        "fertilizeUp", "fertilizeDown" };

    private final ITurtleAccess turtle;

    public GardenerPeripheral(ITurtleAccess turtle) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "gardener";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        if (!Config.turtleGardenerEnabled) {
            throw new LuaException("Gardener turtle upgrade is disabled");
        }
        if (method < 0 || method >= METHODS.length) {
            throw new LuaException("No such method " + method);
        }
        final int selected = method;
        MethodResult result = MainThread.execute(context, new ILuaTask() {

            @Override
            public Object[] execute() {
                return new Object[] { selected < 3 ? getGrowth(selected) : fertilize(selected) };
            }
        });
        return new Object[] { result };
    }

    /** Growth percentage 0-100, or null when the target is not growable. */
    public Double getGrowth(int method) {
        if (method < 0 || method > 2) {
            return null;
        }
        int[] target = target(method);
        World world = turtle.getWorld();
        Block block = world.getBlock(target[0], target[1], target[2]);
        if (!(block instanceof IGrowable)) {
            return null;
        }
        float divisor = block instanceof BlockCocoa ? 8.0F : 7.0F;
        return Math.floor((world.getBlockMetadata(target[0], target[1], target[2]) / divisor) * 100.0F);
    }

    /** Apply one bonemeal from the selected slot to the target. */
    public boolean fertilize(int method) {
        if (method < 3 || method > 5) {
            return false;
        }
        IInventory inventory = turtle.getInventory();
        int slot = turtle.getSelectedSlot();
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack == null || !stack.isItemEqual(new ItemStack(Items.dye, 1, 15))) {
            return false;
        }
        int[] target = target(method - 3);
        World world = turtle.getWorld();
        if (!(world.getBlock(target[0], target[1], target[2]) instanceof IGrowable)) {
            return false;
        }
        boolean grew = ItemDye.applyBonemeal(stack, world, target[0], target[1], target[2], null);
        if (grew) {
            inventory.setInventorySlotContents(slot, stack.stackSize <= 0 ? null : stack);
            if (!world.isRemote) {
                world.playAuxSFX(2005, target[0], target[1], target[2], 0);
            }
        }
        return grew;
    }

    private int[] target(int method) {
        ChunkCoordinates position = turtle.getPosition();
        if (method == 1) {
            return new int[] { position.posX, position.posY + 1, position.posZ };
        }
        if (method == 2) {
            return new int[] { position.posX, position.posY - 1, position.posZ };
        }
        int direction = turtle.getDirection();
        return new int[] { position.posX + Facing.offsetsXForSide[direction],
            position.posY + Facing.offsetsYForSide[direction], position.posZ + Facing.offsetsZForSide[direction] };
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}
}
