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
    public static final int KEY_ENTER = 28;
    public static final int KEY_NUMPAD_ENTER = 156;

    private ClientGlassesWidgetRouter() {}

    /** A hit widget on a client snapshot. */
    public static final class Hit {

        private final long terminalId;
        private final GlassesSurfaceType surfaceType;
        private final GlassesObjectEntry entry;

        private Hit(long terminalId, GlassesSurfaceType surfaceType, GlassesObjectEntry entry) {
            this.terminalId = terminalId;
            this.surfaceType = surfaceType;
            this.entry = entry;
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
            GlassesObjectEntry entry = findEntry(snapshot, actualWidth, actualHeight, mouseX, mouseY);
            if (entry != null
                && (entry.type == GlassesObjectEntry.BUTTON || entry.type == GlassesObjectEntry.TEXT_FIELD)) {
                best = new Hit(terminalId, surfaceType, entry);
            } else if (entry != null) {
                // A non-widget drawable painted above a widget consumes the click, matching server hit dispatch.
                best = null;
            }
        }
        return best;
    }

    /** Topmost clickable, enabled object on one snapshot at an actual client point. */
    public static GlassesObjectEntry findEntry(GlassesTypedSnapshot snapshot, int actualWidth, int actualHeight,
        int mouseX, int mouseY) {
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
        GlassesObjectEntry[] best = new GlassesObjectEntry[1];
        for (GlassesObjectEntry root : roots) {
            GlassesObjectEntry resolved = GlassesCoordinates
                .resolveRootEntry(root, snapshot.relativeWidth, snapshot.relativeHeight);
            hitTest(resolved, children, x, y, best);
        }
        return best[0];
    }

    private static void hitTest(GlassesObjectEntry entry, Map<Integer, List<GlassesObjectEntry>> children, float x,
        float y, GlassesObjectEntry[] best) {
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
            best[0] = entry;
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
