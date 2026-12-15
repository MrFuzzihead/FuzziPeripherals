package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

/** W3b widget focus/active/capture state and cleanup across host state, tiles and computer hosts. */
class GlassesWidgetHostStateTest {

    private boolean oldEnabled;
    private boolean oldHostEnabled;

    @BeforeEach
    void enableWidgets() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldHostEnabled = Config.glassesDebugHostEnabled;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesDebugHostEnabled = oldHostEnabled;
        GlassesHostRegistry.clear();
    }

    @Test
    void focusIsAnImmutableValidatedValue() {
        GlassesWidgetFocus focus = new GlassesWidgetFocus(9L, GlassesSurfaceType.PRIVATE, 4);
        GlassesWidgetFocus same = new GlassesWidgetFocus(9L, GlassesSurfaceType.PRIVATE, 4);
        GlassesWidgetFocus other = new GlassesWidgetFocus(9L, GlassesSurfaceType.GLOBAL, 4);

        assertEquals(focus, same);
        assertEquals(focus.hashCode(), same.hashCode());
        assertNotEquals(focus, other);
        assertEquals(9L, focus.getTerminalId());
        assertEquals(GlassesSurfaceType.PRIVATE, focus.getSurfaceType());
        assertEquals(4, focus.getWidgetId());
        assertTrue(focus.matches(9L, GlassesSurfaceType.PRIVATE, 4));
        assertFalse(focus.matches(9L, GlassesSurfaceType.GLOBAL, 4));
        assertEquals(GlassesSurfaceType.GLOBAL, new GlassesWidgetFocus(9L, null, 1).getSurfaceType());

        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetFocus(0L, GlassesSurfaceType.GLOBAL, 1));
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetFocus(1L, GlassesSurfaceType.GLOBAL, 0));
    }

    @Test
    void widgetStateIsolatesPlayersAndClearsScopes() {
        GlassesWidgetState state = new GlassesWidgetState();
        EntityPlayerMP alice = player("Alice");
        EntityPlayerMP bob = player("Bob");
        GlassesWidgetFocus aliceFocus = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 1);
        GlassesWidgetFocus bobFocus = new GlassesWidgetFocus(7L, GlassesSurfaceType.PRIVATE, 2);

        state.setFocus(alice, aliceFocus);
        state.setFocus(bob, bobFocus);
        state.setActive(alice, aliceFocus);
        state.setCaptureActive(alice, true);

        assertEquals(aliceFocus, state.getFocus(alice));
        assertEquals(bobFocus, state.getFocus(bob));
        assertEquals(aliceFocus, state.getActive(alice));
        assertTrue(state.isCaptureActive(alice));
        assertFalse(state.isCaptureActive(bob));

        state.clearWidget(GlassesSurfaceType.GLOBAL, 1);
        assertNull(state.getFocus(alice));
        assertNull(state.getActive(alice));
        assertTrue(state.isCaptureActive(alice), "removing a widget keeps capture active");
        assertEquals(bobFocus, state.getFocus(bob));

        state.clearPlayer(alice);
        assertFalse(state.isCaptureActive(alice));
        assertEquals(bobFocus, state.getFocus(bob));

        state.clearTerminal(7L);
        assertNull(state.getFocus(bob));
        state.clearAll();
        assertNull(state.getFocus(bob));
    }

    @Test
    void hostStateDelegatesAndClearsWidgetTransientStateWithSurfaces() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = player("Alice");
        GlassesWidgetFocus focus = new GlassesWidgetFocus(12L, GlassesSurfaceType.GLOBAL, 1);
        GlobeFixture fixture = new GlobeFixture(state, player);

        state.setWidgetFocus(player, focus);
        state.setActiveWidget(player, focus);
        state.setWidgetCaptureActive(player, true);
        assertEquals(focus, state.getWidgetFocus(player));
        assertEquals(focus, state.getActiveWidget(player));
        assertTrue(state.isWidgetCaptureActive(player));

        assertTrue(fixture.global.remove(fixture.button.getId()));
        assertNull(state.getWidgetFocus(player), "removing the focused widget clears focus");
        assertNull(state.getActiveWidget(player), "removing the active widget clears active");
        assertTrue(state.isWidgetCaptureActive(player));

        ButtonObject second = state.getGlobalSurface()
            .addButton(0, 0, 10, 10, "second", null);
        GlassesWidgetFocus secondFocus = new GlassesWidgetFocus(12L, GlassesSurfaceType.GLOBAL, second.getId());
        state.setWidgetFocus(player, secondFocus);
        state.setActiveWidget(player, secondFocus);
        state.resetPassiveHud();
        assertNull(state.getWidgetFocus(player));
        assertNull(state.getActiveWidget(player));
        assertFalse(state.isWidgetCaptureActive(player));
        assertNotNull(
            state.getGlobalSurface()
                .getById(second.getId()));

        state.setWidgetFocus(player, secondFocus);
        state.setActiveWidget(player, secondFocus);
        state.setWidgetCaptureActive(player, true);
        state.setTerminalId(13L);
        assertNull(state.getWidgetFocus(player));
        assertNull(state.getActiveWidget(player));
        assertFalse(state.isWidgetCaptureActive(player));

        ButtonObject third = state.getGlobalSurface()
            .addButton(0, 0, 10, 10, "third", null);
        GlassesWidgetFocus thirdFocus = new GlassesWidgetFocus(13L, GlassesSurfaceType.GLOBAL, third.getId());
        state.setWidgetFocus(player, thirdFocus);
        state.clearState();
        assertNull(state.getWidgetFocus(player));
    }

    @Test
    void privateSurfaceWidgetRemovalClearsPrivateFocus() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = player("Alice");
        GlassesSurface privateSurface = state.getPrivateSurface(player);
        ButtonObject button = privateSurface.addButton(0, 0, 10, 10, "private", null);
        GlassesWidgetFocus focus = new GlassesWidgetFocus(12L, GlassesSurfaceType.PRIVATE, button.getId());
        state.setWidgetFocus(player, focus);
        state.setActiveWidget(player, focus);

        assertTrue(privateSurface.remove(button.getId()));

        assertNull(state.getWidgetFocus(player));
        assertNull(state.getActiveWidget(player));
    }

    @Test
    void debugTileAndComputerHostDelegateWidgetState() throws Exception {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        EntityPlayerMP player = player("Alice");
        long terminal = tile.getOrCreateTerminalId();
        ButtonObject button = tile.getGlobalSurface()
            .addButton(0, 0, 10, 10, "tile", null);
        GlassesWidgetFocus focus = new GlassesWidgetFocus(terminal, GlassesSurfaceType.GLOBAL, button.getId());

        tile.setWidgetFocus(player, focus);
        tile.setActiveWidget(player, focus);
        tile.setWidgetCaptureActive(player, true);
        assertEquals(focus, tile.getWidgetFocus(player));
        assertEquals(focus, tile.getActiveWidget(player));
        assertTrue(tile.isWidgetCaptureActive(player));

        tile.getGlobalSurface()
            .remove(button.getId());
        assertNull(tile.getWidgetFocus(player));
        assertNull(tile.getActiveWidget(player));
        tile.setWidgetFocus(player, focus);
        tile.setWidgetCaptureActive(player, true);
        tile.onUserDetached(player);
        assertNull(tile.getWidgetFocus(player));
        assertFalse(tile.isWidgetCaptureActive(player));

        ComputerGlassesHost computer = new ComputerGlassesHost(3);
        GlassesWidgetFocus computerFocus = new GlassesWidgetFocus(9L, GlassesSurfaceType.GLOBAL, 2);
        computer.setWidgetFocus(player, computerFocus);
        computer.setActiveWidget(player, computerFocus);
        computer.setWidgetCaptureActive(player, true);
        assertEquals(computerFocus, computer.getWidgetFocus(player));
        assertEquals(computerFocus, computer.getActiveWidget(player));
        assertTrue(computer.isWidgetCaptureActive(player));
        computer.clearWidgetFocus(player);
        computer.clearPlayerWidgetState(player);
        assertNull(computer.getWidgetFocus(player));
        assertFalse(computer.isWidgetCaptureActive(player));
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
    }

    private static final class GlobeFixture {

        private final GlassesSurface global;
        private final ButtonObject button;

        private GlobeFixture(GlassesHostState state, EntityPlayerMP player) throws Exception {
            this.global = state.getGlobalSurface();
            this.button = global.addButton(0, 0, 10, 10, "one", null);
        }
    }
}
