package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.nio.charset.StandardCharsets;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;

/**
 * Pure client-side single-line text editing model for a focused text field. It tracks the caret and selection anchor
 * in UTF-16 indices at code-point boundaries and applies navigation, selection, clipboard and editing keys while
 * enforcing the same code-point and UTF-8 byte caps as the server. Text mutations are reported to the server as whole
 * field values through the existing TEXT message; caret/selection state stays local.
 */
public final class GlassesTextEdit {

    public static final int KEY_BACKSPACE = ClientGlassesWidgetRouter.KEY_BACKSPACE;
    public static final int KEY_ENTER = ClientGlassesWidgetRouter.KEY_ENTER;
    public static final int KEY_NUMPAD_ENTER = ClientGlassesWidgetRouter.KEY_NUMPAD_ENTER;
    public static final int KEY_LEFT = ClientGlassesWidgetRouter.KEY_LEFT;
    public static final int KEY_RIGHT = ClientGlassesWidgetRouter.KEY_RIGHT;
    public static final int KEY_HOME = ClientGlassesWidgetRouter.KEY_HOME;
    public static final int KEY_END = ClientGlassesWidgetRouter.KEY_END;
    public static final int KEY_DELETE = ClientGlassesWidgetRouter.KEY_DELETE;
    public static final int KEY_A = ClientGlassesWidgetRouter.KEY_A;
    public static final int KEY_C = ClientGlassesWidgetRouter.KEY_C;
    public static final int KEY_V = ClientGlassesWidgetRouter.KEY_V;
    public static final int KEY_X = ClientGlassesWidgetRouter.KEY_X;

    public static final class Result {

        private final GlassesTextEdit state;
        private final boolean changed;
        private final boolean submit;
        private final boolean rejected;
        private final String clipboardToSet;

        private Result(GlassesTextEdit state, boolean changed, boolean submit, boolean rejected,
            String clipboardToSet) {
            this.state = state;
            this.changed = changed;
            this.submit = submit;
            this.rejected = rejected;
            this.clipboardToSet = clipboardToSet;
        }

        public GlassesTextEdit getState() {
            return state;
        }

        public boolean isChanged() {
            return changed;
        }

        public boolean isSubmit() {
            return submit;
        }

        public boolean isRejected() {
            return rejected;
        }

        public String getClipboardToSet() {
            return clipboardToSet;
        }
    }

    private final String text;
    private final int caret;
    private final int anchor;

    public GlassesTextEdit(String text, int caret, int anchor) {
        this.text = text == null ? "" : text;
        this.caret = clampBoundary(this.text, caret);
        this.anchor = clampBoundary(this.text, anchor);
    }

    public static GlassesTextEdit atEnd(String text) {
        String value = text == null ? "" : text;
        return new GlassesTextEdit(value, value.length(), value.length());
    }

    public String getText() {
        return text;
    }

    public int getCaret() {
        return caret;
    }

    public int getAnchor() {
        return anchor;
    }

    public int getSelectionStart() {
        return Math.min(caret, anchor);
    }

    public int getSelectionEnd() {
        return Math.max(caret, anchor);
    }

    public boolean hasSelection() {
        return caret != anchor;
    }

    public String getSelectedText() {
        return text.substring(getSelectionStart(), getSelectionEnd());
    }

    public GlassesTextEdit withCaret(int newCaret) {
        return new GlassesTextEdit(text, newCaret, newCaret);
    }

    public GlassesTextEdit withCaret(int newCaret, boolean keepAnchor) {
        return new GlassesTextEdit(text, newCaret, keepAnchor ? anchor : newCaret);
    }

    public GlassesTextEdit withSelection(int newCaret, int newAnchor) {
        return new GlassesTextEdit(text, newCaret, newAnchor);
    }

    /** Clamp an index to a valid UTF-16 boundary without splitting a surrogate pair. */
    public static int clampBoundary(String text, int index) {
        String value = text == null ? "" : text;
        if (index <= 0) {
            return 0;
        }
        if (index >= value.length()) {
            return value.length();
        }
        if (Character.isLowSurrogate(value.charAt(index)) && Character.isHighSurrogate(value.charAt(index - 1))) {
            return index - 1;
        }
        if (Character.isHighSurrogate(value.charAt(index)) && index + 1 < value.length()
            && Character.isLowSurrogate(value.charAt(index + 1))) {
            // Keep the boundary before the pair when the caller landed inside it.
            return index;
        }
        return index;
    }

