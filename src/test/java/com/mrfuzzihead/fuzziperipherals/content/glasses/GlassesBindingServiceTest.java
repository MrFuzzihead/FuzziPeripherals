package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

/** Shared binding service: worn/carried selection, terminal preservation and copy-safe unbind. */
class GlassesBindingServiceTest {

    @AfterEach
    void reset() {
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
    }

    @Test
    void bindPrefersWornGlassesAndLeavesCarriedCopiesAlone() {
        EntityPlayerMP player = player();
        ItemStack worn = glasses(0L);
        ItemStack carried = glasses(0L);
        player.inventory.armorInventory[3] = worn;
        player.inventory.mainInventory[3] = carried;

        GlassesBindingService.BindResult result = GlassesBindingService.bind(player, 7);

        assertNotNull(result);
        assertSame(worn, result.stack);
        assertTrue(result.worn);
        assertTrue(result.terminalId > 0L);
        assertEquals(7, ComputerBinding.getComputerId(worn));
        assertEquals(0, ComputerBinding.getComputerId(carried), "only the selected stack binds");
        assertSame(worn, GlassesBindingService.wornGlasses(player));
    }

    @Test
    void bindFallsBackToTheLowestCarriedGlassesSlot() {
        EntityPlayerMP player = player();
        ItemStack high = glasses(0L);
        ItemStack low = glasses(0L);
        player.inventory.mainInventory[20] = high;
        player.inventory.mainInventory[2] = low;

        GlassesBindingService.BindResult result = GlassesBindingService.bind(player, 7);

        assertNotNull(result);
        assertSame(low, result.stack);
        assertFalse(result.worn);
        assertEquals(7, ComputerBinding.getComputerId(low));
        assertEquals(0, ComputerBinding.getComputerId(high));
        assertSame(low, GlassesBindingService.carriedGlasses(player));
        assertSame(low, GlassesBindingService.resolveGlasses(player));
    }

    @Test
    void bindingReplacesTheComputerButPreservesTheTerminal() {
        EntityPlayerMP player = player();
        ItemStack stack = glasses(1234L);
        player.inventory.mainInventory[1] = stack;
        ComputerBinding.bind(stack, 3);

        GlassesBindingService.BindResult result = GlassesBindingService.bind(player, 7);

        assertNotNull(result);
        assertEquals(1234L, result.terminalId);
        assertEquals(7, ComputerBinding.getComputerId(stack));
        assertEquals(1234L, TerminalId.get(stack));
    }

    @Test
    void bindWithoutGlassesReturnsNull() {
        assertNull(GlassesBindingService.bind(player(), 7));
        assertNull(GlassesBindingService.bind(null, 7));
    }

    @Test
    void unbindClearsOnlyThisComputerAndPreservesTerminals() {
        EntityPlayerMP player = player();
        ItemStack worn = glasses(11L);
        ItemStack copied = glasses(12L);
        ItemStack other = glasses(13L);
        ComputerBinding.bind(worn, 7);
        ComputerBinding.bind(copied, 7);
        ComputerBinding.bind(other, 8);
        player.inventory.armorInventory[3] = worn;
        player.inventory.mainInventory[0] = copied;
        player.inventory.mainInventory[1] = other;

        assertTrue(GlassesBindingService.isBound(player, 7));
        assertTrue(GlassesBindingService.isBound(player, 8));

        assertEquals(2, GlassesBindingService.unbind(player, 7));

        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(0, ComputerBinding.getComputerId(copied));
        assertEquals(8, ComputerBinding.getComputerId(other));
        assertEquals(11L, TerminalId.get(worn));
        assertEquals(12L, TerminalId.get(copied));
        assertEquals(13L, TerminalId.get(other));
        assertFalse(GlassesBindingService.isBound(player, 7));
        assertTrue(GlassesBindingService.isBound(player, 8));
        assertEquals(0, GlassesBindingService.unbind(player, 7));
    }

    @Test
    void isBoundRejectsStacksWithoutATerminal() {
        EntityPlayerMP player = player();
        ItemStack stack = new ItemStack(new ItemGlasses());
        player.inventory.mainInventory[0] = stack;
        ComputerBinding.bind(stack, 7);
        assertEquals(7, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        assertTrue(GlassesBindingService.isBound(player, 7));
        assertFalse(GlassesBindingService.isBound(player, 0));
        assertFalse(GlassesBindingService.isBound(null, 7));
    }

    static EntityPlayerMP player() {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Holder");
        return player;
    }

    static ItemStack glasses(long terminalId) {
        ItemStack stack = new ItemStack(new ItemGlasses());
        if (terminalId > 0L) {
            TerminalId.set(stack, terminalId);
        }
        return stack;
    }
}
