package com.mrfuzzihead.fuzziperipherals.content.binding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;

class HeldHandsTest {

    @AfterEach
    void reset() {
        HeldHands.resetForTest();
    }

    @Test
    void defaultBackendUsesMainHandAndToleratesMissingOffhand() {
        assertFalse(HeldHands.backhandAvailable());
        ItemStack stack = new ItemStack(new ItemGlasses());
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getCurrentEquippedItem()).thenReturn(stack);

        assertEquals(
            HeldHand.MAIN_HAND,
            HeldHands.active(player)
                .getHand());
        assertSame(
            stack,
            HeldHands.main(player)
                .getStack());
        assertTrue(
            HeldHands.off(player)
                .isEmpty());
        assertTrue(
            HeldHands.opposite(player, stack)
                .isEmpty());
        assertNull(
            HeldHands.active(null)
                .getStack());
        assertTrue(
            HeldHands.heldStacks(null)
                .isEmpty());
        HeldHands.registerOffhandPriority(ItemGlasses.class);
    }

    @Test
    void simulatedBackhandExposesBothHandsAndActiveOrder() {
        ItemStack mainStack = new ItemStack(new ItemGlasses());
        ItemStack offStack = new ItemStack(new ItemGlasses());
        FakeHands hands = new FakeHands(mainStack, offStack, HeldHand.OFF_HAND);
        HeldHands.setAccessForTest(hands);
        EntityPlayer player = mock(EntityPlayer.class);

        assertEquals(
            HeldHand.OFF_HAND,
            HeldHands.active(player)
                .getHand());
        assertSame(
            offStack,
            HeldHands.active(player)
                .getStack());
        assertSame(
            mainStack,
            HeldHands.opposite(player, HeldHand.OFF_HAND)
                .getStack());
        assertSame(
            offStack,
            HeldHands.opposite(player, HeldHand.MAIN_HAND)
                .getStack());
        assertSame(
            mainStack,
            HeldHands.opposite(player, offStack)
                .getStack());
        assertEquals(
            HeldHand.OFF_HAND,
            HeldHands.locate(player, offStack)
                .getHand());
        assertEquals(
            HeldHand.MAIN_HAND,
            HeldHands.locate(player, mainStack)
                .getHand());

        List<HeldStack> ordered = HeldHands.heldStacks(player);
        assertEquals(2, ordered.size());
        assertSame(
            offStack,
            ordered.get(0)
                .getStack());
        assertSame(
            mainStack,
            ordered.get(1)
                .getStack());

        HeldHands.registerOffhandPriority(ItemGlasses.class);
        assertSame(ItemGlasses.class, hands.registeredPriority);
    }

    @Test
    void mainActiveOrderIsMainThenOffAndResetRestoresDefault() {
        ItemStack mainStack = new ItemStack(new ItemGlasses());
        ItemStack offStack = new ItemStack(new ItemGlasses());
        HeldHands.setAccessForTest(new FakeHands(mainStack, offStack, HeldHand.MAIN_HAND));
        EntityPlayer player = mock(EntityPlayer.class);

        List<HeldStack> ordered = HeldHands.heldStacks(player);
        assertSame(
            mainStack,
            ordered.get(0)
                .getStack());
        assertSame(
            offStack,
            ordered.get(1)
                .getStack());
        assertFalse(
            HeldHands.off(player)
                .isEmpty());

        HeldHands.resetForTest();
        when(player.getCurrentEquippedItem()).thenReturn(mainStack);
        assertSame(
            mainStack,
            HeldHands.main(player)
                .getStack());
        assertTrue(
            HeldHands.off(player)
                .isEmpty());
    }
}
