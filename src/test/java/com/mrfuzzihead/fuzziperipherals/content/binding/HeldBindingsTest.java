package com.mrfuzzihead.fuzziperipherals.content.binding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesBindingService;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

class HeldBindingsTest {

    @AfterEach
    void reset() {
        HeldBindings.resetForTest();
        GlassesSlots.setActive(null);
        GlassesWearers.reset();
    }

    @Test
    void blockBindingWorksWithGlassesInTheSimulatedOffhand() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack main = new ItemStack(Items.stick);
        World world = worldWithComputer(42);
        HeldHands.setAccessForTest(new FakeHands(main, glasses, HeldHand.MAIN_HAND));
        EntityPlayer player = player(false);

        assertTrue(HeldBindings.tryBindBlockFromHands(player, world, 0, 0, 0));
        assertEquals(42, ComputerBinding.getComputerId(glasses));
        assertEquals(0, ComputerBinding.getComputerId(main));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void serverEventHandlesBlockBindingAndHeldPairingButIgnoresOtherCases() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        World world = worldWithComputer(42);
        EntityPlayer player = player(false);
        HeldHands.setAccessForTest(new FakeHands(glasses, null, HeldHand.MAIN_HAND));

        PlayerInteractEvent block = event(player, world, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, 0, 0, 0);
        new HeldBindingEvents().onPlayerInteract(block);
        assertTrue(block.isCanceled() || block.useItem == cpw.mods.fml.common.eventhandler.Event.Result.DENY);
        assertEquals(42, ComputerBinding.getComputerId(glasses));

