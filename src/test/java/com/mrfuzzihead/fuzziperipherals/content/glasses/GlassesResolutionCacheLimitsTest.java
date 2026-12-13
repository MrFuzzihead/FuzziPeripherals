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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** Dimension, timeout and rate-window behavior of {@link GlassesResolutionCache}. */
class GlassesResolutionCacheLimitsTest {

    private int maxResolution;
    private int maxReplies;
    private int timeout;

    @BeforeEach
    void captureConfig() {
        maxResolution = Config.glassesMaxResolution;
        maxReplies = Config.glassesMaxResolutionRepliesPerSecond;
        timeout = Config.glassesResolutionTimeoutMillis;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxResolution = maxResolution;
        Config.glassesMaxResolutionRepliesPerSecond = maxReplies;
        Config.glassesResolutionTimeoutMillis = timeout;
        GlassesResolutionCache.clearAll();
    }

    @Test
    void dimensionsAboveTheConfiguredCapAreInvalid() {
        Config.glassesMaxResolution = 100;
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(
            GlassesResolutionCache.Result.INVALID,
            accept(player, 99L, 0, Config.glassesMaxResolution + 1, 100));
        assertEquals(
            GlassesResolutionCache.Result.INVALID,
            accept(player, 99L, 0, 100, Config.glassesMaxResolution + 1));
        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, 0, 100, 100));
        assertArrayEquals(new int[] { 100, 100 }, GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void nonPositiveDimensionsAreInvalid() {
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(GlassesResolutionCache.Result.INVALID, accept(player, 99L, 0, 0, 240));
        assertEquals(GlassesResolutionCache.Result.INVALID, accept(player, 99L, 0, -1, 240));
        assertEquals(GlassesResolutionCache.Result.INVALID, accept(player, 99L, 0, 427, 0));
        assertEquals(GlassesResolutionCache.Result.INVALID, accept(player, 99L, 0, 427, -1));
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void repliesArrivingAfterTheTimeoutAreStale() {
        // A negative timeout makes the elapsed-time comparison fail deterministically; a zero timeout would depend on
        // the system clock granularity.
        Config.glassesResolutionTimeoutMillis = -1;
        EntityPlayerMP player = playerWithTerminal(99L);
        int sequence = GlassesResolutionCache.markRequestForTest(player, 99L);

        assertEquals(GlassesResolutionCache.Result.STALE, accept(player, 99L, sequence, 427, 240));
        assertNull(GlassesResolutionCache.get(player, 99L));
    }

    @Test
    void rateWindowResetsAfterOneSecondWithoutStoringRejectedReplies() throws Exception {
        Config.glassesMaxResolutionRepliesPerSecond = 1;
        EntityPlayerMP player = playerWithTerminal(99L);

        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, 0, 427, 240));
        assertEquals(GlassesResolutionCache.Result.RATE_LIMITED, accept(player, 99L, 0, 800, 600));
        assertArrayEquals(
            new int[] { 427, 240 },
            GlassesResolutionCache.get(player, 99L),
            "a rate-limited reply must not replace the stored resolution");

        Thread.sleep(1100L);

        assertEquals(GlassesResolutionCache.Result.ACCEPTED, accept(player, 99L, 0, 800, 600));
        assertArrayEquals(new int[] { 800, 600 }, GlassesResolutionCache.get(player, 99L));
    }

    private static GlassesResolutionCache.Result accept(EntityPlayerMP player, long terminalId, int sequence, int width,
        int height) {
        return GlassesResolutionCache
            .accept(player, new GlassesResolutionReplyMessage(terminalId, sequence, width, height));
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
