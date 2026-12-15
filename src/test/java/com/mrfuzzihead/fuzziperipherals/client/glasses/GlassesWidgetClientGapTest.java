package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.BoxObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GroupObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W3b client-state, router and appearance edge cases not covered by the baseline widget tests. */
class GlassesWidgetClientGapTest {

    private boolean oldEnabled;
    private int oldTextLength;
    private int oldInputBytes;

    @BeforeEach
    void enable() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        Config.glassesWidgetsEnabled = true;
        ClientGlassesWidgetState.clearAll();
    }

    @AfterEach
    void restore() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
        ClientGlassesWidgetState.clearAll();
    }

    @Test
    void clientWidgetStateIgnoresInvalidMessagesAndScopesClears() {
        ClientGlassesWidgetState.apply(null);
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                0L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                1,
                false,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                -1L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                1,
                false,
                ""));
        assertNull(ClientGlassesWidgetState.getFocus(0L));

        ClientGlassesWidgetState
            .apply(new GlassesWidgetStateMessage(7L, 99, GlassesSurfaceType.GLOBAL, 1, true, "ignored"));
        assertNull(ClientGlassesWidgetState.getFocus(7L));
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 1));
        assertNull(ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 1));

        ClientGlassesWidgetState
            .apply(new GlassesWidgetStateMessage(7L, GlassesWidgetStateMessage.TEXT, null, 8, false, "null-surface"));
        assertEquals("null-surface", ClientGlassesWidgetState.getText(7L, null, 8));
        assertEquals("null-surface", ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 8));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                5,
                false,
                "five"));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                5,
                true,
                ""));
        ClientGlassesWidgetState.clearWidget(7L, GlassesSurfaceType.GLOBAL, 5);
        assertNotNull(ClientGlassesWidgetState.getFocus(7L), "mismatched widget clear preserves focus");
        assertEquals(4, ClientGlassesWidgetState.getFocusedWidgetId(7L));
        assertNull(ClientGlassesWidgetState.getText(7L, GlassesSurfaceType.GLOBAL, 5));
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.GLOBAL, 5));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.PRIVATE,
                4,
                true,
                ""));
        ClientGlassesWidgetState.clearWidget(7L, GlassesSurfaceType.GLOBAL, 4);
        assertNull(ClientGlassesWidgetState.getFocus(7L));
        assertTrue(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.PRIVATE, 4));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                8L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                9,
                true,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                8L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.GLOBAL,
                9,
                false,
                "nine"));
        ClientGlassesWidgetState.clear(7L);
        assertFalse(ClientGlassesWidgetState.isActive(7L, GlassesSurfaceType.PRIVATE, 4));
        assertTrue(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.GLOBAL, 9));
        assertEquals("nine", ClientGlassesWidgetState.getText(8L, GlassesSurfaceType.GLOBAL, 9));
        ClientGlassesWidgetState.clearAll();
        assertFalse(ClientGlassesWidgetState.isActive(8L, GlassesSurfaceType.GLOBAL, 9));
        assertEquals(0, ClientGlassesWidgetState.getFocusedWidgetId(7L));
    }

    @Test
    void routerHandlesBackdropConsumptionInvisibleNonClickableClippingOrphansAndBounds() throws Exception {
        GlassesSurface global = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        ButtonObject button = global.addButtonWithId(1, 10, 10, 20, 10, "under", null);
        BoxObject cover = global.addBox(10, 10, 20, 10, 0x111111);
        GlassesTypedSnapshot globalSnapshot = decode(global);
        assertEquals(cover.getId(), ClientGlassesWidgetRouter.findEntry(globalSnapshot, 320, 180, 15, 15).id);
        assertNull(
            ClientGlassesWidgetRouter.findWidget(7L, globalSnapshot, null, 320, 180, 15, 15),
            "a higher-ordered non-widget consumes the click");
        assertEquals(button.getId(), button.getId());

        GlassesSurface privateConsumer = new GlassesSurface(
            7L,
            GlassesSurfaceType.PRIVATE,
            java.util.UUID.randomUUID());
        privateConsumer.addBox(10, 10, 20, 10, 0x222222);
        GlassesSurface privateWidget = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        privateWidget.addButtonWithId(5, 10, 10, 15, 15, "private", null);
        assertNull(
            ClientGlassesWidgetRouter.findWidget(7L, globalSnapshot, decode(privateConsumer), 320, 180, 15, 15),
            "private non-widget does not cover a global widget with no private hit there");
        ClientGlassesWidgetRouter.Hit privateHit = ClientGlassesWidgetRouter
            .findWidget(7L, globalSnapshot, decode(privateWidget), 320, 180, 15, 15);
        assertNotNull(privateHit);
        assertEquals(GlassesSurfaceType.PRIVATE, privateHit.getSurfaceType());
        assertEquals(5, privateHit.getWidgetId());
        assertEquals(7L, privateHit.getTerminalId());
        assertEquals(GlassesObjectEntry.BUTTON, privateHit.getType());
        assertNotNull(privateHit.getEntry());

        GlassesSurface visibility = new GlassesSurface(7L);
        ButtonObject hidden = visibility.addButtonWithId(20, 0, 0, 20, 20, "hidden", null);
        hidden.setVisible(false);
        ButtonObject unclickable = visibility.addButtonWithId(21, 30, 0, 20, 20, "unclickable", null);
        unclickable.setClickable(false);
        GlassesTypedSnapshot visibilitySnapshot = decode(visibility);
        assertNull(ClientGlassesWidgetRouter.findEntry(visibilitySnapshot, 320, 180, 5, 5));
        assertNull(ClientGlassesWidgetRouter.findWidget(7L, visibilitySnapshot, null, 320, 180, 5, 5));
        assertNull(ClientGlassesWidgetRouter.findEntry(visibilitySnapshot, 320, 180, 35, 5));
        assertNull(ClientGlassesWidgetRouter.findWidget(7L, visibilitySnapshot, null, 320, 180, 35, 5));

        GlassesSurface clipping = new GlassesSurface(7L);
        GroupObject frame = clipping.addFrame(40, 40, 30, 20);
        ButtonObject clipped = frame.addButton(-10, -10, 100, 100, "clipped", null);
        GroupObject rotated = clipping.addGroup(0, 0);
        rotated.setRotation(90);
        ButtonObject rotatedChild = rotated.addButton(0, 0, 10, 20, "rotated", null);
        GlassesTypedSnapshot clipSnapshot = decode(clipping);
        assertEquals(clipped.getId(), ClientGlassesWidgetRouter.findEntry(clipSnapshot, 320, 180, 45, 45).id);
        assertNull(ClientGlassesWidgetRouter.findEntry(clipSnapshot, 320, 180, 35, 45));
        assertNull(ClientGlassesWidgetRouter.findEntry(clipSnapshot, 320, 180, 75, 45));
        assertEquals(
            rotatedChild.getId(),
            ClientGlassesWidgetRouter.findWidget(7L, clipSnapshot, null, 320, 180, -5, 5)
                .getWidgetId());

        assertNull(ClientGlassesWidgetRouter.findEntry(null, 320, 180, 0, 0));
        assertNull(ClientGlassesWidgetRouter.findWidget(7L, null, null, 320, 180, 0, 0));
        assertNull(ClientGlassesWidgetRouter.findById(null, 1));
        assertEquals(clipped.getId(), ClientGlassesWidgetRouter.findById(clipSnapshot, clipped.getId()).id);
        assertNull(ClientGlassesWidgetRouter.findById(clipSnapshot, 999));

        GlassesSurface shapes = new GlassesSurface(7L);
        TextObject text = shapes.addText(0, 0, "ab", null);
        shapes.addLine(20, 30, 30, 40, null);
        shapes.addItemIcon(50, 0, "minecraft:stone", null, null);
        shapes.addTriangle(80, 0, 90, 0, 85, 10, null);
        GlassesTypedSnapshot shapeSnapshot = decode(shapes);
        assertEquals(text.getId(), ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 5, 5).id);
        assertNull(ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 20, 5));
        assertEquals(
            GlassesObjectEntry.LINE,
            ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 22, 32).type);
        assertNull(ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 35, 32));
        assertEquals(
            GlassesObjectEntry.ITEM_ICON,
            ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 55, 5).type);
        assertNull(ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 70, 5));
        assertEquals(
            GlassesObjectEntry.TRIANGLE,
            ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 85, 5).type);
        assertNull(ClientGlassesWidgetRouter.findEntry(shapeSnapshot, 320, 180, 95, 5));

        GlassesObjectEntry orphan = new GlassesObjectEntry(
            GlassesObjectEntry.BOX,
            50,
            0.0F,
            true,
            0xFFFFFF,
            1.0F,
            0,
            0,
            0.0F,
            0.0F,
            10.0F,
            10.0F,
            0.0F,
            0.0F,
            null,
            null,
            0,
            0.0F,
            true,
            0xFFFFFF,
            1.0F,
            0,
            null,
            null,
            null,
            99,
            false,
            false,
            0);
        GlassesTypedSnapshot orphanSnapshot = new GlassesTypedSnapshot(
            7L,
            GlassesSurfaceType.GLOBAL,
            1,
            Collections.singletonList(orphan));
        assertEquals(50, ClientGlassesWidgetRouter.findEntry(orphanSnapshot, 320, 180, 5, 5).id);
    }

    @Test
    void routerApplyKeyHandlesNullWrongTypeAndCharacterBoundaries() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        GlassesObjectEntry field = surface.addTextField(0, 0, 20, 10, "ab", 2, null)
            .toEntry();
        ClientGlassesWidgetRouter.KeyEdit nullField = ClientGlassesWidgetRouter.applyKey(null, "ab", 'c', 0);
        assertFalse(nullField.isChanged());
        assertEquals("ab", nullField.getText());

        GlassesObjectEntry button = surface.addButton(0, 0, 20, 10, "OK", null)
            .toEntry();
        assertFalse(
            ClientGlassesWidgetRouter.applyKey(button, "ab", 'c', 0)
                .isChanged());

        for (char bad : new char[] { '\u0000', '\n', '\u007F', '\uD800', '\uDC00' }) {
            ClientGlassesWidgetRouter.KeyEdit rejected = ClientGlassesWidgetRouter.applyKey(field, "ab", bad, 0);
            assertFalse(rejected.isChanged());
            assertFalse(rejected.isRejected());
            assertEquals("ab", rejected.getText());
        }

        ClientGlassesWidgetRouter.KeyEdit singleBackspace = ClientGlassesWidgetRouter
            .applyKey(field, "a", '\b', ClientGlassesWidgetRouter.KEY_BACKSPACE);
        assertTrue(singleBackspace.isChanged());
        assertEquals("", singleBackspace.getText());
        ClientGlassesWidgetRouter.KeyEdit nullCurrent = ClientGlassesWidgetRouter.applyKey(field, null, 'x', 0);
        assertTrue(nullCurrent.isChanged());
        assertEquals("x", nullCurrent.getText());

        Config.glassesMaxWidgetInputBytes = 1;
        ClientGlassesWidgetRouter.KeyEdit ascii = ClientGlassesWidgetRouter.applyKey(field, "", 'a', 0);
        assertTrue(ascii.isChanged());
        ClientGlassesWidgetRouter.KeyEdit twoByte = ClientGlassesWidgetRouter.applyKey(field, "", '\u00E9', 0);
        assertFalse(twoByte.isChanged());
        assertTrue(twoByte.isRejected());
        Config.glassesMaxWidgetInputBytes = 1024;
        ClientGlassesWidgetRouter.KeyEdit full = ClientGlassesWidgetRouter.applyKey(field, "ab", 'c', 0);
        assertTrue(full.isRejected());
        assertFalse(full.isChanged());
    }

    @Test
    void appearanceHandlesNullEntriesAndComposesDisabledFocusAndActiveColors() throws Exception {
        assertFalse(GlassesWidgetAppearance.isWidget(null));
        assertFalse(GlassesWidgetAppearance.isFocused(1L, GlassesSurfaceType.GLOBAL, null));
        assertFalse(GlassesWidgetAppearance.isActive(1L, GlassesSurfaceType.GLOBAL, null));
        assertEquals("", GlassesWidgetAppearance.displayText(1L, GlassesSurfaceType.GLOBAL, null));
        assertEquals(0, GlassesWidgetAppearance.backgroundColor(null, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.labelColor(null, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.disabledOverlayColor(null, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.borderColor(1L, GlassesSurfaceType.GLOBAL, null, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(1L, GlassesSurfaceType.GLOBAL, null, 1.0F));

        GlassesSurface surface = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        ButtonObject button = surface.addButtonWithId(4, 0, 0, 20, 10, "OK", 0x112233);
        button.setOpacity(0.5D);
        button.setDisabled(true);
        GlassesObjectEntry disabled = surface.getById(4)
            .toEntry();
        assertEquals(0x112233, GlassesWidgetAppearance.backgroundColor(disabled, 0.5F) & 0xFFFFFF);
        assertEquals(64, GlassesWidgetAppearance.backgroundColor(disabled, 0.5F) >>> 24);
        int disabledLabel = GlassesWidgetAppearance.labelColor(disabled, 0.5F);
        assertEquals(0xA0A0A0, disabledLabel & 0xFFFFFF);
        assertEquals(45, disabledLabel >>> 24);
        int disabledOverlay = GlassesWidgetAppearance.disabledOverlayColor(disabled, 0.5F);
        assertEquals(0, disabledOverlay & 0xFFFFFF);
        assertEquals(29, disabledOverlay >>> 24);

        button.setDisabled(false);
        GlassesObjectEntry entry = surface.getById(4)
            .toEntry();
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.FOCUS,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                true,
                ""));
        assertTrue(GlassesWidgetAppearance.isFocused(7L, GlassesSurfaceType.GLOBAL, entry));
        assertTrue(GlassesWidgetAppearance.isActive(7L, GlassesSurfaceType.GLOBAL, entry));
        assertEquals(
            GlassesWidgetAppearance.FOCUS_COLOR & 0xFFFFFF,
            GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.GLOBAL, entry, 1.0F) & 0xFFFFFF);
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(7L, GlassesSurfaceType.GLOBAL, entry, 1.0F));

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(7L, GlassesWidgetStateMessage.BLUR, GlassesSurfaceType.GLOBAL, 4, false, ""));
        assertFalse(GlassesWidgetAppearance.isFocused(7L, GlassesSurfaceType.GLOBAL, entry));
        assertEquals(
            GlassesWidgetAppearance.ACTIVE_COLOR,
            GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.GLOBAL, entry, 1.0F) & 0xFFFFFF);
        int activeOverlay = GlassesWidgetAppearance.activeOverlayColor(7L, GlassesSurfaceType.GLOBAL, entry, 0.5F);
        assertEquals(GlassesWidgetAppearance.ACTIVE_COLOR, activeOverlay & 0xFFFFFF);
        assertEquals(13, activeOverlay >>> 24);

        ClientGlassesWidgetState.apply(
            new GlassesWidgetStateMessage(
                7L,
                GlassesWidgetStateMessage.ACTIVE,
                GlassesSurfaceType.GLOBAL,
                4,
                false,
                ""));
        assertEquals(0, GlassesWidgetAppearance.borderColor(7L, GlassesSurfaceType.GLOBAL, entry, 1.0F));
        assertEquals(0, GlassesWidgetAppearance.activeOverlayColor(7L, GlassesSurfaceType.GLOBAL, entry, 1.0F));

        GlassesObjectEntry noText = new GlassesObjectEntry(
            GlassesObjectEntry.BUTTON,
            9,
            0.0F,
            true,
            0xFFFFFF,
            1.0F,
            0,
            0,
            0.0F,
            0.0F,
            10.0F,
            10.0F,
            0.0F,
            0.0F,
            null,
            null,
            0);
        assertEquals("", GlassesWidgetAppearance.displayText(7L, GlassesSurfaceType.GLOBAL, noText));
        assertEquals(GlassesWidgetAppearance.LABEL_COLOR, GlassesWidgetAppearance.labelColor(noText, 1.0F) & 0xFFFFFF);
    }

    private static GlassesTypedSnapshot decode(GlassesSurface surface) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 1, buffer);
        return GlassesTypedSnapshotCodec.decode(buffer);
    }
}
