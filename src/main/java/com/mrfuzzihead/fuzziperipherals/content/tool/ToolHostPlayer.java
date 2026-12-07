package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Facing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.shared.turtle.core.TurtlePlayer;
import dan200.computercraft.shared.util.DirectionUtil;
import dan200.computercraft.shared.util.InventoryUtil;
import dan200.computercraft.shared.util.WorldUtil;

/**
 * A fake player that acts with the turtle's selected item.
 *
 * <p>
 * This is server-thread-only. It copies the turtle inventory into the fake player for one action,
 * performs a player-like dig/attack/use, and copies the inventory back afterwards. Drops are
 * captured through {@link ToolHostEvents}.
 * </p>
 */
public class ToolHostPlayer extends TurtlePlayer implements IToolHostPlayer {

    private ChunkCoordinates digPosition;
    private Block digBlock;
    private ItemStack loadedStack;
    private ChunkCoordinates coordinates;

    private ITurtleAccess consumerTurtle;
    private ToolHostEvents.IDropConsumer consumer;

    public ToolHostPlayer(ITurtleAccess turtle) {
        super((WorldServer) turtle.getWorld());
        this.playerNetServerHandler = new ToolHostNetHandler(this);

        // FakePlayer starts with a full food bar, so ItemFood.canEat would refuse everything.
        // Only the fake host's food state is affected; the turtle/player food is untouched.
        NBTTagCompound food = new NBTTagCompound();
        food.setInteger("foodLevel", 6);
        food.setInteger("foodTickTimer", 0);
        food.setFloat("foodSaturationLevel", 0.0F);
        food.setFloat("foodExhaustionLevel", 0.0F);
        getFoodStats().readNBT(food);
    }

    public ToolHostEvents.IDropConsumer getConsumer(final ITurtleAccess turtle) {
        if (consumer == null || consumerTurtle != turtle) {
            consumerTurtle = turtle;
            consumer = new ToolHostEvents.IDropConsumer() {

                @Override
                public void consumeDrop(ItemStack drop) {
                    if (drop == null || drop.stackSize <= 0) {
                        return;
                    }
                    ItemStack remainder = InventoryUtil
                        .storeItems(drop, inventory, 0, inventory.getSizeInventory(), turtle.getSelectedSlot());
                    if (remainder != null) {
                        ChunkCoordinates position = turtle.getPosition();
                        WorldUtil.dropItemStack(
                            remainder,
                            worldObj,
                            position.posX,
                            position.posY,
                            position.posZ,
                            Facing.oppositeSide[turtle.getDirection()]);
                    }
                }
            };
        }
        return consumer;
    }

    @Override
    public FakePlayer asPlayer() {
        return this;
    }

    @Override
    public World getWorld() {
        return worldObj;
    }

    @Override
    public double getX() {
        return posX;
    }

    @Override
    public double getY() {
        return posY;
    }

    @Override
    public double getZ() {
        return posZ;
    }

    @Override
    public void setHeldItem(ItemStack stack) {
        inventory.setInventorySlotContents(inventory.currentItem, stack);
    }

    @Override
    public void moveTowards(ForgeDirection direction, double distance) {
        posX += direction.offsetX * distance;
        posY += direction.offsetY * distance;
        posZ += direction.offsetZ * distance;
    }

    @Override
    public boolean finishUseItem(int duration) {
        boolean using = isUsingItem();
        ItemStack inUse = getHeldItem();
        if (using && inUse != null) {
            int maxDuration = inUse.getMaxItemUseDuration();
            if (duration >= maxDuration) {
                // Food/drink complete through onItemUseFinish, not onPlayerStoppedUsing.
                onItemUseFinish();
            } else {
                // Vanilla's argument is the remaining use time, not elapsed time.
                int remaining = Math.max(0, maxDuration - duration);
                if (!ForgeEventFactory.onUseItemStop(this, inUse, remaining)) {
                    inUse.onPlayerStoppedUsing(worldObj, this, remaining);
                }
            }
            clearItemInUse();
        }
        return using;
    }

    public TurtleCommandResult attack(ITurtleAccess turtle, int direction) {
        updateInformation(turtle, direction);
        Vec3 rayDir = getLook(1.0F);
        Vec3 rayStart = Vec3.createVectorHelper(posX, posY, posZ)
            .addVector(rayDir.xCoord * 0.4D, rayDir.yCoord * 0.4D, rayDir.zCoord * 0.4D);
        Entity hitEntity = WorldUtil.rayTraceEntities(turtle.getWorld(), rayStart, rayDir, 1.1D);
        return attack(turtle, hitEntity);
    }

    @Override
    public TurtleCommandResult attack(ITurtleAccess turtle, Entity hitEntity) {
        if (!Config.toolHostAllowAttack) {
            return TurtleCommandResult.failure("Tool Host attacks are disabled");
        }
        if (hitEntity == null) {
            return TurtleCommandResult.failure("Nothing to attack here");
        }

        ToolHostEvents.addEntityConsumer(hitEntity, getConsumer(turtle));
        try {
            attackTargetEntityWithCurrentItem(hitEntity);
        } finally {
            ToolHostEvents.removeEntityConsumer(hitEntity);
        }
        return TurtleCommandResult.success();
    }

    public TurtleCommandResult dig(ITurtleAccess turtle, int direction) {
        return dig(turtle, direction, true);
    }

