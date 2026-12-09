package com.mrfuzzihead.fuzziperipherals.content.turtle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSign;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.turtle.ITurtleAccess;

class CompassSignReaderTest {

    @Test
    void compassReportsTurtleFacing() throws Exception {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        when(turtle.getDirection()).thenReturn(ForgeDirection.NORTH.ordinal());
        CompassPeripheral compass = new CompassPeripheral(turtle);
        assertEquals("north", compass.getFacing());
        assertEquals("north", compass.callMethod(null, null, 0, new Object[0])[0]);

        boolean old = Config.turtleCompassEnabled;
        try {
            Config.turtleCompassEnabled = false;
            assertThrows(LuaException.class, () -> compass.callMethod(null, null, 0, new Object[0]));
        } finally {
            Config.turtleCompassEnabled = old;
        }
    }

    @Test
    void signReaderReadsForwardUpAndDown() throws Exception {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        World world = mock(World.class);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(10, 20, 30));
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getDirection()).thenReturn(ForgeDirection.NORTH.ordinal());

        TileEntitySign forward = sign("one", "two", "three", "four");
        TileEntitySign up = sign("up", "", "", "");
        TileEntitySign down = sign("down", "", "", "");
        BlockSign signBlock = mock(BlockSign.class);
        when(world.getBlock(10, 20, 29)).thenReturn(signBlock);
        when(world.getBlock(10, 21, 30)).thenReturn(signBlock);
        when(world.getBlock(10, 19, 30)).thenReturn(signBlock);
        when(world.getTileEntity(10, 20, 29)).thenReturn(forward);
        when(world.getTileEntity(10, 21, 30)).thenReturn(up);
        when(world.getTileEntity(10, 19, 30)).thenReturn(down);

        SignReaderPeripheral reader = new SignReaderPeripheral(turtle);
        Map<Object, Object> lines = reader.read(ForgeDirection.NORTH);
        assertEquals("one", lines.get(1));
        assertEquals("four", lines.get(4));
        assertEquals(
            "up",
            reader.read(ForgeDirection.UP)
                .get(1));
        assertEquals(
            "down",
            reader.read(ForgeDirection.DOWN)
                .get(1));
        assertEquals("one", ((Map<?, ?>) reader.callMethod(null, null, 0, new Object[0])[0]).get(1));

        when(world.getBlock(10, 20, 29)).thenReturn(mock(Block.class));
        assertNull(reader.read(ForgeDirection.NORTH));
        assertEquals(0, reader.callMethod(null, null, 0, new Object[0]).length);
    }

    @Test
    void signReaderHonoursConfigAndMissingTile() throws Exception {
        ITurtleAccess turtle = mock(ITurtleAccess.class);
        World world = mock(World.class);
        when(turtle.getPosition()).thenReturn(new ChunkCoordinates(1, 2, 3));
        when(turtle.getWorld()).thenReturn(world);
        when(turtle.getDirection()).thenReturn(ForgeDirection.SOUTH.ordinal());
        when(world.getBlock(1, 2, 4)).thenReturn(mock(BlockSign.class));
        SignReaderPeripheral reader = new SignReaderPeripheral(turtle);
        assertNull(reader.read(ForgeDirection.SOUTH));

        boolean old = Config.turtleSignReaderEnabled;
        try {
            Config.turtleSignReaderEnabled = false;
            assertThrows(LuaException.class, () -> reader.callMethod(null, null, 0, new Object[0]));
        } finally {
            Config.turtleSignReaderEnabled = old;
        }
    }

    private static TileEntitySign sign(String... lines) {
        TileEntitySign sign = new TileEntitySign();
        sign.signText = lines;
        return sign;
    }
}
