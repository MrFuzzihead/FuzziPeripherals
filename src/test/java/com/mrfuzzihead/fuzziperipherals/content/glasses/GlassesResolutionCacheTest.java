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

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

class GlassesResolutionCacheTest {

    @AfterEach
    void cleanup() {
        GlassesResolutionCache.clearAll();
    }

    @Test
    void acceptsOnlyTheWornTerminalAndCachesTheLatestResolution() {
        EntityPlayerMP player = playerWithTerminal(99L);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));

        assertEquals(
            GlassesResolutionCache.Result.WRONG_TERMINAL,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(100L, 0, 800, 600)));
        assertEquals(
            GlassesResolutionCache.Result.INVALID,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 0, 240)));
    }

    @Test
    void wrongAndExpiredSequencesAreStale() {
        EntityPlayerMP player = playerWithTerminal(99L);
        int sequence = GlassesResolutionCache.markRequestForTest(player, 99L);
        assertEquals(
            GlassesResolutionCache.Result.STALE,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, sequence + 1, 427, 240)));
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, sequence, 427, 240)));
        assertEquals(
            GlassesResolutionCache.Result.STALE,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, sequence, 800, 600)));
    }

    @Test
    void rateLimitRejectsBursts() {
        int old = Config.glassesMaxResolutionRepliesPerSecond;
        Config.glassesMaxResolutionRepliesPerSecond = 2;
        try {
            EntityPlayerMP player = playerWithTerminal(99L);
            assertEquals(
                GlassesResolutionCache.Result.ACCEPTED,
                GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240)));
            assertEquals(
                GlassesResolutionCache.Result.ACCEPTED,
                GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 428, 241)));
            assertEquals(
                GlassesResolutionCache.Result.RATE_LIMITED,
                GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 429, 242)));
        } finally {
            Config.glassesMaxResolutionRepliesPerSecond = old;
        }
    }

    @Test
    void clearRemovesOnlyTheMatchingPlayerTerminal() {
        EntityPlayerMP player = playerWithTerminal(99L);
        GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 427, 240));
        GlassesResolutionCache.clear(player, 100L);
        assertArrayEquals(new int[] { 427, 240 }, GlassesResolutionCache.get(player, 99L));
        GlassesResolutionCache.clear(player, 99L);
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
        return player;
    }
}