    /** Used by the standalone Shears upgrade, which has its own policy switch. */
    public TurtleCommandResult dig(ITurtleAccess turtle, int direction, boolean checkToolHostPolicy) {
        if (checkToolHostPolicy && !Config.toolHostAllowDig) {
            return TurtleCommandResult.failure("Tool Host digging is disabled");
        }
        updateInformation(turtle, direction);

        World world = turtle.getWorld();
        ChunkCoordinates turtlePosition = turtle.getPosition();
        int x = turtlePosition.posX + Facing.offsetsXForSide[direction];
        int y = turtlePosition.posY + Facing.offsetsYForSide[direction];
        int z = turtlePosition.posZ + Facing.offsetsZForSide[direction];
        Block block = world.getBlock(x, y, z);

        if (world.isAirBlock(x, y, z) || block.getMaterial()
            .isLiquid()) {
            return TurtleCommandResult.failure("Nothing to dig here");
        }
        if (ComputerCraft.turtlesObeyBlockProtection && !ComputerCraft.isBlockEditable(world, x, y, z, this)) {
            return TurtleCommandResult.failure("Cannot break protected block");
        }
        if (block == Blocks.bedrock || block.getBlockHardness(world, x, y, z) <= -1.0F) {
            return TurtleCommandResult.failure("Unbreakable block detected");
        }

        ChunkCoordinates position = new ChunkCoordinates(x, y, z);
        if (block != digBlock || !position.equals(digPosition)) {
            theItemInWorldManager.cancelDestroyingBlock(x, y, z);
            theItemInWorldManager.durabilityRemainingOnBlock = -1;
            digPosition = position;
            digBlock = block;
        }

        ItemInWorldManager manager = theItemInWorldManager;
        ToolHostEvents.addBlockConsumer(world, x, y, z, getConsumer(turtle));
        try {
            for (int i = 0; i < Math.max(1, Math.min(100, Config.toolHostDigFactor)); i++) {
                if (manager.durabilityRemainingOnBlock == -1) {
                    manager.onBlockClicked(x, y, z, Facing.oppositeSide[direction]);
                } else {
                    manager.updateBlockRemoving();
                    if (manager.durabilityRemainingOnBlock >= 9) {
                        manager.uncheckedTryHarvestBlock(x, y, z);
                        manager.durabilityRemainingOnBlock = -1;
                        break;
                    }
                }
            }
        } finally {
            ToolHostEvents.removeBlockConsumer(world, x, y, z);
        }

        return TurtleCommandResult.success();
    }

    @Override
    public ChunkCoordinates getPlayerCoordinates() {
        return coordinates;
    }

    @Override
    public ItemStack getItem(ITurtleAccess turtle) {
        return turtle.getInventory()
            .getStackInSlot(turtle.getSelectedSlot());
    }

    public void updateInformation(ITurtleAccess turtle, int direction) {
        ChunkCoordinates position = coordinates = turtle.getPosition();
        setPositionAndRotation(
            position.posX + 0.5D + 0.51D * Facing.offsetsXForSide[direction],
            position.posY + 0.5D + 0.51D * Facing.offsetsYForSide[direction],
            position.posZ + 0.5D + 0.51D * Facing.offsetsZForSide[direction],
            direction > 2 ? DirectionUtil.toYawAngle(direction) : DirectionUtil.toYawAngle(turtle.getDirection()),
            direction > 2 ? 0.0F : DirectionUtil.toPitchAngle(direction));
    }

    @Override
    public void load(ITurtleAccess turtle, int direction, boolean sneaking) {
        if (loadedStack != null) {
            getAttributeMap().removeAttributeModifiers(loadedStack.getAttributeModifiers());
            loadedStack = null;
        }
        updateInformation(turtle, direction);
        setSneaking(sneaking);
        loadTurtleInventory(turtle);

        loadedStack = inventory.getCurrentItem();
        if (loadedStack != null) {
            getAttributeMap().applyAttributeModifiers(loadedStack.getAttributeModifiers());
        }
    }

    @Override
    public void unload(ITurtleAccess turtle) {
        if (loadedStack != null) {
            getAttributeMap().removeAttributeModifiers(loadedStack.getAttributeModifiers());
            loadedStack = null;
        }
        clearItemInUse();
        setSneaking(false);
        unloadTurtleInventory(turtle);
    }

    private void loadTurtleInventory(ITurtleAccess turtle) {
        IInventory turtleInventory = turtle.getInventory();
        int largerSize = inventory.getSizeInventory();
        int size = Math.min(turtleInventory.getSizeInventory(), largerSize);
        inventory.currentItem = Math.min(turtle.getSelectedSlot(), largerSize - 1);
        for (int i = 0; i < size; i++) {
            inventory.setInventorySlotContents(i, turtleInventory.getStackInSlot(i));
        }
        for (int i = size; i < largerSize; i++) {
            inventory.setInventorySlotContents(i, null);
        }
    }

    private void unloadTurtleInventory(ITurtleAccess turtle) {
        IInventory turtleInventory = turtle.getInventory();
        int largerSize = inventory.getSizeInventory();
        int size = Math.min(turtleInventory.getSizeInventory(), largerSize);
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            turtleInventory.setInventorySlotContents(i, stack == null || stack.stackSize <= 0 ? null : stack);
            inventory.setInventorySlotContents(i, null);
        }
        for (int i = size; i < largerSize; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0) {
                storeItem(stack, turtle);
            }
            inventory.setInventorySlotContents(i, null);
        }
    }

    private void storeItem(ItemStack stack, ITurtleAccess turtle) {
        IInventory turtleInventory = turtle.getInventory();
        ItemStack remainder = InventoryUtil
            .storeItems(stack, turtleInventory, 0, turtleInventory.getSizeInventory(), turtle.getSelectedSlot());
        if (remainder != null) {
            ChunkCoordinates position = turtle.getPosition();
            WorldUtil.dropItemStack(
                remainder,
                worldObj,
                position.posX,
                position.posY,
                position.posZ,
                Facing.oppositeSide[turtle.getDirection()]);
        }
    }
}
