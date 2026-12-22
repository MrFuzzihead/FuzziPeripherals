package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.io.InputStream;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import baubles.api.IBauble;
import baubles.api.expanded.IBaubleExpanded;

class BaublesNeuralCompatTest {

    @AfterEach
    void reset() {
        BaublesNeuralCompat.resetForTest();
        NeuralSlots.resetForTest();
    }

    @Test
    void noBaublesRuntimeIsInertAndDoesNotThrow() {
        assertFalse(BaublesNeuralCompat.isExpandedAvailable());
        assertFalse(BaublesNeuralCompat.isAvailable());
        BaublesNeuralCompat.registerSlot();
        assertFalse(BaublesNeuralCompat.hasNeuralSlot());

        assertNull(BaublesNeuralCompat.getNeural(null));
        assertNull(BaublesNeuralCompat.getNeural(player()));
        BaublesNeuralCompat.setNeural(null, new ItemStack(new ItemNeuralInterface()));
        BaublesNeuralCompat.setNeural(player(), new ItemStack(new ItemNeuralInterface()));
        assertFalse(NeuralSlots.hasAvailableSlot());
        assertNull(NeuralSlots.worn(player()));
    }

    @Test
    void brainSlotWinsWhenAssignedAndHeadSlotsAreOrderedDeduplicated() {
        if (!BaublesNeuralCompat.isExpandedAvailable()) {
            assertNull(BaublesNeuralCompat.getNeural(player()));
        }
        assertArrayEquals(
            new int[] { 2, 0, 1 },
            BaublesNeuralCompat.rankSlotIndexes(new int[] { 2, 0 }, new int[] { 0, 1 }));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(new int[] { 3 }, new int[] { 1 })
                .equals(BaublesNeuralCompat.BRAIN_SLOT_TYPE));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(new int[0], new int[] { 1 })
                .equals(BaublesNeuralCompat.HEAD_SLOT_TYPE));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(null, null)
                .equals(BaublesNeuralCompat.HEAD_SLOT_TYPE));
        assertArrayEquals(new int[0], BaublesNeuralCompat.rankSlotIndexes(null, null));
    }

    @Test
    void baublesVariantAdvertisesHeadFallbackWhenNoBrainSlotAndStaysIsolated() {
        ItemBaublesNeuralInterface item = new ItemBaublesNeuralInterface();
        ItemStack stack = new ItemStack(item);

        assertArrayEquals(new String[] { BaublesNeuralCompat.HEAD_SLOT_TYPE }, item.getBaubleTypes(stack));
        assertNull(item.getBaubleType(stack));
        assertTrue(item.canEquip(stack, null));
        assertTrue(item.canUnequip(stack, null));
        item.onWornTick(stack, null);
        item.onEquipped(stack, null);
        item.onUnequipped(stack, null);
        assertTrue(item instanceof ItemNeuralInterface);
        assertTrue(item instanceof IBauble);
        assertTrue(item instanceof IBaubleExpanded);
    }

    @Test
    void dedicatedBrainSlotTextureIsBundledForBaubles() throws Exception {
        String path = "/assets/baubles/textures/items/empty_bauble_slot_" + BaublesNeuralCompat.BRAIN_SLOT_TYPE
            + ".png";
        try (InputStream stream = BaublesNeuralCompatTest.class.getResourceAsStream(path)) {
            assertTrue(stream != null, "Baubles dedicated brain slot icon must be bundled");
            byte[] header = new byte[24];
            int read = 0;
            while (read < header.length) {
                int count = stream.read(header, read, header.length - read);
                if (count < 0) {
                    break;
                }
                read += count;
            }
            assertEquals(24, read, "Brain slot PNG header must be complete");
            assertEquals(0x89, header[0] & 0xFF);
            assertEquals('P', header[1]);
            assertEquals('N', header[2]);
            assertEquals('G', header[3]);
            assertEquals(16, readInt(header, 16), "Brain slot icon width must be 16px");
            assertEquals(16, readInt(header, 20), "Brain slot icon height must be 16px");
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 24) | ((bytes[offset + 1] & 0xFF) << 16)
            | ((bytes[offset + 2] & 0xFF) << 8)
            | (bytes[offset + 3] & 0xFF);
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }
}
