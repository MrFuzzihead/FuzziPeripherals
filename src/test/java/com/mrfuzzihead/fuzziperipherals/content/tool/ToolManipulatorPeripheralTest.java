package com.mrfuzzihead.fuzziperipherals.content.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.turtle.TurtleCommandResult;

class ToolManipulatorPeripheralTest {

    @Test
    void parseDurationAcceptsZeroAndPositiveNumbers() throws Exception {
        assertEquals(0, ToolManipulatorPeripheral.parseDuration(new Object[0]));
        assertEquals(0, ToolManipulatorPeripheral.parseDuration(new Object[] { null }));
        assertEquals(7, ToolManipulatorPeripheral.parseDuration(new Object[] { 7 }));
        assertEquals(7, ToolManipulatorPeripheral.parseDuration(new Object[] { 7.9D }));
    }

    @Test
    void parseDurationRejectsNegativeAndNonNumbers() {
        assertThrows(LuaException.class, () -> ToolManipulatorPeripheral.parseDuration(new Object[] { -1 }));
        assertThrows(LuaException.class, () -> ToolManipulatorPeripheral.parseDuration(new Object[] { "7" }));
    }

    @Test
    void parseSneakDefaultsAndValidates() throws Exception {
        assertFalse(ToolManipulatorPeripheral.parseSneak(new Object[0], 0));
        assertFalse(ToolManipulatorPeripheral.parseSneak(new Object[] { null }, 0));
        assertTrue(ToolManipulatorPeripheral.parseSneak(new Object[] { true }, 0));
        assertThrows(LuaException.class, () -> ToolManipulatorPeripheral.parseSneak(new Object[] { "true" }, 0));
    }

    @Test
    void resolveSideUsesTheHitFaceWhenAvailable() {
        MovingObjectPosition hit = new MovingObjectPosition(
            1,
            2,
            3,
            ForgeDirection.NORTH.ordinal(),
            Vec3.createVectorHelper(1.5D, 2.5D, 3.0D));
        assertEquals(ForgeDirection.NORTH.ordinal(), ToolManipulatorPeripheral.resolveSide(hit));
    }

    @Test
    void resolveSideDerivesFaceFromHitVectorWhenSideIsMissing() {
        MovingObjectPosition hit = new MovingObjectPosition(1, 2, 3, -1, Vec3.createVectorHelper(1.0D, 2.5D, 3.5D));
        assertEquals(ForgeDirection.WEST.ordinal(), ToolManipulatorPeripheral.resolveSide(hit));

        MovingObjectPosition east = new MovingObjectPosition(1, 2, 3, -1, Vec3.createVectorHelper(2.0D, 2.5D, 3.5D));
        assertEquals(ForgeDirection.EAST.ordinal(), ToolManipulatorPeripheral.resolveSide(east));

        MovingObjectPosition top = new MovingObjectPosition(1, 2, 3, -1, Vec3.createVectorHelper(1.5D, 3.0D, 3.5D));
        assertEquals(ForgeDirection.UP.ordinal(), ToolManipulatorPeripheral.resolveSide(top));
    }

    @Test
    void rightClickProbeIgnoresItemBlocksAndNulls() {
        assertFalse(ToolManipulatorPeripheral.hasRightClickBehaviour(null));
        assertFalse(ToolManipulatorPeripheral.hasRightClickBehaviour(new ItemStack(new ItemBlock(Blocks.stone))));
        assertTrue(ToolManipulatorPeripheral.hasRightClickBehaviour(new ItemStack(new TestItem())));
    }

    private static final class TestItem extends Item {
    }

    @Test
    void commandResultsBecomeLuaTuples() {
        Object[] success = ToolManipulatorPeripheral.toObjectArray(TurtleCommandResult.success());
        assertEquals(Boolean.TRUE, success[0]);

        Object[] values = ToolManipulatorPeripheral
            .toObjectArray(TurtleCommandResult.success(new Object[] { "block", "interact" }));
        assertEquals(Boolean.TRUE, values[0]);
        assertEquals("block", values[1]);
        assertEquals("interact", values[2]);

        Object[] failure = ToolManipulatorPeripheral.toObjectArray(TurtleCommandResult.failure("no target"));
        assertEquals(Boolean.FALSE, failure[0]);
        assertEquals("no target", failure[1]);
    }
}
