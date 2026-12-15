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
import com.mrfuzzihead.fuzziperipherals.client.glasses.ClientGlassesWidgetRouter;

import dan200.computercraft.api.lua.LuaException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W3b widget surface, group cascade, cap boundary, text validation and client/router hit parity gaps. */
class GlassesWidgetSurfaceGapTest {

    private boolean oldEnabled;
    private int oldMaxWidgets;
    private int oldMaxObjects;
    private int oldMaxLabel;
    private int oldMaxText;
    private int oldMaxBytes;
    private int oldMaxComposed;
    private int oldMaxId;
    private int oldMaxGroups;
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
        oldMaxId = Config.glassesMaxId;
        oldMaxGroups = Config.glassesMaxGroups;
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
        Config.glassesMaxId = oldMaxId;
        Config.glassesMaxGroups = oldMaxGroups;
        Config.glassesMaxChildrenPerGroup = oldMaxChildren;
    }

    @Test
    void widgetSetColorDelegatesToBackgroundAndMarksDirty() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        ButtonObject button = surface.addButton(0, 0, 10, 10, "OK", 0x111111);
        surface.markClean();
        button.setColor(0xFFABCDEF);
        assertEquals(0xABCDEF, button.getColor());
        assertEquals(0xABCDEF, button.getBackground());
        assertTrue(surface.isDirty());
        assertEquals(0xABCDEF, button.toEntry().color);

        TextFieldObject field = surface.addTextField(0, 0, 10, 10, "", null, 0x222222);
        surface.markClean();
        field.setColor(0x010203);
        assertEquals(0x010203, field.getBackground());
        assertTrue(surface.isDirty());
    }

    @Test
    void deleteClearElementAndGroupClearCascadeWidgetRemovals() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        List<Integer> removed = new ArrayList<>();
        surface.setRemovalListener(removed::add);

        ButtonObject deleted = surface.addButton(0, 0, 10, 10, "delete", null);
        deleted.delete();
        assertNull(surface.getById(deleted.getId()));
        assertFalse(surface.remove(deleted.getId()));
        assertEquals(Arrays.asList(deleted.getId()), removed);

        ButtonObject cleared = surface.addButtonWithId(20, 0, 0, 10, 10, "clearElement", null);
        assertTrue(surface.clearElement(cleared.getId()));
        assertNull(surface.getById(cleared.getId()));
        assertFalse(surface.clearElement(cleared.getId()));
        assertEquals(Arrays.asList(deleted.getId(), 20), removed);

        removed.clear();
        GroupObject group = surface.addGroup(0, 0);
        ButtonObject direct = group.addButton(0, 0, 10, 10, "direct", null);
        GroupObject nested = group.addGroup(0, 20);
        TextFieldObject deep = nested.addTextField(0, 0, 20, 10, "deep", 8, null);
        BoxObject plain = group.addBox(0, 40, 5, 5, null);
        ButtonObject sibling = surface.addButton(30, 0, 10, 10, "sibling", null);

        group.clear();
        assertNull(surface.getById(direct.getId()));
        assertNull(surface.getById(nested.getId()));
        assertNull(surface.getById(deep.getId()));
        assertNull(surface.getById(plain.getId()));
        assertNotNull(surface.getById(group.getId()), "clearing a group keeps the group itself");
        assertSame(sibling, surface.getById(sibling.getId()));
        assertEquals(Arrays.asList(direct.getId(), deep.getId()), removed);

        group.clear();
        assertEquals(2, removed.size(), "clearing an empty group emits no removals");

        removed.clear();
        surface.clear();
        assertEquals(Arrays.asList(sibling.getId()), removed);
        assertTrue(
            surface.getAllIds()
                .isEmpty());
    }

    @Test
    void groupPositionSizeAndFrameMutatorsValidateAndClamp() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GroupObject plain = surface.addGroup(1, 2);
        assertThrows(LuaException.class, () -> plain.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> plain.setPosition(0, Double.POSITIVE_INFINITY));
        assertEquals(1.0F, plain.getX(), 0.0001F);
        assertEquals(2.0F, plain.getY(), 0.0001F);
        assertEquals(
            "Only frames have clip bounds",
            assertThrows(LuaException.class, () -> plain.setSize(10, 10)).getMessage());

        GroupObject frame = surface.addFrame(0, 0, 10, 20);
        assertThrows(LuaException.class, () -> frame.setSize(-1, 1));
        assertThrows(LuaException.class, () -> frame.setSize(1, -1));
        assertThrows(LuaException.class, () -> frame.setSize(Double.NaN, 1));
        assertThrows(LuaException.class, () -> frame.setSize(1, Double.POSITIVE_INFINITY));
        assertEquals(10.0F, frame.getWidth(), 0.0001F);
        assertEquals(20.0F, frame.getHeight(), 0.0001F);

        surface.markClean();
        frame.setSize(30, 40);
        assertEquals(30.0F, frame.getWidth(), 0.0001F);
        assertEquals(40.0F, frame.getHeight(), 0.0001F);
        assertTrue(surface.isDirty());

        assertThrows(LuaException.class, () -> surface.addFrame(0, 0, -1, 5));
        assertThrows(LuaException.class, () -> surface.addFrame(0, 0, 5, Double.NaN));
        assertThrows(LuaException.class, () -> surface.addFrameWithId(7, 0, 0, -1, 5));
        assertThrows(LuaException.class, () -> surface.addFrameWithId(7, 0, 0, 5, Double.POSITIVE_INFINITY));

        frame.setRotation(360);
        assertEquals(0.0F, frame.getRotation(), 0.0001F);
        assertThrows(LuaException.class, () -> frame.setRotation(45));
        assertThrows(LuaException.class, () -> frame.setRotation(Double.NaN));

        Config.glassesMaxComposedCoordinate = 100;
        surface.setRelativeMode(0, 0);
        frame.setPosition(1000, -1000);
        assertEquals(100.0F, frame.getX(), 0.0001F);
        assertEquals(-100.0F, frame.getY(), 0.0001F);
    }

    @Test
    void widgetCapAndIdAndMaxLengthBoundariesAreExact() throws Exception {
        Config.glassesMaxWidgets = 0;
        GlassesSurface zeroCap = new GlassesSurface(1L);
        zeroCap.addText(0, 0, "not-a-widget", null);
        assertEquals(
            "Surface has reached its widget limit",
            assertThrows(LuaException.class, () -> zeroCap.addButton(0, 0, 10, 10, "x", null)).getMessage());
        assertThrows(LuaException.class, () -> zeroCap.addTextField(0, 0, 10, 10, "", null, null));

        Config.glassesMaxWidgets = 2;
        Config.glassesMaxId = 8;
        GlassesSurface surface = new GlassesSurface(2L);
        surface.addText(0, 0, "non-widget", null);
        ButtonObject first = surface.addButtonWithId(8, 0, 0, 10, 10, "a", null);
        TextFieldObject second = surface.addTextFieldWithId(7, 0, 0, 10, 10, "b", null, null);
        assertThrows(LuaException.class, () -> surface.addButton(0, 0, 10, 10, "c", null));
        assertSame(first, surface.addButtonWithId(8, 1, 1, 20, 20, "updated", null));
        assertSame(second, surface.addTextFieldWithId(7, 1, 1, 20, 20, "updated", null, null));
        assertEquals(8, first.getId());
        assertSame(first, surface.addButtonWithId(8, 1, 1, 20, 20, "again", null));
        assertThrows(LuaException.class, () -> surface.addButtonWithId(9, 0, 0, 10, 10, "too-high", null));
        assertThrows(LuaException.class, () -> surface.addButtonWithId(0, 0, 0, 10, 10, "zero", null));
        assertThrows(LuaException.class, () -> surface.addButtonWithId(-1, 0, 0, 10, 10, "negative", null));
        assertThrows(LuaException.class, () -> surface.addButton(0, 0, 10, 10, "next-id", null));

        Config.glassesMaxWidgetTextLength = 3;
        Config.glassesMaxId = 100;
        GlassesSurface fields = new GlassesSurface(3L);
        TextFieldObject defaulted = fields.addTextField(0, 0, 20, 10, "abc", null, null);
        assertEquals(3, defaulted.getMaxLength());
        assertThrows(LuaException.class, () -> fields.addTextField(0, 0, 20, 10, "abcd", null, null));
        TextFieldObject explicit = fields.addTextField(0, 0, 20, 10, "abc", 3, null);
        assertEquals(3, explicit.getMaxLength());
        assertThrows(LuaException.class, () -> fields.addTextField(0, 0, 20, 10, "", 4, null));
        assertThrows(LuaException.class, () -> fields.addTextField(0, 0, 20, 10, "", 0, null));
        explicit.setMaxLength(3);
        assertThrows(LuaException.class, () -> explicit.setMaxLength(2));
        explicit.setText("ab");
        explicit.setMaxLength(2);
        assertEquals("ab", explicit.getText());
        assertEquals(2, explicit.getMaxLength());
    }

    @Test
    void widgetTextValidationCoversNullSurrogatesControlsAndUtf8Boundaries() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        Config.glassesMaxWidgetLabelLength = 3;
        Config.glassesMaxWidgetTextLength = 3;
        Config.glassesMaxWidgetInputBytes = 4;

        ButtonObject button = surface.addButton(0, 0, 10, 10, null, null);
        assertEquals("", button.getLabel());
        assertEquals("", button.getText());
        assertThrows(LuaException.class, () -> surface.addButton(0, 0, 10, 10, "abcd", null));

        for (String bad : Arrays.asList("\uD800", "\uD800x", "\uDC00", "\u0000", "\n", "\u007F", "\u0085")) {
            assertThrows(LuaException.class, () -> button.setLabel(bad), "label should reject " + escape(bad));
        }

        Config.glassesMaxWidgetLabelLength = 2;
        Config.glassesMaxWidgetInputBytes = 16;
        String emoji = "\uD83D\uDE00";
        button.setLabel(emoji + emoji);
        assertEquals(emoji + emoji, button.getLabel());
        assertThrows(LuaException.class, () -> button.setLabel(emoji + emoji + emoji));

        Config.glassesMaxWidgetLabelLength = 10;
        button.setLabel("abcd");
        Config.glassesMaxWidgetInputBytes = 5;
        button.setLabel("a\u00E9\u00E9");
        assertThrows(LuaException.class, () -> button.setLabel("a\u00E9\u00E9\u00E9"));

        Config.glassesMaxWidgetInputBytes = 1024;
        Config.glassesMaxWidgetTextLength = 8;
        TextFieldObject field = surface.addTextField(0, 0, 20, 10, null, 8, null);
        assertEquals("", field.getText());
        assertThrows(LuaException.class, () -> field.setText("bad\uD83Dx"));
        assertThrows(LuaException.class, () -> field.setText("bad\uDE00"));
        assertThrows(LuaException.class, () -> field.setText("bad\u0085"));

        Config.glassesMaxWidgetTextLength = 2;
        field.setMaxLength(2);
        field.setText(emoji + emoji);
        assertThrows(LuaException.class, () -> field.setText(emoji + emoji + emoji));

        assertEquals("", WidgetObject.validateWidgetText(null, 1, "Test"));
        assertEquals(
            "Test length limit must be positive",
            assertThrows(LuaException.class, () -> WidgetObject.validateWidgetText("ok", 0, "Test")).getMessage());
    }

    @Test
    void widgetGeometryClampsPositionsAndEnforcesExactLimits() throws Exception {
        Config.glassesMaxComposedCoordinate = 100;
        GlassesSurface surface = new GlassesSurface(1L);
        ButtonObject button = surface.addButton(500, -500, 100, 100, "edge", null);
        assertEquals(100.0F, button.getX(), 0.0001F);
        assertEquals(-100.0F, button.getY(), 0.0001F);
        assertEquals(100.0F, button.getWidth(), 0.0001F);
        assertEquals(100.0F, button.getHeight(), 0.0001F);

        surface.markClean();
        button.setPosition(-1000, 1000);
        assertEquals(-100.0F, button.getX(), 0.0001F);
        assertEquals(100.0F, button.getY(), 0.0001F);
        assertTrue(surface.isDirty());
        assertThrows(LuaException.class, () -> button.setPosition(Double.NaN, 0));
        assertThrows(LuaException.class, () -> button.setPosition(0, Double.NEGATIVE_INFINITY));
        assertEquals(-100.0F, button.getX(), 0.0001F);

        button.setSize(100, 100);
        assertThrows(LuaException.class, () -> button.setSize(100.001, 10));
        assertThrows(LuaException.class, () -> button.setSize(10, 100.001));
        assertThrows(LuaException.class, () -> button.setSize(-1, 10));
        assertThrows(LuaException.class, () -> button.setSize(10, Double.NaN));
        assertThrows(LuaException.class, () -> button.setSize(10, Double.POSITIVE_INFINITY));
        assertEquals(100.0F, button.getWidth(), 0.0001F);
        button.setSize(0, 0);
        assertEquals(0.0F, button.getWidth(), 0.0001F);

        assertThrows(LuaException.class, () -> surface.addTextField(0, 0, 101, 10, "", null, null));
        assertThrows(LuaException.class, () -> surface.addTextField(0, 0, 10, 101, "", null, null));

        Config.glassesMaxComposedCoordinate = 40000;
        GlassesSurface capped = new GlassesSurface(2L);
        ButtonObject maxSize = capped.addButton(-40000, 40000, 32768, 32768, "max", null);
        assertEquals(-32768.0F, maxSize.getX(), 0.0001F);
        assertEquals(32768.0F, maxSize.getY(), 0.0001F);
        assertEquals(32768.0F, maxSize.getWidth(), 0.0001F);
        assertThrows(LuaException.class, () -> capped.addButton(0, 0, 32769, 10, "over", null));

        GlassesSurface hitSurface = new GlassesSurface(3L);
        ButtonObject hit = hitSurface.addButton(0, 0, 10, 10, "hit", null);
        assertEquals(
            hit.getId(),
            hitSurface.findHit(0, 0)
                .getId());
        assertEquals(
            hit.getId(),
            hitSurface.findHit(10, 10)
                .getId());
        assertNull(hitSurface.findHit(-0.01F, 0));
        assertNull(hitSurface.findHit(10.01F, 10));
    }

    @Test
    void widgetHitTestingMatchesClientRouterAcrossAnchorsRotationFramesAndRelativeCanvas() throws Exception {
        GlassesSurface surface = new GlassesSurface(77L, GlassesSurfaceType.GLOBAL, null);
        surface.setRelativeMode(100, 50);
        surface.addBox(-60, -20, 200, 100, 0x101010);

        GroupObject frame = surface.addFrame(5, 5, 60, 40);
        ButtonObject clipped = frame.addButton(2, 2, 30, 12, "clipped", null);
        clipped.setAnchor(1, 1);
        clipped.setRotation(20);
        TextFieldObject edge = frame.addTextField(55, 30, 20, 10, "edge", 6, null);
        edge.setAnchor(2, 2);

        GroupObject rotated = surface.addGroup(70, 5);
        rotated.setRotation(30);
        ButtonObject child = rotated.addButton(5, 5, 24, 10, "rotated", null);
        child.setAnchor(1, 2);
        child.setRotation(-15);

        ButtonObject anchored = surface.addButtonWithId(30, -15, 40, 10, 8, "relative", null);
        anchored.setAnchor(1, 1);
        ButtonObject disabled = surface.addButtonWithId(31, 0, 0, 100, 100, "disabled", null);
        disabled.setDisabled(true);
        surface.addText(0, 20, "decor", null);

        GlassesTypedSnapshot snapshot = decode(surface);
        int actualWidth = 200;
        int actualHeight = 100;
        int checked = 0;
        for (int mouseX = 0; mouseX < actualWidth; mouseX += 4) {
            for (int mouseY = 0; mouseY < actualHeight; mouseY += 4) {
                GlassesObject surfaceHit = surface.findHit(mouseX, mouseY, actualWidth, actualHeight);
                GlassesObjectEntry clientHit = ClientGlassesWidgetRouter
                    .findEntry(snapshot, actualWidth, actualHeight, mouseX, mouseY);
                int surfaceId = surfaceHit == null ? 0 : surfaceHit.getId();
                int clientId = clientHit == null ? 0 : clientHit.id;
                assertEquals(surfaceId, clientId, "hit mismatch at actual (" + mouseX + "," + mouseY + ")");
                ClientGlassesWidgetRouter.Hit widgetHit = ClientGlassesWidgetRouter
                    .findWidget(77L, snapshot, null, actualWidth, actualHeight, mouseX, mouseY);
                int expectedWidget = surfaceHit instanceof WidgetObject ? surfaceHit.getId() : 0;
                int routedWidget = widgetHit == null ? 0 : widgetHit.getWidgetId();
                assertEquals(expectedWidget, routedWidget, "widget route mismatch at (" + mouseX + "," + mouseY + ")");
                checked++;
            }
        }
        assertTrue(checked > 1000);
    }

    private static String escape(String value) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            result.append(String.format("\\u%04X", (int) value.charAt(i)));
        }
        return result.toString();
    }

    private static GlassesTypedSnapshot decode(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        return GlassesTypedSnapshotCodec.decode(buffer);
    }
}
