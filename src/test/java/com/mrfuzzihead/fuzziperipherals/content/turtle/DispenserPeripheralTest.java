package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.inventory.IInventory;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleUpgradeType;

class DispenserPeripheralTest {

    private boolean oldEnabled;
    private boolean oldDestructive;
    private ITurtleAccess turtle;
    private IInventory inventory;

    @BeforeEach
    void setUp() {
        oldEnabled = Config.turtleDispenserEnabled;
        oldDestructive = Config.turtleDispenserAllowDestructive;
        Config.turtleDispenserEnabled = true;
        Config.turtleDispenserAllowDestructive = true;
        turtle = mock(ITurtleAccess.class);
        inventory = mock(IInventory.class);
        when(turtle.getInventory()).thenReturn(inventory);
        when(turtle.getWorld()).thenReturn(mock(World.class));
        when(turtle.getSelectedSlot()).thenReturn(4);
        when(inventory.getSizeInventory()).thenReturn(16);
    }

    @AfterEach
    void restore() {
        Config.turtleDispenserEnabled = oldEnabled;
        Config.turtleDispenserAllowDestructive = oldDestructive;
    }

    @Test
    void defaultsToTheSelectedSlot() throws Exception {
        assertEquals(4, DispenserPeripheral.parseSlot(turtle, null));
        assertEquals(4, DispenserPeripheral.parseSlot(turtle, new Object[0]));
    }

    @Test
    void acceptsAOneBasedSlotArgument() throws Exception {
        assertEquals(1, DispenserPeripheral.parseSlot(turtle, new Object[] { 2 }));
        assertEquals(1, DispenserPeripheral.parseSlot(turtle, new Object[] { 2.0D }));
    }

    @Test
    void rejectsNonIntegerSlots() {
        assertThrows(LuaException.class, () -> DispenserPeripheral.parseSlot(turtle, new Object[] { 2.5D }));
        assertThrows(LuaException.class, () -> DispenserPeripheral.parseSlot(turtle, new Object[] { "2" }));
    }

    @Test
    void rejectsOutOfRangeSlots() {
        assertThrows(LuaException.class, () -> DispenserPeripheral.parseSlot(turtle, new Object[] { 0 }));
        assertThrows(LuaException.class, () -> DispenserPeripheral.parseSlot(turtle, new Object[] { 17 }));
    }

    @Test
    void cannotDispenseAnEmptySlot() {
        when(inventory.getStackInSlot(0)).thenReturn(null);

        assertFalse(new DispenserPeripheral(turtle).canDispense(0, 2));
        assertFalse(new DispenserPeripheral(turtle).dispense(0, 2));
    }

    @Test
    void rejectsDisabledUpgradeCalls() {
        Config.turtleDispenserEnabled = false;

        assertThrows(
            LuaException.class,
            () -> new DispenserPeripheral(turtle).callMethod(null, null, 0, new Object[0]));
    }

    @Test
    void reportsItsPeripheralShape() {
        DispenserPeripheral peripheral = new DispenserPeripheral(turtle);

        assertEquals("dispenser", peripheral.getType());
        assertEquals(2, peripheral.getTypes().length);
        assertEquals("flinging", peripheral.getTypes()[1]);
        assertEquals(4, peripheral.getMethodNames().length);
        assertEquals("dispense", peripheral.getMethodNames()[0]);
        assertEquals("canDispense", peripheral.getMethodNames()[3]);
    }

    @Test
    void upgradeHasNoCraftingItemWhenDisabled() {
        Config.turtleDispenserEnabled = false;

        assertNull(new TurtleUpgradeDispenser().getCraftingItem());
        assertTrue(new TurtleUpgradeDispenser().getType() == TurtleUpgradeType.Peripheral);
    }
}
