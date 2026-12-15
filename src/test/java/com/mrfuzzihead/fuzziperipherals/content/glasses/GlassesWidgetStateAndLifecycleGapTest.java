package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

/** W3b state/null safety, focus value edges and host lifecycle cleanup of focus, active and capture state. */
class GlassesWidgetStateAndLifecycleGapTest {

    private boolean oldEnabled;

    @BeforeEach
    void enable() {
        oldEnabled = Config.glassesWidgetsEnabled;
        Config.glassesWidgetsEnabled = true;
        GlassesCaptureEvents.resetForTest();
    }

    @AfterEach
    void cleanup() {
        Config.glassesWidgetsEnabled = oldEnabled;
        GlassesCaptureEvents.resetForTest();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void widgetStateIsNullSafeAndClearsTerminalFocusActiveAndCaptureScopes() {
        GlassesWidgetState state = new GlassesWidgetState();
        EntityPlayerMP noUuid = mock(EntityPlayerMP.class);
        assertNull(state.getFocus(noUuid));
        assertNull(state.getActive(noUuid));
        assertFalse(state.isCaptureActive(noUuid));
        state.setFocus(noUuid, new GlassesWidgetFocus(1L, GlassesSurfaceType.GLOBAL, 1));
        state.setActive(noUuid, new GlassesWidgetFocus(1L, GlassesSurfaceType.GLOBAL, 1));
        state.setCaptureActive(noUuid, true);
        state.clearFocus(noUuid);
        state.clearActive(noUuid);
        state.clearPlayer(noUuid);
        assertNull(state.getFocus(null));
        assertFalse(state.isCaptureActive(null));
        state.setFocus(null, new GlassesWidgetFocus(1L, GlassesSurfaceType.GLOBAL, 1));
        state.setActive(null, new GlassesWidgetFocus(1L, GlassesSurfaceType.GLOBAL, 1));
        state.setCaptureActive(null, true);
        state.clearFocus(null);
        state.clearActive(null);
        state.clearPlayer(null);
        state.clearFocus(mock(EntityPlayerMP.class));
        state.clearActive(mock(EntityPlayerMP.class));

        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        GlassesWidgetFocus aliceSeven = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 1);
        GlassesWidgetFocus aliceEight = new GlassesWidgetFocus(8L, GlassesSurfaceType.PRIVATE, 2);
        GlassesWidgetFocus bobEight = new GlassesWidgetFocus(8L, GlassesSurfaceType.GLOBAL, 3);
        state.setFocus(alice, aliceSeven);
        state.setActive(alice, aliceSeven);
        state.setCaptureActive(alice, true);
        state.setFocus(bob, bobEight);
        state.clearTerminal(8L);
        assertNull(state.getFocus(bob));
        assertEquals(aliceSeven, state.getFocus(alice));
        assertTrue(state.isCaptureActive(alice));

        state.setFocus(bob, new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 4));
        state.setActive(bob, new GlassesWidgetFocus(9L, GlassesSurfaceType.PRIVATE, 5));
        state.clearTerminal(7L);
        assertNull(state.getFocus(alice));
        assertNull(state.getActive(alice));
        assertTrue(state.isCaptureActive(alice), "capture survives terminal widget cleanup");
        assertNull(state.getFocus(bob));
        assertEquals(
            9L,
            state.getActive(bob)
                .getTerminalId());
        assertEquals(
            5,
            state.getActive(bob)
                .getWidgetId());

