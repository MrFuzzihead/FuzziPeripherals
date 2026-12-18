package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;

class NeuralSlotsTest {

    @AfterEach
    void reset() {
        NeuralSlots.resetForTest();
        GlassesSlots.setActive(null);
    }

    @Test
    void resolvesNeuralItemFromActiveSlot() {
        EntityPlayer player = player();
        ItemStack neural = new ItemStack(new ItemNeuralInterface());
        NeuralSlots.setActive(slot("brain", neural, true));

        assertSame(neural, NeuralSlots.worn(player));
        assertTrue(NeuralSlots.isWearing(player));
        assertTrue(NeuralSlots.hasAvailableSlot());
        assertEqualsName(
            "brain",
            NeuralSlots.active()
                .getName());
    }

    @Test
    void defaultResolverNeverFallsBackToHelmetArmorSlot() {
        EntityPlayer player = player();
        player.inventory.armorInventory[3] = new ItemStack(new ItemNeuralInterface());

        assertFalse(NeuralSlots.hasAvailableSlot());
        assertNull(NeuralSlots.worn(player));
        assertFalse(NeuralSlots.isWearing(player));
    }

    @Test
    void activeSlotIgnoresNonNeuralStacksAndUnavailableSlots() {
        EntityPlayer player = player();
        NeuralSlots.setActive(slot("head", new ItemStack(new ItemGlasses()), true));
        assertNull(NeuralSlots.worn(player));

        NeuralSlots.setActive(slot("head", new ItemStack(new ItemNeuralInterface()), false));
        assertFalse(NeuralSlots.hasAvailableSlot());
        assertNull(NeuralSlots.worn(player));
    }

    @Test
    void glassesAndNeuralCanCoexistWithoutReplacingEachOther() {
        EntityPlayer player = player();
        ItemStack glasses = new ItemStack(new ItemGlasses());
        ItemStack neural = new ItemStack(new ItemNeuralInterface());
        player.inventory.armorInventory[3] = glasses;
        NeuralSlots.setActive(slot("head", neural, true));

        assertSame(glasses, GlassesSlots.worn(player));
        assertSame(neural, NeuralSlots.worn(player));
        assertTrue(GlassesSlots.isWearing(player));
        assertTrue(NeuralSlots.isWearing(player));
    }

    @Test
    void nullPlayerAndNullActiveSlotAreSafe() {
        NeuralSlots.setActive(slot("brain", new ItemStack(new ItemNeuralInterface()), true));
        assertNull(NeuralSlots.worn(null));
        assertFalse(NeuralSlots.isWearing(null));

        NeuralSlots.setActive(null);
        assertSame(BaublesNeuralSlot.INSTANCE, NeuralSlots.active());
        assertFalse(NeuralSlots.hasAvailableSlot());
    }

    private static void assertEqualsName(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private static NeuralSlot slot(String name, ItemStack stack, boolean available) {
        return new NeuralSlot() {

            @Override
            public ItemStack get(EntityPlayer player) {
                return stack;
            }

            @Override
            public void set(EntityPlayer player, ItemStack value) {}

            @Override
            public String getName() {
                return name;
            }

            @Override
            public boolean isAvailable() {
                return available;
            }
        };
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }
}
