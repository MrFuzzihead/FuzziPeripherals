package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;

/** Pure cursor, selection, clipboard and editing semantics for single-line W3b fields. */
class GlassesTextEditTest {

    private boolean oldEnabled;
    private int oldTextLength;
    private int oldInputBytes;

    @BeforeEach
    void saveConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
    }

    @Test
    void caretMovementHomeEndSelectionAndCollapseHandleCodePointBoundaries() {
        GlassesObjectEntry field = field("a\uD83D\uDE00b", 8);
        GlassesTextEdit state = new GlassesTextEdit(fieldText(field), 1, 1);

        GlassesTextEdit.Result right = state.pressKey(field, GlassesTextEdit.KEY_RIGHT, ' ', false, false, null);
        assertEquals(
            3,
            right.getState()
                .getCaret(),
            "right skips the whole emoji");
        assertEquals(
            3,
            right.getState()
                .getAnchor());

        GlassesTextEdit.Result shiftRight = right.getState()
            .pressKey(field, GlassesTextEdit.KEY_RIGHT, ' ', true, false, null);
        assertEquals(
            4,
            shiftRight.getState()
                .getCaret());
        assertEquals(
            3,
            shiftRight.getState()
                .getAnchor());
        assertTrue(
            shiftRight.getState()
                .hasSelection());
        assertEquals(
            "b",
            shiftRight.getState()
                .getSelectedText());

        GlassesTextEdit.Result collapseLeft = shiftRight.getState()
            .pressKey(field, GlassesTextEdit.KEY_LEFT, ' ', false, false, null);
        assertEquals(
            3,
            collapseLeft.getState()
                .getCaret());
        assertEquals(
            3,
            collapseLeft.getState()
                .getAnchor());
        assertFalse(
            collapseLeft.getState()
                .hasSelection());

        GlassesTextEdit.Result home = right.getState()
            .pressKey(field, GlassesTextEdit.KEY_HOME, ' ', false, false, null);
        assertEquals(
            0,
            home.getState()
                .getCaret());
        GlassesTextEdit.Result end = home.getState()
            .pressKey(field, GlassesTextEdit.KEY_END, ' ', false, false, null);
        assertEquals(
            4,
            end.getState()
                .getCaret());
        GlassesTextEdit.Result shiftHome = end.getState()
            .pressKey(field, GlassesTextEdit.KEY_HOME, ' ', true, false, null);
        assertEquals(
            0,
            shiftHome.getState()
                .getCaret());
        assertEquals(
            4,
            shiftHome.getState()
                .getAnchor());
        assertEquals(
            "a\uD83D\uDE00b",
            shiftHome.getState()
                .getSelectedText());

        GlassesTextEdit.Result collapseRight = new GlassesTextEdit("abc", 1, 3)
            .pressKey(field, GlassesTextEdit.KEY_RIGHT, ' ', false, false, null);
        assertEquals(
            3,
            collapseRight.getState()
                .getCaret());

        GlassesTextEdit.Result selectAll = end.getState()
            .pressKey(field, GlassesTextEdit.KEY_A, (char) 1, false, true, null);
        assertEquals(
            0,
            selectAll.getState()
                .getAnchor());
        assertEquals(
            4,
            selectAll.getState()
                .getCaret());
        assertEquals(
            "a\uD83D\uDE00b",
            selectAll.getState()
                .getSelectedText());
    }

    @Test
    void insertBackspaceDeleteAndSelectionReplacementRespectBounds() {
        GlassesObjectEntry field = field("abc", 8);
        GlassesTextEdit.Result insert = new GlassesTextEdit("abc", 1, 1).pressKey(field, 0, 'X', false, false, null);
        assertTrue(insert.isChanged());
        assertEquals(
            "aXbc",
            insert.getState()
                .getText());
        assertEquals(
            2,
            insert.getState()
                .getCaret());

        GlassesTextEdit.Result replace = new GlassesTextEdit("abcd", 3, 1).pressKey(field, 0, 'X', false, false, null);
        assertTrue(replace.isChanged());
        assertEquals(
            "aXd",
            replace.getState()
                .getText());
        assertEquals(
            2,
            replace.getState()
                .getCaret());
        assertFalse(
            replace.getState()
                .hasSelection());

        GlassesTextEdit.Result backspace = new GlassesTextEdit("a\uD83D\uDE00b", 3, 3)
            .pressKey(field, GlassesTextEdit.KEY_BACKSPACE, '\b', false, false, null);
        assertTrue(backspace.isChanged());
        assertEquals(
            "ab",
            backspace.getState()
                .getText());
        assertEquals(
            1,
            backspace.getState()
                .getCaret());

        GlassesTextEdit.Result backspaceSelection = new GlassesTextEdit("abcd", 3, 1)
            .pressKey(field, GlassesTextEdit.KEY_BACKSPACE, '\b', false, false, null);
        assertEquals(
            "ad",
            backspaceSelection.getState()
                .getText());
        assertEquals(
            1,
            backspaceSelection.getState()
                .getCaret());

        GlassesTextEdit.Result delete = new GlassesTextEdit("a\uD83D\uDE00b", 1, 1)
            .pressKey(field, GlassesTextEdit.KEY_DELETE, ' ', false, false, null);
        assertTrue(delete.isChanged());
        assertEquals(
            "ab",
            delete.getState()
                .getText());
        assertEquals(
            1,
            delete.getState()
                .getCaret());

        GlassesTextEdit.Result deleteSelection = new GlassesTextEdit("abcd", 1, 3)
            .pressKey(field, GlassesTextEdit.KEY_DELETE, ' ', false, false, null);
        assertEquals(
            "ad",
            deleteSelection.getState()
                .getText());
        assertEquals(
            1,
            deleteSelection.getState()
                .getCaret());

        GlassesTextEdit.Result atStart = new GlassesTextEdit("", 0, 0)
            .pressKey(field, GlassesTextEdit.KEY_BACKSPACE, '\b', false, false, null);
        assertFalse(atStart.isChanged());
        GlassesTextEdit.Result atEnd = new GlassesTextEdit("", 0, 0)
            .pressKey(field, GlassesTextEdit.KEY_DELETE, ' ', false, false, null);
        assertFalse(atEnd.isChanged());
    }

    @Test
    void capsRejectTypingAndTruncatePasteWhileRespectingSelection() {
        GlassesObjectEntry smallField = field("abcd", 4);
        GlassesTextEdit.Result full = new GlassesTextEdit("abcd", 4, 4)
            .pressKey(smallField, 0, 'e', false, false, null);
        assertFalse(full.isChanged());
        assertTrue(full.isRejected());
        assertEquals(
            "abcd",
            full.getState()
                .getText());

        GlassesTextEdit.Result replaceSelection = new GlassesTextEdit("abcd", 4, 1)
            .pressKey(smallField, 0, 'e', false, false, null);
        assertTrue(replaceSelection.isChanged());
        assertEquals(
            "ae",
            replaceSelection.getState()
                .getText());

        GlassesTextEdit.Result pasteTruncated = new GlassesTextEdit("ab", 2, 2)
            .pressKey(smallField, GlassesTextEdit.KEY_V, 'v', false, true, "cdef");
        assertTrue(pasteTruncated.isChanged());
        assertTrue(pasteTruncated.isRejected());
        assertEquals(
            "abcd",
            pasteTruncated.getState()
                .getText());

        GlassesTextEdit.Result pasteReplacesSelection = new GlassesTextEdit("abcd", 0, 4)
            .pressKey(smallField, GlassesTextEdit.KEY_V, 'v', false, true, "XYZ");
        assertTrue(pasteReplacesSelection.isChanged());
        assertEquals(
            "XYZ",
            pasteReplacesSelection.getState()
                .getText());
        assertEquals(
            3,
            pasteReplacesSelection.getState()
                .getCaret());

        Config.glassesMaxWidgetInputBytes = 3;
        GlassesObjectEntry byteField = field("", 8);
        GlassesTextEdit.Result ascii = new GlassesTextEdit("ab", 2, 2)
            .pressKey(byteField, GlassesTextEdit.KEY_V, 'v', false, true, "c\u00E9");
        assertTrue(ascii.isChanged());
        assertEquals(
            "abc",
            ascii.getState()
                .getText(),
            "2-byte character does not fit the byte cap");
    }

    @Test
    void clipboardCopyCutPasteAndSanitizationWork() {
        GlassesObjectEntry field = field("abcdef", 8);
        GlassesTextEdit selected = new GlassesTextEdit("abcdef", 4, 1);
        GlassesTextEdit.Result copy = selected.pressKey(field, GlassesTextEdit.KEY_C, 'c', false, true, null);
        assertFalse(copy.isChanged());
        assertEquals("bcd", copy.getClipboardToSet());
        assertEquals(
            "abcdef",
            copy.getState()
                .getText());

        GlassesTextEdit.Result copyEmpty = new GlassesTextEdit("abc", 1, 1)
            .pressKey(field, GlassesTextEdit.KEY_C, 'c', false, true, null);
        assertNull(copyEmpty.getClipboardToSet());

        GlassesTextEdit.Result cut = selected.pressKey(field, GlassesTextEdit.KEY_X, 'x', false, true, null);
        assertTrue(cut.isChanged());
        assertEquals(
            "aef",
            cut.getState()
                .getText());
        assertEquals(
            1,
            cut.getState()
                .getCaret());
        assertEquals("bcd", cut.getClipboardToSet());

        GlassesTextEdit.Result paste = new GlassesTextEdit("ad", 1, 1)
            .pressKey(field, GlassesTextEdit.KEY_V, 'v', false, true, "XY");
        assertTrue(paste.isChanged());
        assertEquals(
            "aXYd",
            paste.getState()
                .getText());
        assertEquals(
            3,
            paste.getState()
                .getCaret());

        GlassesTextEdit.Result pasteSanitized = new GlassesTextEdit("", 0, 0)
            .pressKey(field, GlassesTextEdit.KEY_V, 'v', false, true, "a\nb\t\u0007c\uD800d");
        assertTrue(pasteSanitized.isChanged());
        assertEquals(
            "abcd",
            pasteSanitized.getState()
                .getText());
        assertEquals("abcd", GlassesTextEdit.sanitizeClipboard("a\nb\t\u0007c\uD800d"));

        GlassesTextEdit.Result pasteEmpty = new GlassesTextEdit("abc", 1, 1)
            .pressKey(field, GlassesTextEdit.KEY_V, 'v', false, true, "\n\u0007\uD800");
        assertFalse(pasteEmpty.isChanged());
        assertNull(pasteEmpty.getClipboardToSet());
    }

    @Test
    void submitDisabledAndInvalidInputsAreSafe() {
        GlassesObjectEntry field = field("abc", 8);
        GlassesTextEdit.Result submit = new GlassesTextEdit("abc", 1, 1)
            .pressKey(field, GlassesTextEdit.KEY_ENTER, '\r', false, false, null);
        assertTrue(submit.isSubmit());
        assertFalse(submit.isChanged());
        assertEquals(
            1,
            submit.getState()
                .getCaret());
        assertTrue(
            new GlassesTextEdit("abc", 1, 1).pressKey(field, GlassesTextEdit.KEY_NUMPAD_ENTER, '\r', false, false, null)
                .isSubmit());

        GlassesObjectEntry disabled = disabledField("abc", 8);
        assertFalse(
            new GlassesTextEdit("abc", 1, 1).pressKey(disabled, 0, 'x', false, false, null)
                .isChanged());
        assertFalse(
            new GlassesTextEdit("abc", 1, 1).pressKey(null, 0, 'x', false, false, null)
                .isChanged());
        GlassesObjectEntry button = button();
        assertFalse(
            new GlassesTextEdit("abc", 1, 1).pressKey(button, 0, 'x', false, false, null)
                .isChanged());

        for (char bad : new char[] { '\u0000', '\n', '\u007F', '\uD800', '\uDC00' }) {
            GlassesTextEdit.Result rejected = new GlassesTextEdit("abc", 1, 1)
                .pressKey(field, 0, bad, false, false, null);
            assertFalse(rejected.isChanged());
            assertEquals(
                "abc",
                rejected.getState()
                    .getText());
        }
        assertFalse(
            new GlassesTextEdit("abc", 1, 1).pressKey(field, 99, 'x', false, true, null)
                .isChanged());
        assertEquals(3, new GlassesTextEdit("abc", 99, -5).getCaret());
        assertEquals(0, new GlassesTextEdit("abc", 99, -5).getAnchor());
        assertEquals(1, new GlassesTextEdit("a\uD83D\uDE00", 2, 2).getCaret(), "mid-surrogate clamps back");
    }

    private static String fieldText(GlassesObjectEntry entry) {
        return entry.text == null ? "" : entry.text;
    }

    private static GlassesObjectEntry field(String text, int maxLength) {
        return field(text, maxLength, false);
    }

    private static GlassesObjectEntry disabledField(String text, int maxLength) {
        return field(text, maxLength, true);
    }

    private static GlassesObjectEntry field(String text, int maxLength, boolean disabled) {
        GlassesSurface surface = new GlassesSurface(1L);
        try {
            GlassesObjectEntry entry = surface.addTextField(0, 0, 60, 12, text, maxLength, null)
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

    private static GlassesObjectEntry button() {
        GlassesSurface surface = new GlassesSurface(1L);
        try {
            return surface.addButton(0, 0, 40, 12, "OK", null)
                .toEntry();
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
