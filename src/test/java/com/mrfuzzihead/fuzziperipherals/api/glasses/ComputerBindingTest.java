package com.mrfuzzihead.fuzziperipherals.api.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;

class ComputerBindingTest {

    @Test
    void unboundStackReportsNoComputerOrTerminal() {
        ItemStack stack = new ItemStack(new ItemGlasses());

        assertEquals(0, ComputerBinding.getComputerId(stack));
        assertFalse(ComputerBinding.isBound(stack));
        assertEquals(0L, TerminalId.get(stack));
    }

    @Test
    void bindStoresComputerIdAndCreatesATerminal() {
        ItemStack stack = new ItemStack(new ItemGlasses());

        ComputerBinding.bind(stack, 42);

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertTrue(ComputerBinding.isBound(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        assertEquals(42, new ItemGlasses().getBoundComputerId(stack));
    }

    @Test
    void bindKeepsAnExistingTerminal() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        TerminalId.set(stack, 12345L);

        ComputerBinding.bind(stack, 7);

        assertEquals(12345L, TerminalId.get(stack));
        assertEquals(7, ComputerBinding.getComputerId(stack));
    }

    @Test
    void clearRemovesTheComputerButKeepsTheTerminal() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, 7);
        long terminalId = TerminalId.get(stack);

        ComputerBinding.clear(stack);

        assertEquals(0, ComputerBinding.getComputerId(stack));
        assertFalse(ComputerBinding.isBound(stack));
        assertEquals(terminalId, TerminalId.get(stack));
    }

    @Test
    void clearOnUnboundStackIsSafeAndRemovesEmptyTag() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.clear(stack);
        assertEquals(0, ComputerBinding.getComputerId(stack));

        ComputerBinding.bind(stack, 7);
        ComputerBinding.clear(stack);
        assertTrue(stack.hasTagCompound(), "the terminal tag created by bind survives unbinding");
        assertFalse(ComputerBinding.isBound(stack));
    }

    @Test
    void invalidComputerIdsAreRejected() {
        ItemStack stack = new ItemStack(new ItemGlasses());

        assertThrows(IllegalArgumentException.class, () -> ComputerBinding.bind(stack, 0));
        assertThrows(IllegalArgumentException.class, () -> ComputerBinding.bind(stack, -3));
        assertThrows(IllegalArgumentException.class, () -> ComputerBinding.bind(null, 1));
        assertEquals(0, ComputerBinding.getComputerId(stack));
    }

    @Test
    void copiedStacksResolveTheSameBinding() {
        ItemStack original = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(original, 11);
        long terminalId = TerminalId.get(original);

        ItemStack copy = original.copy();

        assertEquals(11, ComputerBinding.getComputerId(copy));
        assertEquals(terminalId, TerminalId.get(copy));
        assertNotEquals(0L, terminalId);
    }

    @Test
    void rebindReplacesTheComputerAndPreservesTheTerminal() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, 7);
        long terminalId = TerminalId.get(stack);

        ComputerBinding.bind(stack, 8);
        assertEquals(8, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));

        ComputerBinding.bind(stack, 8);
        assertEquals(8, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
    }

    @Test
    void bindAfterClearPreservesTheTerminalAndReusesIt() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, 7);
        long terminalId = TerminalId.get(stack);
        ComputerBinding.clear(stack);

        ComputerBinding.bind(stack, 9);

        assertEquals(9, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
    }

    @Test
    void invalidBindDoesNotMutateAnExistingBinding() {
        ItemStack stack = new ItemStack(new ItemGlasses());
        TerminalId.set(stack, 12345L);
        ComputerBinding.bind(stack, 7);

        assertThrows(IllegalArgumentException.class, () -> ComputerBinding.bind(stack, 0));
        assertThrows(IllegalArgumentException.class, () -> ComputerBinding.bind(stack, -4));

        assertEquals(7, ComputerBinding.getComputerId(stack));
        assertEquals(12345L, TerminalId.get(stack));
    }

    @Test
    void nullAndNonPositiveTagsAreTreatedAsUnbound() {
        assertFalse(ComputerBinding.isBound(null));
        assertEquals(0, ComputerBinding.getComputerId(null));
        ComputerBinding.clear(null);

        ItemStack zero = new ItemStack(new ItemGlasses());
        zero.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        zero.getTagCompound()
            .setInteger(ComputerBinding.BOUND_COMPUTER_TAG, 0);
        assertEquals(0, ComputerBinding.getComputerId(zero));
        assertFalse(ComputerBinding.isBound(zero));

        ItemStack negative = new ItemStack(new ItemGlasses());
        negative.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        negative.getTagCompound()
            .setInteger(ComputerBinding.BOUND_COMPUTER_TAG, -9);
        assertEquals(0, ComputerBinding.getComputerId(negative));
        assertFalse(ComputerBinding.isBound(negative));
    }
}
