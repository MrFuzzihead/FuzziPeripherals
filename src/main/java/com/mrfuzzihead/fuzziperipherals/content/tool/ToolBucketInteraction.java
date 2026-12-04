package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidContainerRegistry.FluidContainerData;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleCommandResult;

/**
 * Bucket handling for the Tool Manipulator.
 *
 * <p>
 * Vanilla buckets are handled as source-only fill and side-aware pour. Forge fluid containers and
 * {@link IFluidBlock}s are accepted too, but the container is only drained after it has confirmed
 * it can accept the fluid, so a refused transfer leaves the world untouched.
 * </p>
 */
final class ToolBucketInteraction {

    private ToolBucketInteraction() {}

    static boolean canUse(ITurtleAccess turtle, FakePlayer player, ItemStack stack, ForgeDirection direction,
        MovingObjectPosition hit) {
        if (!Config.toolHostAllowBucket || !isBucket(stack)) {
            return false;
        }
        World world = turtle.getWorld();
        if (isFilled(stack)) {
            int[] target = placeTarget(turtle, direction, hit);
            return target != null && isEditable(world, target[0], target[1], target[2], player)
                && canPlace(world, target[0], target[1], target[2]);
        }
        int[] source = sourceTarget(turtle, direction, hit);
        return source != null && isEditable(world, source[0], source[1], source[2], player)
            && sourceFluid(world, source[0], source[1], source[2]) != null;
    }

    static TurtleCommandResult use(ITurtleAccess turtle, FakePlayer player, ItemStack stack, ForgeDirection direction,
        MovingObjectPosition hit) {
        if (!Config.toolHostAllowBucket || !isBucket(stack)) {
            return null;
        }
        World world = turtle.getWorld();

        if (isFilled(stack)) {
            int[] target = placeTarget(turtle, direction, hit);
            if (target == null) {
                return null;
            }
            int x = target[0];
            int y = target[1];
            int z = target[2];
            if (!isEditable(world, x, y, z, player)) {
                return TurtleCommandResult.failure("Cannot use protected block");
            }
            ItemStack emptied = place(world, x, y, z, stack);
            if (emptied == null) {
                return null;
            }
            replaceHeld(player, stack, emptied);
            return TurtleCommandResult.success(new Object[] { "bucket", "place" });
        }

        int[] source = sourceTarget(turtle, direction, hit);
        if (source == null) {
            return null;
        }
        int x = source[0];
        int y = source[1];
        int z = source[2];
        if (!isEditable(world, x, y, z, player)) {
            return TurtleCommandResult.failure("Cannot use protected block");
        }
        ItemStack filled = fill(world, x, y, z, stack);
        if (filled == null) {
            return null;
        }
        replaceHeld(player, stack, filled);
        return TurtleCommandResult.success(new Object[] { "bucket", "fill" });
    }

    private static int[] sourceTarget(ITurtleAccess turtle, ForgeDirection direction, MovingObjectPosition hit) {
        if (isBlockHit(hit)) {
            return new int[] { hit.blockX, hit.blockY, hit.blockZ };
        }
        ChunkCoordinates position = turtle.getPosition();
        return new int[] { position.posX + direction.offsetX, position.posY + direction.offsetY,
            position.posZ + direction.offsetZ };
    }

    private static int[] placeTarget(ITurtleAccess turtle, ForgeDirection direction, MovingObjectPosition hit) {
        if (isBlockHit(hit)) {
            int side = hit.sideHit;
            if (side < 0 || side >= Facing.offsetsXForSide.length) {
                return null;
            }
            return new int[] { hit.blockX + Facing.offsetsXForSide[side], hit.blockY + Facing.offsetsYForSide[side],
                hit.blockZ + Facing.offsetsZForSide[side] };
        }
        if (hit != null) {
            return null;
        }
        ChunkCoordinates position = turtle.getPosition();
        int x = position.posX + direction.offsetX;
        int y = position.posY + direction.offsetY;
        int z = position.posZ + direction.offsetZ;
        return isSupported(turtle.getWorld(), x, y, z) ? new int[] { x, y, z } : null;
    }

