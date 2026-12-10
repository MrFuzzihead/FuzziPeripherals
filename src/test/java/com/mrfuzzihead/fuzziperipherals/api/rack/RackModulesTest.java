package com.mrfuzzihead.fuzziperipherals.api.rack;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.api.peripheral.IPeripheral;

class RackModulesTest {

    @AfterEach
    void clear() {
        RackModules.clear();
    }

    @Test
    void registersAndRejectsExplicitModules() {
        Item registered = new Item();
        IPeripheral peripheral = mock(IPeripheral.class);
        RackModules.register(registered, (stack, world, x, y, z) -> new RackModuleHandle() {

            @Override
            public IPeripheral getPeripheral() {
                return peripheral;
            }

            @Override
            public TileEntity getTileEntity() {
                return null;
            }
        });

        assertNotNull(RackModules.get(new ItemStack(registered)));
        assertNull(RackModules.get(new ItemStack(new Item())));
        assertThrows(IllegalStateException.class, () -> RackModules.register(registered, (s, w, x, y, z) -> null));
    }
}
