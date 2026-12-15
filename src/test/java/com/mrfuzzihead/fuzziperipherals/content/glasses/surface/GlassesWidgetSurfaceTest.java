package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/** W3b button/text-field objects, gating, validation, caps, group scoping and hit-testing. */
class GlassesWidgetSurfaceTest {

    private boolean oldEnabled;
    private int oldMaxWidgets;
    private int oldMaxObjects;
    private int oldMaxLabel;
    private int oldMaxText;
    private int oldMaxBytes;
    private int oldMaxComposed;
    private int oldMaxChildren;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldMaxWidgets = Config.glassesMaxWidgets;
        oldMaxObjects = Config.glassesMaxObjects;
        oldMaxLabel = Config.glassesMaxWidgetLabelLength;
        oldMaxText = Config.glassesMaxWidgetTextLength;
        oldMaxBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxComposed = Config.glassesMaxComposedCoordinate;
        oldMaxChildren = Config.glassesMaxChildrenPerGroup;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgets = oldMaxWidgets;
        Config.glassesMaxObjects = oldMaxObjects;
        Config.glassesMaxWidgetLabelLength = oldMaxLabel;
        Config.glassesMaxWidgetTextLength = oldMaxText;
        Config.glassesMaxWidgetInputBytes = oldMaxBytes;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
        Config.glassesMaxChildrenPerGroup = oldMaxChildren;
    }

    @Test
    void widgetsAreGatedByTheFlagIncludingGroupsAndUpserts() throws Exception {
        Config.glassesWidgetsEnabled = false;
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject group = surface.addGroup(0, 0);

        LuaException error = assertThrows(LuaException.class, () -> surface.addButton(0, 0, 10, 10, "OK", null));
        assertEquals("Glasses widgets are disabled", error.getMessage());
        assertThrows(LuaException.class, () -> surface.addButtonWithId(1, 0, 0, 10, 10, "OK", null));
        assertThrows(LuaException.class, () -> surface.addTextField(0, 0, 10, 10, "", null, null));
        assertThrows(LuaException.class, () -> surface.addTextFieldWithId(2, 0, 0, 10, 10, "", null, null));
        assertThrows(LuaException.class, () -> group.addButton(0, 0, 10, 10, "OK", null));
        assertThrows(LuaException.class, () -> group.addTextField(0, 0, 10, 10, "", null, null));
        assertEquals(
            1,
            surface.getAllIds()
                .size(),
            "only the pre-existing group remains");
    }

    @Test
    void buttonDefaultsSettersAndEntryMapping() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ButtonObject button = surface.addButton(1, 2, 30, 40, "OK", 0x112233);

        assertEquals(GlassesObjectEntry.BUTTON, button.getType());
        assertEquals("OK", button.getLabel());
        assertEquals("OK", button.getText());
        assertEquals(1.0F, button.getX(), 0.0001F);
        assertEquals(2.0F, button.getY(), 0.0001F);
        assertEquals(30.0F, button.getWidth(), 0.0001F);
        assertEquals(40.0F, button.getHeight(), 0.0001F);
        assertEquals(0x112233, button.getBackground());
        assertEquals(0x112233, button.getColor());
        assertFalse(button.getDisabled());
        assertTrue(button.getClickable());

        button.setLabel("Go");
        button.setText("Next");
        button.setPosition(5, 6);
        button.setSize(50, 20);
        button.setBackground(0xFF445566);
        button.setDisabled(true);

        GlassesObjectEntry entry = button.toEntry();
        assertEquals(GlassesObjectEntry.BUTTON, entry.type);
        assertEquals("Next", entry.text);
        assertEquals(0x445566, entry.color);
        assertEquals(5.0F, entry.x, 0.0001F);
        assertEquals(6.0F, entry.y, 0.0001F);
        assertEquals(50.0F, entry.width, 0.0001F);
        assertEquals(20.0F, entry.height, 0.0001F);
        assertTrue(entry.disabled);
        assertEquals(0, entry.maxLength);
        assertNull(button.getUserdata());
    }

    @Test
    void textFieldDefaultsSettersAndValidation() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextFieldObject field = surface.addTextField(3, 4, 100, 12, "abc", 8, 0x223344);

        assertEquals(GlassesObjectEntry.TEXT_FIELD, field.getType());
        assertEquals("abc", field.getText());
        assertEquals(8, field.getMaxLength());
        assertEquals(0x223344, field.getBackground());
        assertFalse(field.getDisabled());

        field.setText("hello");
        field.setMaxLength(10);
        field.setDisabled(true);
        GlassesObjectEntry entry = field.toEntry();
        assertEquals(GlassesObjectEntry.TEXT_FIELD, entry.type);
        assertEquals("hello", entry.text);
        assertEquals(10, entry.maxLength);
        assertEquals(0x223344, entry.color);
        assertTrue(entry.disabled);

        assertThrows(LuaException.class, () -> field.setText("bad\nchar"));
        assertThrows(LuaException.class, () -> field.setText("bad\u0001char"));
        assertThrows(LuaException.class, () -> field.setText("bad\uD800surrogate"));
        assertThrows(LuaException.class, () -> field.setText("12345678901"));
        assertEquals("hello", field.getText());

        field.setMaxLength(5);
        assertThrows(LuaException.class, () -> field.setMaxLength(4));
        assertThrows(LuaException.class, () -> field.setMaxLength(0));
        assertThrows(LuaException.class, () -> field.setMaxLength(Config.glassesMaxWidgetTextLength + 1));
        assertEquals(5, field.getMaxLength());
    }

    @Test
    void supplementaryCodePointsCountAsOneButBytesAreStillBounded() throws Exception {
        Config.glassesMaxWidgetTextLength = 2;
        Config.glassesMaxWidgetLabelLength = 2;
        GlassesSurface surface = new GlassesSurface(1L);
        String emoji = "\uD83D\uDE00";

        TextFieldObject field = surface.addTextField(0, 0, 10, 10, emoji, 1, null);
        assertEquals(emoji, field.getText());
        assertThrows(LuaException.class, () -> field.setText(emoji + emoji));

        ButtonObject button = surface.addButton(0, 0, 10, 10, emoji + emoji, null);
        assertEquals(emoji + emoji, button.getLabel());
        assertThrows(LuaException.class, () -> button.setLabel(emoji + emoji + emoji));

        Config.glassesMaxWidgetInputBytes = 4;
        GlassesSurface bounded = new GlassesSurface(2L);
        assertEquals(
            emoji,
            bounded.addTextField(0, 0, 10, 10, emoji, 2, null)
                .getText());
        assertThrows(LuaException.class, () -> bounded.addTextField(0, 0, 10, 10, emoji + emoji, 2, null));
        assertThrows(LuaException.class, () -> bounded.addButton(0, 0, 10, 10, emoji + emoji, null));
    }

    @Test
    void geometryValidationAndCapsAreBoundaryExact() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);

        assertThrows(LuaException.class, () -> surface.addButton(Double.NaN, 0, 10, 10, "x", null));
        assertThrows(LuaException.class, () -> surface.addButton(0, Double.POSITIVE_INFINITY, 10, 10, "x", null));
        assertThrows(LuaException.class, () -> surface.addButton(0, 0, -1, 10, "x", null));
        assertThrows(LuaException.class, () -> surface.addTextField(0, 0, 10, -1, "", null, null));

        Config.glassesMaxComposedCoordinate = 100;
        assertThrows(LuaException.class, () -> surface.addButton(0, 0, 101, 10, "x", null));
        assertThrows(LuaException.class, () -> surface.addTextField(0, 0, 10, 101, "", null, null));

        Config.glassesMaxWidgets = 1;
        ButtonObject button = surface.addButton(0, 0, 10, 10, "one", null);
        LuaException widgetError = assertThrows(
            LuaException.class,
            () -> surface.addTextField(0, 0, 10, 10, "two", null, null));
        assertEquals("Surface has reached its widget limit", widgetError.getMessage());
        assertEquals(
            1,
            surface.getAllIds()
                .size());
        assertTrue(surface.remove(button.getId()));
        assertNotNull(surface.addTextField(0, 0, 10, 10, "two", null, null));

        Config.glassesMaxWidgets = 10;
        Config.glassesMaxObjects = 1;
        GlassesSurface objectBounded = new GlassesSurface(2L);
        objectBounded.addButton(0, 0, 10, 10, "one", null);
        assertEquals(
            "Surface has reached its object limit",
            assertThrows(LuaException.class, () -> objectBounded.addTextField(0, 0, 10, 10, "two", null, null))
                .getMessage());
    }

    @Test
    void withIdUpsertsPreserveIdentityUserdataAndShareTheIdNamespace() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ButtonObject button = surface.addButtonWithId(5, 0, 0, 10, 10, "one", 0x111111);
        button.setUserdata("marker");
        button.setDisabled(true);

        ButtonObject updated = surface.addButtonWithId(5, 2, 3, 20, 30, "two", 0x222222);
        assertSame(button, updated);
        assertSame(button, surface.getById(5));
        assertEquals("marker", updated.getUserdata());
        assertEquals("two", updated.getLabel());
        assertEquals(2.0F, updated.getX(), 0.0001F);
        assertEquals(30.0F, updated.getHeight(), 0.0001F);
        assertTrue(updated.getDisabled(), "same-id update preserves the disabled state");

        TextFieldObject field = surface.addTextFieldWithId(6, 0, 0, 40, 12, "abc", 5, 0x333333);
        field.setDisabled(true);
        assertSame(field, surface.addTextFieldWithId(6, 1, 1, 50, 14, "def", 8, 0x444444));
        assertEquals("def", field.getText());
        assertEquals(8, field.getMaxLength());
        assertEquals(0x444444, field.getBackground());
        assertTrue(field.getDisabled(), "text-field same-id update preserves the disabled state");

        assertThrows(LuaException.class, () -> surface.addTextFieldWithId(5, 0, 0, 10, 10, "", null, null));
        assertEquals(
            GlassesObjectEntry.BUTTON,
            surface.getById(5)
                .getType());

        ButtonObject automatic = surface.addButton(0, 0, 10, 10, "auto", null);
        assertEquals(7, automatic.getId(), "automatic ids continue after explicit ids");
        assertEquals(Arrays.asList(5, 6, 7), surface.getAllIds());
    }

    @Test
    void groupScopedWidgetsUseParentIdsHitTestingAndRemovalCallbacks() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        List<Integer> removedWidgets = new ArrayList<>();
        surface.setRemovalListener(removedWidgets::add);
        GroupObject group = surface.addGroup(10, 20);
        ButtonObject button = group.addButton(0, 0, 30, 10, "OK", null);
        TextFieldObject field = group.addTextField(0, 20, 30, 10, "", null, null);

        assertEquals(group.getId(), button.getParentId());
        assertEquals(group.getId(), field.getParentId());
        assertEquals(
            button.getId(),
            surface.findHit(15, 25)
                .getId());
        assertEquals(
            field.getId(),
            surface.findHit(15, 45)
                .getId());

        button.setDisabled(true);
        assertNull(surface.findHit(15, 25), "disabled widgets are skipped by surface hit-testing");
        assertEquals(
            field.getId(),
            surface.findHit(15, 45)
                .getId());

        assertTrue(surface.remove(group.getId()));
        assertEquals(Arrays.asList(button.getId(), field.getId()), removedWidgets);
        assertTrue(
            surface.getAllIds()
                .isEmpty());

        surface.addButton(0, 0, 10, 10, "clear", null);
        surface.clear();
        assertEquals(3, removedWidgets.size());
    }

    @Test
    void relativeModeAndWidgetEntryRootResolutionKeepWidgetFields() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        surface.setRelativeMode(100, 50);
        TextFieldObject field = surface.addTextField(-10, -5, 20, 10, "abc", 6, 0x112233);

        assertEquals(
            field.getId(),
            surface.findHit(95, 48)
                .getId());
        field.setDisabled(true);
        GlassesObjectEntry resolved = GlassesCoordinates.resolveRootEntry(field.toEntry(), 100, 50);
        assertEquals(90.0F, resolved.x, 0.0001F);
        assertEquals(45.0F, resolved.y, 0.0001F);
        assertEquals("abc", resolved.text);
        assertEquals(6, resolved.maxLength);
        assertTrue(resolved.disabled);
        assertEquals(0x112233, resolved.color);
    }
}