    static boolean isBucket(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        if (stack.getItem() == Items.bucket || stack.getItem() == Items.water_bucket
            || stack.getItem() == Items.lava_bucket) {
            return true;
        }
        try {
            return FluidContainerRegistry.isEmptyContainer(stack) || FluidContainerRegistry.isFilledContainer(stack);
        } catch (ExceptionInInitializerError | NoClassDefFoundError unavailable) {
            // Unit tests do not bootstrap Forge's fluid registry; in game the registry is present.
            return false;
        }
    }

    private static boolean isFilled(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        if (stack.getItem() == Items.water_bucket || stack.getItem() == Items.lava_bucket) {
            return true;
        }
        try {
            return FluidContainerRegistry.isFilledContainer(stack);
        } catch (ExceptionInInitializerError | NoClassDefFoundError unavailable) {
            return false;
        }
    }

    private static boolean isBlockHit(MovingObjectPosition hit) {
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
    }

    private static boolean isEditable(World world, int x, int y, int z, FakePlayer player) {
        return !ComputerCraft.turtlesObeyBlockProtection || ComputerCraft.isBlockEditable(world, x, y, z, player);
    }

    private static boolean canPlace(World world, int x, int y, int z) {
        Material material = world.getBlock(x, y, z)
            .getMaterial();
        return world.isAirBlock(x, y, z) || !material.isSolid();
    }

    private static boolean isSupported(World world, int x, int y, int z) {
        Block below = world.getBlock(x, y - 1, z);
        return below != null && below.getMaterial()
            .isSolid();
    }

    private static FluidStack sourceFluid(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial() == Material.water) {
            return world.getBlockMetadata(x, y, z) == 0 ? new FluidStack(FluidRegistry.WATER, 1000) : null;
        }
        if (block.getMaterial() == Material.lava) {
            return world.getBlockMetadata(x, y, z) == 0 ? new FluidStack(FluidRegistry.LAVA, 1000) : null;
        }
        return block instanceof IFluidBlock ? ((IFluidBlock) block).drain(world, x, y, z, false) : null;
    }

    private static ItemStack fill(World world, int x, int y, int z, ItemStack empty) {
        Block block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        if (block.getMaterial() == Material.water && metadata == 0) {
            world.setBlockToAir(x, y, z);
            return new ItemStack(Items.water_bucket);
        }
        if (block.getMaterial() == Material.lava && metadata == 0) {
            world.setBlockToAir(x, y, z);
            return new ItemStack(Items.lava_bucket);
        }

        FluidStack fluid = sourceFluid(world, x, y, z);
        if (fluid == null) {
            return null;
        }
        ItemStack filled = FluidContainerRegistry.fillFluidContainer(fluid, empty);
        if (filled == null) {
            return null;
        }
        FluidStack contents = FluidContainerRegistry.getFluidForFilledItem(filled);
        if (contents == null || contents.amount <= 0 || !takeFluid(world, x, y, z)) {
            return null;
        }
        return filled;
    }

    private static boolean takeFluid(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block instanceof IFluidBlock) {
            FluidStack drained = ((IFluidBlock) block).drain(world, x, y, z, true);
            return drained != null && drained.amount > 0;
        }
        return block.getMaterial()
            .isLiquid() && world.setBlockToAir(x, y, z);
    }

    private static ItemStack place(World world, int x, int y, int z, ItemStack filled) {
        if (!(filled.getItem() instanceof ItemBucket)) {
            return null;
        }
        if (!((ItemBucket) filled.getItem()).tryPlaceContainedLiquid(world, x, y, z)) {
            return null;
        }
        ItemStack empty = emptyContainer(filled);
        return empty == null ? new ItemStack(Items.bucket) : empty;
    }

    private static ItemStack emptyContainer(ItemStack filled) {
        for (FluidContainerData data : FluidContainerRegistry.getRegisteredFluidContainerData()) {
            if (data.filledContainer.getItem() == filled.getItem()
                && data.filledContainer.getItemDamage() == filled.getItemDamage()) {
                ItemStack empty = data.emptyContainer.copy();
                empty.stackSize = 1;
                return empty;
            }
        }
        return null;
    }

    private static void replaceHeld(FakePlayer player, ItemStack held, ItemStack container) {
        container.stackSize = 1;
        if (held.stackSize > 1) {
            held.stackSize--;
            if (!player.inventory.addItemStackToInventory(container)) {
                player.dropPlayerItemWithRandomChoice(container, false);
            }
        } else {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, container);
        }
    }
}
