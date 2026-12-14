package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

class ItemGlassesBindingTest {

    @Test
    void rightClickBindsAnUnboundItemToTheComputer() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
    }

    @Test
    void rightClickingANonComputerBlockIsIgnored() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();
        when(world.getTileEntity(0, 0, 0)).thenReturn(null);

        assertFalse(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(0, ComputerBinding.getComputerId(stack));
    }

    @Test
    void invalidComputerIsRejectedWithoutStoringABinding() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(null);
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(0, ComputerBinding.getComputerId(stack));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void rightClickingTheSameComputerIsANoOp() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();
        ComputerBinding.bind(stack, 42);
        long terminalId = TerminalId.get(stack);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
    }

    @Test
    void rebindingAnotherComputerRequiresSneaking() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = world();
        ComputerBinding.bind(stack, 42);

        EntityPlayer notSneaking = player(false);
        assertTrue(item.onItemUse(stack, notSneaking, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(42, ComputerBinding.getComputerId(stack));

        EntityPlayer sneaking = player(true);
        TileComputerBase otherComputer = computerTile(world, 77);
        when(world.getTileEntity(0, 0, 0)).thenReturn(otherComputer);
        assertTrue(item.onItemUse(stack, sneaking, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(77, ComputerBinding.getComputerId(stack));
    }

    @Test
    void clearBindingKeepsTheTerminalIdentity() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.bindToComputer(stack, 42);
        long terminalId = item.getTerminalId(stack);

        item.clearComputerBinding(stack);

        assertEquals(0, item.getBoundComputerId(stack));
        assertEquals(terminalId, item.getTerminalId(stack));
    }

    @Test
    void clientSideClicksNeverBind() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();
        world.isRemote = true;

        assertFalse(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        verify(player, never()).addChatMessage(any(net.minecraft.util.IChatComponent.class));
        assertEquals(0, ComputerBinding.getComputerId(stack));
    }

    @Test
    void fallsBackToThePersistedComputerIdWhenTheComputerIsNotRunning() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = mock(World.class);
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(null);
        org.mockito.Mockito.doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger("computerID", 63);
            return null;
        })
            .when(tile)
            .writeToNBT(any(NBTTagCompound.class));
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(63, ComputerBinding.getComputerId(stack));
    }

    @Test
    void bindingToADebugHostClearsTheComputerBinding() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.bindToComputer(stack, 42);
        assertEquals(42, item.getBoundComputerId(stack));

        item.bindToDebugHost(stack, 555L);

        assertEquals(0, item.getBoundComputerId(stack));
        assertEquals(555L, item.getTerminalId(stack));
    }

    @Test
    void bindingToAComputerAvoidsATerminalOwnedByADebugHost() {
        TileGlassesDebugHost debugHost = new TileGlassesDebugHost();
        debugHost.validate();
        long debugTerminal = debugHost.getTerminalId();
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        TerminalId.set(stack, debugTerminal);

        item.bindToComputer(stack, 42);

        assertEquals(42, item.getBoundComputerId(stack));
        assertTrue(item.getTerminalId(stack) > 0L);
        assertTrue(item.getTerminalId(stack) != debugTerminal);
        debugHost.invalidate();
    }

    @Test
    void turtleRightClickBindsThroughTheFixedComputerPathAndStoresNbt() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        NBTTagCompound root = stack.getTagCompound();
        assertTrue(root != null && root.hasKey(ComputerBinding.BOUND_COMPUTER_TAG));
        assertEquals(32, root.getInteger(ComputerBinding.BOUND_COMPUTER_TAG));
        assertTrue(root.hasKey(TerminalId.ROOT_TAG));
        assertEquals(
            TerminalId.get(stack),
            root.getCompoundTag(TerminalId.ROOT_TAG)
                .getLong(TerminalId.GUID_TAG));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void turtleSameIdRightClickIsANoOpAndDifferentIdRequiresSneaking() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);
        ComputerBinding.bind(stack, 32);
        long terminalId = TerminalId.get(stack);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));

        TileTurtle otherTurtle = turtleTile(world, 33);
        when(world.getTileEntity(0, 0, 0)).thenReturn(otherTurtle);
        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));

        assertTrue(item.onItemUse(stack, player(true), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(33, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
    }

    @Test
    void turtleInvalidIdNeverMutatesAnExistingBindingOrTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle invalidTurtle = mock(TileTurtle.class);
        when(invalidTurtle.getWorldObj()).thenReturn(world);
        when(invalidTurtle.getServerComputer()).thenReturn(null);
        org.mockito.Mockito.doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger("computerID", 0);
            return null;
        })
            .when(invalidTurtle)
            .writeToNBT(any(NBTTagCompound.class));
        when(world.getTileEntity(0, 0, 0)).thenReturn(invalidTurtle);
        EntityPlayer player = player(false);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(0, ComputerBinding.getComputerId(stack));
        assertEquals(0L, TerminalId.get(stack));

        ComputerBinding.bind(stack, 32);
        long terminalId = TerminalId.get(stack);
        EntityPlayer sneaking = player(true);
        assertTrue(item.onItemUse(stack, sneaking, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
        verify(sneaking).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void turtlePersistedIdResolvesWhenTheTurtleIsNotRunning() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = mock(TileTurtle.class);
        when(turtle.getWorldObj()).thenReturn(world);
        when(turtle.getServerComputer()).thenReturn(null);
        org.mockito.Mockito.doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger("computerID", 32);
            return null;
        })
            .when(turtle)
            .writeToNBT(any(NBTTagCompound.class));
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
    }

    @Test
    void turtleBindingReplacesADebugHostTerminalButKeepsTheBinding() {
        TileGlassesDebugHost debugHost = new TileGlassesDebugHost();
        debugHost.validate();
        long debugTerminal = debugHost.getTerminalId();
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.bindToDebugHost(stack, debugTerminal);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        assertTrue(TerminalId.get(stack) != debugTerminal);
        debugHost.invalidate();
    }

    private static World world() {
        World world = mock(World.class);
        TileComputerBase tile = computerTile(world, 42);
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);
        return world;
    }

    private static TileTurtle turtleTile(World world, int computerId) {
        TileTurtle tile = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(computer);
        when(computer.getID()).thenReturn(computerId);
        return tile;
    }

    private static TileComputerBase computerTile(World world, int computerId) {
        TileComputerBase tile = mock(TileComputerBase.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(computer);
        when(computer.getID()).thenReturn(computerId);
        return tile;
    }

    private static EntityPlayer player(boolean sneaking) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.isSneaking()).thenReturn(sneaking);
        return player;
    }

    @Test
    void invalidOffComputerIdsAreRejectedAndNeverReplaceAnExistingBinding() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        ComputerBinding.bind(stack, 42);
        long terminalId = TerminalId.get(stack);
        TileComputerBase tile = mock(TileComputerBase.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(computer);
        when(computer.getID()).thenReturn(0);
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);
        EntityPlayer player = player(false);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void negativePersistedComputerIdIsRejected() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileComputerBase tile = mock(TileComputerBase.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(null);
        org.mockito.Mockito.doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger("computerID", -7);
            return null;
        })
            .when(tile)
            .writeToNBT(any(NBTTagCompound.class));
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);
        EntityPlayer player = player(false);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(0, ComputerBinding.getComputerId(stack));
        assertEquals(0L, TerminalId.get(stack));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void sneakingRebindPreservesTerminalAndTargetsTheNewComputer() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = world();
        ComputerBinding.bind(stack, 42);
        long terminalId = TerminalId.get(stack);
        TileComputerBase other = computerTile(world, 77);
        when(world.getTileEntity(0, 0, 0)).thenReturn(other);
        EntityPlayer sneaking = player(true);

        assertTrue(item.onItemUse(stack, sneaking, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(77, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(sneaking).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void duplicateBindingOnTheSameComputerIsANoOpEvenWhileSneaking() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = world();
        ComputerBinding.bind(stack, 42);
        long terminalId = TerminalId.get(stack);
        EntityPlayer sneaking = player(true);

        assertTrue(item.onItemUse(stack, sneaking, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(sneaking).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void bindingToAComputerReplacesADebugHostsTerminal() {
        TileGlassesDebugHost debugHost = new TileGlassesDebugHost();
        debugHost.validate();
        long debugTerminal = debugHost.getTerminalId();
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        item.bindToDebugHost(stack, debugTerminal);
        World world = world();
        EntityPlayer player = player(false);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(42, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        assertTrue(TerminalId.get(stack) != debugTerminal);
        debugHost.invalidate();
    }

    @Test
    void nullWorldPlayerAndStackAreRejectedSafely() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        EntityPlayer player = player(false);
        World world = world();

        assertFalse(item.onItemUse(null, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertFalse(item.onItemUse(stack, null, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertFalse(item.onItemUse(stack, player, null, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(0, ComputerBinding.getComputerId(stack));
    }
}
