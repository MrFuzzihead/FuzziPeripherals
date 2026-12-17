package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Pocket-computer binding, copy, surface, ownership and teardown coverage. */
class PocketComputerGlassesHostCoverageTest {

    @AfterEach
    void reset() {
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void bindExplicitlyReplacesAnotherComputerBindingAndPreservesTerminal() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(501L);
        ItemStack carried = GlassesBindingServiceTest.glasses(502L);
        ComputerBinding.bind(worn, 9);
        ComputerBinding.bind(carried, 9);
        holder.inventory.armorInventory[3] = worn;
        holder.inventory.mainInventory[2] = carried;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertEquals(501L, host.bind());

        assertEquals(7, ComputerBinding.getComputerId(worn));
        assertEquals(501L, TerminalId.get(worn));
        assertEquals(9, ComputerBinding.getComputerId(carried), "bind only changes the selected stack");
        assertEquals(502L, TerminalId.get(carried));
        assertTrue(host.hasSeenPocketHolder());
        assertTrue(host.isBound());
        assertSame(host, GlassesHostRegistry.get(501L));
    }

    @Test
    void bindAndUnbindThrowWithoutMutationWhenNoHolderOrNoGlasses() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(601L);
        holder.inventory.armorInventory[3] = worn;
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost noHolder = new PocketComputerGlassesHost(7);

        assertThrows(LuaException.class, noHolder::bind);
        assertThrows(LuaException.class, noHolder::unbind);
        assertFalse(noHolder.hasSeenPocketHolder());
        assertFalse(noHolder.isBound());
        assertFalse(noHolder.isSessionActive());
        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(601L, TerminalId.get(worn));
        assertNull(GlassesHostRegistry.get(601L));

        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        holder.inventory.armorInventory[3] = null;
        PocketComputerGlassesHost noGlasses = new PocketComputerGlassesHost(7);

