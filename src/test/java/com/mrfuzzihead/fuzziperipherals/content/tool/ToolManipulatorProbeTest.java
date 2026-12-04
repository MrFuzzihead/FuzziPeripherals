package com.mrfuzzihead.fuzziperipherals.content.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.core.InteractDirection;

class ToolManipulatorProbeTest {

    private static final class TestItem extends Item {
    }

    @Test
    void canUseIsTrueForANonBlockItemWhenNothingIsHit() throws Exception {
        ToolFixture fixture = fixture(null, new ItemStack(new TestItem()));
        MethodResult result = fixture.peripheral
            .canUse(fixture.computer, fixture.context, InteractDirection.Forward, new Object[0]);
        assertTrue(result.isImmediate());
        assertEquals(Boolean.TRUE, result.getResults()[0]);
    }

    @Test
    void canUseIsFalseForAnEmptyHandWhenNothingIsHit() throws Exception {
        ToolFixture fixture = fixture(null, null);
        MethodResult result = fixture.peripheral
            .canUse(fixture.computer, fixture.context, InteractDirection.Forward, new Object[0]);
        assertFalse((Boolean) result.getResults()[0]);
    }

    @Test
    void canSwingIsTrueForAHarvestableBlock() throws Exception {
        Block block = mock(Block.class);
        when(block.canHarvestBlock(any(), any(Integer.class))).thenReturn(true);
        MovingObjectPosition hit = blockHit();
        ToolFixture fixture = fixture(hit, null);
        when(fixture.world.getBlock(1, 2, 3)).thenReturn(block);
        when(fixture.world.getBlockMetadata(1, 2, 3)).thenReturn(0);

        MethodResult result = fixture.peripheral
            .canSwing(fixture.computer, fixture.context, InteractDirection.Forward, new Object[0]);
        assertEquals(Boolean.TRUE, result.getResults()[0]);
    }

    @Test
    void emptyHandEntityInteractionIsEnabledByDefault() {
        assertTrue(Config.toolHostAllowEmptyHandEntity);
        assertFalse(Config.toolHostAllowEmptyHandEntityPlayers);
    }

    @Test
    void emptyHandEntityInteractionIsOptOutAndPlayerGated() {
        Entity entity = mock(Entity.class);
        EntityPlayer player = mock(EntityPlayer.class);
        boolean oldEntity = Config.toolHostAllowEmptyHandEntity;
        boolean oldPlayers = Config.toolHostAllowEmptyHandEntityPlayers;
        try {
            Config.toolHostAllowEmptyHandEntity = false;
            Config.toolHostAllowEmptyHandEntityPlayers = false;
            assertFalse(ToolManipulatorPeripheral.canInteractWithEntity(entity, null));
            assertTrue(ToolManipulatorPeripheral.canInteractWithEntity(entity, new ItemStack(new TestItem())));

            Config.toolHostAllowEmptyHandEntity = true;
            assertTrue(ToolManipulatorPeripheral.canInteractWithEntity(entity, null));
            assertFalse(ToolManipulatorPeripheral.canInteractWithEntity(player, null));

            Config.toolHostAllowEmptyHandEntityPlayers = true;
            assertTrue(ToolManipulatorPeripheral.canInteractWithEntity(player, null));
        } finally {
            Config.toolHostAllowEmptyHandEntity = oldEntity;
            Config.toolHostAllowEmptyHandEntityPlayers = oldPlayers;
        }
    }

    @Test
    void getTargetRunsOnTheMainThread() throws Exception {
        ToolFixture fixture = fixture(null, null);
        MethodResult result = fixture.peripheral
            .getTarget(fixture.computer, fixture.context, InteractDirection.Forward, new Object[0]);
        assertTrue(result.isImmediate());
        assertEquals("none", ((java.util.Map<?, ?>) result.getResults()[0]).get("type"));
        verify(fixture.context).executeMainThreadTask(any(ILuaTask.class));
    }

    @Test
    void canSwingIsTrueForAnEntity() throws Exception {
        MovingObjectPosition hit = new MovingObjectPosition(mock(net.minecraft.entity.Entity.class));
        ToolFixture fixture = fixture(hit, null);
        MethodResult result = fixture.peripheral
            .canSwing(fixture.computer, fixture.context, InteractDirection.Forward, new Object[0]);
        assertEquals(Boolean.TRUE, result.getResults()[0]);
    }

    private static ToolFixture fixture(MovingObjectPosition hit, ItemStack held) {
        ITurtleAccess access = mock(ITurtleAccess.class);
        IToolHostPlayer player = mock(IToolHostPlayer.class);
        World world = mock(World.class);
        when(access.getWorld()).thenReturn(world);
        when(player.getWorld()).thenReturn(world);
        when(player.getHeldItem()).thenReturn(held);
        ToolHitResolver resolver = (testWorld, x, y, z, facing, range) -> hit;
        ToolManipulatorPeripheral peripheral = new ToolManipulatorPeripheral(access, player, TurtleSide.Left, resolver);
        IComputerAccess computer = mock(IComputerAccess.class);
        dan200.computercraft.api.lua.ILuaContext context = mock(dan200.computercraft.api.lua.ILuaContext.class);
        try {
            when(context.executeMainThreadTask(any(ILuaTask.class))).thenAnswer(invocation -> {
                ILuaTask task = invocation.getArgument(0);
                return MethodResult.of(task.execute());
            });
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return new ToolFixture(peripheral, computer, context, world);
    }

    private static MovingObjectPosition blockHit() {
        return new MovingObjectPosition(
            1,
            2,
            3,
            ForgeDirection.NORTH.ordinal(),
            net.minecraft.util.Vec3.createVectorHelper(1.5D, 2.5D, 3.0D));
    }

    private static final class ToolFixture {

        private final ToolManipulatorPeripheral peripheral;
        private final IComputerAccess computer;
        private final dan200.computercraft.api.lua.ILuaContext context;
        private final World world;

        private ToolFixture(ToolManipulatorPeripheral peripheral, IComputerAccess computer,
            dan200.computercraft.api.lua.ILuaContext context, World world) {
            this.peripheral = peripheral;
            this.computer = computer;
            this.context = context;
            this.world = world;
        }
    }
}
