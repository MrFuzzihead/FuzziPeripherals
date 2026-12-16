package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;
import dan200.computercraft.shared.computer.core.ClientComputerRegistry;

class ItemGlassesTooltipTest {

    private ClientComputerRegistry originalRegistry;

    @BeforeEach
    void captureRegistry() {
        originalRegistry = ComputerCraft.clientComputerRegistry;
    }

    @AfterEach
    void restoreRegistry() {
        ComputerCraft.clientComputerRegistry = originalRegistry;
    }

    @Test
    void tooltipShowsTheBoundComputerFallbackAndFormattedTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.setTerminalId(stack, 0x12345678L);
        item.bindToComputer(stack, 31);

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);

        assertEquals(StatCollector.translateToLocal("item.fuzziperipherals.glasses.tooltip"), tooltip.get(0));
        assertEquals("\u00a7aBound to Computer 31", tooltip.get(1));
        assertEquals("\u00a7bTerminal: " + TerminalId.format(0x12345678L), tooltip.get(2));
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

            assertEquals("\u00a7aBound to My Pocket", tooltip.get(1));
            assertEquals("\u00a7bTerminal: 39U", tooltip.get(2));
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

        assertEquals("\u00a7cNot bound to a computer", tooltip.get(1));
        assertTrue(tooltip.contains("\u00a7bTerminal: " + TerminalId.format(0x12345678L)));
    }

    @Test
    void tooltipUsesTrimmedClientLabelForTheBoundComputerId() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.setTerminalId(stack, 0x12345678L);
        item.bindToComputer(stack, 31);
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer computer = mock(ClientComputer.class);
        when(registry.lookup(31)).thenReturn(computer);
        when(computer.getLabel()).thenReturn("  Navigation Rig  ");
        ComputerCraft.clientComputerRegistry = registry;

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);

        assertEquals("\u00a7aBound to Navigation Rig", tooltip.get(1));
        assertEquals("\u00a7bTerminal: " + TerminalId.format(0x12345678L), tooltip.get(2));
        assertEquals("Navigation Rig", ItemGlasses.boundComputerName(31));
        verify(registry, times(2)).lookup(31);
    }

    @Test
    void tooltipFallsBackToIdForMissingBlankOrNonStringLabels() {
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer computer = mock(ClientComputer.class);
        when(registry.lookup(31)).thenReturn(computer);
        ComputerCraft.clientComputerRegistry = registry;
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.bindToComputer(stack, 31);

        for (String label : new String[] { null, "", "   ", "\t\n" }) {
            when(computer.getLabel()).thenReturn(label);
            List<String> tooltip = new ArrayList<>();
            item.addInformation(stack, null, tooltip, false);
            assertEquals("Computer 31", ItemGlasses.boundComputerName(31));
            assertEquals("\u00a7aBound to Computer 31", tooltip.get(1));
        }
    }

    @Test
    void tooltipFallsBackWhenTheRegistryIsMissingOrThrows() {
        ComputerCraft.clientComputerRegistry = null;
        assertEquals("Computer 31", ItemGlasses.boundComputerName(31));

        ClientComputerRegistry throwingLookup = mock(ClientComputerRegistry.class);
        when(throwingLookup.lookup(31)).thenThrow(new IllegalStateException("not ready"));
        ComputerCraft.clientComputerRegistry = throwingLookup;
        assertEquals("Computer 31", ItemGlasses.boundComputerName(31));

        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer computer = mock(ClientComputer.class);
        when(registry.lookup(31)).thenReturn(computer);
        when(computer.getLabel()).thenThrow(new IllegalStateException("bad state"));
        ComputerCraft.clientComputerRegistry = registry;
        assertEquals("Computer 31", ItemGlasses.boundComputerName(31));
    }

    @Test
    void tooltipIgnoresMalformedBindingsAndOmitsMissingTerminalLines() {
        ItemGlasses item = new ItemGlasses();
        ItemStack malformed = new ItemStack(item);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger(ComputerBinding.BOUND_COMPUTER_TAG, -4);
        malformed.setTagCompound(tag);

        List<String> malformedTooltip = new ArrayList<>();
        item.addInformation(malformed, null, malformedTooltip, false);

        assertEquals(2, malformedTooltip.size());
        assertEquals("\u00a7cNot bound to a computer", malformedTooltip.get(1));

        ItemStack unbound = new ItemStack(item);
        List<String> unboundTooltip = new ArrayList<>();
        item.addInformation(unbound, null, unboundTooltip, false);

        assertEquals(2, unboundTooltip.size());
        assertEquals("\u00a7cNot bound to a computer", unboundTooltip.get(1));
    }
}
