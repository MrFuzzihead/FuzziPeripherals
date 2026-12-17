package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** Netty-to-server resolution queue behavior of {@link GlassesResolutionEvents}. */
class GlassesResolutionEventsDrainTest {

    private int maxResolution;
    private int maxReplies;
    private int timeout;

    @BeforeEach
    void reset() {
        maxResolution = Config.glassesMaxResolution;
        maxReplies = Config.glassesMaxResolutionRepliesPerSecond;
        timeout = Config.glassesResolutionTimeoutMillis;
        GlassesResolutionEvents.resetForTest();
    }

    @AfterEach
    void cleanup() {
        GlassesResolutionEvents.resetForTest();
        GlassesHostRegistry.clear();
        Config.glassesMaxResolution = maxResolution;
        Config.glassesMaxResolutionRepliesPerSecond = maxReplies;
        Config.glassesResolutionTimeoutMillis = timeout;
    }

    @Test
    void acceptedReplyIsQueuedToTheMatchingHostWithTheFullArgumentList() {
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");
        String uuid = player.getUniqueID()
            .toString();

        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));

        assertEquals(1, GlassesResolutionEvents.drainForTest());
        assertEquals(1, host.events.size());
        assertEquals("glasses_resolution", host.events.get(0));
        assertArrayEquals(new Object[] { TerminalId.format(99L), "Alice", uuid, 427, 240, 0 }, host.arguments.get(0));
        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void replyForAnUnknownHostIsIgnoredWithoutCaching() {
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");

        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));

        assertEquals(0, GlassesResolutionEvents.drainForTest());
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void replyRejectedByTheHostIsNotAcceptedOrReported() {
        RecordingHost host = new RecordingHost(99L);
        host.acceptsUser = false;
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");

        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));

        assertEquals(0, GlassesResolutionEvents.drainForTest());
        assertTrue(host.events.isEmpty());
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void replyForATerminalThePlayerIsNotWearingIsDropped() {
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(98L, "Alice");

        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));

        assertEquals(0, GlassesResolutionEvents.drainForTest());
        assertTrue(host.events.isEmpty());
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void replayedSequenceIsDroppedAfterTheFirstAcceptedReply() {
        int sequence = 1;
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");
        GlassesResolutionCache.markRequestForTest(player, 99L);

        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, sequence, 427, 240));
        GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, sequence, 800, 600));

        assertEquals(1, GlassesResolutionEvents.drainForTest());
        assertEquals(1, host.events.size());
        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void pendingQueueIsBoundedToTheBuiltInCap() {
        Config.glassesMaxResolutionRepliesPerSecond = 1000;
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");
        for (int i = 0; i < 70; i++) {
            GlassesResolutionEvents.enqueue(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));
        }

        assertEquals(64, GlassesResolutionEvents.drainForTest(), "the queue must keep at most 64 pending replies");
        assertEquals(64, host.events.size());
    }

    @Test
    void nullPlayersAndMessagesAreIgnored() {
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L, "Alice");

        GlassesResolutionEvents.enqueue(null, new GlassesResolutionReplyMessage(99L, 0, 427, 240));
        GlassesResolutionEvents.enqueue(player, null);

        assertEquals(0, GlassesResolutionEvents.drainForTest());
        assertTrue(host.events.isEmpty());
    }

    @Test
    void drainingAnEmptyQueueReturnsZero() {
        assertEquals(0, GlassesResolutionEvents.drainForTest());
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId, String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
        return player;
    }

    private static final class RecordingHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> arguments = new ArrayList<>();
        private boolean acceptsUser = true;

        private RecordingHost(long terminalId) {
            this.terminalId = terminalId;
            this.surface = new GlassesSurface(terminalId);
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
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public boolean acceptsUser(EntityPlayerMP player) {
            return acceptsUser;
        }

        @Override
        public void queueInput(String event, Object[] args) {
            events.add(event);
            arguments.add(args);
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
