package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesCoordinates;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;

/**
 * Pure client-side widget hit-testing and text-key editing. No Minecraft or GL state is touched, so the capture
 * screen and unit tests share the exact same routing logic.
 */
public final class ClientGlassesWidgetRouter {

    public static final int KEY_BACKSPACE = 14;
    public static final int KEY_TAB = 15;
    public static final int KEY_ENTER = 28;
    public static final int KEY_NUMPAD_ENTER = 156;
    public static final int KEY_A = 30;
    public static final int KEY_X = 45;
    public static final int KEY_C = 46;
    public static final int KEY_V = 47;
    public static final int KEY_SPACE = 57;
    public static final int KEY_HOME = 199;
    public static final int KEY_LEFT = 203;
    public static final int KEY_RIGHT = 205;
    public static final int KEY_END = 207;
    public static final int KEY_DELETE = 211;

    private ClientGlassesWidgetRouter() {}

    /** A hit widget on a client snapshot. */
    public static final class Hit {

        private final long terminalId;
        private final GlassesSurfaceType surfaceType;
        private final GlassesObjectEntry entry;
        private final float localX;
        private final float localY;

        private Hit(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry, float localX,
            float localY) {
            this.terminalId = terminalId;
            this.surfaceType = surfaceType;
            this.entry = entry;
            this.localX = localX;
            this.localY = localY;
        }

        public long getTerminalId() {
            return terminalId;
        }

        public GlassesSurfaceType getSurfaceType() {
            return surfaceType;
        }

        public GlassesObjectEntry getEntry() {
            return entry;
        }

        public int getWidgetId() {
            return entry.id;
        }

        public int getType() {
            return entry.type;
        }

        public boolean isTextField() {
            return entry.type == GlassesObjectEntry.TEXT_FIELD;
        }

        /** X offset inside the widget's anchored rectangle, after group and widget rotation. */
        public float getLocalX() {
            return localX;
        }

        /** Y offset inside the widget's anchored rectangle, after group and widget rotation. */
        public float getLocalY() {
            return localY;
        }
    }

    private static final class EntryHit {

        private final GlassesObjectEntry entry;
        private final float localX;
        private final float localY;

        private EntryHit(GlassesObjectEntry entry, float localX, float localY) {
            this.entry = entry;
            this.localX = localX;
            this.localY = localY;
        }
    }

    /** Result of applying one key to a focused text field. */
    public static final class KeyEdit {

        private final String text;
        private final boolean changed;
        private final boolean submit;
        private final boolean rejected;

        private KeyEdit(String text, boolean changed, boolean submit, boolean rejected) {
            this.text = text;
            this.changed = changed;
            this.submit = submit;
            this.rejected = rejected;
        }

        public String getText() {
            return text;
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
    }

    /** Topmost interactive widget at a scaled client mouse point, or null when the click belongs to the backdrop. */
    public static Hit findWidget(long terminalId, GlassesTypedSnapshot global, GlassesTypedSnapshot privateSurface,
        int actualWidth, int actualHeight, int mouseX, int mouseY) {
        Hit best = null;
        for (GlassesSurfaceType surfaceType : GlassesDrawOrder.SURFACE_ORDER) {
            GlassesTypedSnapshot snapshot = surfaceType == GlassesSurfaceType.PRIVATE ? privateSurface : global;
            if (snapshot == null || snapshot.terminalId != terminalId) {
                continue;
            }
            EntryHit hit = findEntryHit(snapshot, actualWidth, actualHeight, mouseX, mouseY);
            if (hit != null
                && (hit.entry.type == GlassesObjectEntry.BUTTON || hit.entry.type == GlassesObjectEntry.TEXT_FIELD)) {
                best = new Hit(terminalId, surfaceType, hit.entry, hit.localX, hit.localY);
            } else if (hit != null) {
                // A non-widget drawable painted above a widget consumes the click, matching server hit dispatch.
                best = null;
            }
        }
        return best;
    }

