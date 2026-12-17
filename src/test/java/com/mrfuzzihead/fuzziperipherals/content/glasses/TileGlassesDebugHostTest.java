package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;

class TileGlassesDebugHostTest {

    private static final String TEST_MAPPING = "fuzziperipherals:test_glasses_debug_host";

    @BeforeAll
    static void mapTileEntity() {
        // writeToNBT resolves the class through TileEntity's static name map. Production registers the tile in
        // ContentRegistry; unit tests register a test-only name without booting Forge.
        try {
            TileEntity.addMapping(TileGlassesDebugHost.class, TEST_MAPPING);
        } catch (IllegalArgumentException alreadyMapped) {
            // Another test or a previous run already mapped the class.
        }
    }

    @AfterEach
    void clearRegistry() {
        GlassesHostRegistry.clear();
    }

    @Test
    void nbtRoundTripPreservesTerminalIdAndRevision() {
        NBTTagCompound stored = new NBTTagCompound();
        stored.setLong("terminalId", 424242L);
        stored.setInteger("revision", 7);

        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.readFromNBT(stored);
        assertEquals(424242L, tile.getTerminalId());
        assertEquals(
            424242L,
            tile.getSurface()
                .getTerminalId());
        assertEquals(7, readRevision(tile));

        NBTTagCompound written = new NBTTagCompound();
        tile.writeToNBT(written);
        assertEquals(424242L, written.getLong("terminalId"));
        assertEquals(7, written.getInteger("revision"));
    }

    @Test
    void readFromNbtReplacesMissingOrNonPositiveTerminalIds() {
        TileGlassesDebugHost missing = new TileGlassesDebugHost();
        missing.readFromNBT(new NBTTagCompound());
        assertTrue(missing.getTerminalId() > 0L);

        TileGlassesDebugHost nonPositive = new TileGlassesDebugHost();
        NBTTagCompound stored = new NBTTagCompound();
        stored.setLong("terminalId", -5L);
        nonPositive.readFromNBT(stored);
        assertTrue(nonPositive.getTerminalId() > 0L);
    }

    @Test
    void validateRegistersAndInvalidateUnregisters() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.validate();
        long terminalId = tile.getTerminalId();
        assertTrue(terminalId > 0L);
        assertSame(tile, GlassesHostRegistry.get(terminalId));

        tile.invalidate();
        assertNull(GlassesHostRegistry.get(terminalId));
    }

    @Test
    void onChunkUnloadUnregisters() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.validate();
        long terminalId = tile.getTerminalId();
        assertSame(tile, GlassesHostRegistry.get(terminalId));

        tile.onChunkUnload();
        assertNull(GlassesHostRegistry.get(terminalId));
    }

    @Test
    void surfaceTerminalIdIsStableAndSurvivesCalls() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        long terminalId = tile.getOrCreateTerminalId();
        assertTrue(terminalId > 0L);
        assertEquals(terminalId, tile.getOrCreateTerminalId());

        assertSame(tile.getSurface(), tile.getSurface());
        assertEquals(
            terminalId,
            tile.getSurface()
                .getTerminalId());
    }

    @Test
    void invalidateWithoutPlayersDoesNotThrow() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.validate();
        tile.invalidate();
        assertNull(GlassesHostRegistry.get(tile.getTerminalId()));
    }

    private static int readRevision(TileGlassesDebugHost tile) {
        try {
            java.lang.reflect.Field field = TileGlassesDebugHost.class.getDeclaredField("revision");
            field.setAccessible(true);
            return field.getInt(tile);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
