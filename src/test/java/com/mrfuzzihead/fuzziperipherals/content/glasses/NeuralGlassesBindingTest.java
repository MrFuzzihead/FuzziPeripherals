package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindingEvents;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldStack;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;
import com.mrfuzzihead.fuzziperipherals.content.player.ItemPermissionCard;
import com.mrfuzzihead.fuzziperipherals.network.binding.BindingNetwork;
import com.mrfuzzihead.fuzziperipherals.network.binding.WornBindingRequestMessage;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralGlassesBindingTest {

    private static final UUID ACTOR = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String SENTINEL_TAG = "test_sentinel";

    private boolean oldCoreEnabled;
    private boolean oldAdaptersEnabled;
    private boolean oldNeuralEnabled;
    private boolean oldNeuralAuditLog;
    private ServerComputerRegistry previousRegistry;
    private TestNeuralSlot neuralSlot;
    private TestGlassesSlot glassesSlot;

    @BeforeEach
    void setUp() {
        oldCoreEnabled = Config.coreEnabled;
        oldAdaptersEnabled = Config.adaptersEnabled;
        oldNeuralEnabled = Config.neuralEnabled;
        oldNeuralAuditLog = Config.neuralAuditLog;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralHostManager.resetForTest();
        NeuralSlots.resetForTest();
        ComputerHostResolver.resetForTest();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesServerEvents.reset();
        HeldBindings.resetForTest();
        HeldHands.resetForTest();
        GlassesSlots.setActive(null);

        neuralSlot = new TestNeuralSlot();
        glassesSlot = new TestGlassesSlot();
        NeuralSlots.setActive(neuralSlot);
        GlassesSlots.setActive(glassesSlot);
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralSlots.resetForTest();
        ComputerHostResolver.resetForTest();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesServerEvents.reset();
        HeldBindings.resetForTest();
        HeldHands.resetForTest();
        GlassesSlots.setActive(null);
        ComputerCraft.serverComputerRegistry = previousRegistry;
        Config.coreEnabled = oldCoreEnabled;
        Config.adaptersEnabled = oldAdaptersEnabled;
        Config.neuralEnabled = oldNeuralEnabled;
        Config.neuralAuditLog = oldNeuralAuditLog;
    }

    @Test
    void glassesBindHeldToHeldNeuralPreservesTerminalAndExistingTags() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        ItemGlasses item = new ItemGlasses();
        ItemStack glasses = glassesWithSentinel(777L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 500);

        assertTrue(item.canBindHeld(glasses, player, new HeldStack(HeldHand.OFF_HAND, neural)));
        assertTrue(item.bindHeld(glasses, player, world, new HeldStack(HeldHand.OFF_HAND, neural)));

        assertEquals(500, ComputerBinding.getComputerId(glasses));
        assertEquals(777L, TerminalId.get(glasses));
        NBTTagCompound tag = glasses.getTagCompound();
        assertNotNull(tag);
        assertEquals("keep", tag.getString(SENTINEL_TAG));
        NBTTagCompound openp = tag.getCompoundTag(TerminalId.ROOT_TAG);
        assertEquals(777L, openp.getLong(TerminalId.GUID_TAG));
        assertEquals(500, tag.getInteger(ComputerBinding.BOUND_COMPUTER_TAG));
        assertChatMessage(player, "Glasses bound to Neural Interface 500 (terminal " + TerminalId.format(777L) + ")");
    }

    @Test
    void neuralBindHeldToHeldGlassesCreatesFreshTerminal() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        ItemNeuralInterface item = new ItemNeuralInterface();
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 600);
        ItemStack glasses = new ItemStack(new ItemGlasses());

        assertTrue(item.canBindHeld(neural, player, new HeldStack(HeldHand.MAIN_HAND, glasses)));
        assertTrue(item.bindHeld(neural, player, world, new HeldStack(HeldHand.MAIN_HAND, glasses)));

        long terminalId = TerminalId.get(glasses);
        assertTrue(terminalId > 0L);
        assertEquals(600, ComputerBinding.getComputerId(glasses));
        assertChatMessage(
            player,
            "Glasses bound to Neural Interface 600 (terminal " + TerminalId.format(terminalId) + ")");
    }

    @Test
    void sameComputerRepeatedBindIsNoOpWithFeedbackAndPreservesTerminal() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        ItemStack glasses = glassesWithSentinel(555L);
        ComputerBinding.bind(glasses, 500);
        TerminalId.set(glasses, 555L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 500);

        assertTrue(NeuralGlassesBinding.tryBind(player, world, glasses, neural));

        assertEquals(500, ComputerBinding.getComputerId(glasses));
        assertEquals(555L, TerminalId.get(glasses));
        assertEquals(
            "keep",
            glasses.getTagCompound()
                .getString(SENTINEL_TAG));
        assertChatMessage(player, "These glasses are already bound to Neural Interface 500");
    }

    @Test
    void rejectsDisabledModuleAndUnavailableSlotWithoutMutation() {
        World world = serverWorld();
        ItemNeuralInterface item = new ItemNeuralInterface();

        Config.neuralEnabled = false;
        EntityPlayer disabledPlayer = player(ACTOR, true);
        ItemStack disabledGlasses = glassesWithSentinel(111L);
        ItemStack disabledNeural = claimedNeural(ACTOR, UUID.randomUUID(), 700);
        assertTrue(NeuralGlassesBinding.tryBind(disabledPlayer, world, disabledGlasses, disabledNeural));
        assertEquals(0, ComputerBinding.getComputerId(disabledGlasses));
        assertEquals(111L, TerminalId.get(disabledGlasses));
        assertEquals(
            "keep",
            disabledGlasses.getTagCompound()
                .getString(SENTINEL_TAG));
        assertChatMessage(disabledPlayer, "The neural interface module is disabled.");

        Config.neuralEnabled = true;
        neuralSlot.setAvailable(false);
        EntityPlayer noSlotPlayer = player(ACTOR, true);
        ItemStack noSlotGlasses = glassesWithSentinel(112L);
        ItemStack noSlotNeural = claimedNeural(ACTOR, UUID.randomUUID(), 701);
        assertTrue(item.bindHeld(noSlotNeural, noSlotPlayer, world, heldStack(noSlotGlasses)));
        assertEquals(0, ComputerBinding.getComputerId(noSlotGlasses));
        assertEquals(112L, TerminalId.get(noSlotGlasses));
        assertEquals(
            "keep",
            noSlotGlasses.getTagCompound()
                .getString(SENTINEL_TAG));
        assertChatMessage(noSlotPlayer, "The Neural Interface requires a Baubles brain or head slot.");
    }

    @Test
    void rejectsUnclaimedMismatchedOwnerAndIncompleteIdentityWithoutMutation() {
        World world = serverWorld();

        assertRejected(
            world,
            glassesWithSentinel(201L),
            new ItemStack(new ItemNeuralInterface()),
            "Wear the Neural Interface once to claim and activate it before binding glasses.");

        ItemStack mismatched = claimedNeural(OTHER, UUID.randomUUID(), 710);
        assertRejected(world, glassesWithSentinel(202L), mismatched, "You do not own that Neural Interface.");

        ItemStack missingHost = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setOwner(missingHost, ACTOR);
        NeuralNbt.setComputerId(missingHost, 711);
        assertRejected(
            world,
            glassesWithSentinel(203L),
            missingHost,
            "Wear the Neural Interface once to claim and activate it before binding glasses.");

        ItemStack missingComputer = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setOwner(missingComputer, ACTOR);
        NeuralNbt.setHostId(missingComputer, UUID.randomUUID());
        assertRejected(
            world,
            glassesWithSentinel(204L),
            missingComputer,
            "Wear the Neural Interface once to claim and activate it before binding glasses.");
    }

    @Test
    void rejectsDuplicateNeuralStackInPlayerInventory() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        ItemStack target = claimedNeural(ACTOR, UUID.randomUUID(), 800);
        neuralSlot.setWorn(player, target);
        player.inventory.mainInventory[0] = target.copy();
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(player));

        ItemStack glasses = glassesWithSentinel(333L);
        assertTrue(NeuralGlassesBinding.tryBind(player, world, glasses, target));

        assertUnboundWithTerminal(glasses, 333L);
        assertChatMessage(player, "Neural Interface 800 is duplicated; remove the copies before binding glasses.");
    }

    @Test
    void rejectsConflictingActiveHostWithoutMutation() {
        World world = serverWorld();
        EntityPlayerMP other = mpPlayer(OTHER, true);
        other.worldObj = world;
        ItemStack otherNeural = new ItemStack(new ItemNeuralInterface());
        neuralSlot.setWorn(other, otherNeural);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(other));
        NeuralHostManager.setComputerIdAllocatorForTest(ignored -> 900);

        NeuralHostManager.scan(Collections.singletonList(other));
        assertTrue(NeuralHostManager.hasActiveHost(OTHER));
        assertEquals(900, NeuralNbt.getComputerId(otherNeural));
        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);

        EntityPlayer actor = player(ACTOR, true);
        ItemStack target = claimedNeural(ACTOR, UUID.randomUUID(), 900);
        ItemStack glasses = glassesWithSentinel(444L);
        assertTrue(NeuralGlassesBinding.tryBind(actor, world, glasses, target));

        assertUnboundWithTerminal(glasses, 444L);
        assertChatMessage(actor, "Neural Interface 900 is active on another host; remove the conflict before binding.");
    }

    @Test
    void heldPairingBindsHeldGlassesAndHeldNeuralInEitherHand() {
        World world = serverWorld();
        ItemGlasses glassesItem = new ItemGlasses();
        ItemStack glasses = glassesWithSentinel(611L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 501);

        EntityPlayer mainPlayer = player(ACTOR, true);
        HeldHands.setAccessForTest(new FakeHands(glasses, neural, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(mainPlayer, world));
        assertEquals(501, ComputerBinding.getComputerId(glasses));
        assertEquals(611L, TerminalId.get(glasses));
        assertChatMessage(
            mainPlayer,
            "Glasses bound to Neural Interface 501 (terminal " + TerminalId.format(611L) + ")");

        ItemStack reverseGlasses = new ItemStack(glassesItem);
        ItemStack reverseNeural = claimedNeural(ACTOR, UUID.randomUUID(), 502);
        EntityPlayer offhandPlayer = player(ACTOR, true);
        HeldHands.setAccessForTest(new FakeHands(reverseNeural, reverseGlasses, HeldHand.OFF_HAND));
        assertTrue(HeldBindings.tryPair(offhandPlayer, world));
        assertEquals(502, ComputerBinding.getComputerId(reverseGlasses));
        assertTrue(TerminalId.get(reverseGlasses) > 0L);
        assertChatMessage(
            offhandPlayer,
            "Glasses bound to Neural Interface 502 (terminal " + TerminalId.format(TerminalId.get(reverseGlasses))
                + ")");
    }

    @Test
    void wornNeuralBindsHeldGlassesThroughRegistration() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        HeldBindings.registerBindable(new ItemNeuralInterface());
        ItemStack wornNeural = claimedNeural(ACTOR, UUID.randomUUID(), 510);
        neuralSlot.setWorn(player, wornNeural);
        ItemStack heldGlasses = glassesWithSentinel(710L);
        HeldHands.setAccessForTest(new FakeHands(heldGlasses, null, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(510, ComputerBinding.getComputerId(heldGlasses));
        assertEquals(710L, TerminalId.get(heldGlasses));
        assertChatMessage(player, "Glasses bound to Neural Interface 510 (terminal " + TerminalId.format(710L) + ")");
    }

    @Test
    void wornGlassesBindHeldNeuralThroughRegistration() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        HeldBindings.registerBindable(new ItemGlasses());
        ItemStack wornGlasses = glassesWithSentinel(720L);
        glassesSlot.setStack(wornGlasses);
        ItemStack heldNeural = claimedNeural(ACTOR, UUID.randomUUID(), 520);
        HeldHands.setAccessForTest(new FakeHands(heldNeural, null, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(520, ComputerBinding.getComputerId(wornGlasses));
        assertEquals(720L, TerminalId.get(wornGlasses));
        assertChatMessage(player, "Glasses bound to Neural Interface 520 (terminal " + TerminalId.format(720L) + ")");
    }

    @Test
    void wornToWornPairingWorksWithEmptyHands() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        HeldBindings.registerBindable(new ItemGlasses());
        HeldBindings.registerBindable(new ItemNeuralInterface());
        ItemStack wornGlasses = glassesWithSentinel(730L);
        ItemStack wornNeural = claimedNeural(ACTOR, UUID.randomUUID(), 530);
        glassesSlot.setStack(wornGlasses);
        neuralSlot.setWorn(player, wornNeural);
        HeldHands.setAccessForTest(new FakeHands(null, null, HeldHand.MAIN_HAND));

        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(530, ComputerBinding.getComputerId(wornGlasses));
        assertEquals(730L, TerminalId.get(wornGlasses));
        assertChatMessage(player, "Glasses bound to Neural Interface 530 (terminal " + TerminalId.format(730L) + ")");
    }

    @Test
    void rightClickAirEventPairsWornGlassesAndWornNeuralWhenSneaking() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        HeldBindings.registerBindable(new ItemGlasses());
        HeldBindings.registerBindable(new ItemNeuralInterface());
        ItemStack wornGlasses = glassesWithSentinel(731L);
        ItemStack wornNeural = claimedNeural(ACTOR, UUID.randomUUID(), 531);
        glassesSlot.setStack(wornGlasses);
        neuralSlot.setWorn(player, wornNeural);
        HeldHands.setAccessForTest(new FakeHands(null, null, HeldHand.MAIN_HAND));

        PlayerInteractEvent event = event(player, world, PlayerInteractEvent.Action.RIGHT_CLICK_AIR);
        new HeldBindingEvents().onPlayerInteract(event);

        assertTrue(event.isCanceled() || event.useItem == Event.Result.DENY);
        assertEquals(531, ComputerBinding.getComputerId(wornGlasses));
        assertEquals(731L, TerminalId.get(wornGlasses));
        assertChatMessage(player, "Glasses bound to Neural Interface 531 (terminal " + TerminalId.format(731L) + ")");
    }

    @Test
    void emptyHandAirBindingRequestCommitsWornToWornPairing() {
        World world = serverWorld();
        EntityPlayerMP player = mpPlayer(ACTOR, true);
        player.worldObj = world;
        HeldBindings.registerBindable(new ItemGlasses());
        HeldBindings.registerBindable(new ItemNeuralInterface());
        ItemStack wornGlasses = glassesWithSentinel(742L);
        ItemStack wornNeural = claimedNeural(ACTOR, UUID.randomUUID(), 542);
        glassesSlot.setStack(wornGlasses);
        neuralSlot.setWorn(player, wornNeural);
        HeldHands.setAccessForTest(new FakeHands(null, null, HeldHand.MAIN_HAND));

        NetHandlerPlayServer net = mock(NetHandlerPlayServer.class);
        net.playerEntity = player;
        assertNull(
            new BindingNetwork.WornBindingRequestHandler()
                .onMessage(new WornBindingRequestMessage(), context(net, Side.SERVER)));
        assertEquals(542, ComputerBinding.getComputerId(wornGlasses));
        assertEquals(742L, TerminalId.get(wornGlasses));
        assertChatMessage(player, "Glasses bound to Neural Interface 542 (terminal " + TerminalId.format(742L) + ")");
    }

    @Test
    void wornToWornBindingDefersWhenUsablePermissionCardIsHeld() {
        World world = serverWorld();
        EntityPlayer player = player(ACTOR, true);
        when(player.getGameProfile()).thenReturn(new com.mojang.authlib.GameProfile(ACTOR, "Player"));
        HeldBindings.registerBindable(new ItemGlasses());
        HeldBindings.registerBindable(new ItemNeuralInterface());
        ItemStack wornGlasses = glassesWithSentinel(741L);
        ItemStack wornNeural = claimedNeural(ACTOR, UUID.randomUUID(), 541);
        glassesSlot.setStack(wornGlasses);
        neuralSlot.setWorn(player, wornNeural);
        ItemStack card = new ItemStack(new ItemPermissionCard());
        HeldHands.setAccessForTest(new FakeHands(card, null, HeldHand.MAIN_HAND));

        assertFalse(HeldBindings.tryPair(player, world));
        assertEquals(0, ComputerBinding.getComputerId(wornGlasses));
        PlayerInteractEvent event = event(player, world, PlayerInteractEvent.Action.RIGHT_CLICK_AIR);
        new HeldBindingEvents().onPlayerInteract(event);
        assertFalse(event.isCanceled());
        assertEquals(Event.Result.DEFAULT, event.useItem);
        assertEquals(0, ComputerBinding.getComputerId(wornGlasses));

        // The permission card's own server callback still runs and binds a profile.
        ItemStack returned = ((ItemPermissionCard) card.getItem()).onItemRightClick(card, world, player);
        assertSame(card, returned);
        assertTrue(
            card.hasTagCompound() && card.getTagCompound()
                .hasKey(ItemPermissionCard.TAG_PROFILE));
        assertEquals(741L, TerminalId.get(wornGlasses));

        // Harmless non-usable held items still preserve the existing worn-to-worn fallback.
        HeldHands.setAccessForTest(new FakeHands(new ItemStack(Items.stick), null, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.tryPair(player, world));
        assertEquals(541, ComputerBinding.getComputerId(wornGlasses));
    }

    @Test
    void nonSneakingAndWrongTargetsDoNotBind() {
        World world = serverWorld();
        ItemGlasses glassesItem = new ItemGlasses();
        ItemNeuralInterface neuralItem = new ItemNeuralInterface();
        ItemStack glasses = glassesWithSentinel(811L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 541);
        EntityPlayer notSneaking = player(ACTOR, false);
        HeldHands.setAccessForTest(new FakeHands(glasses, neural, HeldHand.MAIN_HAND));

        assertFalse(HeldBindings.tryPair(notSneaking, world));
        assertSame(glasses, glassesItem.onItemRightClick(glasses, world, notSneaking));
        assertUnboundWithTerminal(glasses, 811L);
        verify(notSneaking, never()).addChatMessage(any(IChatComponent.class));

        PlayerInteractEvent event = event(notSneaking, world, PlayerInteractEvent.Action.RIGHT_CLICK_AIR);
        new HeldBindingEvents().onPlayerInteract(event);
        assertFalse(event.isCanceled());
        assertUnboundWithTerminal(glasses, 811L);

        EntityPlayer sneaking = player(ACTOR, true);
        ItemStack wrongTarget = new ItemStack(Items.stick);
        HeldHands.setAccessForTest(new FakeHands(glasses, wrongTarget, HeldHand.MAIN_HAND));
        assertFalse(HeldBindings.tryPair(sneaking, world));
        assertFalse(glassesItem.canBindHeld(glasses, sneaking, heldStack(wrongTarget)));
        assertFalse(glassesItem.bindHeld(glasses, sneaking, world, heldStack(wrongTarget)));
        assertFalse(neuralItem.canBindHeld(neural, sneaking, heldStack(wrongTarget)));
        assertFalse(neuralItem.bindHeld(neural, sneaking, world, heldStack(wrongTarget)));
        assertUnboundWithTerminal(glasses, 811L);
    }

    @Test
    void remoteWorldDoesNotMutateOrSendFeedback() {
        World remote = remoteWorld();
        EntityPlayer player = player(ACTOR, true);
        ItemStack glasses = glassesWithSentinel(911L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 551);
        HeldHands.setAccessForTest(new FakeHands(glasses, neural, HeldHand.MAIN_HAND));

        assertFalse(HeldBindings.tryPair(player, remote));
        assertFalse(NeuralGlassesBinding.tryBind(player, remote, glasses, neural));
        assertFalse(new ItemGlasses().bindHeld(glasses, player, remote, heldStack(neural)));
        assertFalse(new ItemNeuralInterface().bindHeld(neural, player, remote, heldStack(glasses)));

        assertUnboundWithTerminal(glasses, 911L);
        verify(player, never()).addChatMessage(any(IChatComponent.class));
    }

    @Test
    void itemCallbacksPairOnServerAndPredictCopiesOnClient() {
        World server = serverWorld();
        ItemGlasses glassesItem = new ItemGlasses();
        ItemNeuralInterface neuralItem = new ItemNeuralInterface();

        EntityPlayer glassesPlayer = player(ACTOR, true);
        ItemStack glasses = glassesWithSentinel(921L);
        ItemStack neural = claimedNeural(ACTOR, UUID.randomUUID(), 561);
        HeldHands.setAccessForTest(new FakeHands(glasses, neural, HeldHand.MAIN_HAND));
        ItemStack glassesResult = glassesItem.onItemRightClick(glasses, server, glassesPlayer);
        assertSame(glasses, glassesResult);
        assertEquals(561, ComputerBinding.getComputerId(glasses));
        assertEquals(921L, TerminalId.get(glasses));
        assertChatMessage(
            glassesPlayer,
            "Glasses bound to Neural Interface 561 (terminal " + TerminalId.format(921L) + ")");

        EntityPlayer neuralPlayer = player(ACTOR, true);
        ItemStack neuralGlasses = new ItemStack(glassesItem);
        ItemStack neuralHeld = claimedNeural(ACTOR, UUID.randomUUID(), 562);
        HeldHands.setAccessForTest(new FakeHands(neuralGlasses, neuralHeld, HeldHand.MAIN_HAND));
        ItemStack neuralResult = neuralItem.onItemRightClick(neuralHeld, server, neuralPlayer);
        assertSame(neuralHeld, neuralResult);
        assertEquals(562, ComputerBinding.getComputerId(neuralGlasses));
        assertTrue(TerminalId.get(neuralGlasses) > 0L);
        assertChatMessage(
            neuralPlayer,
            "Glasses bound to Neural Interface 562 (terminal " + TerminalId.format(TerminalId.get(neuralGlasses))
                + ")");

        World remote = remoteWorld();
        EntityPlayer clientPlayer = player(ACTOR, true);
        ItemStack clientGlasses = glassesWithSentinel(931L);
        ItemStack clientNeural = claimedNeural(ACTOR, UUID.randomUUID(), 571);
        HeldHands.setAccessForTest(new FakeHands(clientGlasses, clientNeural, HeldHand.MAIN_HAND));
        assertTrue(HeldBindings.shouldConsumeClientPair(clientPlayer, clientGlasses));
        ItemStack predictedGlasses = glassesItem.onItemRightClick(clientGlasses, remote, clientPlayer);
        assertNotSame(clientGlasses, predictedGlasses);
        assertTrue(HeldBindings.shouldConsumeClientPair(clientPlayer, clientNeural));
        ItemStack predictedNeural = neuralItem.onItemRightClick(clientNeural, remote, clientPlayer);
        assertNotSame(clientNeural, predictedNeural);
        assertUnboundWithTerminal(clientGlasses, 931L);

        EntityPlayer stillClient = player(ACTOR, false);
        HeldHands.setAccessForTest(new FakeHands(clientGlasses, clientNeural, HeldHand.MAIN_HAND));
        assertSame(clientGlasses, glassesItem.onItemRightClick(clientGlasses, remote, stillClient));
        assertSame(clientNeural, neuralItem.onItemRightClick(clientNeural, remote, stillClient));
    }

    private static MessageContext context(INetHandler handler, Side side) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(handler, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create MessageContext", e);
        }
    }

    private void assertRejected(World world, ItemStack glasses, ItemStack neural, String expectedMessage) {
        EntityPlayer player = player(ACTOR, true);
        long terminalBefore = TerminalId.get(glasses);
        assertTrue(NeuralGlassesBinding.tryBind(player, world, glasses, neural));
        assertUnboundWithTerminal(glasses, terminalBefore);
        assertChatMessage(player, expectedMessage);
    }

    private static void assertUnboundWithTerminal(ItemStack glasses, long expectedTerminal) {
        assertEquals(0, ComputerBinding.getComputerId(glasses));
        assertEquals(expectedTerminal, TerminalId.get(glasses));
        NBTTagCompound tag = glasses.getTagCompound();
        assertNotNull(tag);
        assertEquals("keep", tag.getString(SENTINEL_TAG));
    }

    private static void assertChatMessage(EntityPlayer player, String expected) {
        ArgumentCaptor<IChatComponent> captor = ArgumentCaptor.forClass(IChatComponent.class);
        verify(player, org.mockito.Mockito.atLeastOnce()).addChatMessage(captor.capture());
        List<IChatComponent> messages = captor.getAllValues();
        assertEquals(
            expected,
            messages.get(messages.size() - 1)
                .getUnformattedText());
    }

    private static ItemStack claimedNeural(UUID owner, UUID hostId, int computerId) {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setHostId(stack, hostId);
        NeuralNbt.setComputerId(stack, computerId);
        return stack;
    }

    private static ItemStack glassesWithSentinel(long terminalId) {
        ItemStack stack = new ItemStack(new ItemGlasses());
        TerminalId.set(stack, terminalId);
        stack.getTagCompound()
            .setString(SENTINEL_TAG, "keep");
        return stack;
    }

    private static HeldStack heldStack(ItemStack stack) {
        return new HeldStack(HeldHand.OFF_HAND, stack);
    }

    private static EntityPlayer player(UUID uuid, boolean sneaking) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Player");
        when(player.isSneaking()).thenReturn(sneaking);
        player.inventory = new InventoryPlayer(player);
        player.isDead = false;
        return player;
    }

    private static EntityPlayerMP mpPlayer(UUID uuid, boolean sneaking) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Other");
        when(player.isSneaking()).thenReturn(sneaking);
        player.inventory = new InventoryPlayer(player);
        player.isDead = false;
        return player;
    }

    private static World serverWorld() {
        return world(false);
    }

    private static World remoteWorld() {
        return world(true);
    }

    private static World world(boolean remote) {
        World world = mock(World.class);
        world.isRemote = remote;
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = 0;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        return world;
    }

    private static PlayerInteractEvent event(EntityPlayer player, World world, PlayerInteractEvent.Action action) {
        return new PlayerInteractEvent(player, action, 0, 0, 0, 1, world);
    }

    private static final class FakeHands implements HeldHands.Access {

        private final ItemStack mainStack;
        private final ItemStack offStack;
        private final HeldHand activeHand;

        private FakeHands(ItemStack mainStack, ItemStack offStack, HeldHand activeHand) {
            this.mainStack = mainStack;
            this.offStack = offStack;
            this.activeHand = activeHand == null ? HeldHand.MAIN_HAND : activeHand;
        }

        @Override
        public HeldHand activeHand(EntityPlayer player) {
            return activeHand;
        }

        @Override
        public ItemStack mainStack(EntityPlayer player) {
            return mainStack;
        }

        @Override
        public ItemStack offStack(EntityPlayer player) {
            return offStack;
        }

        @Override
        public void registerOffhandPriority(Class<? extends Item> itemClass) {}
    }

    private static final class TestNeuralSlot implements NeuralSlot {

        private final Map<UUID, ItemStack> worn = new HashMap<>();
        private boolean available = true;

        void setAvailable(boolean available) {
            this.available = available;
        }

        void setWorn(EntityPlayer player, ItemStack stack) {
            worn.put(player.getUniqueID(), stack);
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return player == null ? null : worn.get(player.getUniqueID());
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            if (player != null && player.getUniqueID() != null) {
                worn.put(player.getUniqueID(), stack);
            }
        }

        @Override
        public String getName() {
            return "test_brain";
        }

        @Override
        public boolean isAvailable() {
            return available;
        }
    }

    private static final class TestGlassesSlot implements GlassesSlot {

        private ItemStack stack;

        void setStack(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return stack;
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public String getName() {
            return "test_glasses";
        }
    }
}
