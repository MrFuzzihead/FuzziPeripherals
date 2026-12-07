package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Facing;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.tool.ToolHostPlayer;
import com.mrfuzzihead.fuzziperipherals.core.util.MainThread;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IMultiTypePeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.util.InventoryUtil;
import dan200.computercraft.shared.util.WorldUtil;

/** Dispenser behavior bridge for a turtle inventory. */
public final class DispenserPeripheral implements IMultiTypePeripheral {

    private static final Item PROBE_ITEM = new Item();
    private static final String[] METHODS = new String[] { "dispense", "dispenseUp", "dispenseDown", "canDispense" };

    private final ITurtleAccess turtle;

    public DispenserPeripheral(ITurtleAccess turtle) {
        this.turtle = turtle;
    }

    @Override
    public String getType() {
        return "dispenser";
    }

    @Override
    public String[] getTypes() {
        return new String[] { "dispenser", "flinging" };
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        if (!Config.turtleDispenserEnabled) {
            throw new LuaException("Dispenser turtle upgrade is disabled");
        }
        if (method < 0 || method >= METHODS.length) {
            throw new LuaException("No such method " + method);
        }
        final int slot = parseSlot(turtle, args);
        final int direction = method == 1 ? ForgeDirection.UP.flag
            : method == 2 ? ForgeDirection.DOWN.flag : turtle.getDirection();
        final boolean query = method == 3;
        MethodResult result = MainThread.execute(context, new ILuaTask() {

            @Override
            public Object[] execute() {
                return new Object[] { query ? canDispense(slot, direction) : dispense(slot, direction) };
            }
        });
        return new Object[] { result };
    }

    /** True when the slot has an item with a registered dispenser behavior that may run here. */
    public boolean canDispense(int slot, int direction) {
        if (slot < 0 || slot >= turtle.getInventory()
            .getSizeInventory()) {
            return false;
        }
        ItemStack stack = turtle.getInventory()
            .getStackInSlot(slot);
        return stack != null && isAllowed(stack) && behaviorFor(stack) != null && targetEditable(direction);
    }

    /**
     * Run the registered behavior for one item. The item is only consumed by the behavior after all policy checks pass.
     *
     * @return true when a registered behavior was invoked
     */
    public boolean dispense(int slot, int direction) {
        if (!canDispense(slot, direction)) {
            return false;
        }
        IInventory inventory = turtle.getInventory();
        ItemStack stack = inventory.getStackInSlot(slot);
        ItemStack original = stack.copy();
        IBehaviorDispenseItem behavior = behaviorFor(stack);
        TurtleBlockSource source = new TurtleBlockSource(turtle, direction);
        try {
            ItemStack result = behavior.dispense(source, stack);
            inventory.setInventorySlotContents(slot, result == null || result.stackSize <= 0 ? null : result);
            absorbSourceItems(source);
            return true;
        } catch (RuntimeException e) {
            // Some vanilla/modded behaviors assume a real dispenser tile. Leave the original item in place if the
            // behavior could not complete instead of losing it to a half-applied action.
            inventory.setInventorySlotContents(slot, original);
            return false;
        }
    }

    private void absorbSourceItems(TurtleBlockSource source) {
        IInventory inventory = turtle.getInventory();
        for (int i = 0; i < source.dispenser.getSizeInventory(); i++) {
            ItemStack extra = source.dispenser.getStackInSlot(i);
            if (extra == null || extra.stackSize <= 0) {
                continue;
            }
            source.dispenser.setInventorySlotContents(i, null);
            ItemStack remainder = InventoryUtil
                .storeItems(extra, inventory, 0, inventory.getSizeInventory(), turtle.getSelectedSlot());
            if (remainder != null) {
                ChunkCoordinates position = turtle.getPosition();
                WorldUtil.dropItemStack(
                    remainder,
                    turtle.getWorld(),
                    position.posX,
                    position.posY,
                    position.posZ,
                    Facing.oppositeSide[turtle.getDirection()]);
            }
        }
    }

    private static IBehaviorDispenseItem behaviorFor(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        IBehaviorDispenseItem behavior = (IBehaviorDispenseItem) BlockDispenser.dispenseBehaviorRegistry
            .getObject(stack.getItem());
        if (behavior == null || behavior == IBehaviorDispenseItem.itemDispenseBehaviorProvider
            || behavior == defaultBehavior()
            || behavior.getClass() == BehaviorDefaultDispenseItem.class) {
            return null;
        }
        return behavior;
    }

    private static IBehaviorDispenseItem defaultBehavior() {
        return (IBehaviorDispenseItem) BlockDispenser.dispenseBehaviorRegistry.getObject(PROBE_ITEM);
    }

    private static boolean isAllowed(ItemStack stack) {
        if (Config.turtleDispenserAllowDestructive) {
            return true;
        }
        Item item = stack.getItem();
        return item != Item.getItemFromBlock(Blocks.tnt) && item != Items.fire_charge
            && item != Items.flint_and_steel
            && item != Items.lava_bucket;
    }

    private boolean targetEditable(int direction) {
        if (!ComputerCraft.turtlesObeyBlockProtection) {
            return true;
        }
        ChunkCoordinates position = turtle.getPosition();
        World world = turtle.getWorld();
        int x = position.posX + Facing.offsetsXForSide[direction];
        int y = position.posY + Facing.offsetsYForSide[direction];
        int z = position.posZ + Facing.offsetsZForSide[direction];
        return ComputerCraft.isBlockEditable(world, x, y, z, new ToolHostPlayer(turtle));
    }

    static int parseSlot(ITurtleAccess turtle, Object[] args) throws LuaException {
        int slot = turtle.getSelectedSlot() + 1;
        if (args != null && args.length > 0 && args[0] != null) {
            if (!(args[0] instanceof Number)) {
                throw new LuaException("Expected number for slot");
            }
            Number number = (Number) args[0];
            int value = number.intValue();
            if (number.doubleValue() != value) {
                throw new LuaException("Expected an integer slot");
            }
            slot = value;
        }
        if (slot < 1 || slot > turtle.getInventory()
            .getSizeInventory()) {
            throw new LuaException("Slot out of range: " + slot);
        }
        return slot - 1;
    }

    private static final class TurtleBlockSource implements IBlockSource {

        private final ITurtleAccess turtle;
        private final int direction;
        private final TileEntityDispenser dispenser = new TileEntityDispenser();

        private TurtleBlockSource(ITurtleAccess turtle, int direction) {
            this.turtle = turtle;
            this.direction = direction;
            ChunkCoordinates position = turtle.getPosition();
            dispenser.setWorldObj(turtle.getWorld());
            dispenser.xCoord = position.posX;
            dispenser.yCoord = position.posY;
            dispenser.zCoord = position.posZ;
        }

        @Override
        public double getX() {
            return turtle.getPosition().posX;
        }

        @Override
        public double getY() {
            return turtle.getPosition().posY;
        }

        @Override
        public double getZ() {
            return turtle.getPosition().posZ;
        }

        @Override
        public int getXInt() {
            return turtle.getPosition().posX;
        }

        @Override
        public int getYInt() {
            return turtle.getPosition().posY;
        }

        @Override
        public int getZInt() {
            return turtle.getPosition().posZ;
        }

        @Override
        public int getBlockMetadata() {
            return direction;
        }

        @Override
        public TileEntity getBlockTileEntity() {
            return dispenser;
        }

        @Override
        public World getWorld() {
            return turtle.getWorld();
        }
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
