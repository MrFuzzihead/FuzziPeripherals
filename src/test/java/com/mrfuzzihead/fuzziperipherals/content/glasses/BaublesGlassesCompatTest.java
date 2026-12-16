package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class BaublesGlassesCompatTest {

    private boolean oldEnabled;
    private boolean oldOnly;

    @BeforeEach
    void saveConfig() {
        oldEnabled = Config.glassesBaublesEnabled;
        oldOnly = Config.glassesBaublesOnly;
    }

    @AfterEach
    void restoreConfigAndCache() {
        Config.glassesBaublesEnabled = oldEnabled;
        Config.glassesBaublesOnly = oldOnly;
        BaublesGlassesCompat.resetForTest();
    }

    @Test
    void saysDedicatedSlotTypeIsGlasses() {
        assertEquals("glasses", BaublesGlassesCompat.SLOT_TYPE);
    }

    @Test
    void configGateDisablesBridgeRegistrationAndLookup() {
        Config.glassesBaublesEnabled = false;
        assertFalse(BaublesGlassesCompat.isAvailable());
        assertFalse(BaublesGlassesCompat.isExpandedAvailable());
        assertFalse(BaublesGlassesCompat.hasGlassesSlot());

        BaublesGlassesCompat.registerSlot();
        assertFalse(BaublesGlassesCompat.hasGlassesSlot());

        assertNull(BaublesGlassesCompat.getGlasses(null));
        assertNull(BaublesGlassesCompat.getGlasses(player()));
    }

    @Test
    void unavailableBaublesFallsBackCleanlyWithoutThrowing() {
        Config.glassesBaublesEnabled = true;
        assertFalse(BaublesGlassesCompat.hasGlassesSlot());
        assertNull(BaublesGlassesCompat.getGlasses(null));
        assertNull(BaublesGlassesCompat.getGlasses(player()));

        BaublesGlassesCompat.resetForTest();
        assertFalse(BaublesGlassesCompat.hasGlassesSlot());
    }

    @Test
    void nullPlayerAndMissingInventoryAreTolerated() {
        Config.glassesBaublesEnabled = true;
        assertNull(BaublesGlassesCompat.getGlasses(null));

        EntityPlayer noInventory = mock(EntityPlayer.class);
        noInventory.inventory = null;
        assertNull(BaublesGlassesCompat.getGlasses(noInventory));
        assertTrue(Config.glassesBaublesEnabled);
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }
}
