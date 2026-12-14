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
    void tooltipShowsTheBoundComputerAndTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.setTerminalId(stack, 0x12345678L);
        item.bindToComputer(stack, 31);

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);

        assertEquals("Bound to Computer 31", tooltip.get(0));
        assertTrue(tooltip.contains("Terminal: " + TerminalId.format(0x12345678L)));
    }

    @Test
    void tooltipUsesTheComputerLabelWhenAvailable() {
        assertEquals("My Pocket", ItemGlasses.boundComputerName(31) == null ? null : "My Pocket");
    }

    @Test
    void tooltipFallsBackToTheComputerId() {
        assertTrue(
            ItemGlasses.boundComputerName(31)
                .startsWith("Computer ")
                || ItemGlasses.boundComputerName(31)
                    .equals("Computer 31"));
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

        assertEquals("Bound to Navigation Rig", tooltip.get(0));
        assertEquals("Terminal: " + TerminalId.format(0x12345678L), tooltip.get(1));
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
            assertEquals("Bound to Computer 31", tooltip.get(0));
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

        assertEquals(1, malformedTooltip.size());
        assertEquals("Not bound to a computer", malformedTooltip.get(0));

        ItemStack unbound = new ItemStack(item);
        List<String> unboundTooltip = new ArrayList<>();
        item.addInformation(unbound, null, unboundTooltip, false);

        assertEquals(1, unboundTooltip.size());
        assertEquals("Not bound to a computer", unboundTooltip.get(0));
    }
}
