package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;

/**
 * One player-scoped inventory. Reads and transfers are 1-based and permission checked; all inventory
 * work is queued onto the server thread.
 */
final class PlayerInventoryLuaObject implements ILuaObject {

    private static final String[] METHODS = new String[] { "getSize", "getStackInSlot", "retrieveFromSlot",
        "pushToSlot", "push", "getSlotType" };

    private final PlayerInterfaceTile tile;
    private final IInventory inventory;
    private final PlayerAccess access;
    private final Scope scope;
    private final boolean baubles;

    enum Scope {
        MAIN,
        EQUIPMENT,
        BAUBLES,
        ENDER
    }

    PlayerInventoryLuaObject(PlayerInterfaceTile tile, IInventory inventory, PlayerAccess access, Scope scope) {
        this.tile = tile;
        this.inventory = inventory;
        this.access = access;
        this.scope = scope;
        this.baubles = scope == Scope.BAUBLES;
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object callMethodResult(ILuaContext context, int method, Object[] args) throws LuaException {
        switch (method) {
            case 0:
                access.requireRead();
                return context.executeMainThreadTask(new ILuaTask() {

                    @Override
                    public Object[] execute() {
                        return new Object[] { inventory.getSizeInventory() };
                    }
                });
            case 1:
                return getStackInSlot(context, args);
            case 2:
                return retrieveFromSlot(context, args);
            case 3:
                return pushToSlot(context, args);
            case 4:
                return push(context, args);
            case 5:
                return getSlotType(context, args);
            default:
                throw new LuaException("No such method index " + method);
        }
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] args) throws LuaException {
        Object result = callMethodResult(context, method, args);
        if (result instanceof Object[]) {
            return (Object[]) result;
        }
        return new Object[] { result };
    }

    private Object getStackInSlot(ILuaContext context, Object[] args) throws LuaException {
        access.requireRead();
        final int slot = integer(args, 0, "slot") - 1;
        checkSlot(slot);
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() {
                ItemStack stack = inventory.getStackInSlot(slot);
                return stack == null ? new Object[] { null } : new Object[] { LuaTypeConverter.toLua(stack) };
            }
        });
    }

    private Object retrieveFromSlot(ILuaContext context, Object[] args) throws LuaException {
        access.requireWithdraw();
        final int slot = integer(args, 0, "slot") - 1;
        final int amount = integer(args, 1, "amount");
        checkSlot(slot);
        if (amount <= 0) {
            throw new LuaException("amount must be positive");
        }
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                ForgeDirection side = tile.getOutputSide();
                if (side == null) {
                    throw new LuaException("No output side configured; call setOutputSide first");
                }
                IInventory output = tile.getInventoryAt(side);
                if (output == null) {
                    throw new LuaException("No inventory on the output side");
                }
                return new Object[] { PlayerInventoryTransfer.move(inventory, slot, output, -1, amount) };
            }
        });
    }

    private Object pushToSlot(ILuaContext context, Object[] args) throws LuaException {
        access.requireDeposit();
        final int targetSlot = integer(args, 0, "targetSlot") - 1;
        final int sourceSlot = integer(args, 1, "sourceSlot") - 1;
        final int amount = integer(args, 2, "amount");
        checkSlot(targetSlot);
        if (sourceSlot < 0 || amount <= 0) {
            throw new LuaException("sourceSlot and amount must be positive");
        }
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                IInventory input = input();
                return new Object[] { PlayerInventoryTransfer.move(input, sourceSlot, inventory, targetSlot, amount) };
            }
        });
    }

    private Object push(ILuaContext context, Object[] args) throws LuaException {
        access.requireDeposit();
        final int sourceSlot = integer(args, 0, "sourceSlot") - 1;
        final int amount = integer(args, 1, "amount");
        if (sourceSlot < 0 || amount <= 0) {
            throw new LuaException("sourceSlot and amount must be positive");
        }
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                IInventory input = input();
                return new Object[] { PlayerInventoryTransfer.move(input, sourceSlot, inventory, -1, amount) };
            }
        });
    }

    private Object getSlotType(ILuaContext context, Object[] args) throws LuaException {
        access.requireRead();
        final int slot = integer(args, 0, "slot") - 1;
        checkSlot(slot);
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() {
                if (baubles) {
                    return new Object[] { BaublesCompat.getSlotType(slot) };
                }
                if (scope == Scope.EQUIPMENT) {
                    return new Object[] { slot < 4 ? "armor" : "held" };
                }
                return new Object[] { null };
            }
        });
    }

    private IInventory input() throws LuaException {
        ForgeDirection side = tile.getInputSide();
        if (side == null) {
            throw new LuaException("No input side configured; call setInputSide first");
        }
        IInventory input = tile.getInventoryAt(side);
        if (input == null) {
            throw new LuaException("No inventory on the input side");
        }
        return input;
    }

    private void checkSlot(int slot) throws LuaException {
        if (slot < 0 || slot >= inventory.getSizeInventory()) {
            throw new LuaException("Slot " + (slot + 1) + " is outside this inventory");
        }
    }

    private static int integer(Object[] args, int index, String name) throws LuaException {
        if (args == null || index >= args.length || !(args[index] instanceof Number)) {
            throw new LuaException("Expected a number for argument '" + name + "'");
        }
        Number number = (Number) args[index];
        int value = number.intValue();
        if (number.doubleValue() != value) {
            throw new LuaException("Expected an integer for argument '" + name + "'");
        }
        return value;
    }
}
