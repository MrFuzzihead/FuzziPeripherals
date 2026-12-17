package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** Cache keying, clearing and input validation that {@code GlassesResolutionCacheTest} does not cover. */
class GlassesResolutionCacheIsolationTest {

    @AfterEach
    void cleanup() {
        GlassesResolutionCache.clearAll();
    }

    @Test
    void entriesAreSeparatedByPlayerEvenOnTheSameTerminal() {
        EntityPlayerMP alice = playerWithTerminal(99L);
        EntityPlayerMP bob = playerWithTerminal(99L);

        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(alice, 99L, 0, 427, 240));
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(bob, 99L, 0, 800, 600));

        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(alice, 99L));
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(bob, 99L));

        GlassesResolutionCache.clear(alice, 99L);

        assertNull(GlassesResolutionCache.get(alice, 99L), "clearing one player must not touch another");
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(bob, 99L));
    }

    @Test
    void entriesAreSeparatedByTerminalForTheSamePlayer() {
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, 0, 427, 240));

        player.inventory.armorInventory[3] = glasses(100L);
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 100L, 0, 800, 600));

        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(player, 100L));
    }

    @Test
    void clearTerminalRemovesEveryPlayerOnThatTerminalOnly() {
        EntityPlayerMP alice = playerWithTerminal(99L);
        EntityPlayerMP bob = playerWithTerminal(99L);
        EntityPlayerMP carol = playerWithTerminal(100L);
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(alice, 99L, 0, 427, 240));
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(bob, 99L, 0, 428, 241));
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(carol, 100L, 0, 800, 600));

        GlassesResolutionCache.clearTerminal(99L);

        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertNull(GlassesResolutionCache.get(bob, 99L));
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(carol, 100L));
    }

    @Test
    void clearAllRemovesEveryPlayerAndTerminal() {
        EntityPlayerMP alice = playerWithTerminal(99L);
        EntityPlayerMP bob = playerWithTerminal(100L);
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(alice, 99L, 0, 427, 240));
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(bob, 100L, 0, 800, 600));

        GlassesResolutionCache.clearAll();

        assertNull(GlassesResolutionCache.get(alice, 99L));
        assertNull(GlassesResolutionCache.get(bob, 100L));
    }

    @Test
    void getRejectsInvalidArgumentsAndUnknownTerminals() {
        EntityPlayerMP player = playerWithTerminal(99L);

        assertNull(GlassesResolutionCache.get(null, 99L));
        assertNull(GlassesResolutionCache.get(player, 0L));
        assertNull(GlassesResolutionCache.get(player, -1L));
        assertNull(GlassesResolutionCache.get(player, 1234L), "a terminal that never reported has no entry");
    }

    @Test
    void acceptRejectsNullInputsAndPlayersWithoutAWorld() {
        EntityPlayerMP player = playerWithTerminal(99L);
        EntityPlayerMP worldless = playerWithTerminal(99L);
        worldless.worldObj = null;

        assertEquals(GlassesResolutionCache.Result.INVALID, GlassesResolutionCache.accept(null, reply(99L, 0, 1, 1)));
        assertEquals(GlassesResolutionCache.Result.INVALID, GlassesResolutionCache.accept(player, null));
        assertEquals(
            GlassesResolutionCache.Result.INVALID,
            GlassesResolutionCache.accept(worldless, reply(99L, 0, 427, 240)));
        assertEquals(
            GlassesResolutionCache.Result.INVALID,
            GlassesResolutionCache.accept(player, reply(0L, 0, 427, 240)));

        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void requestRefusesHostsAndPlayersThatCannotBeCached() {
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(0, GlassesResolutionCache.request(null, player));
        assertEquals(0, GlassesResolutionCache.request(new StubHost(0L), player));
        assertEquals(0, GlassesResolutionCache.request(new StubHost(-5L), player));
        assertEquals(0, GlassesResolutionCache.request(new StubHost(99L), null));
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void markRequestAssignsIncreasingSequencesAndRejectsInvalidInput() {
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(0, GlassesResolutionCache.markRequestForTest(null, 99L));
        assertEquals(0, GlassesResolutionCache.markRequestForTest(player, 0L));
        assertEquals(1, GlassesResolutionCache.markRequestForTest(player, 99L));
        assertEquals(2, GlassesResolutionCache.markRequestForTest(player, 99L));
    }

    @Test
    void sequenceSurvivesConsumptionSoLaterRequestsKeepIncreasing() {
        EntityPlayerMP player = playerWithTerminal(99L);
        int first = GlassesResolutionCache.markRequestForTest(player, 99L);

        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, first, 427, 240));
        assertEquals(GlassesResolutionCache.Result.STALE, accept(player, 99L, first, 428, 241));

        int second = GlassesResolutionCache.markRequestForTest(player, 99L);
        assertEquals(first + 1, second, "a consumed request must not roll the sequence back");
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, second, 800, 600));
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void sequencedReplyWithoutAPendingRequestIsStaleAndNotCached() {
        EntityPlayerMP player = playerWithTerminal(99L);
        int sequence = GlassesResolutionCache.markRequestForTest(player, 99L);
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, sequence, 427, 240));

        assertEquals(
            GlassesResolutionCache.Result.STALE,
            accept(player, 99L, sequence + 1, 800, 600),
            "a reply must match the outstanding request");
        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));
    }

    private static GlassesResolutionCache.Result accept(EntityPlayerMP player, long terminalId, int sequence, int width,
        int height) {
        return GlassesResolutionCache
            .accept(player, new GlassesResolutionReplyMessage(terminalId, sequence, width, height));
    }

    private static GlassesResolutionReplyMessage reply(long terminalId, int sequence, int width, int height) {
        return new GlassesResolutionReplyMessage(terminalId, sequence, width, height);
    }

    private static ItemStack glasses(long terminalId) {
        ItemStack stack = new ItemStack(new ItemGlasses());
        TerminalId.set(stack, terminalId);
        return stack;
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        inventory.armorInventory[3] = glasses(terminalId);
        return player;
    }

    /** Minimal host for the request guards; never reaches the network. */
    private static final class StubHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;

        private StubHost(long terminalId) {
            this.terminalId = terminalId;
            this.surface = terminalId <= 0L ? null : new GlassesSurface(terminalId);
        }

        @Override
        public long getTerminalId() {
            return terminalId;
        }

        @Override
        public GlassesSurface getSurface() {
            return surface;
        }

        @Override
        public java.util.List<EntityPlayerMP> getUsers() {
            return java.util.Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
