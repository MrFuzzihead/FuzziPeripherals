package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;

/** waitForResolution queues its network/cache work for the server tick instead of touching it on the worker. */
class GlassesHostAdapterWaitForResolutionTest {

    @AfterEach
    void cleanup() {
        GlassesServerEvents.reset();
        GlassesResolutionCache.clearAll();
        GlassesWearers.reset();
    }

    @Test
    void requestIsQueuedUntilTheServerTick() throws Exception {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new net.minecraft.entity.player.InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Alice");
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, 99L);
        player.inventory.armorInventory[3] = glasses;

        FakeHost host = new FakeHost(99L, Collections.singletonList(player));
        MethodResult result = new GlassesHostAdapter().waitForResolution(host, "Alice");
        assertTrue(!result.isImmediate(), "no cached resolution suspends on the glasses_resolution event");

        // The sequence is not marked pending until the queued server task runs.
        assertEquals(
            GlassesResolutionCache.Result.STALE,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 1, 427, 240)));
        GlassesResolutionCache.clearAll();

        GlassesServerEvents.drainTasksForTest();

        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 1, 427, 240)));
    }

    @Test
    void cachedResolutionReturnsImmediately() throws Exception {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new net.minecraft.entity.player.InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn("Alice");
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, 99L);
        player.inventory.armorInventory[3] = glasses;
        GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));
        FakeHost host = new FakeHost(99L, Collections.singletonList(player));

        MethodResult result = new GlassesHostAdapter().waitForResolution(host, "Alice");

        assertTrue(result.isImmediate());
        java.util.Map<?, ?> table = (java.util.Map<?, ?>) result.getResults()[0];
        assertEquals(427, ((Number) table.get("width")).intValue());
        assertEquals(240, ((Number) table.get("height")).intValue());
    }

    @Test
    void unlinkedPlayerIsRejected() throws Exception {
        FakeHost host = new FakeHost(99L, Collections.<EntityPlayerMP>emptyList());
        try {
            new GlassesHostAdapter().waitForResolution(host, "Bob");
        } catch (LuaException expected) {
            assertEquals("Player is not linked to this terminal: Bob", expected.getMessage());
            return;
        }
        throw new AssertionError("expected LuaException");
    }

    private static final class FakeHost implements DisplayHost {

        private final long terminalId;
        private final List<EntityPlayerMP> users;
        private final GlassesSurface surface;

        private FakeHost(long terminalId, List<EntityPlayerMP> users) {
            this.terminalId = terminalId;
            this.users = users;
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
            return users;
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
