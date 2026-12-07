package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleUpgradeType;

class FeederPeripheralTest {

    private static final class TestItem extends Item {
    }

    private boolean oldEnabled;
    private ITurtleAccess turtle;
    private IInventory inventory;
    private World world;
    private EntityAnimal animal;

    @BeforeEach
    void setUp() {
        oldEnabled = Config.turtleFeederEnabled;
        Config.turtleFeederEnabled = true;
        turtle = mock(ITurtleAccess.class);
        inventory = mock(IInventory.class);
        world = mock(World.class);
        animal = mock(EntityAnimal.class);
        when(turtle.getInventory()).thenReturn(inventory);
        when(turtle.getSelectedSlot()).thenReturn(0);
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(4, 64, 4));
        when(inventory.getStackInSlot(0)).thenReturn(new ItemStack(new TestItem(), 2));
        when(animal.getGrowingAge()).thenReturn(0);
        when(animal.isInLove()).thenReturn(false);
        when(animal.isBreedingItem(any(ItemStack.class))).thenReturn(true);
        when(world.getEntitiesWithinAABB(eq(EntityAnimal.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(animal));
    }

    @AfterEach
    void restore() {
        Config.turtleFeederEnabled = oldEnabled;
    }

    @Test
    void feedsOneEligibleAnimalAndConsumesOneItem() {
        FeederPeripheral peripheral = new FeederPeripheral(turtle);

        assertTrue(peripheral.feed());
        verify(animal).func_146082_f(null);
        ArgumentCaptor<ItemStack> captor = ArgumentCaptor.forClass(ItemStack.class);
        verify(inventory).setInventorySlotContents(eq(0), captor.capture());
        assertEquals(1, captor.getValue().stackSize);
    }

    @Test
    void emptiesTheSelectedSlotAfterTheLastItem() {
        when(inventory.getStackInSlot(0)).thenReturn(new ItemStack(new TestItem(), 1));

        assertTrue(new FeederPeripheral(turtle).feed());
        verify(inventory).setInventorySlotContents(0, null);
    }

    @Test
    void ignoresAnimalsThatAreNotReadyToBreed() {
        when(animal.getGrowingAge()).thenReturn(-1);

        assertFalse(new FeederPeripheral(turtle).feed());
        verify(animal, never()).func_146082_f(any());
    }

    @Test
    void ignoresAnimalsAlreadyInLove() {
        when(animal.isInLove()).thenReturn(true);

        assertFalse(new FeederPeripheral(turtle).feed());
        verify(animal, never()).func_146082_f(any());
    }

    @Test
    void returnsFalseWithAnEmptySelectedSlot() {
        when(inventory.getStackInSlot(0)).thenReturn(null);

        assertFalse(new FeederPeripheral(turtle).feed());
        verify(animal, never()).isBreedingItem(any(ItemStack.class));
    }

    @Test
    void reportsItsPeripheralShape() {
        FeederPeripheral peripheral = new FeederPeripheral(turtle);

        assertEquals("feeder", peripheral.getType());
        assertEquals(1, peripheral.getMethodNames().length);
        assertEquals("feed", peripheral.getMethodNames()[0]);
    }

    @Test
    void upgradeHasNoCraftingItemWhenDisabled() {
        Config.turtleFeederEnabled = false;

        assertNull(new TurtleUpgradeFeeder().getCraftingItem());
        assertTrue(new TurtleUpgradeFeeder().getType() == TurtleUpgradeType.Peripheral);
    }
}
