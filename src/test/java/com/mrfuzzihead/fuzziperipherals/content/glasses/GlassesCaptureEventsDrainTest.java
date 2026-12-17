package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.BoxObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

class GlassesCaptureEventsDrainTest {

    @AfterEach
    void cleanup() {
        GlassesCaptureEvents.resetForTest();
        GlassesHostRegistry.clear();
    }

    @Test
    void drainsAtMostTheConfiguredEventsPerTick() {
        int oldLimit = Config.glassesInputEventsPerTick;
        Config.glassesInputEventsPerTick = 2;
        try {
            RecordingHost host = new RecordingHost(99L);
            GlassesHostRegistry.register(host);
            EntityPlayerMP player = playerWithTerminal(99L);
            GlassesCaptureEvents.resetForTest();
            for (int i = 0; i < 3; i++) {
                GlassesCaptureEvents.enqueue(
                    player,
                    new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30 + i, 97, 0, 0, 0, 0));
            }

            GlassesCaptureEvents.drainForTest();
            assertEquals(2, host.events.size());
            assertEquals("glasses_key_down", host.events.get(0));

            GlassesCaptureEvents.drainForTest();
            assertEquals(3, host.events.size());
        } finally {
            Config.glassesInputEventsPerTick = oldLimit;
        }
    }

    @Test
    void unauthorizedAndUnknownHostEventsAreDropped() {
        RecordingHost host = new RecordingHost(99L);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(98L);
        GlassesCaptureEvents.resetForTest();
        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(98L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        assertEquals(0, host.events.size());
    }

    @Test
    void privateSurfaceWinsTheHitBecauseItIsPaintedLast() throws Exception {
        PrivateAwareHost host = new PrivateAwareHost(99L);
        java.util.UUID owner = java.util.UUID.randomUUID();
        BoxObject globalBox = host.getGlobalSurface()
            .addBox(0, 0, 100, 100, 0xFF0000);
        BoxObject privateBox = host.getPrivateSurface0(owner)
            .addBox(0, 0, 100, 100, 0x00FF00);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        when(player.getUniqueID()).thenReturn(owner);
        GlassesCaptureEvents.resetForTest();
        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(99L, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, 50, 50, 0, 0));

        GlassesCaptureEvents.drainForTest();

        assertEquals(1, host.events.size());
        assertEquals("glasses_component_mouse_down", host.events.get(0));
        assertEquals(privateBox.getId(), host.lastArgs[3]);
        assertEquals("private", host.lastArgs[4]);
    }

    @Test
    void hostRejectedUserInputIsNotDispatched() {
        RecordingHost host = new RecordingHost(99L);
        host.acceptsUser = false;
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        GlassesCaptureEvents.resetForTest();
        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));

        GlassesCaptureEvents.drainForTest();

        assertEquals(0, host.events.size());
    }

    @Test
    void pendingQueueIsBoundedAndNullEntriesAreIgnored() {
        int oldLimit = Config.glassesInputEventsPerTick;
        Config.glassesInputEventsPerTick = 1000;
        try {
            RecordingHost host = new RecordingHost(99L);
            GlassesHostRegistry.register(host);
            EntityPlayerMP player = playerWithTerminal(99L);
            GlassesCaptureEvents.resetForTest();
            GlassesCaptureEvents
                .enqueue(null, new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
            GlassesCaptureEvents.enqueue(player, null);
            for (int i = 0; i < 300; i++) {
                GlassesCaptureEvents.enqueue(
                    player,
                    new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 30, 97, 0, 0, 0, 0));
            }

            GlassesCaptureEvents.drainForTest();

            assertEquals(256, host.events.size(), "the capture queue must keep at most 256 pending events");
        } finally {
            Config.glassesInputEventsPerTick = oldLimit;
        }
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getCommandSenderName()).thenReturn("TestPlayer");
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
        return player;
    }

    private static final class PrivateAwareHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private GlassesSurface privateSurface;
        private final List<String> events = new ArrayList<>();
        private Object[] lastArgs = new Object[0];

        private PrivateAwareHost(long terminalId) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
        }

        private GlassesSurface getPrivateSurface0(java.util.UUID owner) {
            if (privateSurface == null) {
                privateSurface = new GlassesSurface(terminalId, GlassesSurfaceType.PRIVATE, owner);
            }
            return privateSurface;
        }

        @Override
        public long getTerminalId() {
            return terminalId;
        }

        @Override
        public GlassesSurface getSurface() {
            return global;
        }

        @Override
        public GlassesSurface getGlobalSurface() {
            return global;
        }

        @Override
        public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
            return privateSurface;
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public void queueInput(String event, Object[] args) {
            events.add(event);
            lastArgs = args;
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }

    private static final class RecordingHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;
        private final List<String> events = new ArrayList<>();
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
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