    /** Topmost clickable, enabled object on one snapshot at an actual client point. */
    public static GlassesObjectEntry findEntry(GlassesTypedSnapshot snapshot, int actualWidth, int actualHeight,
        int mouseX, int mouseY) {
        EntryHit hit = findEntryHit(snapshot, actualWidth, actualHeight, mouseX, mouseY);
        return hit == null ? null : hit.entry;
    }

    private static EntryHit findEntryHit(GlassesTypedSnapshot snapshot, int actualWidth, int actualHeight, int mouseX,
        int mouseY) {
        if (snapshot == null) {
            return null;
        }
        Set<Integer> ids = new HashSet<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            ids.add(object.id);
        }
        Map<Integer, List<GlassesObjectEntry>> children = new HashMap<>();
        List<GlassesObjectEntry> roots = new ArrayList<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            if (object.parentId == 0 || !ids.contains(object.parentId)) {
                roots.add(object);
            } else {
                children.computeIfAbsent(object.parentId, ignored -> new ArrayList<>())
                    .add(object);
            }
        }
        Comparator<GlassesObjectEntry> order = GlassesDrawOrder.OBJECT_ORDER;
        roots.sort(order);
        for (List<GlassesObjectEntry> list : children.values()) {
            list.sort(order);
        }
        float x = GlassesCoordinates.toVirtualX(mouseX, snapshot.relativeWidth, actualWidth);
        float y = GlassesCoordinates.toVirtualY(mouseY, snapshot.relativeHeight, actualHeight);
        EntryHit[] best = new EntryHit[1];
        for (GlassesObjectEntry root : roots) {
            GlassesObjectEntry resolved = GlassesCoordinates
                .resolveRootEntry(root, snapshot.relativeWidth, snapshot.relativeHeight);
            hitTest(resolved, children, x, y, best);
        }
        return best[0];
    }

    private static void hitTest(GlassesObjectEntry entry, Map<Integer, List<GlassesObjectEntry>> children, float x,
        float y, EntryHit[] best) {
        if (!entry.visible) {
            return;
        }
        if (entry.type == GlassesObjectEntry.GROUP) {
            float localX = x - entry.x;
            float localY = y - entry.y;
            double radians = Math.toRadians(-entry.rotation);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            double rotatedX = localX * cos - localY * sin;
            double rotatedY = localX * sin + localY * cos;
            if (entry.clip
                && (rotatedX < 0.0D || rotatedY < 0.0D || rotatedX > entry.width || rotatedY > entry.height)) {
                return;
            }
            List<GlassesObjectEntry> list = children.get(entry.id);
            if (list != null) {
                for (GlassesObjectEntry child : list) {
                    hitTest(child, children, (float) rotatedX, (float) rotatedY, best);
                }
            }
            return;
        }
        if (!entry.clickable) {
            return;
        }
        if (entry.disabled
            && (entry.type == GlassesObjectEntry.BUTTON || entry.type == GlassesObjectEntry.TEXT_FIELD)) {
            return;
        }
        float width = entry.width;
        float height = entry.height;
        float left = entry.x;
        float top = entry.y;
        if (entry.type == GlassesObjectEntry.TEXT) {
            width = (entry.text == null ? 0 : entry.text.length()) * 6.0F;
            height = 8.0F;
        } else if (entry.type == GlassesObjectEntry.LINE) {
            left = Math.min(entry.x, entry.x2);
            top = Math.min(entry.y, entry.y2);
            width = Math.abs(entry.x2 - entry.x) + 3.0F;
            height = Math.abs(entry.y2 - entry.y) + 3.0F;
        } else if (entry.points != null && entry.points.length >= 4) {
            float[] pointBounds = GlassesGeometry.pointBounds(entry.points);
            left = pointBounds[0];
            top = pointBounds[1];
            width = pointBounds[2];
            height = pointBounds[3];
        } else if (entry.type == GlassesObjectEntry.ITEM_ICON) {
            width = 16.0F;
            height = 16.0F;
        }
        left += GlassesGeometry.anchorOffsetX(entry.anchorX, width);
        top += GlassesGeometry.anchorOffsetY(entry.anchorY, height);
        float centerX = left + width / 2.0F;
        float centerY = top + height / 2.0F;
        double radians = Math.toRadians(-entry.rotation);
        double dx = x - centerX;
        double dy = y - centerY;
        double localX = dx * Math.cos(radians) - dy * Math.sin(radians) + centerX;
        double localY = dx * Math.sin(radians) + dy * Math.cos(radians) + centerY;
        if (localX >= left && localX <= left + width && localY >= top && localY <= top + height) {
            best[0] = new EntryHit(entry, (float) localX - left, (float) localY - top);
        }
    }

    /** Find an entry by widget id within a client snapshot. */
    public static GlassesObjectEntry findById(GlassesTypedSnapshot snapshot, int widgetId) {
        if (snapshot == null) {
            return null;
        }
        for (GlassesObjectEntry entry : snapshot.objects) {
            if (entry.id == widgetId) {
                return entry;
            }
        }
        return null;
    }

    /** Ordered visible, enabled widgets across global then private surfaces. */
    public static List<GlassesWidgetFocus> focusableWidgets(long terminalId, GlassesTypedSnapshot global,
        GlassesTypedSnapshot privateSurface) {
        List<GlassesWidgetFocus> result = new ArrayList<>();
        for (GlassesSurfaceType surfaceType : GlassesDrawOrder.SURFACE_ORDER) {
            GlassesTypedSnapshot snapshot = surfaceType == GlassesSurfaceType.PRIVATE ? privateSurface : global;
            if (snapshot == null || snapshot.terminalId != terminalId) {
                continue;
            }
            collectFocusable(snapshot, surfaceType, terminalId, result);
        }
        return result;
    }

    /** Next/previous focusable widget with wrap-around, or null when none exist. */
    public static GlassesWidgetFocus nextFocus(long terminalId, GlassesTypedSnapshot global,
        GlassesTypedSnapshot privateSurface, GlassesWidgetFocus current, boolean reverse) {
        List<GlassesWidgetFocus> candidates = focusableWidgets(terminalId, global, privateSurface);
        if (candidates.isEmpty()) {
            return null;
        }
        int index = -1;
        if (current != null) {
            for (int i = 0; i < candidates.size(); i++) {
                if (current.matches(
                    terminalId,
                    candidates.get(i)
                        .getSurfaceType(),
                    candidates.get(i)
                        .getWidgetId())) {
                    index = i;
                    break;
                }
            }
        }
        if (index < 0) {
            return reverse ? candidates.get(candidates.size() - 1) : candidates.get(0);
        }
        int next = reverse ? (index - 1 + candidates.size()) % candidates.size() : (index + 1) % candidates.size();
        return candidates.get(next);
    }

    private static void collectFocusable(GlassesTypedSnapshot snapshot, GlassesSurfaceType surfaceType, long terminalId,
        List<GlassesWidgetFocus> result) {
        Set<Integer> ids = new HashSet<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            ids.add(object.id);
        }
        Map<Integer, List<GlassesObjectEntry>> children = new HashMap<>();
        List<GlassesObjectEntry> roots = new ArrayList<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            if (object.parentId == 0 || !ids.contains(object.parentId)) {
                roots.add(object);
            } else {
                children.computeIfAbsent(object.parentId, ignored -> new ArrayList<>())
                    .add(object);
            }
        }
        Comparator<GlassesObjectEntry> order = GlassesDrawOrder.OBJECT_ORDER;
        roots.sort(order);
        for (List<GlassesObjectEntry> list : children.values()) {
            list.sort(order);
        }
        for (GlassesObjectEntry root : roots) {
            collectFocusableNode(root, children, surfaceType, terminalId, result);
        }
    }

    private static void collectFocusableNode(GlassesObjectEntry entry, Map<Integer, List<GlassesObjectEntry>> children,
        GlassesSurfaceType surfaceType, long terminalId, List<GlassesWidgetFocus> result) {
        if (entry == null || !entry.visible) {
            return;
        }
        if (entry.type == GlassesObjectEntry.GROUP) {
            List<GlassesObjectEntry> nested = children.get(entry.id);
            if (nested != null) {
                for (GlassesObjectEntry child : nested) {
                    collectFocusableNode(child, children, surfaceType, terminalId, result);
                }
            }
            return;
        }
        if ((entry.type == GlassesObjectEntry.BUTTON || entry.type == GlassesObjectEntry.TEXT_FIELD) && entry.clickable
            && !entry.disabled) {
            result.add(new GlassesWidgetFocus(terminalId, surfaceType, entry.id));
        }
    }

    /** Convert a local field-pixel X coordinate into the nearest UTF-16 caret boundary. */
    public static int caretIndexAtX(String text, float localTextX, float maxWidth, TextWidth measure) {
        String value = text == null ? "" : text;
        if (value.isEmpty() || measure == null) {
            return 0;
        }
        float limit = Math.max(0.0F, maxWidth);
        float target = Math.max(0.0F, Math.min(limit, localTextX));
        int visibleEnd = 0;
        for (int index = 0; index < value.length();) {
            int next = index + Character.charCount(value.codePointAt(index));
            float width = measure.width(value.substring(0, next));
            if (width > limit) {
                break;
            }
            visibleEnd = next;
            index = next;
        }
        int bestIndex = 0;
        float bestDistance = Float.MAX_VALUE;
        for (int index = 0; index <= visibleEnd;) {
            float width = index == 0 ? 0.0F : measure.width(value.substring(0, index));
            float distance = Math.abs(width - target);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestIndex = index;
            }
            if (index >= visibleEnd) {
                break;
            }
            index += Character.charCount(value.codePointAt(index));
        }
        return bestIndex;
    }

    /** Minimal text measurement seam so cursor placement can be tested without a FontRenderer. */
    public interface TextWidth {

        int width(String text);
    }

    /** Apply a keyTyped event to one focused text field, enforcing code-point and UTF-8 input bounds. */
    public static KeyEdit applyKey(GlassesObjectEntry field, String currentText, char typedChar, int keyCode) {
        String current = currentText == null ? "" : currentText;
        if (field == null || field.type != GlassesObjectEntry.TEXT_FIELD || field.disabled) {
            return new KeyEdit(current, false, false, false);
        }
        if (keyCode == KEY_BACKSPACE) {
            if (current.isEmpty()) {
                return new KeyEdit(current, false, false, false);
            }
            int cut = current.codePointCount(0, current.length()) <= 1 ? 0
                : current.offsetByCodePoints(current.length(), -1);
            return new KeyEdit(current.substring(0, cut), true, false, false);
        }
        if (keyCode == KEY_ENTER || keyCode == KEY_NUMPAD_ENTER) {
            return new KeyEdit(current, false, true, false);
        }
        if (typedChar < 32 || typedChar == 127
            || Character.isISOControl(typedChar)
            || Character.isSurrogate(typedChar)) {
            return new KeyEdit(current, false, false, false);
        }
        String candidate = current + typedChar;
        int maxLength = Math.max(1, field.maxLength);
        int maxBytes = Math.max(1, Config.glassesMaxWidgetInputBytes);
        if (candidate.codePointCount(0, candidate.length()) > maxLength
            || candidate.getBytes(StandardCharsets.UTF_8).length > maxBytes) {
            return new KeyEdit(current, false, false, true);
        }
        return new KeyEdit(candidate, true, false, false);
    }
}
