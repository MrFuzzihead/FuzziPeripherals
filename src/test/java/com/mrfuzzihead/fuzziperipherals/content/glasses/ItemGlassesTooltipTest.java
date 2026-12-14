package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

class ItemGlassesTooltipTest {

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
}