    public Result pressKey(GlassesObjectEntry field, int keyCode, char typedChar, boolean shift, boolean ctrl,
        String clipboard) {
        if (field == null || field.type != GlassesObjectEntry.TEXT_FIELD || field.disabled) {
            return unchanged();
        }
        if (keyCode == KEY_ENTER || keyCode == KEY_NUMPAD_ENTER) {
            return new Result(this, false, true, false, null);
        }
        if (ctrl) {
            return pressControlKey(field, keyCode, clipboard);
        }
        switch (keyCode) {
            case KEY_BACKSPACE:
                return backspace();
            case KEY_DELETE:
                return delete();
            case KEY_LEFT:
                return moveLeft(shift);
            case KEY_RIGHT:
                return moveRight(shift);
            case KEY_HOME:
                return moveHome(shift);
            case KEY_END:
                return moveEnd(shift);
            default:
                break;
        }
        if (typedChar < 32 || typedChar == 127
            || Character.isISOControl(typedChar)
            || Character.isSurrogate(typedChar)
            || Character.getType(typedChar) == Character.CONTROL) {
            return unchanged();
        }
        return replaceSelection(field, String.valueOf(typedChar), false);
    }

    private Result pressControlKey(GlassesObjectEntry field, int keyCode, String clipboard) {
        if (keyCode == KEY_A) {
            return new Result(new GlassesTextEdit(text, text.length(), 0), false, false, false, null);
        }
        if (keyCode == KEY_C) {
            if (!hasSelection()) {
                return unchanged();
            }
            return new Result(this, false, false, false, getSelectedText());
        }
        if (keyCode == KEY_X) {
            if (!hasSelection()) {
                return unchanged();
            }
            String selected = getSelectedText();
            int start = getSelectionStart();
            String newText = text.substring(0, start) + text.substring(getSelectionEnd());
            return new Result(
                new GlassesTextEdit(newText, start, start),
                !newText.equals(text),
                false,
                false,
                selected);
        }
        if (keyCode == KEY_V) {
            String sanitized = sanitizeClipboard(clipboard);
            if (sanitized.isEmpty()) {
                return unchanged();
            }
            return replaceSelection(field, sanitized, true);
        }
        return unchanged();
    }

    private Result backspace() {
        if (hasSelection()) {
            int start = getSelectionStart();
            String newText = text.substring(0, start) + text.substring(getSelectionEnd());
            return new Result(new GlassesTextEdit(newText, start, start), true, false, false, null);
        }
        if (caret <= 0) {
            return unchanged();
        }
        int start = previousBoundary(text, caret);
        String newText = text.substring(0, start) + text.substring(caret);
        return new Result(new GlassesTextEdit(newText, start, start), true, false, false, null);
    }

    private Result delete() {
        if (hasSelection()) {
            int start = getSelectionStart();
            String newText = text.substring(0, start) + text.substring(getSelectionEnd());
            return new Result(new GlassesTextEdit(newText, start, start), true, false, false, null);
        }
        if (caret >= text.length()) {
            return unchanged();
        }
        int end = nextBoundary(text, caret);
        String newText = text.substring(0, caret) + text.substring(end);
        return new Result(new GlassesTextEdit(newText, caret, caret), true, false, false, null);
    }

    private Result moveLeft(boolean shift) {
        if (!shift) {
            int position = hasSelection() ? getSelectionStart() : previousBoundary(text, caret);
            return new Result(new GlassesTextEdit(text, position, position), false, false, false, null);
        }
        int oldCaret = caret;
        int newCaret = previousBoundary(text, caret);
        int newAnchor = hasSelection() ? anchor : oldCaret;
        return new Result(new GlassesTextEdit(text, newCaret, newAnchor), false, false, false, null);
    }

