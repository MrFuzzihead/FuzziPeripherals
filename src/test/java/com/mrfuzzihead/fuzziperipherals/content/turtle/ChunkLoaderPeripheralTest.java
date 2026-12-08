package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;

class ChunkLoaderPeripheralTest {

    private boolean oldEnabled;
    private ITurtleAccess turtle;

    @BeforeEach
    void setUp() {
        oldEnabled = Config.turtleChunkLoaderEnabled;
        Config.turtleChunkLoaderEnabled = true;
        turtle = mock(ITurtleAccess.class);
        when(turtle.getWorld()).thenReturn(mock(World.class));
        when(turtle.getPosition()).thenReturn(new net.minecraft.util.ChunkCoordinates(32, 64, -16));
    }

    @AfterEach
    void restore() {
        Config.turtleChunkLoaderEnabled = oldEnabled;
    }

    @Test
    void radiusZeroLoadsOnlyTheCurrentChunk() {
        List<ChunkCoordIntPair> chunks = ChunkLoaderPeripheral.chunksInRadius(new ChunkCoordIntPair(2, -1), 0);

        assertEquals(1, chunks.size());
        assertTrue(chunks.contains(new ChunkCoordIntPair(2, -1)));
    }

    @Test
    void radiusOneLoadsTheNineChunkSquare() {
        List<ChunkCoordIntPair> chunks = ChunkLoaderPeripheral.chunksInRadius(new ChunkCoordIntPair(2, -1), 1);

        assertEquals(9, chunks.size());
        assertTrue(chunks.contains(new ChunkCoordIntPair(1, -2)));
        assertTrue(chunks.contains(new ChunkCoordIntPair(3, 0)));
    }

    @Test
    void radiusTwoLoadsTheTwentyFiveChunkSquare() {
        assertEquals(
            25,
            ChunkLoaderPeripheral.chunksInRadius(new ChunkCoordIntPair(0, 0), 2)
                .size());
    }

    @Test
    void reportsThePrimaryAndLegacyTypes() {
        ChunkLoaderPeripheral peripheral = new ChunkLoaderPeripheral(turtle, TurtleSide.Left);

        assertEquals("chunk_loader", peripheral.getType());
        assertEquals("chunkLoader", peripheral.getTypes()[1]);
        assertEquals(0, peripheral.getMethodNames().length);
    }

    @Test
    void upgradeHasNoCraftingItemWhenDisabled() {
        Config.turtleChunkLoaderEnabled = false;

        assertNull(new TurtleUpgradeChunkLoader().getCraftingItem());
        assertTrue(new TurtleUpgradeChunkLoader().getType() == TurtleUpgradeType.Peripheral);
    }
}
