package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/** Boundary coverage for {@link ComputerIds} tile/NBT resolution. */
class ComputerIdsTest {

    @Test
    void nullTileMissingWorldAndRemoteWorldAreRejected() {
        assertEquals(-1, ComputerIds.resolve(null));

        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(null);
        assertEquals(-1, ComputerIds.resolve(tile));

        World remote = mock(World.class);
        remote.isRemote = true;
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(42);
        when(tile.getWorldObj()).thenReturn(remote);
        when(tile.getServerComputer()).thenReturn(computer);
        assertEquals(-1, ComputerIds.resolve(tile));
        verify(tile, never()).writeToNBT(any(NBTTagCompound.class));
    }

    @Test
    void runningComputerIdWinsWithoutReadingNbt() {
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(mock(World.class));
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(42);
        when(tile.getServerComputer()).thenReturn(computer);

        assertEquals(42, ComputerIds.resolve(tile));
        verify(tile, never()).writeToNBT(any(NBTTagCompound.class));
    }

    @Test
    void nonPositiveRunningIdFallsBackToThePersistedTag() {
        TileComputerBase tile = tileWithPersistedId(63);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(0);
        when(tile.getServerComputer()).thenReturn(computer);

        assertEquals(63, ComputerIds.resolve(tile));
    }

    @Test
    void runningIdLookupFailureFallsBackToThePersistedTag() {
        TileComputerBase tile = tileWithPersistedId(12);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenThrow(new IllegalStateException("computer not initialized"));
        when(tile.getServerComputer()).thenReturn(computer);

        assertEquals(12, ComputerIds.resolve(tile));
    }

    @Test
    void offComputerUsesThePersistedTagAndRejectsNonPositiveValues() {
        TileComputerBase valid = tileWithPersistedId(63);
        assertEquals(63, ComputerIds.resolve(valid));

        TileComputerBase zero = tileWithPersistedId(0);
        assertEquals(-1, ComputerIds.resolve(zero));

        TileComputerBase negative = tileWithPersistedId(-9);
        assertEquals(-1, ComputerIds.resolve(negative));
    }

    @Test
    void nbtWriteFailureIsRejectedInsteadOfGuessingAnId() {
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(mock(World.class));
        when(tile.getServerComputer()).thenReturn(null);
        doAnswer(invocation -> { throw new IllegalStateException("broken tile"); }).when(tile)
            .writeToNBT(any(NBTTagCompound.class));

        assertEquals(-1, ComputerIds.resolve(tile));
    }

    private static TileComputerBase tileWithPersistedId(int id) {
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(mock(World.class));
        when(tile.getServerComputer()).thenReturn(null);
        doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger(ComputerIds.COMPUTER_ID_TAG, id);
            return null;
        }).when(tile)
            .writeToNBT(any(NBTTagCompound.class));
        return tile;
    }
}
