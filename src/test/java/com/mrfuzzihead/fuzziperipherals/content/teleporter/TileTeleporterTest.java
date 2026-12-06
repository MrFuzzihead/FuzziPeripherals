package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.registry.GameRegistry;

class TileTeleporterTest {

    @BeforeAll
    static void registerTileEntity() {
        GameRegistry.registerTileEntity(TileTeleporter.class, "fuzziperipherals:test_teleporter");
    }

    @Test
    void linkCapacityAndUpgradeAreEnforced() {
        TileTeleporter tile = new TileTeleporter();
        assertTrue(tile.addLink(0, 10, 64, 10, "Base"));
        assertFalse(tile.addLink(0, 11, 64, 10, "Second"));
        assertFalse(tile.addLink(0, 10, 64, 10, "Duplicate"));
        assertEquals(
            1,
            tile.getLinks()
                .size());
        assertEquals(1, tile.getMaxLinks());

        assertTrue(tile.upgrade());
        assertFalse(tile.upgrade());
        assertEquals(8, tile.getMaxLinks());
        assertTrue(tile.addLink(0, 11, 64, 10, "Second"));
        assertEquals(
            2,
            tile.getLinks()
                .size());
    }

    @Test
    void linksCanBeRenamedAndRemoved() {
        TileTeleporter tile = new TileTeleporter();
        tile.addLink(0, 1, 2, 3, "Old");
        assertTrue(tile.renameLink(0, "New"));
        assertEquals(
            "New",
            tile.getLinks()
                .get(0)
                .getName());
        assertTrue(tile.removeLink(0));
        assertNull(tile.findLink(0, 1, 2, 3));
        assertFalse(tile.renameLink(0, "Missing"));
    }

    @Test
    void linksSurviveNbt() {
        TileTeleporter tile = new TileTeleporter();
        tile.upgrade();
        tile.addLink(0, 10, 64, -20, "Outpost");
        tile.addLink(-1, -4, 70, 8, "Nether");

        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        TileTeleporter loaded = new TileTeleporter();
        loaded.readFromNBT(tag);

        assertEquals(8, loaded.getMaxLinks());
        assertEquals(
            2,
            loaded.getLinks()
                .size());
        assertEquals(
            "Outpost",
            loaded.getLinks()
                .get(0)
                .getName());
        assertEquals(
            -1,
            loaded.getLinks()
                .get(1)
                .getDimension());
        assertNotNull(loaded.findLink(-1, -4, 70, 8));
    }
}
