package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;
import dan200.computercraft.shared.computer.core.ClientComputerRegistry;

class ItemGlassesTooltipTest {

    @Test
    void tooltipShowsTheBoundComputerFallbackAndFormattedTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.setTerminalId(stack, 0x12345678L);
        item.bindToComputer(stack, 31);

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);

        assertEquals("Bound to Computer 31", tooltip.get(0));
        assertEquals("Terminal: " + TerminalId.format(0x12345678L), tooltip.get(1));
        assertEquals("39U", TerminalId.format(4242L));
        assertEquals("Z", TerminalId.format(35L));
        assertEquals("10", TerminalId.format(36L));
        assertEquals("0", TerminalId.format(0L));
    }

    @Test
    void tooltipUsesTheTrimmedComputerLabelWhenTheRegistryKnowsIt() {
        ClientComputerRegistry original = ComputerCraft.clientComputerRegistry;
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer computer = mock(ClientComputer.class);
        when(computer.getLabel()).thenReturn("  My Pocket  ");
        when(registry.lookup(31)).thenReturn(computer);
        try {
            ComputerCraft.clientComputerRegistry = registry;

            assertEquals("My Pocket", ItemGlasses.boundComputerName(31));

            ItemGlasses item = new ItemGlasses();
            ItemStack stack = new ItemStack(item);
            item.setTerminalId(stack, 4242L);
            item.bindToComputer(stack, 31);
            List<String> tooltip = new ArrayList<>();
            item.addInformation(stack, null, tooltip, false);

            assertEquals("Bound to My Pocket", tooltip.get(0));
            assertEquals("Terminal: 39U", tooltip.get(1));
        } finally {
            ComputerCraft.clientComputerRegistry = original;
        }
    }

    @Test
    void tooltipFallsBackToTheComputerIdForMissingBlankOrFailedLabels() {
        ClientComputerRegistry original = ComputerCraft.clientComputerRegistry;
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer blankComputer = mock(ClientComputer.class);
        when(blankComputer.getLabel()).thenReturn("   ");
        when(registry.lookup(31)).thenReturn(blankComputer);
        when(registry.lookup(32)).thenThrow(new IllegalStateException("registry not ready"));
        try {
            ComputerCraft.clientComputerRegistry = registry;

            assertEquals("Computer 31", ItemGlasses.boundComputerName(31));
            assertEquals("Computer 32", ItemGlasses.boundComputerName(32));
            assertEquals("Computer 33", ItemGlasses.boundComputerName(33), "missing entries use the numeric id");

            ComputerCraft.clientComputerRegistry = null;
            assertEquals("Computer 34", ItemGlasses.boundComputerName(34));
        } finally {
            ComputerCraft.clientComputerRegistry = original;
        }
    }

    @Test
    void tooltipReportsAnUnboundTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.setTerminalId(stack, 0x12345678L);
        ComputerBinding.clear(stack);

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);

        assertEquals("Not bound to a computer", tooltip.get(0));
        assertTrue(tooltip.contains("Terminal: " + TerminalId.format(0x12345678L)));
    }
}
