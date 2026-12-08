package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.List;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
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

/** The feeder turtle's one-method peripheral. */
public final class FeederPeripheral implements IPeripheral {

    private static final double RANGE = 1.5D;
    private static final String[] METHODS = new String[] { "feed" };

    private final ITurtleAccess turtle;

    public FeederPeripheral(ITurtleAccess turtle) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "feeder";
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        if (!Config.turtleFeederEnabled) {
            throw new LuaException("Feeder turtle upgrade is disabled");
        }
        if (method != 0) {
            throw new LuaException("No such method " + method);
        }
        MethodResult result = MainThread.execute(context, new ILuaTask() {

            @Override
            public Object[] execute() {
                return new Object[] { feed() };
            }
        });
        return new Object[] { result };
    }

    /**
     * Feed one adult animal that is ready to breed and accepts the selected item. The old PPP upgrade deliberately
     * feeds one animal per call rather than draining the whole stack; callers loop when feeding a pen.
     */
    public boolean feed() {
        IInventory inventory = turtle.getInventory();
        int slot = turtle.getSelectedSlot();
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack == null || stack.stackSize <= 0) {
            return false;
        }

        ChunkCoordinates position = turtle.getPosition();
        World world = turtle.getWorld();
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            position.posX - RANGE,
            position.posY - RANGE,
            position.posZ - RANGE,
            position.posX + RANGE,
            position.posY + RANGE,
            position.posZ + RANGE);
        List<EntityAnimal> animals = world.getEntitiesWithinAABB(EntityAnimal.class, area);
        for (EntityAnimal animal : animals) {
            if (animal == null || animal.getGrowingAge() != 0 || animal.isInLove() || !animal.isBreedingItem(stack)) {
                continue;
            }
            animal.func_146082_f(null);
            stack.stackSize--;
            inventory.setInventorySlotContents(slot, stack.stackSize <= 0 ? null : stack);
            return true;
        }
        return false;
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
