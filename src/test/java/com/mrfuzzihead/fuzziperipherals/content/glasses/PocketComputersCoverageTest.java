package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** Boundary and copy coverage for pocket-computer holder resolution. */
class PocketComputersCoverageTest {

    @AfterEach
    void reset() {
        GlassesWearers.reset();
    }

    @Test
    void scansEveryMainInventoryAndHotbarSlot() {
        for (int slot = 0; slot < 36; slot++) {
            EntityPlayerMP holder = player("Slot" + slot);
            holder.inventory.mainInventory[slot] = PocketComputersTest.pocket(77);
            GlassesWearers.setSource(() -> Collections.singletonList(holder));

            PocketComputers.Resolution resolution = PocketComputers.resolve(77);

            assertTrue(resolution.resolved(), "slot " + slot + " must resolve its holder");
            assertSame(holder, resolution.holder);
            assertEquals(1, resolution.matchingStacks);
            assertFalse(resolution.ambiguous);
        }
    }

    @Test
    void ignoresPocketComputersPlacedInArmorSlots() {
        EntityPlayerMP holder = player("Armored");
        for (int slot = 0; slot < holder.inventory.armorInventory.length; slot++) {
            holder.inventory.armorInventory[slot] = PocketComputersTest.pocket(77);
        }
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertFalse(resolution.resolved());
        assertEquals(0, resolution.matchingStacks);
        assertFalse(PocketComputers.isPocketComputer(77));
        assertEquals(0, PocketComputers.countStacks(holder, 77));
    }

    @Test
    void ignoresMissingZeroAndNegativeComputerIds() {
        EntityPlayerMP missing = player("Missing");
        missing.inventory.mainInventory[0] = new ItemStack(new ItemPocketComputer());
        EntityPlayerMP negativeOne = player("NegativeOne");
        negativeOne.inventory.mainInventory[1] = PocketComputersTest.pocket(-1);
        EntityPlayerMP zero = player("Zero");
        zero.inventory.mainInventory[2] = PocketComputersTest.pocket(0);
        EntityPlayerMP negative = player("Negative");
        negative.inventory.mainInventory[8] = PocketComputersTest.pocket(-9);
        EntityPlayerMP glassesOnly = player("GlassesOnly");
        glassesOnly.inventory.mainInventory[8] = GlassesBindingServiceTest.glasses(123L);
        GlassesWearers.setSource(() -> Arrays.asList(missing, negativeOne, zero, negative, glassesOnly));

        assertFalse(
            PocketComputers.resolve(77)
                .resolved());
        assertFalse(
            PocketComputers.resolve(0)
                .resolved());
        assertFalse(
            PocketComputers.resolve(-1)
                .resolved());
        assertFalse(PocketComputers.isPocketComputer(77));
        assertFalse(PocketComputers.isPocketComputer(0));
        assertFalse(PocketComputers.isPocketComputer(-1));

        EntityPlayerMP valid = player("Valid");
        valid.inventory.mainInventory[9] = PocketComputersTest.pocket(77);
        GlassesWearers.setSource(() -> Arrays.asList(missing, negativeOne, zero, negative, glassesOnly, valid));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertTrue(resolution.resolved());
        assertSame(valid, resolution.holder);
        assertEquals(1, resolution.matchingStacks);
    }

    @Test
    void countsEveryCopiedStackAcrossSlotsAndPlayers() {
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        alice.inventory.mainInventory[0] = PocketComputersTest.pocket(77);
        alice.inventory.mainInventory[35] = PocketComputersTest.pocket(77);
        alice.inventory.mainInventory[9] = PocketComputersTest.pocket(88);
        bob.inventory.mainInventory[8] = PocketComputersTest.pocket(77);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputers.Resolution copied = PocketComputers.resolve(77);

        assertTrue(copied.ambiguous);
        assertFalse(copied.resolved());
        assertEquals(3, copied.matchingStacks);
        assertTrue(PocketComputers.isPocketComputer(77));

        PocketComputers.Resolution differentId = PocketComputers.resolve(88);

        assertTrue(differentId.resolved());
        assertSame(alice, differentId.holder);
        assertEquals(1, differentId.matchingStacks);
        assertFalse(differentId.ambiguous);
    }

    @Test
    void countStacksHandlesNullAndMalformedInventories() {
        assertEquals(0, PocketComputers.countStacks(null, 77));

        EntityPlayerMP noInventory = mock(EntityPlayerMP.class);
        assertEquals(0, PocketComputers.countStacks(noInventory, 77));

        noInventory.inventory = mock(InventoryPlayer.class);
        assertEquals(0, PocketComputers.countStacks(noInventory, 77));

        EntityPlayerMP nullSlots = player("NullSlots");
        nullSlots.inventory.mainInventory[0] = null;
        nullSlots.inventory.mainInventory[7] = new ItemStack(new ItemPocketComputer());
        assertEquals(0, PocketComputers.countStacks(nullSlots, 77));
    }

    @Test
    void nullOnlineSourceAndNullPlayerListResolveToNothing() {
        GlassesWearers.setSource(() -> null);

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertFalse(resolution.resolved());
        assertFalse(resolution.ambiguous);
        assertEquals(0, resolution.matchingStacks);
        assertFalse(PocketComputers.isPocketComputer(77));
    }

    @Test
    void multipleMatchingPlayersAreAllCountedButResolutionIsUnusable() {
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        alice.inventory.mainInventory[0] = PocketComputersTest.pocket(77);
        bob.inventory.mainInventory[0] = PocketComputersTest.pocket(77);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertTrue(resolution.ambiguous);
        assertFalse(resolution.resolved());
        assertEquals(2, resolution.matchingStacks);
        assertTrue(resolution.holder == alice || resolution.holder == bob);
        assertNotSame(alice, bob);
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
    }
}
