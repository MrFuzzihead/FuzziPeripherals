package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** NBT surface-map lifecycle and computer/registry cleanup for {@link TileGlassesDebugHost}. */
class TileGlassesDebugHostLifecycleTest {

    private static final String TEST_MAPPING = "fuzziperipherals:test_glasses_debug_host_lifecycle";

    @BeforeAll
    static void mapTileEntity() {
        try {
            TileEntity.addMapping(TileGlassesDebugHost.class, TEST_MAPPING);
        } catch (IllegalArgumentException alreadyMapped) {
            // Another test class already mapped the tile class.
        }
    }

    @AfterEach
    void clearRegistry() {
        GlassesHostRegistry.clear();
    }

    @Test
    void readFromNbtReplacesTheGlobalSurfaceAndDropsPrivateSurfaces() throws Exception {
        TileGlassesDebugHost original = new TileGlassesDebugHost();
        original.readFromNBT(new NBTTagCompound());
        original.getGlobalSurface()
            .addText(0, 0, "stale", null);
        EntityPlayerMP player = player(UUID.randomUUID());
        assertSame(original.getPrivateSurface(player), original.getPrivateSurface(player));

        NBTTagCompound stored = new NBTTagCompound();
        original.writeToNBT(stored);

        TileGlassesDebugHost restored = new TileGlassesDebugHost();
        restored.readFromNBT(stored);

        assertEquals(original.getTerminalId(), restored.getTerminalId());
        assertNotSame(original.getGlobalSurface(), restored.getGlobalSurface());
        assertTrue(
            restored.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "global contents must not survive NBT load");
        assertNotSame(
            original.getPrivateSurface(player),
            restored.getPrivateSurface(player),
            "private surfaces must be rebuilt after NBT load");
        assertTrue(
            restored.getPrivateSurface(player)
                .getAllIds()
                .isEmpty());
    }

    @Test
    void readFromNbtReplacesPreviousInMemorySurfaces() throws Exception {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.getGlobalSurface()
            .addText(0, 0, "before", null);
        EntityPlayerMP player = player(UUID.randomUUID());
        tile.getPrivateSurface(player)
            .addText(0, 0, "private-before", null);

        NBTTagCompound stored = new NBTTagCompound();
        stored.setLong("terminalId", 1234L);
        tile.readFromNBT(stored);

        assertTrue(
            tile.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            tile.getPrivateSurface(player)
                .getAllIds()
                .isEmpty());
        assertEquals(
            1234L,
            tile.getGlobalSurface()
                .getTerminalId());
    }

    @Test
    void writeToNbtAssignsATerminalIdWhenNoneExists() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        assertEquals(0L, tile.getTerminalId());

        NBTTagCompound written = new NBTTagCompound();
        tile.writeToNBT(written);

        assertTrue(written.getLong("terminalId") > 0L);
        assertEquals(written.getLong("terminalId"), tile.getOrCreateTerminalId());
    }

    @Test
    void validateIsIdempotentAndInvalidateTwiceIsSafe() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.validate();
        tile.validate();
        long terminalId = tile.getTerminalId();
        assertSame(tile, GlassesHostRegistry.get(terminalId));

        tile.invalidate();
        tile.invalidate();
        assertNull(GlassesHostRegistry.get(terminalId));
    }

    @Test
    void onChunkUnloadClearsAttachedComputers() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        IComputerAccess computer = mock(IComputerAccess.class);
        tile.addComputer(computer);

        tile.onChunkUnload();
        tile.onUserAttached(player(UUID.randomUUID()));

        verify(computer, never()).queueEvent(eq("glasses_attach"), any(Object[].class));
    }

    @Test
    void invalidateClearsAttachedComputers() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        IComputerAccess computer = mock(IComputerAccess.class);
        tile.addComputer(computer);

        tile.invalidate();
        tile.onUserDetached(player(UUID.randomUUID()));

        verify(computer, never()).queueEvent(eq("glasses_detach"), any(Object[].class));
    }

    @Test
    void nullComputersAndPlayersAreIgnored() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addComputer(null);
        tile.onUserAttached(null);
        tile.onUserDetached(null);
        tile.sendSnapshot(null);
        tile.sendClear(null);
    }

    @Test
    void attachEventUsesTheTerminalFormatForEveryAttachedComputer() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        long terminalId = tile.getOrCreateTerminalId();
        IComputerAccess first = mock(IComputerAccess.class);
        IComputerAccess second = mock(IComputerAccess.class);
        tile.addComputer(first);
        tile.addComputer(second);

        EntityPlayerMP player = player(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Bob");
        tile.onUserAttached(player);

        Object[] expected = new Object[] { com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId.format(terminalId),
            "Bob", player.getUniqueID()
                .toString() };
        verify(first).queueEvent(eq("glasses_attach"), aryEq(expected));
        verify(second).queueEvent(eq("glasses_attach"), aryEq(expected));
    }

    private static EntityPlayerMP player(UUID uuid) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        return player;
    }

    @Test
    void nullComputerRemovalIsSafe() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        tile.addComputer(null);
        tile.removeComputer(null);
    }
}
