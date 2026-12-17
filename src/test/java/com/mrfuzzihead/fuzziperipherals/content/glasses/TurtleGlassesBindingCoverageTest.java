package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/**
 * W5c Turtle right-click boundary coverage that complements {@link ItemGlassesBindingTest}: chat messages, no
 * auto-label side effects, running-versus-persisted id precedence, terminal ownership and re-placed Turtle identity.
 */
class TurtleGlassesBindingCoverageTest {

    @AfterEach
    void cleanup() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void turtleRightClickChatMessagesCoverBindNoOpRefusalInvalidAndSneakReplace() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        EntityPlayer bindingPlayer = player(false);
        List<String> bindingChat = recordChat(bindingPlayer);
        assertTrue(item.onItemUse(stack, bindingPlayer, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        long terminalId = TerminalId.get(stack);
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(
            Collections.singletonList("Glasses bound to Computer 32 (terminal " + TerminalId.format(terminalId) + ")"),
            bindingChat);

        EntityPlayer sameIdPlayer = player(false);
        List<String> sameIdChat = recordChat(sameIdPlayer);
        assertTrue(item.onItemUse(stack, sameIdPlayer, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertEquals(Collections.singletonList("These glasses are already bound to Computer 32"), sameIdChat);

        TileTurtle otherTurtle = turtleTile(world, 33);
        when(world.getTileEntity(0, 0, 0)).thenReturn(otherTurtle);
        EntityPlayer refusedPlayer = player(false);
        List<String> refusedChat = recordChat(refusedPlayer);
        assertTrue(item.onItemUse(stack, refusedPlayer, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertEquals(
            Collections
                .singletonList("These glasses are bound to Computer 32. Sneak-right-click to replace that binding."),
            refusedChat);

        EntityPlayer sneakingPlayer = player(true);
        List<String> sneakingChat = recordChat(sneakingPlayer);
        assertTrue(item.onItemUse(stack, sneakingPlayer, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(33, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertEquals(
            Collections.singletonList("Glasses bound to Computer 33 (terminal " + TerminalId.format(terminalId) + ")"),
            sneakingChat);

        TileTurtle invalidTurtle = invalidTurtleTile(world, 0);
        when(world.getTileEntity(0, 0, 0)).thenReturn(invalidTurtle);
        EntityPlayer invalidPlayer = player(true);
        List<String> invalidChat = recordChat(invalidPlayer);
        assertTrue(item.onItemUse(stack, invalidPlayer, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(33, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertEquals(Collections.singletonList("That Computer or Turtle is not ready to bind yet."), invalidChat);
    }

    @Test
    void turtleBindingNeverLabelsTheTurtleTileOrChangesItsComputerId() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        verify(turtle, never()).setLabel(anyString());
        verify(turtle, never()).setComputerID(anyInt());
    }

    @Test
    void turtleWithoutALabelStillBindsByItsComputerId() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
        verify(turtle, never()).setLabel(anyString());
    }

    @Test
    void turtleWithoutAnAssignedIdIsRejectedEvenWhileSneakingAndKeepsTheExistingBinding() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        ComputerBinding.bind(stack, 44);
        long terminalId = TerminalId.get(stack);
        World world = mock(World.class);
        TileTurtle turtle = invalidTurtleTile(world, 0);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);
        EntityPlayer player = player(true);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(44, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(player).addChatMessage(any(IChatComponent.class));
    }

    @Test
    void turtleRunningIdLookupFailureFallsBackToThePersistedTag() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenThrow(new IllegalStateException("computer not started"));
        when(turtle.getWorldObj()).thenReturn(world);
        when(turtle.getServerComputer()).thenReturn(computer);
        writePersistedId(turtle, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertTrue(TerminalId.get(stack) > 0L);
    }

    @Test
    void turtleRunningComputerWithNonPositiveIdFallsBackToThePersistedTag() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(0);
        when(turtle.getWorldObj()).thenReturn(world);
        when(turtle.getServerComputer()).thenReturn(computer);
        writePersistedId(turtle, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
    }

    @Test
    void turtleRunningIdWinsOverADifferentPersistedTag() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(32);
        when(turtle.getWorldObj()).thenReturn(world);
        when(turtle.getServerComputer()).thenReturn(computer);
        writePersistedId(turtle, 99);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
    }

    @Test
    void turtleBindingPreservesATerminalOwnedByAnActiveComputerHost() throws Exception {
        EntityPlayerMP wearer = ComputerGlassesHostLifecycleTest.wearer("TurtleOwner", 40, 0x5C000040L);
        long terminalId = TerminalId.get(GlassesSlots.worn(wearer));
        GlassesWearers.setSource(() -> Collections.singletonList(wearer));
        ComputerGlassesHost ownerHost = new ComputerGlassesHost(40);
        ownerHost.activate();
        GlassesServerEvents.drainTasksForTest();
        assertSame(ownerHost, GlassesHostRegistry.get(terminalId));

        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        TerminalId.set(stack, terminalId);

        item.bindToComputer(stack, 32);

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertSame(ownerHost, GlassesHostRegistry.get(terminalId));
    }

    @Test
    void repeatedTurtleBindingKeepsOneStableBindingAndCopiedGlassesShareTheTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle turtle = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        long terminalId = TerminalId.get(stack);
        NBTTagCompound firstTag = stack.getTagCompound();
        assertNotNull(firstTag);

        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertSame(firstTag, stack.getTagCompound());
        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        assertTrue(
            stack.getTagCompound()
                .hasKey(ComputerBinding.BOUND_COMPUTER_TAG));
        assertTrue(
            stack.getTagCompound()
                .hasKey(TerminalId.ROOT_TAG));

        ItemStack copy = stack.copy();
        assertTrue(item.onItemUse(copy, player(true), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(32, ComputerBinding.getComputerId(copy));
        assertEquals(terminalId, TerminalId.get(copy));
        assertEquals(terminalId, TerminalId.get(stack), "binding a copied stack must not touch the original");
    }

    @Test
    void replacingTheTurtleTileWithTheSamePersistedIdKeepsTheBindingAndTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        World world = mock(World.class);
        TileTurtle original = turtleTile(world, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(original);
        assertTrue(item.onItemUse(stack, player(false), world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        long terminalId = TerminalId.get(stack);

        TileTurtle replaced = mock(TileTurtle.class);
        when(replaced.getWorldObj()).thenReturn(world);
        when(replaced.getServerComputer()).thenReturn(null);
        writePersistedId(replaced, 32);
        when(world.getTileEntity(0, 0, 0)).thenReturn(replaced);
        EntityPlayer player = player(true);

        assertTrue(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(player).addChatMessage(any(IChatComponent.class));
    }

    @Test
    void boundGlassesRightClickOnANonComputerBlockKeepsBindingTerminalAndSendsNoChat() {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        ComputerBinding.bind(stack, 32);
        long terminalId = TerminalId.get(stack);
        World world = mock(World.class);
        when(world.getTileEntity(0, 0, 0)).thenReturn(mock(TileEntity.class));
        EntityPlayer player = player(true);

        assertFalse(item.onItemUse(stack, player, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));

        assertEquals(32, ComputerBinding.getComputerId(stack));
        assertEquals(terminalId, TerminalId.get(stack));
        verify(player, never()).addChatMessage(any(IChatComponent.class));
    }

    private static void writePersistedId(TileTurtle tile, int id) {
        doAnswer(invocation -> {
            NBTTagCompound tag = invocation.getArgument(0);
            tag.setInteger(ComputerIds.COMPUTER_ID_TAG, id);
            return null;
        }).when(tile)
            .writeToNBT(any(NBTTagCompound.class));
    }

    private static TileTurtle turtleTile(World world, int computerId) {
        TileTurtle tile = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(computer);
        when(computer.getID()).thenReturn(computerId);
        return tile;
    }

    private static TileTurtle invalidTurtleTile(World world, int persistedId) {
        TileTurtle tile = mock(TileTurtle.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(null);
        writePersistedId(tile, persistedId);
        return tile;
    }

    private static EntityPlayer player(boolean sneaking) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.isSneaking()).thenReturn(sneaking);
        return player;
    }

    private static List<String> recordChat(EntityPlayer player) {
        List<String> messages = new ArrayList<>();
        doAnswer(invocation -> {
            IChatComponent component = invocation.getArgument(0);
            messages.add(component.getUnformattedText());
            return null;
        }).when(player)
            .addChatMessage(any(IChatComponent.class));
        return messages;
    }
}
