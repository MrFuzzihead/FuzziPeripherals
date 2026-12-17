package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

/** Widget visual-state precedence and atlas presentation helpers layered over the legacy appearance contract. */
class GlassesWidgetVisualStateTest {

    private static final long TERMINAL = 7L;
    private boolean oldEnabled;

    @BeforeEach
    void enableWidgets() {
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
    void statePrecedenceIsDisabledFocusedPressedHoverNormal() throws Exception {
        GlassesSurface surface = new GlassesSurface(TERMINAL, GlassesSurfaceType.GLOBAL, null);
        surface.addButtonWithId(4, 0, 0, 20, 10, "OK", 0x112233);
        surface.addButtonWithId(5, 0, 20, 20, 10, "Other", 0x112233);
        surface.addTextFieldWithId(6, 0, 40, 40, 12, "", 12, null);
        GlassesObjectEntry button = surface.getById(4)
            .toEntry();
        GlassesObjectEntry field = surface.getById(6)
            .toEntry();
        GlassesWidgetFocus hovered = new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 4);
        GlassesWidgetFocus pressed = new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 4);

        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, null, null));
        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, null, hovered, pressed));
        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                button,
                new GlassesWidgetFocus(8L, GlassesSurfaceType.GLOBAL, 4),
                null));
        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                button,
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.PRIVATE, 4),
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 5)));
        assertEquals(
            GlassesUiTheme.WidgetState.HOVER,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, null));
        assertEquals(
            GlassesUiTheme.WidgetState.PRESSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, pressed),
            "local pressed wins over hover");
        assertEquals(
            GlassesUiTheme.WidgetState.HOVER,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                button,
                hovered,
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 5)),
            "pressed focus for another widget does not leak");

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        assertEquals(
            GlassesUiTheme.WidgetState.PRESSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, null),
            "server active matches local pressed visually");
        assertEquals(
            GlassesUiTheme.WidgetState.PRESSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, pressed),
            "local pressed plus server active stays pressed");

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        assertEquals(
            GlassesUiTheme.WidgetState.PRESSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, pressed),
            "focused buttons still show the pressed state while held or keyboard-activated");
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        assertEquals(
            GlassesUiTheme.WidgetState.FOCUSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, button, hovered, null),
            "focused buttons show focus after release");
        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.PRIVATE, button, null, null));

        ((ButtonObject) surface.getById(4)).setDisabled(true);
        GlassesObjectEntry disabledButton = surface.getById(4)
            .toEntry();
        assertEquals(
            GlassesUiTheme.WidgetState.DISABLED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, disabledButton, hovered, pressed),
            "disabled wins over every other state");
        assertEquals(
            GlassesUiTheme.WidgetState.NORMAL,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, field, null, null));
        assertEquals(
            GlassesUiTheme.WidgetState.HOVER,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                field,
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 6),
                null));
        assertEquals(
            GlassesUiTheme.WidgetState.PRESSED,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                field,
                null,
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 6)));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                6,
                false,
                ""));
        assertEquals(
            GlassesUiTheme.WidgetState.FOCUSED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, field, null, null));
        assertEquals(
            GlassesUiTheme.WidgetState.FOCUSED,
            GlassesWidgetAppearance.resolveState(
                TERMINAL,
                GlassesSurfaceType.GLOBAL,
                field,
                null,
                new GlassesWidgetFocus(TERMINAL, GlassesSurfaceType.GLOBAL, 6)),
            "focused text fields keep their rim and caret while clicked");
        ((TextFieldObject) surface.getById(6)).setDisabled(true);
        GlassesObjectEntry disabledField = surface.getById(6)
            .toEntry();
        assertEquals(
            GlassesUiTheme.WidgetState.DISABLED,
            GlassesWidgetAppearance.resolveState(TERMINAL, GlassesSurfaceType.GLOBAL, disabledField, null, null));
    }

    @Test
    void placeholderHelperOnlyShowsForEnabledUnfocusedEmptyTextFields() throws Exception {
        GlassesSurface surface = new GlassesSurface(TERMINAL, GlassesSurfaceType.GLOBAL, null);
        surface.addTextFieldWithId(6, 0, 0, 40, 12, "", 12, null);
        surface.addButtonWithId(4, 0, 20, 20, 10, "OK", null);
        GlassesObjectEntry field = surface.getById(6)
            .toEntry();
        GlassesObjectEntry button = surface.getById(4)
            .toEntry();

        assertTrue(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.NORMAL, ""));
        assertTrue(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.NORMAL, null));
        assertTrue(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.HOVER, ""));
        assertTrue(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.PRESSED, ""));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.NORMAL, "typed"));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.FOCUSED, ""));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(field, GlassesUiTheme.WidgetState.DISABLED, ""));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(button, GlassesUiTheme.WidgetState.NORMAL, ""));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(null, GlassesUiTheme.WidgetState.NORMAL, ""));

        ((TextFieldObject) surface.getById(6)).setDisabled(true);
        GlassesObjectEntry disabledField = surface.getById(6)
            .toEntry();
        assertFalse(GlassesWidgetAppearance.showPlaceholder(disabledField, GlassesUiTheme.WidgetState.NORMAL, ""));
        assertFalse(GlassesWidgetAppearance.showPlaceholder(disabledField, GlassesUiTheme.WidgetState.DISABLED, ""));
    }

    @Test
    void caretFocusRingAndTextFieldHelpersRespectTypeAndEnabledState() throws Exception {
        GlassesSurface surface = new GlassesSurface(TERMINAL, GlassesSurfaceType.GLOBAL, null);
        surface.addTextFieldWithId(6, 0, 0, 40, 12, "", 12, null);
        surface.addButtonWithId(4, 0, 20, 20, 10, "OK", null);
        GlassesObjectEntry field = surface.getById(6)
            .toEntry();
        GlassesObjectEntry button = surface.getById(4)
            .toEntry();

        assertTrue(GlassesWidgetAppearance.isTextField(field));
        assertFalse(GlassesWidgetAppearance.isTextField(button));
        assertFalse(GlassesWidgetAppearance.isTextField(null));

        assertTrue(GlassesWidgetAppearance.showCaret(field, GlassesUiTheme.WidgetState.FOCUSED));
        assertFalse(GlassesWidgetAppearance.showCaret(field, GlassesUiTheme.WidgetState.NORMAL));
        assertFalse(GlassesWidgetAppearance.showCaret(field, GlassesUiTheme.WidgetState.HOVER));
        assertFalse(GlassesWidgetAppearance.showCaret(field, GlassesUiTheme.WidgetState.PRESSED));
        assertFalse(GlassesWidgetAppearance.showCaret(field, GlassesUiTheme.WidgetState.DISABLED));
        assertFalse(GlassesWidgetAppearance.showCaret(button, GlassesUiTheme.WidgetState.FOCUSED));
        assertFalse(GlassesWidgetAppearance.showCaret(null, GlassesUiTheme.WidgetState.FOCUSED));

        assertTrue(GlassesWidgetAppearance.showFocusRing(button, GlassesUiTheme.WidgetState.FOCUSED));
        assertFalse(GlassesWidgetAppearance.showFocusRing(button, GlassesUiTheme.WidgetState.NORMAL));
        assertFalse(GlassesWidgetAppearance.showFocusRing(button, GlassesUiTheme.WidgetState.HOVER));
        assertFalse(GlassesWidgetAppearance.showFocusRing(button, GlassesUiTheme.WidgetState.PRESSED));
        assertFalse(GlassesWidgetAppearance.showFocusRing(button, GlassesUiTheme.WidgetState.DISABLED));
        assertFalse(GlassesWidgetAppearance.showFocusRing(field, GlassesUiTheme.WidgetState.FOCUSED));
        assertFalse(GlassesWidgetAppearance.showFocusRing(null, GlassesUiTheme.WidgetState.FOCUSED));

        ((TextFieldObject) surface.getById(6)).setDisabled(true);
        GlassesObjectEntry disabledField = surface.getById(6)
            .toEntry();
        assertFalse(GlassesWidgetAppearance.showCaret(disabledField, GlassesUiTheme.WidgetState.FOCUSED));

        ((ButtonObject) surface.getById(4)).setDisabled(true);
        GlassesObjectEntry disabledButton = surface.getById(4)
            .toEntry();
        assertFalse(GlassesWidgetAppearance.showFocusRing(disabledButton, GlassesUiTheme.WidgetState.FOCUSED));
    }

    @Test
    void legacyAppearanceMethodsKeepTheirPreAtlasSemantics() throws Exception {
        GlassesSurface surface = new GlassesSurface(TERMINAL, GlassesSurfaceType.GLOBAL, null);
        surface.addButtonWithId(4, 0, 0, 20, 10, "OK", 0x112233);
        GlassesObjectEntry button = surface.getById(4)
            .toEntry();

        assertEquals(0xFF112233, GlassesWidgetAppearance.backgroundColor(button, 1.0F));
        assertEquals(0xFFFFFFFF, GlassesWidgetAppearance.labelColor(button, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.borderColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.disabledOverlayColor(button, 1.0F));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        assertEquals(
            GlassesWidgetAppearance.ACTIVE_COLOR,
            GlassesWidgetAppearance.borderColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F) & 0xFFFFFF);
        assertTrue(
            (GlassesWidgetAppearance.activeOverlayColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F) >>> 24) > 0);
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                TERMINAL,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        assertEquals(
            GlassesWidgetAppearance.FOCUS_COLOR,
            GlassesWidgetAppearance.borderColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(TERMINAL, GlassesSurfaceType.GLOBAL, button, 1.0F));

        ((ButtonObject) surface.getById(4)).setDisabled(true);
        GlassesObjectEntry disabled = surface.getById(4)
            .toEntry();
        assertTrue((GlassesWidgetAppearance.disabledOverlayColor(disabled, 1.0F) >>> 24) > 0);
        assertEquals(
            GlassesWidgetAppearance.DISABLED_LABEL_COLOR,
            GlassesWidgetAppearance.labelColor(disabled, 1.0F) & 0xFFFFFF);
    }
}
