package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** Boundary, copy and no-mutation coverage for {@link GlassesBindingService}. */
class GlassesBindingServiceCoverageTest {

    @AfterEach
    void reset() {
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
    }

    @Test
    void bindRejectsNonPositiveIdsWithoutMutatingExistingState() {
        EntityPlayerMP player = GlassesBindingServiceTest.player();
        ItemStack stack = GlassesBindingServiceTest.glasses(1234L);
        ComputerBinding.bind(stack, 7);
        player.inventory.mainInventory[0] = stack;

        assertThrows(IllegalArgumentException.class, () -> GlassesBindingService.bind(player, 0));
        assertThrows(IllegalArgumentException.class, () -> GlassesBindingService.bind(player, -3));
        assertThrows(IllegalArgumentException.class, () -> GlassesBindingService.bind(null, 0));

        assertEquals(7, ComputerBinding.getComputerId(stack));
        assertEquals(1234L, TerminalId.get(stack));

        EntityPlayerMP fresh = GlassesBindingServiceTest.player();
        ItemStack unbound = GlassesBindingServiceTest.glasses(0L);
        fresh.inventory.mainInventory[0] = unbound;
        assertThrows(IllegalArgumentException.class, () -> GlassesBindingService.bind(fresh, 0));
        assertEquals(0, ComputerBinding.getComputerId(unbound));
        assertEquals(0L, TerminalId.get(unbound));
    }

    @Test
    void bindChoosesTheLowestCarriedSlotAcrossHotbarAndMainBoundaries() {
        assertSelectedSlot(new int[] { 35, 9, 8 }, 8);
        assertSelectedSlot(new int[] { 35, 9 }, 9);
        assertSelectedSlot(new int[] { 35 }, 35);
        assertSelectedSlot(new int[] { 20, 2, 8 }, 2);
    }

    @Test
    void wornGlassesWinOverEveryCarriedCopy() {
        EntityPlayerMP player = GlassesBindingServiceTest.player();
        ItemStack worn = GlassesBindingServiceTest.glasses(0L);
        player.inventory.armorInventory[3] = worn;
        for (int slot = 0; slot < 36; slot += 7) {
            player.inventory.mainInventory[slot] = GlassesBindingServiceTest.glasses(0L);
        }

        GlassesBindingService.BindResult result = GlassesBindingService.bind(player, 7);

        assertNotNull(result);
        assertSame(worn, result.stack);
        assertTrue(result.worn);
        assertEquals(7, ComputerBinding.getComputerId(worn));
        for (int slot = 0; slot < 36; slot += 7) {
            assertEquals(0, ComputerBinding.getComputerId(player.inventory.mainInventory[slot]));
        }
    }

    @Test
    void unbindClearsEveryMatchingCopyAndPreservesOtherBindingsAndTerminals() {
        EntityPlayerMP player = GlassesBindingServiceTest.player();
        ItemStack worn = GlassesBindingServiceTest.glasses(11L);
        ItemStack hotbar = GlassesBindingServiceTest.glasses(12L);
        ItemStack main = GlassesBindingServiceTest.glasses(13L);
        ItemStack other = GlassesBindingServiceTest.glasses(14L);
        ItemStack unbound = GlassesBindingServiceTest.glasses(15L);
        ComputerBinding.bind(worn, 7);
        ComputerBinding.bind(hotbar, 7);
        ComputerBinding.bind(main, 7);
        ComputerBinding.bind(other, 8);
        player.inventory.armorInventory[3] = worn;
        player.inventory.mainInventory[0] = hotbar;
        player.inventory.mainInventory[35] = main;
        player.inventory.mainInventory[9] = other;
        player.inventory.mainInventory[10] = unbound;

        assertEquals(3, GlassesBindingService.unbind(player, 7));

        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(0, ComputerBinding.getComputerId(hotbar));
        assertEquals(0, ComputerBinding.getComputerId(main));
        assertEquals(8, ComputerBinding.getComputerId(other));
        assertEquals(0, ComputerBinding.getComputerId(unbound));
        assertEquals(11L, TerminalId.get(worn));
        assertEquals(12L, TerminalId.get(hotbar));
        assertEquals(13L, TerminalId.get(main));
        assertEquals(14L, TerminalId.get(other));
        assertEquals(15L, TerminalId.get(unbound));
        assertFalse(GlassesBindingService.isBound(player, 7));
        assertTrue(GlassesBindingService.isBound(player, 8));
        assertEquals(0, GlassesBindingService.unbind(player, 7));
    }

