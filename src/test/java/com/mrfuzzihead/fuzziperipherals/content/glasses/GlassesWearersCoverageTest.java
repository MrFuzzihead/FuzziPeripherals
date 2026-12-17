package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** Source and worn-item resolution coverage for {@link GlassesWearers}. */
class GlassesWearersCoverageTest {

    @AfterEach
    void reset() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
    }

    @Test
    void onlineTreatsNullSourceListsAsEmpty() {
        GlassesWearers.setSource(null);
        assertTrue(
            GlassesWearers.online()
                .isEmpty());

        GlassesWearers.setSource(() -> null);
        assertTrue(
            GlassesWearers.online()
                .isEmpty());
    }

    @Test
    void wearingComputerMatchesOnlyWornGlassesBoundToTheComputer() {
        EntityPlayerMP matching = player();
        matching.inventory.armorInventory[3] = glasses(50L, 7);
        EntityPlayerMP carriedOnly = player();
        carriedOnly.inventory.mainInventory[0] = glasses(51L, 7);
        EntityPlayerMP otherComputer = player();
        otherComputer.inventory.armorInventory[3] = glasses(52L, 8);
        EntityPlayerMP nonGlasses = player();
        nonGlasses.inventory.armorInventory[3] = new ItemStack(new ItemPocketComputer());
        GlassesWearers.setSource(() -> Arrays.asList(matching, carriedOnly, otherComputer, nonGlasses));

        List<EntityPlayerMP> wearers = GlassesWearers.wearingComputer(7);

        assertEquals(1, wearers.size());
        assertSame(matching, wearers.get(0));
        assertTrue(
            GlassesWearers.wearingComputer(0)
                .isEmpty());
        assertTrue(
            GlassesWearers.wearingComputer(-1)
                .isEmpty());
    }

    @Test
    void wearingTerminalMatchesWornTerminalAndRejectsNonPositiveIds() {
        EntityPlayerMP first = player();
        first.inventory.armorInventory[3] = glasses(50L, 7);
        EntityPlayerMP carried = player();
        carried.inventory.mainInventory[0] = glasses(50L, 7);
        EntityPlayerMP second = player();
        second.inventory.armorInventory[3] = glasses(50L, 8);
        GlassesWearers.setSource(() -> Arrays.asList(first, carried, second));

        List<EntityPlayerMP> wearers = GlassesWearers.wearingTerminal(50L);

        assertEquals(2, wearers.size());
        assertSame(first, wearers.get(0));
        assertSame(second, wearers.get(1));
        assertTrue(
            GlassesWearers.wearingTerminal(0L)
                .isEmpty());
        assertTrue(
            GlassesWearers.wearingTerminal(-5L)
                .isEmpty());
    }

    @Test
    void onlineUsesTheConfiguredSourceOrder() {
        EntityPlayerMP first = player();
        EntityPlayerMP second = player();
        GlassesWearers.setSource(() -> Arrays.asList(first, second));

        List<EntityPlayerMP> online = GlassesWearers.online();

        assertEquals(2, online.size());
        assertSame(first, online.get(0));
        assertSame(second, online.get(1));
    }

    private static EntityPlayerMP player() {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Wearer");
        return player;
    }

    private static ItemStack glasses(long terminalId, int computerId) {
        ItemStack stack = GlassesBindingServiceTest.glasses(terminalId);
        ComputerBinding.bind(stack, computerId);
        TerminalId.set(stack, terminalId);
        return stack;
    }
}
