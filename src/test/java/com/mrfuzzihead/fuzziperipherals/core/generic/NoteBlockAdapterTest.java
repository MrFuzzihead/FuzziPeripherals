package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntityNote;
import net.minecraft.world.World;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

class NoteBlockAdapterTest {

    private static final int X = 4;
    private static final int Y = 120;
    private static final int Z = 8;

    private final NoteBlockAdapter adapter = new NoteBlockAdapter();
    private World world;
    private TileEntityNote noteBlock;
    private Block air;
    private Block rock;
    private Block sand;
    private Block glass;
    private Block wood;
    private Block dirt;

    @BeforeEach
    void setUp() {
        world = mock(World.class);
        air = block(Material.air);
        rock = block(Material.rock);
        sand = block(Material.sand);
        glass = block(Material.glass);
        wood = block(Material.wood);
        dirt = block(Material.ground);
        when(world.getBlock(anyInt(), anyInt(), anyInt())).thenReturn(air);
        noteBlock = new TileEntityNote();
        noteBlock.setWorldObj(world);
        noteBlock.xCoord = X;
        noteBlock.yCoord = Y;
        noteBlock.zCoord = Z;
    }

    @Test
    void readsTheStoredNoteAndRejectsOutOfRangeValues() {
        noteBlock.note = 7;
        assertEquals(7, adapter.getNote(noteBlock));
        assertThrows(LuaException.class, () -> adapter.setNote(noteBlock, -1));
        assertThrows(LuaException.class, () -> adapter.setNote(noteBlock, 25));
    }

    @Test
    void readsInstrumentFromTheBlockBelow() {
        when(world.getBlock(X, Y - 1, Z)).thenReturn(rock);
        assertEquals(1, adapter.getInstrumentId(noteBlock));
        assertEquals("basedrum", adapter.getInstrument(noteBlock));

        when(world.getBlock(X, Y - 1, Z)).thenReturn(sand);
        assertEquals(2, adapter.getInstrumentId(noteBlock));
        assertEquals("snare", adapter.getInstrument(noteBlock));

        when(world.getBlock(X, Y - 1, Z)).thenReturn(glass);
        assertEquals(3, adapter.getInstrumentId(noteBlock));
        assertEquals("hat", adapter.getInstrument(noteBlock));

        when(world.getBlock(X, Y - 1, Z)).thenReturn(wood);
        assertEquals(4, adapter.getInstrumentId(noteBlock));
        assertEquals("bass", adapter.getInstrument(noteBlock));

        when(world.getBlock(X, Y - 1, Z)).thenReturn(dirt);
        assertEquals(0, adapter.getInstrumentId(noteBlock));
        assertEquals("harp", adapter.getInstrument(noteBlock));
    }

    @Test
    void playsOnlyWhenTheBlockAboveIsAir() {
        noteBlock.note = 10;
        assertTrue(adapter.playNote(noteBlock));

        when(world.getBlock(X, Y + 1, Z)).thenReturn(rock);
        assertFalse(adapter.playNote(noteBlock));
        assertFalse(adapter.triggerNote(noteBlock));
    }

    @Test
    void exposesTheVanillaAndLegacyTypes() {
        assertEquals(TileEntityNote.class, adapter.getTargetClass());
        assertEquals("fuzziperipherals_vanilla_note_block", adapter.getSourceId());
        assertTrue(
            adapter.getAdditionalTypes()
                .contains("noteBlock"));
    }

    private static Block block(Material material) {
        Block block = mock(Block.class);
        when(block.getMaterial()).thenReturn(material);
        return block;
    }
}