        state.setFocus(alice, new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 2));
        state.setActive(alice, aliceEight);
        state.clearWidget(null, 2);
        assertNull(state.getFocus(alice), "null surface type clears global widgets only");
        assertEquals(aliceEight, state.getActive(alice), "private widget is not cleared by null surface");
        state.clearWidget(GlassesSurfaceType.PRIVATE, 2);
        assertNull(state.getActive(alice));
        assertTrue(state.isCaptureActive(alice));

        state.setFocus(alice, aliceSeven);
        state.setFocus(alice, null);
        assertNull(state.getFocus(alice));
        state.setActive(alice, aliceSeven);
        state.setActive(alice, null);
        assertNull(state.getActive(alice));
        state.setCaptureActive(alice, false);
        assertFalse(state.isCaptureActive(alice));
    }

    @Test
    void focusValueCoversToStringMatchesAndEqualityEdges() {
        GlassesWidgetFocus focus = new GlassesWidgetFocus(9L, null, 4);
        assertEquals(GlassesSurfaceType.GLOBAL, focus.getSurfaceType());
        assertTrue(focus.matches(9L, null, 4));
        assertTrue(focus.matches(9L, GlassesSurfaceType.GLOBAL, 4));
        assertFalse(focus.matches(10L, GlassesSurfaceType.GLOBAL, 4));
        assertFalse(focus.matches(9L, GlassesSurfaceType.PRIVATE, 4));
        assertFalse(focus.matches(9L, GlassesSurfaceType.GLOBAL, 5));
        assertEquals("GlassesWidgetFocus{terminal=9,surface=GLOBAL,widget=4}", focus.toString());
        assertTrue(focus.equals(focus));
        assertFalse(focus.equals(null));
        assertFalse(focus.equals("other"));
        assertNotEquals(focus, new GlassesWidgetFocus(9L, GlassesSurfaceType.GLOBAL, 5));
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetFocus(-1L, null, 1));
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetFocus(1L, null, -1));
    }

    @Test
    void debugTileInvalidateAndChunkUnloadClearFocusActiveAndCapture() throws Exception {
        EntityPlayerMP player = playerWithTerminal(0L);
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        long terminal = tile.getOrCreateTerminalId();
        retiePlayer(player, terminal);
        ButtonObject button = tile.getGlobalSurface()
            .addButtonWithId(1, 0, 0, 20, 20, "OK", null);
        GlassesWidgetFocus focus = new GlassesWidgetFocus(terminal, GlassesSurfaceType.GLOBAL, button.getId());
        tile.setWidgetFocus(player, focus);
        tile.setActiveWidget(player, focus);
        GlassesWidgetEvents.setCaptureActive(tile, player, terminal, true);
        assertEquals(focus, tile.getWidgetFocus(player));
        assertEquals(focus, tile.getActiveWidget(player));
        assertTrue(tile.isWidgetCaptureActive(player));

        tile.invalidate();
        assertNull(tile.getWidgetFocus(player));
        assertNull(tile.getActiveWidget(player));
        assertFalse(tile.isWidgetCaptureActive(player));
        assertNull(GlassesHostRegistry.get(terminal));

        tile.validate();
        tile.getGlobalSurface()
            .addButtonWithId(2, 0, 0, 20, 20, "OK", null);
        enqueueClickAndDrain(player, terminal, 5, 5);
        assertNull(tile.getActiveWidget(player), "invalidate cleared the static capture authorization");

        tile.setWidgetFocus(player, new GlassesWidgetFocus(terminal, GlassesSurfaceType.GLOBAL, 2));
        tile.setActiveWidget(player, new GlassesWidgetFocus(terminal, GlassesSurfaceType.GLOBAL, 2));
        GlassesWidgetEvents.setCaptureActive(tile, player, terminal, true);
        tile.onChunkUnload();
        assertNull(tile.getWidgetFocus(player));
        assertNull(tile.getActiveWidget(player));
        assertFalse(tile.isWidgetCaptureActive(player));
        enqueueClickAndDrain(player, terminal, 5, 5);
        assertNull(tile.getActiveWidget(player), "chunk unload cleared the static capture authorization");
    }

    @Test
    void computerEndSessionAndClearPlayerStateDropWidgetFocusActiveAndCapture() throws Exception {
        EntityPlayerMP player = playerWithTerminal(99L);
        ComputerGlassesHost host = new ComputerGlassesHost(7);
        host.startSession(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButtonWithId(1, 0, 0, 20, 20, "OK", null);
        GlassesWidgetFocus focus = new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, button.getId());
        host.setWidgetFocus(player, focus);
        host.setActiveWidget(player, focus);
        GlassesWidgetEvents.setCaptureActive(host, player, 99L, true);
        assertTrue(host.isWidgetCaptureActive(player));

        GlassesWidgetEvents.clearPlayerState(host, player, 99L);
        assertNull(host.getWidgetFocus(player));
        assertNull(host.getActiveWidget(player));
        assertFalse(host.isWidgetCaptureActive(player));

        host.setWidgetFocus(player, focus);
        host.setActiveWidget(player, focus);
        GlassesWidgetEvents.setCaptureActive(host, player, 99L, true);
        host.endSession();
        assertEquals(0L, host.getTerminalId());
        assertNull(host.getWidgetFocus(player));
        assertNull(host.getActiveWidget(player));
        assertFalse(host.isWidgetCaptureActive(player));

        host.startSession(99L);
        host.getGlobalSurface()
            .addButtonWithId(2, 0, 0, 20, 20, "OK", null);
        enqueueClickAndDrain(player, 99L, 5, 5);
        assertNull(host.getActiveWidget(player), "endSession cleared static capture authorization");
    }

    private static void enqueueClickAndDrain(EntityPlayerMP player, long terminalId, int x, int y) {
        GlassesWidgetEvents.enqueue(
            player,
            new GlassesWidgetInputMessage(
                terminalId,
                GlassesWidgetInputMessage.CLICK,
                GlassesSurfaceType.GLOBAL,
                0,
                x,
                y,
                1,
                ""));
        GlassesCaptureEvents.drainForTest();
    }

    private static void retiePlayer(EntityPlayerMP player, long terminalId) {
        InventoryPlayer inventory = (InventoryPlayer) player.inventory;
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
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
}