    private Result moveRight(boolean shift) {
        if (!shift) {
            int position = hasSelection() ? getSelectionEnd() : nextBoundary(text, caret);
            return new Result(new GlassesTextEdit(text, position, position), false, false, false, null);
        }
        int oldCaret = caret;
        int newCaret = nextBoundary(text, caret);
        int newAnchor = hasSelection() ? anchor : oldCaret;
        return new Result(new GlassesTextEdit(text, newCaret, newAnchor), false, false, false, null);
    }

    private Result moveHome(boolean shift) {
        if (!shift) {
            return new Result(new GlassesTextEdit(text, 0, 0), false, false, false, null);
        }
        int newAnchor = hasSelection() ? anchor : caret;
        return new Result(new GlassesTextEdit(text, 0, newAnchor), false, false, false, null);
    }

    private Result moveEnd(boolean shift) {
        if (!shift) {
            return new Result(new GlassesTextEdit(text, text.length(), text.length()), false, false, false, null);
        }
        int newAnchor = hasSelection() ? anchor : caret;
        return new Result(new GlassesTextEdit(text, text.length(), newAnchor), false, false, false, null);
    }

    private Result replaceSelection(GlassesObjectEntry field, String insertion, boolean partialAllowed) {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        String prefix = text.substring(0, start);
        String suffix = text.substring(end);
        int maxLength = Math.max(1, field.maxLength);
        int maxBytes = Math.max(1, Config.glassesMaxWidgetInputBytes);
        String candidate = prefix + insertion + suffix;
        if (fits(candidate, maxLength, maxBytes)) {
            int newCaret = start + insertion.length();
            if (candidate.equals(text)) {
                return new Result(new GlassesTextEdit(candidate, newCaret, newCaret), false, false, false, null);
            }
            return new Result(new GlassesTextEdit(candidate, newCaret, newCaret), true, false, false, null);
        }
        if (!partialAllowed) {
            return new Result(this, false, false, true, null);
        }
        StringBuilder accepted = new StringBuilder();
        for (int i = 0; i < insertion.length();) {
            int codePoint = insertion.codePointAt(i);
            int charCount = Character.charCount(codePoint);
            String trial = accepted.toString() + insertion.substring(i, i + charCount);
            String trialCandidate = prefix + trial + suffix;
            if (!fits(trialCandidate, maxLength, maxBytes)) {
                break;
            }
            accepted.appendCodePoint(codePoint);
            i += charCount;
        }
        String newText = prefix + accepted + suffix;
        boolean rejected = accepted.length() < insertion.length();
        if (newText.equals(text)) {
            return new Result(this, false, false, rejected, null);
        }
        int newCaret = start + accepted.length();
        return new Result(new GlassesTextEdit(newText, newCaret, newCaret), true, false, rejected, null);
    }

    private static boolean fits(String candidate, int maxLength, int maxBytes) {
        return candidate.codePointCount(0, candidate.length()) <= maxLength
            && candidate.getBytes(StandardCharsets.UTF_8).length <= maxBytes;
    }

    /** Strip controls and invalid surrogates so pasted content remains valid single-line field text. */
    public static String sanitizeClipboard(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length();) {
            char current = raw.charAt(i);
            int codePoint;
            if (Character.isHighSurrogate(current)) {
                if (i + 1 >= raw.length() || !Character.isLowSurrogate(raw.charAt(i + 1))) {
                    i++;
                    continue;
                }
                codePoint = Character.toCodePoint(current, raw.charAt(i + 1));
                i += 2;
            } else if (Character.isLowSurrogate(current)) {
                i++;
                continue;
            } else {
                codePoint = current;
                i++;
            }
            if (codePoint < 32 || codePoint == 127
                || Character.isISOControl(codePoint)
                || Character.getType(codePoint) == Character.CONTROL) {
                continue;
            }
            out.appendCodePoint(codePoint);
        }
        return out.toString();
    }

    private static int previousBoundary(String text, int index) {
        if (index <= 0) {
            return 0;
        }
        int codePoint = text.codePointBefore(index);
        return index - Character.charCount(codePoint);
    }

    private static int nextBoundary(String text, int index) {
        if (index >= text.length()) {
            return text.length();
        }
        int codePoint = text.codePointAt(index);
        return index + Character.charCount(codePoint);
    }

    private Result unchanged() {
        return new Result(this, false, false, false, null);
    }
}
