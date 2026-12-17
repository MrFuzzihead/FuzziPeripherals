package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GroupObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Pure client widget hit routing and bounded text editing. */
class ClientGlassesWidgetRouterTest {

    private boolean oldEnabled;
    private int oldTextLength;
    private int oldInputBytes;

    @BeforeEach
    void enableWidgets() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restore() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
        ClientGlassesWidgetState.clearAll();
    }

    @Test
    void routesGlobalGroupPrivateAndDisabledWidgets() throws Exception {
        GlassesSurface global = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        GlassesObjectEntry root = global.addButtonWithId(50, 10, 10, 40, 12, "root", 0x112233)
            .toEntry();
        GlassesObjectEntry disabled = global.addButtonWithId(51, 10, 30, 40, 12, "off", null)
            .toEntry();
        ((ButtonObject) global.getById(51)).setDisabled(true);
        GroupObject group = global.addGroup(100, 100);
        GlassesObjectEntry nested = group.addTextField(0, 0, 60, 12, "child", 8, null)
            .toEntry();
        GlassesTypedSnapshot globalSnapshot = decode(global);

        GlassesSurface privateSurface = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        GlassesObjectEntry privateButton = privateSurface.addButtonWithId(1, 200, 10, 40, 12, "priv", null)
            .toEntry();
        GlassesTypedSnapshot privateSnapshot = decode(privateSurface);

        ClientGlassesWidgetRouter.Hit rootHit = ClientGlassesWidgetRouter
            .findWidget(7L, globalSnapshot, privateSnapshot, 320, 180, 15, 15);
        assertNotNull(rootHit);
        assertEquals(GlassesSurfaceType.GLOBAL, rootHit.getSurfaceType());
        assertEquals(root.id, rootHit.getWidgetId());
        assertEquals(GlassesObjectEntry.BUTTON, rootHit.getType());

        assertNull(
            ClientGlassesWidgetRouter.findWidget(7L, globalSnapshot, privateSnapshot, 320, 180, 15, 35),
            "disabled widgets are not routed");

        ClientGlassesWidgetRouter.Hit nestedHit = ClientGlassesWidgetRouter
            .findWidget(7L, globalSnapshot, privateSnapshot, 320, 180, 105, 105);
        assertNotNull(nestedHit);
        assertEquals(nested.id, nestedHit.getWidgetId());
        assertTrue(nestedHit.isTextField());

        ClientGlassesWidgetRouter.Hit privateHit = ClientGlassesWidgetRouter
            .findWidget(7L, globalSnapshot, privateSnapshot, 320, 180, 210, 15);
        assertNotNull(privateHit);
        assertEquals(GlassesSurfaceType.PRIVATE, privateHit.getSurfaceType());
        assertEquals(privateButton.id, privateHit.getWidgetId());

        assertNull(
            ClientGlassesWidgetRouter.findWidget(7L, globalSnapshot, privateSnapshot, 320, 180, 2, 2),
            "empty backdrop is not a widget hit");
        assertNull(
            ClientGlassesWidgetRouter.findWidget(8L, globalSnapshot, privateSnapshot, 320, 180, 15, 15),
            "snapshots for another terminal are ignored");
        assertNotNull(disabled);
    }

    @Test
    void privateWidgetPaintsAboveAndConsumesOverlappingGlobalWidget() throws Exception {
        GlassesSurface global = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        global.addButtonWithId(50, 10, 10, 60, 20, "global", null);
        GlassesSurface privateSurface = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        privateSurface.addButtonWithId(1, 10, 10, 60, 20, "private", null);

        ClientGlassesWidgetRouter.Hit hit = ClientGlassesWidgetRouter
            .findWidget(7L, decode(global), decode(privateSurface), 320, 180, 20, 15);
        assertNotNull(hit);
        assertEquals(GlassesSurfaceType.PRIVATE, hit.getSurfaceType());
        assertEquals(1, hit.getWidgetId());
    }

    @Test
    void relativeCanvasScalesMouseIntoVirtualSpace() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        surface.setRelativeMode(100, 50);
        GlassesObjectEntry button = surface.addButtonWithId(5, -20, 10, 10, 10, "edge", null)
            .toEntry();
        GlassesTypedSnapshot snapshot = decode(surface);

        ClientGlassesWidgetRouter.Hit hit = ClientGlassesWidgetRouter.findWidget(7L, snapshot, null, 640, 360, 540, 90);
        assertNotNull(hit, "x=90 virtual and y=12.5 virtual map to actual 576/90");
        assertEquals(button.id, hit.getWidgetId());
        assertEquals(5, button.id);
    }

    @Test
    void textKeyEditingAppendsBackspacesSubmitsAndEnforcesBounds() {
        GlassesObjectEntry field = field("abc", 4);
        ClientGlassesWidgetRouter.KeyEdit append = ClientGlassesWidgetRouter.applyKey(field, "ab", 'c', 0);
        assertTrue(append.isChanged());
        assertEquals("abc", append.getText());

        ClientGlassesWidgetRouter.KeyEdit full = ClientGlassesWidgetRouter.applyKey(field, "abcd", 'e', 0);
        assertFalse(full.isChanged());
        assertTrue(full.isRejected());
        assertEquals("abcd", full.getText());

        ClientGlassesWidgetRouter.KeyEdit control = ClientGlassesWidgetRouter.applyKey(field, "ab", '\n', 0);
        assertFalse(control.isChanged());
        assertFalse(control.isRejected());

        ClientGlassesWidgetRouter.KeyEdit backspace = ClientGlassesWidgetRouter
            .applyKey(field, "a\uD83D\uDE00", '\b', ClientGlassesWidgetRouter.KEY_BACKSPACE);
        assertTrue(backspace.isChanged());
        assertEquals("a", backspace.getText());
        assertFalse(backspace.isSubmit());

        ClientGlassesWidgetRouter.KeyEdit emptyBackspace = ClientGlassesWidgetRouter
            .applyKey(field, "", '\b', ClientGlassesWidgetRouter.KEY_BACKSPACE);
        assertFalse(emptyBackspace.isChanged());
        assertEquals("", emptyBackspace.getText());

        ClientGlassesWidgetRouter.KeyEdit enter = ClientGlassesWidgetRouter
            .applyKey(field, "abcd", '\r', ClientGlassesWidgetRouter.KEY_ENTER);
        assertTrue(enter.isSubmit());
        assertFalse(enter.isChanged());
        assertEquals("abcd", enter.getText());

        ClientGlassesWidgetRouter.KeyEdit numpadEnter = ClientGlassesWidgetRouter
            .applyKey(field, "abcd", '\r', ClientGlassesWidgetRouter.KEY_NUMPAD_ENTER);
        assertTrue(numpadEnter.isSubmit());

        GlassesObjectEntry disabled = field("abc", 4, true);
        ClientGlassesWidgetRouter.KeyEdit disabledEdit = ClientGlassesWidgetRouter.applyKey(disabled, "abc", 'd', 0);
        assertFalse(disabledEdit.isChanged());

        Config.glassesMaxWidgetInputBytes = 2;
        ClientGlassesWidgetRouter.KeyEdit byteLimited = ClientGlassesWidgetRouter.applyKey(field, "a", 'b', 0);
        assertTrue(byteLimited.isChanged());
        ClientGlassesWidgetRouter.KeyEdit byteRejected = ClientGlassesWidgetRouter.applyKey(field, "ab", 'c', 0);
        assertFalse(byteRejected.isChanged());
        assertTrue(byteRejected.isRejected());
    }

    @Test
    void focusTraversalOrdersVisibleEnabledWidgetsAndWrapsAcrossSurfaces() throws Exception {
        GlassesSurface global = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        global.addButtonWithId(10, 0, 0, 20, 10, "first", null);
        global.addTextFieldWithId(11, 30, 0, 20, 10, "second", 8, null);
        ButtonObject hidden = global.addButtonWithId(12, 60, 0, 20, 10, "hidden", null);
        hidden.setVisible(false);
        ButtonObject disabled = global.addButtonWithId(13, 90, 0, 20, 10, "off", null);
        disabled.setDisabled(true);
        GlassesSurface privateSurface = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        privateSurface.addButtonWithId(1, 0, 20, 20, 10, "private", null);
        TextFieldObject privateDisabled = privateSurface.addTextFieldWithId(2, 30, 20, 20, 10, "off", 8, null);
        privateDisabled.setDisabled(true);

        GlassesTypedSnapshot globalSnapshot = decode(global);
        GlassesTypedSnapshot privateSnapshot = decode(privateSurface);
        java.util.List<com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus> candidates = ClientGlassesWidgetRouter
            .focusableWidgets(7L, globalSnapshot, privateSnapshot);
        assertEquals(3, candidates.size());
        assertEquals(
            10,
            candidates.get(0)
                .getWidgetId());
        assertEquals(
            11,
            candidates.get(1)
                .getWidgetId());
        assertEquals(
            GlassesSurfaceType.PRIVATE,
            candidates.get(2)
                .getSurfaceType());
        assertEquals(
            1,
            candidates.get(2)
                .getWidgetId());

        com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus first = candidates.get(0);
        com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus second = candidates.get(1);
        com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus third = candidates.get(2);
        assertEquals(second, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, first, false));
        assertEquals(third, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, second, false));
        assertEquals(first, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, third, false));
        assertEquals(third, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, first, true));
        assertEquals(first, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, null, false));
        assertEquals(third, ClientGlassesWidgetRouter.nextFocus(7L, globalSnapshot, privateSnapshot, null, true));
        assertEquals(
            first,
            ClientGlassesWidgetRouter.nextFocus(
                7L,
                globalSnapshot,
                privateSnapshot,
                new com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus(
                    7L,
                    GlassesSurfaceType.GLOBAL,
                    999),
                false));

        GlassesSurface empty = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        assertTrue(ClientGlassesWidgetRouter.nextFocus(7L, decode(empty), null, null, false) == null);
        assertNull(ClientGlassesWidgetRouter.nextFocus(8L, globalSnapshot, privateSnapshot, null, false));
    }

    @Test
    void hitCarriesWidgetLocalCoordinatesAcrossRelativeCanvasAndNestedGroups() throws Exception {
        GlassesSurface surface = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        surface.setRelativeMode(320, 180);
        GroupObject group = surface.addGroup(20, 30);
        ButtonObject child = group.addButton(5, 7, 40, 20, "child", null);
        GlassesTypedSnapshot snapshot = decode(surface);

        ClientGlassesWidgetRouter.Hit hit = ClientGlassesWidgetRouter.findWidget(7L, snapshot, null, 640, 360, 70, 80);
        assertNotNull(hit);
        assertEquals(child.getId(), hit.getWidgetId());
        assertEquals(10.0F, hit.getLocalX(), 0.001F);
        assertEquals(3.0F, hit.getLocalY(), 0.001F);
    }

    @Test
    void caretIndexAtXUsesNearestBoundaryAndClampsToVisibleWidth() {
        ClientGlassesWidgetRouter.TextWidth measure = text -> text.codePointCount(0, text.length()) * 6;
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX("abcd", -10.0F, 100.0F, measure));
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX("abcd", 0.0F, 100.0F, measure));
        assertEquals(1, ClientGlassesWidgetRouter.caretIndexAtX("abcd", 7.0F, 100.0F, measure));
        assertEquals(2, ClientGlassesWidgetRouter.caretIndexAtX("abcd", 10.0F, 100.0F, measure));
        assertEquals(4, ClientGlassesWidgetRouter.caretIndexAtX("abcd", 1000.0F, 100.0F, measure));
        assertEquals(3, ClientGlassesWidgetRouter.caretIndexAtX("a\uD83D\uDE00b", 10.0F, 100.0F, measure));
        assertEquals(3, ClientGlassesWidgetRouter.caretIndexAtX("a\uD83D\uDE00b", 1000.0F, 12.0F, measure));
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX(null, 5.0F, 100.0F, measure));
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX("", 5.0F, 100.0F, measure));
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX("abc", 5.0F, 100.0F, null));
        assertEquals(0, ClientGlassesWidgetRouter.caretIndexAtX("abc", 5.0F, -2.0F, measure));
    }

    private static GlassesObjectEntry field(String text, int maxLength) {
        return field(text, maxLength, false);
    }

    private static GlassesObjectEntry field(String text, int maxLength, boolean disabled) {
        GlassesSurface surface = new GlassesSurface(1L);
        try {
            GlassesObjectEntry entry = surface.addTextField(0, 0, 20, 10, text, maxLength, null)
                .toEntry();
            if (disabled) {
                ((TextFieldObject) surface.getById(entry.id)).setDisabled(true);
                return surface.getById(entry.id)
                    .toEntry();
            }
            return entry;
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static GlassesTypedSnapshot decode(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        return GlassesTypedSnapshotCodec.decode(buffer);
    }
}
