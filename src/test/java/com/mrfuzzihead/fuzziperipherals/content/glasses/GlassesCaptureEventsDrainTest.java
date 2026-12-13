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
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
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

    private static final class RecordingHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface surface;
        private final List<String> events = new ArrayList<>();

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
