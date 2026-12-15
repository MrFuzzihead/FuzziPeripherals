package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

/** Pure renderer helpers for widget text, focus/active flags and colour composition. */
class GlassesWidgetAppearanceTest {

    private boolean oldEnabled;

    @BeforeEach
    void enable() {
        oldEnabled = Config.glassesWidgetsEnabled;
        Config.glassesWidgetsEnabled = true;
        ClientGlassesWidgetState.clearAll();
    }

    @AfterEach
    void restore() {
        Config.glassesWidgetsEnabled = oldEnabled;
        ClientGlassesWidgetState.clearAll();
    }

    @Test
    void displayTextUsesServerStateOverridePerSurfaceAndWidget() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        GlassesObjectEntry entry = surface.addTextField(0, 0, 20, 10, "snapshot", 12, null)
            .toEntry();
        assertEquals("snapshot", GlassesWidgetAppearance.displayText(7L, GlassesSurfaceType.GLOBAL, entry));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                entry.id,
                false,
                "typed"));
        assertEquals("typed", GlassesWidgetAppearance.displayText(7L, GlassesSurfaceType.GLOBAL, entry));
        assertEquals("snapshot", GlassesWidgetAppearance.displayText(7L, GlassesSurfaceType.PRIVATE, entry));
        assertEquals("snapshot", GlassesWidgetAppearance.displayText(8L, GlassesSurfaceType.GLOBAL, entry));

        GlassesObjectEntry button = surface.addButton(0, 0, 20, 10, "OK", 0x112233)
            .toEntry();
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                button.id,
                false,
                "ignored"));
        assertEquals("OK", GlassesWidgetAppearance.displayText(7L, GlassesSurfaceType.GLOBAL, button));
    }

    @Test
    void focusActiveAndDisabledAppearanceAreResolvedPerSurface() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        GlassesObjectEntry button = surface.addButtonWithId(4, 0, 0, 20, 10, "OK", 0x112233)
            .toEntry();
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        assertFalse(GlassesWidgetAppearance.isFocused(7L, GlassesSurfaceType.PRIVATE, button));
        assertTrue(ClientGlassesWidgetState.isFocused(7L, GlassesSurfaceType.GLOBAL, 4));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.PRIVATE,
                4,
                false,
                ""));
        assertTrue(GlassesWidgetAppearance.isFocused(7L, GlassesSurfaceType.PRIVATE, button));
        assertEquals(
            GlassesWidgetAppearance.FOCUS_COLOR,
            GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.PRIVATE, button, 1.0F));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.PRIVATE,
                4,
                true,
                ""));
        assertTrue(GlassesWidgetAppearance.isActive(7L, GlassesSurfaceType.PRIVATE, button));
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(7L, GlassesSurfaceType.PRIVATE, button, 1.0F));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.BLUR,
                GlassesSurfaceType.PRIVATE,
                4,
                false,
                ""));
        assertTrue(
            (GlassesWidgetAppearance.activeOverlayColor(7L, GlassesSurfaceType.PRIVATE, button, 1.0F) >>> 24) > 0);
        assertEquals(
            GlassesWidgetAppearance.ACTIVE_COLOR & 0xFFFFFF,
            GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.PRIVATE, button, 1.0F) & 0xFFFFFF);

        assertEquals(0xFF112233, GlassesWidgetAppearance.backgroundColor(button, 1.0F));
        assertEquals(0x80FFFFFF, GlassesWidgetAppearance.labelColor(button, 0.5F));
        assertEquals(0, GlassesWidgetAppearance.disabledOverlayColor(button, 1.0F));

        GlassesSurface disabledSurface = new GlassesSurface(8L);
        GlassesObjectEntry disabled = disabledSurface.addButton(0, 0, 20, 10, "off", 0x112233)
            .toEntry();
        ((ButtonObject) disabledSurface.getById(disabled.id)).setDisabled(true);
        GlassesObjectEntry disabledEntry = disabledSurface.getById(disabled.id)
            .toEntry();
        assertTrue(GlassesWidgetAppearance.isWidget(disabledEntry));
        assertTrue((GlassesWidgetAppearance.disabledOverlayColor(disabledEntry, 1.0F) >>> 24) > 0);
        assertEquals(
            GlassesWidgetAppearance.DISABLED_LABEL_COLOR,
            GlassesWidgetAppearance.labelColor(disabledEntry, 1.0F) & 0xFFFFFF);
        assertFalse(
            GlassesWidgetAppearance.isWidget(
                surface.addText(0, 0, "plain", null)
                    .toEntry()));

        ClientGlassesWidgetState.clearAll();
        assertEquals(0, ClientGlassesWidgetState.getFocusedWidgetId(7L));
        assertEquals(0, GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.PRIVATE, button, 1.0F));
    }
}
