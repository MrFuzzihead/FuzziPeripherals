package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

/** Minimal client widget focus/text/active cache and terminal cleanup. */
class ClientGlassesWidgetStateTest {

    private final ClientGlassesSink sink = new ClientGlassesSink();

    @AfterEach
    void reset() {
        ClientGlassesWidgetState.clearAll();
        ClientGlassesState.clearAll();
        ClientGlassesMessageState.clearAll();
        ClientGlassesHudState.clearAll();
    }

    @Test
    void focusBlurAndTextAreCachedPerTerminalAndWidget() {
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(7L);
        assertNotNull(focus);
        assertEquals(4, focus.getWidgetId());
        assertEquals(GlassesSurfaceType.GLOBAL, focus.getSurfaceType());
        assertEquals(4, ClientGlassesWidgetState.getFocusedWidgetId(7L));
        assertEquals(0, ClientGlassesWidgetState.getFocusedWidgetId(8L));
        assertTrue(ClientGlassesWidgetState.isFocused(7L, GlassesSurfaceType.GLOBAL, 4));
        assertFalse(ClientGlassesWidgetState.isFocused(7L, GlassesSurfaceType.PRIVATE, 4));
        assertFalse(ClientGlassesWidgetState.isFocused(8L, GlassesSurfaceType.GLOBAL, 4));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                "hello"));
        assertEquals("hello", ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 4));
        assertNull(ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.PRIVATE, 4));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.BLUR,
                GlassesSurfaceType.PRIVATE,
                4,
                false,
                ""));
        assertNotNull(ClientGlassesWidgetState.getFocus(7L), "a mismatched blur must not clear focus");

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(7L, GlassesWidgetStateMessage.BLUR, GlassesSurfaceType.GLOBAL, 4, false, ""));
        assertNull(ClientGlassesWidgetState.getFocus(7L));
        assertEquals(0, ClientGlassesWidgetState.getFocusedWidgetId(7L));
    }

    @Test
    void activeFlagsAndClearMethodsAreScoped() {
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.PRIVATE,
                5,
                true,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                8L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        assertTrue(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 4));
        assertTrue(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.PRIVATE, 5));
        assertFalse(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.PRIVATE, 5));

        ClientGlassesWidgetState.clearWidget(7L, GlassesSurfaceType.GLOBAL, 4);
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 4));
        assertTrue(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.PRIVATE, 5));
        assertTrue(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.GLOBAL, 4));

        ClientGlassesWidgetState.clear(7L);
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.PRIVATE, 5));
        assertTrue(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.GLOBAL, 4));

        ClientGlassesWidgetState.clearAll();
        assertFalse(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.GLOBAL, 4));
    }

    @Test
    void clientStateClearAndClearAllAlsoClearWidgetState() {
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                9L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                2,
                false,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                10L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                3,
                false,
                "other"));
        ClientGlassesState.clear(9L);
        assertNull(ClientGlassesWidgetState.getFocus(9L));
        assertEquals("other", ClientGlassesWidgetState.getText(10L, GlassesSurfaceType.GLOBAL, 3));

        ClientGlassesState.clearAll();
        assertNull(ClientGlassesWidgetState.getText(10L, GlassesSurfaceType.GLOBAL, 3));
    }

    @Test
    void clientSinkRoutesWidgetStateAndClearsItWithTheTerminal() {
        sink.widgetState(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        sink.widgetState(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                "typed"));
        sink.widgetState(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        assertNotNull(ClientGlassesWidgetState.getFocus(7L));
        assertEquals("typed", ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 4));
        assertTrue(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 4));

        sink.clear(7L);

        assertNull(ClientGlassesWidgetState.getFocus(7L));
        assertNull(ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 4));
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 4));
    }
}
