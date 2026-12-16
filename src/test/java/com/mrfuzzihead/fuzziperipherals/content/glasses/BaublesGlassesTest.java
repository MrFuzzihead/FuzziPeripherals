package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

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

    @Test
    void dedicatedGlassesSlotTextureIsBundledForBaubles() throws Exception {
        try (InputStream stream = BaublesGlassesTest.class
            .getResourceAsStream("/assets/baubles/textures/items/empty_bauble_slot_glasses.png")) {
            assertTrue(stream != null && stream.read() >= 0, "Baubles glasses slot icon must be bundled");
        }
    }
}