        assertThrows(LuaException.class, noGlasses::bind);
        assertFalse(noGlasses.hasSeenPocketHolder(), "a failed bind with no glasses must not mark pocketSeen");
        assertFalse(noGlasses.isBound());
        assertFalse(noGlasses.isSessionActive());
        assertFalse(noGlasses.unbind());
        noGlasses.refresh();
        assertTrue(noGlasses.hasSeenPocketHolder());
        assertFalse(noGlasses.isSessionActive());
        assertNull(GlassesHostRegistry.get(601L));
    }

    @Test
    void ambiguousHolderBlocksBindAndUnbindWithoutChangingTheBinding() throws Exception {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        ItemStack worn = GlassesBindingServiceTest.glasses(701L);
        ComputerBinding.bind(worn, 7);
        alice.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        PocketComputerGlassesHostTest.putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertThrows(LuaException.class, host::bind);
        assertThrows(LuaException.class, host::unbind);

        assertEquals(7, ComputerBinding.getComputerId(worn));
        assertEquals(701L, TerminalId.get(worn));
        assertFalse(host.isBound());
        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(701L));

        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();
        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(701L));
        assertTrue(host.unbind());
        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(701L, TerminalId.get(worn));
        assertFalse(host.isSessionActive());
    }

    @Test
    void unbindClearsEveryHolderCopyAndPreservesOtherComputerBindings() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(801L);
        ItemStack hotbar = GlassesBindingServiceTest.glasses(802L);
        ItemStack other = GlassesBindingServiceTest.glasses(803L);
        ItemStack unbound = GlassesBindingServiceTest.glasses(804L);
        ComputerBinding.bind(worn, 7);
        ComputerBinding.bind(hotbar, 7);
        ComputerBinding.bind(other, 9);
        holder.inventory.armorInventory[3] = worn;
        holder.inventory.mainInventory[0] = hotbar;
        holder.inventory.mainInventory[8] = other;
        holder.inventory.mainInventory[35] = unbound;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 1);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertTrue(host.unbind());
        assertFalse(host.unbind());

        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(0, ComputerBinding.getComputerId(hotbar));
        assertEquals(9, ComputerBinding.getComputerId(other));
        assertEquals(0, ComputerBinding.getComputerId(unbound));
        assertEquals(801L, TerminalId.get(worn));
        assertEquals(802L, TerminalId.get(hotbar));
        assertEquals(803L, TerminalId.get(other));
        assertEquals(804L, TerminalId.get(unbound));
        assertFalse(host.isBound());
    }

    @Test
    void isBoundRequiresAnUnambiguousPocketHolder() {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        ItemStack worn = GlassesBindingServiceTest.glasses(811L);
        ComputerBinding.bind(worn, 7);
        alice.inventory.armorInventory[3] = worn;
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertFalse(host.isBound(), "glasses alone are not a pocket holder");
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        assertTrue(host.isBound());

        PocketComputerGlassesHostTest.putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        assertFalse(host.isBound(), "copied pocket holders make the binding unresolvable");

        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        assertTrue(host.isBound());
        alice.inventory.mainInventory[0] = null;
        assertFalse(host.isBound());
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        ComputerBinding.clear(worn);
        assertFalse(host.isBound());
    }

    @Test
    void carriedBindingPreservesSurfaceUntilWornThenClearingGlassesDropsAllState() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        holder.worldObj = mock(World.class);
        ItemStack carried = GlassesBindingServiceTest.glasses(901L);
        ComputerBinding.bind(carried, 7);
        holder.inventory.mainInventory[5] = carried;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(901L, host.getTerminalId());
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(901L));
        assertTrue(host.hasSeenPocketHolder());
        assertTrue(host.isBound());
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "persist", null)
            .getId();
        host.addMessage("notice", 0x112233, 0.5F);
        host.setHudBackground(0x445566, 0.75F);
        host.setHudVisible(true);

        host.refresh();

        assertNull(GlassesHostRegistry.get(901L));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());
        assertTrue(host.isHudVisible());

        holder.inventory.mainInventory[5] = null;
        holder.inventory.armorInventory[3] = carried;
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(holder, new GlassesResolutionReplyMessage(901L, 0, 427, 240)));
        host.refresh();

        assertSame(host, GlassesHostRegistry.get(901L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(host.acceptsUser(holder));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertNotNull(GlassesResolutionCache.get(holder, 901L));

        holder.inventory.armorInventory[3] = null;
        host.refresh();

        assertTrue(host.isSessionActive(), "temporarily absent glasses keep the pocket surface for reattach");
        assertEquals(901L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(901L));
        assertFalse(host.acceptsUser(holder));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());

        holder.inventory.armorInventory[3] = carried;
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(901L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(host.acceptsUser(holder));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
    }

    @Test
    void ambiguousPocketCopyEndsActiveSessionClearsStateAndReattachesFresh() throws Exception {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        alice.worldObj = mock(World.class);
        ItemStack worn = GlassesBindingServiceTest.glasses(1001L);
        alice.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.bind();
        host.getGlobalSurface()
            .addText(1, 1, "old", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(1001L, 0, 427, 240)));

        PocketComputerGlassesHostTest.putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(1001L));
        assertFalse(host.acceptsUser(alice));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertEquals(0, host.getHudBackground());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(alice, 1001L));
        assertTrue(host.hasSeenPocketHolder());

        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();

        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(1001L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "reattaching after a copy rejection must start from a fresh surface");
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
    }

    @Test
    void ownerLogoutEndsAndClearsSessionThenReturningOwnerReattachesFresh() throws Exception {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        alice.worldObj = mock(World.class);
        ItemStack worn = GlassesBindingServiceTest.glasses(1101L);
        ComputerBinding.bind(worn, 7);
        alice.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "old", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(1101L, 0, 427, 240)));

        GlassesWearers.setSource(Collections::emptyList);
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(1101L));
        assertFalse(host.acceptsUser(alice));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(alice, 1101L));

        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();

        assertTrue(host.isSessionActive());
        assertSame(host, GlassesHostRegistry.get(1101L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(host.acceptsUser(alice));
    }

    @Test
    void ownershipTransferDropsOldTerminalStateAndOldWearerAccess() throws Exception {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        alice.worldObj = mock(World.class);
        ItemStack aliceGlasses = GlassesBindingServiceTest.glasses(1201L);
        ComputerBinding.bind(aliceGlasses, 7);
        alice.inventory.armorInventory[3] = aliceGlasses;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.refresh();
        host.getGlobalSurface()
            .addText(1, 1, "alice", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(1201L, 0, 427, 240)));

        ItemStack bobGlasses = GlassesBindingServiceTest.glasses(1202L);
        ComputerBinding.bind(bobGlasses, 7);
        bob.inventory.armorInventory[3] = bobGlasses;
        PocketComputerGlassesHostTest.putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(bob));
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(1202L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(1202L));
        assertNull(GlassesHostRegistry.get(1201L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertSame(
            bob,
            host.getUsers()
                .get(0));
        assertTrue(host.acceptsUser(bob));
        assertFalse(host.acceptsUser(alice));
        assertNull(GlassesResolutionCache.get(alice, 1201L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
    }

    @Test
    void wornUnboundGlassesShadowValidCarriedGlasses() {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(1301L);
        ItemStack carried = GlassesBindingServiceTest.glasses(1302L);
        ComputerBinding.bind(carried, 7);
        holder.inventory.armorInventory[3] = worn;
        holder.inventory.mainInventory[2] = carried;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        host.refresh();

        assertTrue(host.hasSeenPocketHolder());
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(1302L));
        assertFalse(host.acceptsUser(holder));
    }

    @Test
    void deactivationTearsDownPocketSessionAndQueuedRefreshDoesNotReactivate() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        holder.worldObj = mock(World.class);
        ItemStack worn = GlassesBindingServiceTest.glasses(1401L);
        ComputerBinding.bind(worn, 7);
        holder.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.activate();
        assertNull(ComputerGlassesHosts.get(7));
        GlassesServerEvents.drainTasksForTest();
        assertSame(host, ComputerGlassesHosts.get(7));
        assertTrue(host.isSessionActive());
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);
        host.getGlobalSurface()
            .addText(1, 1, "teardown", null);
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(holder, new GlassesResolutionReplyMessage(1401L, 0, 427, 240)));

        host.deactivate();

        assertSame(host, ComputerGlassesHosts.get(7));
        assertSame(host, GlassesHostRegistry.get(1401L));
        assertEquals(1, host.computerCount());

        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(7));
        assertNull(GlassesHostRegistry.get(1401L));
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertFalse(host.hasComputers());
        assertEquals(0, host.computerCount());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertNull(GlassesResolutionCache.get(holder, 1401L));
        assertThrows(LuaException.class, host::bind);
        assertThrows(LuaException.class, host::unbind);

        host.refresh();
        host.requestRefresh();
        GlassesServerEvents.drainTasksForTest();

        assertNull(ComputerGlassesHosts.get(7));
        assertNull(GlassesHostRegistry.get(1401L));
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
    }

    @Test
    void workerRefreshesCoalesceWithoutTouchingTheHolderUntilDrain() throws Exception {
        EntityPlayerMP first = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack firstGlasses = GlassesBindingServiceTest.glasses(1501L);
        ComputerBinding.bind(firstGlasses, 7);
        first.inventory.armorInventory[3] = firstGlasses;
        PocketComputerGlassesHostTest.putPocket(first, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(first));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.refresh();
        assertEquals(1501L, host.getTerminalId());

        EntityPlayerMP moved = PocketComputerGlassesHostTest.holder("Alice");
        ItemStack movedGlasses = GlassesBindingServiceTest.glasses(1502L);
        ComputerBinding.bind(movedGlasses, 7);
        moved.inventory.armorInventory[3] = movedGlasses;
        PocketComputerGlassesHostTest.putPocket(moved, 7, 0);
        AtomicInteger sourceCalls = new AtomicInteger();
        AtomicBoolean workerTouchedSource = new AtomicBoolean();
        GlassesWearers.setSource(() -> {
            if ("ComputerCraft worker".equals(
                Thread.currentThread()
                    .getName())) {
                workerTouchedSource.set(true);
            }
            sourceCalls.incrementAndGet();
            return Collections.singletonList(moved);
        });

        Field serverField = MinecraftServer.class.getDeclaredField("mcServer");
        serverField.setAccessible(true);
        Object originalServer = serverField.get(null);
        serverField.set(null, mock(MinecraftServer.class));
        final Throwable[] failure = new Throwable[1];
        try {
            Thread worker = new Thread(new Runnable() {

                @Override
                public void run() {
                    try {
                        host.refresh();
                        host.refresh();
                    } catch (Throwable t) {
                        failure[0] = t;
                    }
                }
            }, "ComputerCraft worker");
            worker.start();
            worker.join(5000L);
        } finally {
            serverField.set(null, originalServer);
        }

        assertNull(failure[0]);
        assertFalse(workerTouchedSource.get());
        assertEquals(0, sourceCalls.get(), "worker refreshes must not resolve holders");
        assertEquals(1501L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(1501L));

        GlassesServerEvents.drainTasksForTest();

        assertEquals(1, sourceCalls.get(), "duplicate queued refreshes must collapse into one server refresh");
        assertEquals(1502L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(1502L));
        assertNull(GlassesHostRegistry.get(1501L));
    }

    @Test
    void pocketSeenIsOnlySetByARealHolderAndSurvivesHolderLogout() {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        ItemStack glasses = GlassesBindingServiceTest.glasses(1601L);
        ComputerBinding.bind(glasses, 7);
        bob.inventory.armorInventory[3] = glasses;
        GlassesWearers.setSource(() -> Collections.singletonList(bob));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        host.refresh();

        assertFalse(host.hasSeenPocketHolder(), "only glasses are present, not a pocket holder");
        assertFalse(host.isSessionActive());
        assertFalse(host.acceptsUser(bob));

        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        host.refresh();
        assertTrue(host.hasSeenPocketHolder());
        assertFalse(host.isSessionActive(), "the holder carries no glasses");

        GlassesWearers.setSource(() -> Collections.singletonList(bob));
        host.refresh();
        assertTrue(host.hasSeenPocketHolder());
        assertFalse(host.isSessionActive());
        assertFalse(host.acceptsUser(bob));
    }
}
