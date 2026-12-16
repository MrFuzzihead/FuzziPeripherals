package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class BaublesGlassesTest {

    @Test
    void baublesVariantAdvertisesOnlyTheDedicatedGlassesSlot() {
        ItemBaublesGlasses item = new ItemBaublesGlasses();
        ItemStack stack = new ItemStack(item);
        assertArrayEquals(new String[] { "glasses" }, item.getBaubleTypes(stack));
        assertNull(item.getBaubleType(stack));
        assertTrue(item.canEquip(stack, null));
        assertTrue(item.canUnequip(stack, null));
        item.onEquipped(stack, null);
        item.onWornTick(stack, null);
        item.onUnequipped(stack, null);
    }
}
