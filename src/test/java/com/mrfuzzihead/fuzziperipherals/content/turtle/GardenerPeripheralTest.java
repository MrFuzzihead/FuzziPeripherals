package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleUpgradeType;

class GardenerPeripheralTest {

    private boolean oldEnabled;
    private ITurtleAccess turtle;
    private IInventory inventory;
    private World world;

    @BeforeEach
    void setUp() {
        oldEnabled = Config.turtleGardenerEnabled;
        Config.turtleGardenerEnabled = true;
        turtle = mock(ITurtleAccess.class);
        inventory = mock(IInventory.class);
        world = mock(World.class);
        when(turtle.getInventory()).thenReturn(inventory);
        when(turtle.getSelectedSlot()).thenReturn(0);
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(4, 64, 4));
        when(turtle.getDirection()).thenReturn(2);
    }

    @AfterEach
    void restore() {
        Config.turtleGardenerEnabled = oldEnabled;
    }

    @Test
    void reportsCropGrowthFromMetadata() {
        int x = 4 + Facing.offsetsXForSide[2];
        int z = 4 + Facing.offsetsZForSide[2];
        when(world.getBlock(x, 64, z)).thenReturn(mock(BlockCrops.class));
        when(world.getBlockMetadata(x, 64, z)).thenReturn(7);

        assertEquals(100.0D, new GardenerPeripheral(turtle).getGrowth(0));
    }

    @Test
    void reportsCocoaGrowthUsingItsLargerMetadataRange() {
        when(world.getBlock(4, 65, 4)).thenReturn(mock(BlockCocoa.class));
        when(world.getBlockMetadata(4, 65, 4)).thenReturn(4);

        assertEquals(50.0D, new GardenerPeripheral(turtle).getGrowth(1));
    }

    @Test
    void returnsNullForNonGrowableBlocks() {
        when(world.getBlock(4, 63, 4)).thenReturn(mock(Block.class));

        assertNull(new GardenerPeripheral(turtle).getGrowth(2));
    }

    @Test
    void refusesToFertilizeWithoutBonemeal() {
        when(inventory.getStackInSlot(0)).thenReturn(null);

        assertFalse(new GardenerPeripheral(turtle).fertilize(3));
    }

    @Test
    void reportsItsPeripheralShape() {
        GardenerPeripheral peripheral = new GardenerPeripheral(turtle);

        assertEquals("gardener", peripheral.getType());
        assertEquals(6, peripheral.getMethodNames().length);
        assertEquals("getGrowth", peripheral.getMethodNames()[0]);
        assertEquals("fertilizeDown", peripheral.getMethodNames()[5]);
    }

    @Test
    void upgradeHasNoCraftingItemWhenDisabled() {
        Config.turtleGardenerEnabled = false;

        assertNull(new TurtleUpgradeGardener().getCraftingItem());
        assertTrue(new TurtleUpgradeGardener().getType() == TurtleUpgradeType.Peripheral);
    }
}
