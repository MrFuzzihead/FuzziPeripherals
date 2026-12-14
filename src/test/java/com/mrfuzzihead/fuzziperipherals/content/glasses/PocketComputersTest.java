package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/** Pocket Computer holder resolution by computer id, including copy/ambiguity rules. */
class PocketComputersTest {

    @AfterEach
    void reset() {
        GlassesWearers.reset();
    }

    @Test
    void resolvesTheSingleHolderByComputerId() {
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        alice.inventory.mainInventory[4] = pocket(77);
        bob.inventory.mainInventory[2] = pocket(88);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertTrue(resolution.resolved());
        assertSame(alice, resolution.holder);
        assertEquals(1, resolution.matchingStacks);
        assertFalse(resolution.ambiguous);
        assertTrue(PocketComputers.isPocketComputer(77));
        assertFalse(PocketComputers.isPocketComputer(99));
    }

    @Test
    void rejectsTwoCopiedStacksInOneInventory() {
        EntityPlayerMP alice = player("Alice");
        alice.inventory.mainInventory[0] = pocket(77);
        alice.inventory.mainInventory[9] = pocket(77);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertSame(alice, resolution.holder);
        assertTrue(resolution.ambiguous);
        assertFalse(resolution.resolved());
        assertEquals(2, resolution.matchingStacks);
        assertTrue(PocketComputers.isPocketComputer(77), "a copied pocket is still a pocket computer");
    }

    @Test
    void rejectsCopiesSplitAcrossPlayers() {
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        alice.inventory.mainInventory[0] = pocket(77);
        bob.inventory.mainInventory[0] = pocket(77);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertTrue(resolution.ambiguous);
        assertFalse(resolution.resolved());
        assertEquals(2, resolution.matchingStacks);
    }

    @Test
    void ignoresNonPocketStacksAndMissingInventories() {
        EntityPlayerMP alice = player("Alice");
        alice.inventory.mainInventory[0] = new ItemStack(new ItemGlasses());
        EntityPlayerMP noInventory = mock(EntityPlayerMP.class);
        GlassesWearers.setSource(() -> Arrays.asList(alice, noInventory, (EntityPlayerMP) null));

        PocketComputers.Resolution resolution = PocketComputers.resolve(77);

        assertFalse(resolution.resolved());
        assertEquals(0, resolution.matchingStacks);
        assertFalse(PocketComputers.isPocketComputer(77));
        assertFalse(PocketComputers.isPocketComputer(0));
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
    }

    static ItemStack pocket(int computerId) {
        ItemStack stack = new ItemStack(new ItemPocketComputer());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("computerID", computerId);
        stack.setTagCompound(tag);
        return stack;
    }
}
