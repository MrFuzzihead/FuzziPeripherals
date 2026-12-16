package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** W4b/W5b Pocket Computer reattach edge cases: cursor, multiple glasses, holder transfer and explicit bind cycles. */
class PocketComputerGlassesReattachCoverageTest {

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
    void cursorAbsenceWithMultipleGlassesPreservesSurfaceUntilWornAgain() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        holder.worldObj = mock(World.class);
        ItemStack active = GlassesBindingServiceTest.glasses(2001L);
        ItemStack sameTerminalCopy = GlassesBindingServiceTest.glasses(2001L);
        ItemStack unboundCarry = GlassesBindingServiceTest.glasses(2002L);
        ComputerBinding.bind(active, 7);
        ComputerBinding.bind(sameTerminalCopy, 7);
        holder.inventory.armorInventory[3] = active;
        holder.inventory.mainInventory[2] = sameTerminalCopy;
        holder.inventory.mainInventory[4] = unboundCarry;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertEquals(2001L, host.bind());
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "keep", null)
            .getId();
        host.addMessage("notice", 0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(holder, new GlassesResolutionReplyMessage(2001L, 0, 427, 240)));

        holder.inventory.armorInventory[3] = null;
        holder.inventory.setItemStack(active);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(2001L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(2001L));
        assertTrue(
            host.getUsers()
                .isEmpty());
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
        assertTrue(host.isHudVisible());
        assertTrue(GlassesResolutionCache.get(holder, 2001L) != null);

        holder.inventory.setItemStack(null);
        holder.inventory.armorInventory[3] = active;
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(2001L));
        assertTrue(host.acceptsUser(holder));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));

        holder.inventory.mainInventory[2] = null;
        holder.inventory.armorInventory[3] = null;
        holder.inventory.setItemStack(active);
        host.refresh();

        assertTrue(
            host.isSessionActive(),
            "only an unbound carried pair remains while the active pair is on the cursor");
        assertEquals(2001L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(2001L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .contains(surfaceId));

        holder.inventory.setItemStack(null);
        holder.inventory.armorInventory[3] = active;
        host.refresh();
        assertSame(host, GlassesHostRegistry.get(2001L));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
    }

    @Test
    void holderTransferWithoutGlassesClearsOldSessionAndReturningHolderStartsFresh() throws Exception {
        EntityPlayerMP alice = PocketComputerGlassesHostTest.holder("Alice");
        EntityPlayerMP bob = PocketComputerGlassesHostTest.holder("Bob");
        alice.worldObj = mock(World.class);
        bob.worldObj = mock(World.class);
        ItemStack worn = GlassesBindingServiceTest.glasses(2101L);
        ComputerBinding.bind(worn, 7);
        alice.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        host.bind();
        int oldSurfaceId = host.getGlobalSurface()
            .addText(1, 1, "old", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(alice, new GlassesResolutionReplyMessage(2101L, 0, 427, 240)));

        alice.inventory.mainInventory[0] = null;
        PocketComputerGlassesHostTest.putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(2101L));
        assertFalse(host.acceptsUser(alice));
        assertFalse(host.acceptsUser(bob));
        assertTrue(host.hasSeenPocketHolder());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());
        assertFalse(host.isHudVisible());
        assertEquals(0, host.getHudBackground());
        assertNull(GlassesResolutionCache.get(alice, 2101L));
        assertEquals(7, ComputerBinding.getComputerId(worn));
        assertEquals(2101L, TerminalId.get(worn));

        bob.inventory.mainInventory[0] = null;
        PocketComputerGlassesHostTest.putPocket(alice, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(2101L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(2101L));
        assertTrue(host.acceptsUser(alice));
        assertFalse(
            host.getGlobalSurface()
                .getAllIds()
                .contains(oldSurfaceId));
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
    void explicitBindUnbindRebindPreservesTerminalAndFreshOrKeptSurface() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        holder.worldObj = mock(World.class);
        ItemStack worn = GlassesBindingServiceTest.glasses(2201L);
        holder.inventory.armorInventory[3] = worn;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertEquals(2201L, host.bind());
        int surfaceId = host.getGlobalSurface()
            .addText(1, 1, "kept", null)
            .getId();
        host.addMessage("notice", 0xFFFFFF, 1.0F);
        assertEquals(2201L, host.bind());
        assertSame(host, GlassesHostRegistry.get(2201L));
        assertEquals(
            surfaceId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
        assertEquals(
            1,
            host.getMessages()
                .size());

        assertTrue(host.unbind());
        assertFalse(host.isBound());
        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(2201L, TerminalId.get(worn));
        assertNull(GlassesHostRegistry.get(2201L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            host.getMessages()
                .isEmpty());

        assertEquals(2201L, host.bind());
        assertTrue(host.isBound());
        assertTrue(host.isSessionActive());
        assertEquals(2201L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(2201L));
        assertTrue(host.acceptsUser(holder));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "rebinding after unbind starts from a fresh surface");
        int reboundId = host.getGlobalSurface()
            .addText(2, 2, "rebound", null)
            .getId();
        assertEquals(2201L, host.bind());
        assertSame(host, GlassesHostRegistry.get(2201L));
        assertEquals(
            reboundId,
            host.getGlobalSurface()
                .getAllIds()
                .get(0));
    }

    @Test
    void carriedGlassesForAnotherTerminalReplaceAnAbsentActiveSession() throws Exception {
        EntityPlayerMP holder = PocketComputerGlassesHostTest.holder("Alice");
        holder.worldObj = mock(World.class);
        ItemStack active = GlassesBindingServiceTest.glasses(2301L);
        ItemStack carried = GlassesBindingServiceTest.glasses(2302L);
        ComputerBinding.bind(active, 7);
        ComputerBinding.bind(carried, 7);
        holder.inventory.armorInventory[3] = active;
        holder.inventory.mainInventory[2] = carried;
        PocketComputerGlassesHostTest.putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));
        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);

        assertEquals(2301L, host.bind());
        int oldSurfaceId = host.getGlobalSurface()
            .addText(1, 1, "old", null)
            .getId();
        holder.inventory.armorInventory[3] = null;
        holder.inventory.setItemStack(active);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(2302L, host.getTerminalId());
        assertNull(GlassesHostRegistry.get(2302L));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertFalse(
            host.getGlobalSurface()
                .getAllIds()
                .contains(oldSurfaceId));

        holder.inventory.setItemStack(null);
        holder.inventory.armorInventory[3] = active;
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(2301L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(2301L));
        assertTrue(host.acceptsUser(holder));
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty(),
            "switching back to the worn terminal starts a fresh surface");
    }
}