        ItemStack pairGlasses = new ItemStack(item);
        HeldHands.setAccessForTest(new FakeHands(pairGlasses, pocket, HeldHand.MAIN_HAND));
        EntityPlayer sneaking = player(true);
        PlayerInteractEvent air = event(sneaking, world, PlayerInteractEvent.Action.RIGHT_CLICK_AIR, 0, 0, 0);
        new HeldBindingEvents().onPlayerInteract(air);
        assertTrue(air.isCanceled() || air.useItem == cpw.mods.fml.common.eventhandler.Event.Result.DENY);
        assertEquals(42, ComputerBinding.getComputerId(pairGlasses));
    }

    @Test
    void serverEventIgnoresLeftClickAndRemoteWorlds() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        EntityPlayer player = player(true);
        World remote = mock(World.class);
        remote.isRemote = true;
        HeldHands.setAccessForTest(new FakeHands(glasses, null, HeldHand.MAIN_HAND));

        PlayerInteractEvent remoteEvent = event(player, remote, PlayerInteractEvent.Action.RIGHT_CLICK_AIR, 0, 0, 0);
        new HeldBindingEvents().onPlayerInteract(remoteEvent);
        assertFalse(remoteEvent.isCanceled());
        assertEquals(cpw.mods.fml.common.eventhandler.Event.Result.DEFAULT, remoteEvent.useItem);

        World server = mock(World.class);
        PlayerInteractEvent left = event(player, server, PlayerInteractEvent.Action.LEFT_CLICK_BLOCK, 0, 0, 0);
        new HeldBindingEvents().onPlayerInteract(left);
        assertFalse(left.isCanceled());
        assertEquals(cpw.mods.fml.common.eventhandler.Event.Result.DEFAULT, left.useItem);
        assertEquals(0, ComputerBinding.getComputerId(glasses));
        new HeldBindingEvents().onPlayerInteract(null);
    }

    @Test
    void heldPairingWorksInEitherHandAndPreservesTerminal() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        TerminalId.set(glasses, 777L);
        ItemStack pocket = pocketStack(42);
        EntityPlayer player = player(true);
        World world = mock(World.class);

        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(42, ComputerBinding.getComputerId(glasses));
        assertEquals(777L, TerminalId.get(glasses));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));

        ItemStack reverseGlasses = new ItemStack(item);
        HeldHands.setAccessForTest(new FakeHands(pocket, reverseGlasses, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(42, ComputerBinding.getComputerId(reverseGlasses));
        assertNotNull(reverseGlasses.getTagCompound());
        assertTrue(TerminalId.get(reverseGlasses) > 0L);
    }

    @Test
    void heldPairingRequiresSneakingAndCanBeInvokedByItemCallback() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        World world = mock(World.class);
        EntityPlayer notSneaking = player(false);
        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));

        assertFalse(HeldBindings.tryPair(notSneaking, world));
        assertEquals(0, ComputerBinding.getComputerId(glasses));

        EntityPlayer sneaking = player(true);
        assertTrue(HeldBindings.tryPair(glasses, sneaking, world));
        assertEquals(42, ComputerBinding.getComputerId(glasses));

        ItemStack directGlasses = new ItemStack(item);
        HeldHands.setAccessForTest(new FakeHands(directGlasses, pocket, HeldHand.MAIN_HAND));
        ItemStack returned = item.onItemRightClick(directGlasses, world, sneaking);
        assertSame(directGlasses, returned);
        assertEquals(42, ComputerBinding.getComputerId(directGlasses));
    }

    @Test
    void wornGlassesBindToHeldPocketComputerThroughRegistration() {
        ItemGlasses item = new ItemGlasses();
        HeldBindings.registerBindable(item);
        ItemStack worn = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        EntityPlayer player = player(true);
        player.inventory = new InventoryPlayer(player);
        player.inventory.armorInventory[3] = worn;
        World world = mock(World.class);
        HeldHands.setAccessForTest(new FakeHands(pocket, null, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(42, ComputerBinding.getComputerId(worn));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void invalidPocketComputerIdIsReportedWithoutBinding() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack invalid = new ItemStack(new ItemPocketComputer());
        EntityPlayer player = player(true);
        World world = mock(World.class);
        HeldHands.setAccessForTest(new FakeHands(glasses, invalid, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(0, ComputerBinding.getComputerId(glasses));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));
    }

    @Test
    void validServerHolderBindsAndCopiesOrMissingHoldersAreRejected() {
        ItemPocketComputer pocketItem = new ItemPocketComputer();
        ItemStack pocket = pocketStack(42, pocketItem);
        ItemStack glasses = new ItemStack(new ItemGlasses());
        EntityPlayerMP holder = mpPlayer();
        holder.inventory.mainInventory[0] = pocket;
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));
        when(holder.isSneaking()).thenReturn(true);
        World world = mock(World.class);

        assertTrue(HeldBindings.tryPair(holder, world));
        assertEquals(42, ComputerBinding.getComputerId(glasses));

        ItemStack copiedGlasses = new ItemStack(new ItemGlasses());
        EntityPlayerMP copy = mpPlayer();
        copy.inventory.mainInventory[0] = pocketStack(42, pocketItem);
        GlassesWearers.setSource(() -> Arrays.asList(holder, copy));
        HeldHands.setAccessForTest(new FakeHands(copiedGlasses, pocket, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(holder, world));
        assertEquals(0, ComputerBinding.getComputerId(copiedGlasses));
        verify(holder, atLeastOnce()).addChatMessage(any(net.minecraft.util.IChatComponent.class));

        ItemStack missingGlasses = new ItemStack(new ItemGlasses());
        GlassesWearers.setSource(Collections::<EntityPlayerMP>emptyList);
        HeldHands.setAccessForTest(new FakeHands(missingGlasses, pocket, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(holder, world));
        assertEquals(0, ComputerBinding.getComputerId(missingGlasses));

        ItemStack otherGlasses = new ItemStack(new ItemGlasses());
        EntityPlayerMP owner = mpPlayer();
        owner.inventory.mainInventory[0] = pocketStack(42, pocketItem);
        EntityPlayerMP other = mpPlayer();
        GlassesWearers.setSource(() -> Collections.singletonList(owner));
        HeldHands.setAccessForTest(new FakeHands(otherGlasses, pocket, HeldHand.MAIN_HAND));
        when(other.isSneaking()).thenReturn(true);
        assertTrue(HeldBindings.tryPair(other, world));
        assertEquals(0, ComputerBinding.getComputerId(otherGlasses));
    }

    @Test
    void registerBindableRegistersOffhandPriorityOnceAndIgnoresUnsupportedItems() {
        FakeHands hands = new FakeHands(null, null, HeldHand.MAIN_HAND);
        HeldHands.setAccessForTest(hands);
        ItemGlasses bindable = new ItemGlasses();

        HeldBindings.registerBindable(null);
        HeldBindings.registerBindable(Items.stick);
        assertNull(hands.registeredPriority);
        assertEquals(0, hands.registrationCount);

        HeldBindings.registerBindable(bindable);
        HeldBindings.registerBindable(bindable);
        assertSame(ItemGlasses.class, hands.registeredPriority);
        assertEquals(1, hands.registrationCount, "duplicate registration is ignored");
    }

    @Test
    void serverEventBlockPairingRespectsSneakingAndNonComputerBlocks() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        World world = mock(World.class);
        EntityPlayer sneaking = player(true);
        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));

        PlayerInteractEvent pairBlock = event(sneaking, world, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, 4, 5, 6);
        new HeldBindingEvents().onPlayerInteract(pairBlock);
        assertTrue(pairBlock.isCanceled() || pairBlock.useItem == cpw.mods.fml.common.eventhandler.Event.Result.DENY);
        assertEquals(42, ComputerBinding.getComputerId(glasses));

        ItemStack notSneakingGlasses = new ItemStack(item);
        HeldHands.setAccessForTest(new FakeHands(notSneakingGlasses, pocket, HeldHand.MAIN_HAND));
        EntityPlayer notSneaking = player(false);
        PlayerInteractEvent notSneakingBlock = event(
            notSneaking,
            world,
            PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
            4,
            5,
            6);
        new HeldBindingEvents().onPlayerInteract(notSneakingBlock);
        assertFalse(notSneakingBlock.isCanceled());
        assertEquals(cpw.mods.fml.common.eventhandler.Event.Result.DEFAULT, notSneakingBlock.useItem);
        assertEquals(0, ComputerBinding.getComputerId(notSneakingGlasses));

        PlayerInteractEvent notSneakingAir = event(
            notSneaking,
            world,
            PlayerInteractEvent.Action.RIGHT_CLICK_AIR,
            0,
            0,
            0);
        new HeldBindingEvents().onPlayerInteract(notSneakingAir);
        assertFalse(notSneakingAir.isCanceled());
        assertEquals(0, ComputerBinding.getComputerId(notSneakingGlasses));
    }

    @Test
    void pocketPairingSameComputerIsANoOpAndDirectRejectionsAreSafe() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        ComputerBinding.bind(glasses, 42);
        TerminalId.set(glasses, 555L);
        EntityPlayer player = player(true);
        World world = mock(World.class);
        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(42, ComputerBinding.getComputerId(glasses));
        assertEquals(555L, TerminalId.get(glasses));
        verify(player).addChatMessage(any(net.minecraft.util.IChatComponent.class));

        HeldStack stick = new HeldStack(HeldHand.OFF_HAND, new ItemStack(Items.stick));
        assertTrue(item.canBindHeld(glasses, player, new HeldStack(HeldHand.OFF_HAND, pocket)));
        assertFalse(item.canBindHeld(glasses, player, stick));
        assertFalse(item.canBindHeld(null, player, stick));
        assertFalse(item.bindHeld(glasses, player, world, stick));
        assertFalse(item.bindHeld(null, player, world, new HeldStack(HeldHand.OFF_HAND, pocket)));
        assertNull(item.wornStack(null));
    }

    @Test
    void clientPredictionConsumesOnlyWhenBindingCanHandled() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        ItemStack pocket = pocketStack(42);
        World remote = mock(World.class);
        remote.isRemote = true;
        EntityPlayer sneaking = player(true);
        HeldHands.setAccessForTest(new FakeHands(glasses, pocket, HeldHand.MAIN_HAND));

        assertNotSame(glasses, item.onItemRightClick(glasses, remote, sneaking));
        assertSame(glasses, item.onItemRightClick(glasses, remote, player(false)));
        assertEquals(0, ComputerBinding.getComputerId(glasses));

        World blockWorld = mock(World.class);
        blockWorld.isRemote = true;
        TileComputerBase tile = mock(TileComputerBase.class);
        when(blockWorld.getTileEntity(5, 6, 7)).thenReturn(tile);
        assertTrue(item.onItemUse(glasses, sneaking, blockWorld, 5, 6, 7, 1, 0.5F, 0.5F, 0.5F));
        assertFalse(item.onItemUse(glasses, player(false), blockWorld, 5, 6, 7, 1, 0.5F, 0.5F, 0.5F));

        HeldHands.setAccessForTest(new FakeHands(glasses, null, HeldHand.MAIN_HAND));
        when(blockWorld.getTileEntity(5, 6, 7)).thenReturn(null);
        assertFalse(item.onItemUse(glasses, sneaking, blockWorld, 5, 6, 7, 1, 0.5F, 0.5F, 0.5F));
    }

    @Test
    void bindingServiceBindStackValidatesAndUsesSharedCommitPath() {
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = new ItemStack(item);
        TerminalId.set(glasses, 99L);
        long terminal = TerminalId.get(glasses);
        GlassesBindingService.BindResult result = GlassesBindingService.bindStack(glasses, 12);
        assertNotNull(result);
        assertSame(glasses, result.stack);
        assertEquals(12, ComputerBinding.getComputerId(glasses));
        assertEquals(terminal, TerminalId.get(glasses));
        assertFalse(result.worn);
        assertNull(GlassesBindingService.bindStack(new ItemStack(Items.stick), 12));
        assertNull(GlassesBindingService.bindStack(null, 12));
        try {
            GlassesBindingService.bindStack(glasses, 0);
            org.junit.jupiter.api.Assertions.fail("invalid id must throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    private static World worldWithComputer(int computerId) {
        World world = mock(World.class);
        TileComputerBase tile = mock(TileComputerBase.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(tile.getWorldObj()).thenReturn(world);
        when(tile.getServerComputer()).thenReturn(computer);
        when(computer.getID()).thenReturn(computerId);
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);
        return world;
    }

    private static ItemStack pocketStack(int computerId) {
        return pocketStack(computerId, new ItemPocketComputer());
    }

    private static ItemStack pocketStack(int computerId, ItemPocketComputer item) {
        ItemStack stack = new ItemStack(item);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("computerID", computerId);
        stack.setTagCompound(tag);
        return stack;
    }

    private static EntityPlayer player(boolean sneaking) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.isSneaking()).thenReturn(sneaking);
        return player;
    }

    private static EntityPlayerMP mpPlayer() {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueID()).thenReturn(uuid);
        return player;
    }

    private static PlayerInteractEvent event(EntityPlayer player, World world, PlayerInteractEvent.Action action, int x,
        int y, int z) {
        return new PlayerInteractEvent(player, action, x, y, z, 1, world);
    }
}