    @Test
    void unbindAndIsBoundIgnoreInvalidIdsNullPlayersAndMissingInventories() {
        EntityPlayerMP player = GlassesBindingServiceTest.player();
        ItemStack stack = GlassesBindingServiceTest.glasses(123L);
        ComputerBinding.bind(stack, 7);
        player.inventory.mainInventory[0] = stack;

        assertEquals(0, GlassesBindingService.unbind(player, 0));
        assertEquals(0, GlassesBindingService.unbind(player, -2));
        assertEquals(0, GlassesBindingService.unbind(null, 7));
        assertFalse(GlassesBindingService.isBound(player, 0));
        assertFalse(GlassesBindingService.isBound(player, -2));
        assertFalse(GlassesBindingService.isBound(null, 7));
        assertEquals(7, ComputerBinding.getComputerId(stack));

        EntityPlayerMP noInventory = mock(EntityPlayerMP.class);
        noInventory.inventory = null;
        assertFalse(GlassesBindingService.isBound(noInventory, 7));
        assertEquals(0, GlassesBindingService.unbind(noInventory, 7));
        assertNull(GlassesBindingService.bind(noInventory, 7));

        EntityPlayerMP noMain = mock(EntityPlayerMP.class);
        noMain.inventory = mock(InventoryPlayer.class);
        noMain.inventory.armorInventory = new ItemStack[4];
        assertNull(GlassesBindingService.carriedGlasses(noMain));
        assertNull(GlassesBindingService.resolveGlasses(noMain));
        assertFalse(GlassesBindingService.isBound(noMain, 7));
        assertEquals(0, GlassesBindingService.unbind(noMain, 7));
    }

    @Test
    void carriedAndResolveGlassesAreNullSafeAndIgnoreNonGlasses() {
        assertNull(GlassesBindingService.wornGlasses(null));
        assertNull(GlassesBindingService.carriedGlasses(null));
        assertNull(GlassesBindingService.resolveGlasses(null));

        EntityPlayerMP player = GlassesBindingServiceTest.player();
        player.inventory.mainInventory[0] = new ItemStack(new ItemPocketComputer());
        player.inventory.mainInventory[1] = null;
        assertNull(GlassesBindingService.carriedGlasses(player));

        ItemStack worn = GlassesBindingServiceTest.glasses(44L);
        ItemStack carried = GlassesBindingServiceTest.glasses(45L);
        player.inventory.armorInventory[3] = worn;
        player.inventory.mainInventory[2] = carried;
        assertSame(worn, GlassesBindingService.wornGlasses(player));
        assertSame(carried, GlassesBindingService.carriedGlasses(player));
        assertSame(worn, GlassesBindingService.resolveGlasses(player));
    }

    private static void assertSelectedSlot(int[] occupiedSlots, int expectedSlot) {
        EntityPlayerMP player = GlassesBindingServiceTest.player();
        for (int slot : occupiedSlots) {
            player.inventory.mainInventory[slot] = GlassesBindingServiceTest.glasses(0L);
        }

        GlassesBindingService.BindResult result = GlassesBindingService.bind(player, 7);

        assertNotNull(result);
        assertFalse(result.worn);
        assertSame(player.inventory.mainInventory[expectedSlot], result.stack);
        for (int slot : occupiedSlots) {
            assertEquals(
                slot == expectedSlot ? 7 : 0,
                ComputerBinding.getComputerId(player.inventory.mainInventory[slot]));
        }
    }
}
