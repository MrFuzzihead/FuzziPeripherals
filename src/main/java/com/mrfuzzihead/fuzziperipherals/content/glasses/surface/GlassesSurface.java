package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** Terminal-keyed drawable surface shared by all hosts. */
@ScriptObject
public final class GlassesSurface {

    private final long terminalId;
    private final GlassesSurfaceType type;
    private final UUID owner;
    private final Map<Integer, GlassesObject> objects = new LinkedHashMap<>();
    private int nextId = 1;
    private int relativeWidth;
    private int relativeHeight;
    private int revision;
    private boolean dirty;

    public GlassesSurface(long terminalId) {
        this(terminalId, GlassesSurfaceType.GLOBAL, null);
    }

    public GlassesSurface(long terminalId, GlassesSurfaceType type, UUID owner) {
        this.terminalId = terminalId;
        this.type = type == null ? GlassesSurfaceType.GLOBAL : type;
        this.owner = owner;
    }

    public long getTerminalId() {
        return terminalId;
    }

    public GlassesSurfaceType getType() {
        return type;
    }

    public UUID getOwner() {
        return owner;
    }

    public int getRevision() {
        return revision;
    }

    /** Virtual canvas width from the codec header. W4a.1 always reports 0. */
    public int getRelativeWidth() {
        return relativeWidth;
    }

    /** Virtual canvas height from the codec header. W4a.1 always reports 0. */
    public int getRelativeHeight() {
        return relativeHeight;
    }

    public synchronized int nextRevision() {
        return ++revision;
    }

    @ScriptCallable(name = "getType", description = "Get the surface type: global or private.", returnTypes = {})
    public String scriptGetType() {
        return type.name()
            .toLowerCase(java.util.Locale.ROOT);
    }

    @ScriptCallable(name = "addText", description = "Add a text object to this surface.", returnTypes = {})
    public TextObject addText(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "text", description = "Text to draw") String text,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        return addTextInGroup(0, x, y, text, color);
    }

    TextObject addTextInGroup(int parentId, double x, double y, String text, Integer color) throws LuaException {
        validatePosition(x, y);
        if (text == null) {
            text = "";
        }
        if (text.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(0);
            TextObject object = new TextObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                text,
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addBox", description = "Add a filled box to this surface.", returnTypes = {})
    public BoxObject addBox(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y, @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        return addBoxInGroup(0, x, y, width, height, color);
    }

    BoxObject addBoxInGroup(int parentId, double x, double y, double width, double height, Integer color)
        throws LuaException {
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Box size must be finite and non-negative");
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(0);
            BoxObject object = new BoxObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addLine", description = "Add a line to this surface.", returnTypes = {})
    public LineObject addLine(@Arg(name = "x1", description = "Start X") double x1,
        @Arg(name = "y1", description = "Start Y") double y1, @Arg(name = "x2", description = "End X") double x2,
        @Arg(name = "y2", description = "End Y") double y2,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        return addLineInGroup(0, x1, y1, x2, y2, color);
    }

    LineObject addLineInGroup(int parentId, double x1, double y1, double x2, double y2, Integer color)
        throws LuaException {
        validatePosition(x1, y1);
        validatePosition(x2, y2);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.LINE, 1);
            LineObject object = new LineObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x1),
                clampCoordinate(y1),
                clampCoordinate(x2),
                clampCoordinate(y2),
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addItemIcon", description = "Add an item icon to this surface.", returnTypes = {})
    public ItemIconObject addItemIcon(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "itemId", description = "Item registry name") String itemId,
        @Optionals @Arg(name = "damage", description = "Item damage/meta") Integer damage,
        @Optionals @Arg(name = "color", description = "Tint colour") Integer color) throws LuaException {
        return addItemIconInGroup(0, x, y, itemId, damage, color);
    }

    ItemIconObject addItemIconInGroup(int parentId, double x, double y, String itemId, Integer damage, Integer color)
        throws LuaException {
        validatePosition(x, y);
        if (itemId == null || itemId.trim()
            .isEmpty()) {
            throw new LuaException("Item id cannot be empty");
        }
        if (itemId.length() > 256) {
            throw new LuaException("Item id is too long");
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.ITEM_ICON);
            ItemIconObject object = new ItemIconObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                itemId.trim(),
                damage == null ? 0 : Math.max(0, damage),
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addGroup", description = "Add a transform-only group to this surface.", returnTypes = {})
    public GroupObject addGroup(@Arg(name = "x", description = "Parent-local X") double x,
        @Arg(name = "y", description = "Parent-local Y") double y) throws LuaException {
        return addGroupInGroup(0, x, y);
    }

    GroupObject addGroupInGroup(int parentId, double x, double y) throws LuaException {
        validatePosition(x, y);
        synchronized (this) {
            validateGroupParent(parentId);
            checkObjectCap(GlassesObjectEntry.GROUP);
            checkGroupCap();
            GroupObject object = new GroupObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                0,
                0,
                false);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addFrame", description = "Add a clipped frame to this surface.", returnTypes = {})
    public GroupObject addFrame(@Arg(name = "x", description = "Parent-local X") double x,
        @Arg(name = "y", description = "Parent-local Y") double y,
        @Arg(name = "width", description = "Clip width") double width,
        @Arg(name = "height", description = "Clip height") double height) throws LuaException {
        return addFrameInGroup(0, x, y, width, height);
    }

    GroupObject addFrameInGroup(int parentId, double x, double y, double width, double height) throws LuaException {
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Frame size must be finite and non-negative");
        }
        synchronized (this) {
            validateGroupParent(parentId);
            checkObjectCap(GlassesObjectEntry.GROUP);
            checkGroupCap();
            GroupObject object = new GroupObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                true);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "clear", description = "Remove every object from this surface.")
    public void clear() {
        synchronized (this) {
            objects.clear();
            dirty = true;
        }
    }

    @ScriptCallable(
        name = "remove",
        description = "Remove one object and any group descendants by id.",
        returnTypes = {})
    public boolean remove(@Arg(name = "id", description = "Object id") int id) {
        synchronized (this) {
            GlassesObject object = objects.get(id);
            if (object == null) {
                return false;
            }
            List<Integer> removed = new ArrayList<>();
            collectSubtree(id, removed);
            for (Integer removedId : removed) {
                objects.remove(removedId);
            }
            dirty = true;
            return true;
        }
    }

    private void collectSubtree(int id, List<Integer> out) {
        out.add(id);
        for (GlassesObject candidate : objects.values()) {
            if (candidate.getParentId() == id) {
                collectSubtree(candidate.getId(), out);
            }
        }
    }

    @ScriptCallable(name = "getById", description = "Get an object by id.", returnTypes = {})
    public GlassesObject getById(@Arg(name = "id", description = "Object id") int id) {
        synchronized (this) {
            return objects.get(id);
        }
    }

    @ScriptCallable(name = "getAllIds", description = "Get all object ids.", returnTypes = {})
    public List<Integer> getAllIds() {
        synchronized (this) {
            return new ArrayList<>(objects.keySet());
        }
    }

    public synchronized List<GlassesObject> getObjects() {
        return new ArrayList<>(objects.values());
    }

    public synchronized void markDirty() {
        dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        dirty = false;
    }

    /**
     * Topmost clickable object at a screen point. Traversal mirrors rendering: depth-first roots then children,
     * each level ordered by (z, id), with group translation/rotation and frame clipping applied.
     */
    public synchronized GlassesObject findHit(float screenX, float screenY) {
        GlassesObject[] best = new GlassesObject[1];
        float[] bestZ = new float[] { Float.NEGATIVE_INFINITY };
        int[] bestDepth = new int[] { -1 };
        for (GlassesObject object : sortedChildren(0)) {
            hitTest(object, screenX, screenY, best, bestZ, bestDepth, Float.NEGATIVE_INFINITY, 0);
        }
        return best[0];
    }

    private void hitTest(GlassesObject object, float x, float y, GlassesObject[] best, float[] bestZ, int[] bestDepth,
        float inheritedZ, int depth) {
        if (!object.getVisible()) {
            return;
        }
        if (object instanceof GroupObject) {
            GroupObject group = (GroupObject) object;
            float localX = x - group.getX();
            float localY = y - group.getY();
            double radians = Math.toRadians(-group.getRotation());
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            double rotatedX = localX * cos - localY * sin;
            double rotatedY = localX * sin + localY * cos;
            if (group.isClip() && (rotatedX < 0.0D || rotatedY < 0.0D
                || rotatedX > group.getWidth()
                || rotatedY > group.getHeight())) {
                return;
            }
            float effectiveZ = Math.max(inheritedZ, group.getZ());
            for (GlassesObject child : sortedChildren(group.getId())) {
                hitTest(child, (float) rotatedX, (float) rotatedY, best, bestZ, bestDepth, effectiveZ, depth + 1);
            }
            return;
        }
        GlassesObjectEntry entry = object.toEntry();
        if (!entry.clickable) {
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
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            for (int i = 0; i + 1 < entry.points.length; i += 2) {
                minX = Math.min(minX, entry.points[i]);
                minY = Math.min(minY, entry.points[i + 1]);
                maxX = Math.max(maxX, entry.points[i]);
                maxY = Math.max(maxY, entry.points[i + 1]);
            }
            left = minX;
            top = minY;
            width = maxX - minX;
            height = maxY - minY;
        } else if (entry.type == GlassesObjectEntry.ITEM_ICON) {
            width = 16.0F;
            height = 16.0F;
        }
        if (entry.anchorX == 1) {
            left -= width / 2.0F;
        } else if (entry.anchorX == 2) {
            left -= width;
        }
        if (entry.anchorY == 1) {
            top -= height / 2.0F;
        } else if (entry.anchorY == 2) {
            top -= height;
        }
        float centerX = left + width / 2.0F;
        float centerY = top + height / 2.0F;
        double radians = Math.toRadians(-entry.rotation);
        double dx = x - centerX;
        double dy = y - centerY;
        double localX = dx * Math.cos(radians) - dy * Math.sin(radians) + centerX;
        double localY = dx * Math.sin(radians) + dy * Math.cos(radians) + centerY;
        if (localX >= left && localX <= left + width && localY >= top && localY <= top + height) {
            float effectiveZ = Math.max(inheritedZ, entry.z);
            if (effectiveZ > bestZ[0] || (effectiveZ == bestZ[0] && depth > bestDepth[0])) {
                best[0] = object;
                bestZ[0] = effectiveZ;
                bestDepth[0] = depth;
            }
        }
    }

    /** Depth-first render order: roots and each group's children sorted by (z, id). */
    public synchronized List<GlassesObject> orderedObjects() {
        List<GlassesObject> result = new ArrayList<>(objects.size());
        for (GlassesObject root : sortedChildren(0)) {
            appendOrdered(root, result);
        }
        return result;
    }

    private void appendOrdered(GlassesObject object, List<GlassesObject> out) {
        out.add(object);
        if (object instanceof GroupObject) {
            for (GlassesObject child : sortedChildren(object.getId())) {
                appendOrdered(child, out);
            }
        }
    }

    public synchronized List<GlassesObject> getDirectChildren(int parentId) {
        return sortedChildren(parentId);
    }

    private List<GlassesObject> sortedChildren(int parentId) {
        List<GlassesObject> children = new ArrayList<>();
        for (GlassesObject object : objects.values()) {
            if (object.getParentId() == parentId) {
                children.add(object);
            }
        }
        children.sort(
            java.util.Comparator.comparingDouble(GlassesObject::getZ)
                .thenComparingInt(GlassesObject::getId));
        return children;
    }

    /** Effective visibility including hidden ancestor groups. */
    public synchronized boolean isEffectivelyVisible(GlassesObject object) {
        GlassesObject current = object;
        while (current != null) {
            if (!current.getVisible()) {
                return false;
            }
            current = current.getParentId() == 0 ? null : objects.get(current.getParentId());
        }
        return true;
    }

    /** Effective opacity: the product of the object opacity and every ancestor group opacity. */
    public synchronized float effectiveOpacity(GlassesObject object) {
        float opacity = 1.0F;
        GlassesObject current = object;
        while (current != null) {
            opacity *= current.getOpacity();
            current = current.getParentId() == 0 ? null : objects.get(current.getParentId());
        }
        return opacity;
    }

    public synchronized List<GlassesObjectEntry> snapshotObjects() {
        List<GlassesObjectEntry> result = new ArrayList<>(objects.size());
        for (GlassesObject object : objects.values()) {
            result.add(object.toEntry());
        }
        return result;
    }

    /** W0-compatible text-only view. */
    public synchronized List<GlassesTextEntry> snapshotTexts() {
        List<GlassesTextEntry> result = new ArrayList<>();
        for (GlassesObject object : objects.values()) {
            if (object instanceof TextObject) {
                TextObject text = (TextObject) object;
                result.add(
                    new GlassesTextEntry(
                        text.getId(),
                        text.getX(),
                        text.getY(),
                        text.getColor(),
                        text.getVisible(),
                        text.getText()));
            }
        }
        return result;
    }

    @ScriptCallable(name = "addGradientBox", description = "Add a two-colour box.", returnTypes = {})
    public GradientBoxObject addGradientBox(@Arg(name = "x") double x, @Arg(name = "y") double y,
        @Arg(name = "width") double width, @Arg(name = "height") double height, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2,
        @Optionals @Arg(name = "gradient") Integer gradient) throws LuaException {
        return addGradientBoxInGroup(0, x, y, width, height, color, color2, opacity2, gradient);
    }

    GradientBoxObject addGradientBoxInGroup(int parentId, double x, double y, double width, double height, int color,
        int color2, Double opacity2, Integer gradient) throws LuaException {
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0 || height < 0) {
            throw new LuaException("Box size must be finite and non-negative");
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.GRADIENT_BOX);
            GradientBoxObject object = new GradientBoxObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                color,
                color2,
                opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
                gradient == null ? 1 : gradient);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addTriangle", description = "Add a solid triangle.", returnTypes = {})
    public ShapeObject addTriangle(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return addShapeInGroup(
            0,
            GlassesObjectEntry.TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(name = "addGradientTriangle", description = "Add a gradient triangle.", returnTypes = {})
    public ShapeObject addGradientTriangle(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return addShapeInGroup(
            0,
            GlassesObjectEntry.GRADIENT_TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    @ScriptCallable(name = "addQuad", description = "Add a solid quad.", returnTypes = {})
    public ShapeObject addQuad(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Arg(name = "x3") double x3, @Arg(name = "y3") double y3,
        @Arg(name = "x4") double x4, @Arg(name = "y4") double y4, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return addShapeInGroup(
            0,
            GlassesObjectEntry.QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(name = "addGradientQuad", description = "Add a gradient quad.", returnTypes = {})
    public ShapeObject addGradientQuad(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Arg(name = "x4") double x4, @Arg(name = "y4") double y4,
        @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return addShapeInGroup(
            0,
            GlassesObjectEntry.GRADIENT_QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    @ScriptCallable(name = "addPolygon", description = "Add a solid polygon from a point table.", returnTypes = {})
    public ShapeObject addPolygon(@Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        return addShapeInGroup(
            0,
            GlassesObjectEntry.POLYGON,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(name = "addGradientPolygon", description = "Add a gradient polygon.", returnTypes = {})
    public ShapeObject addGradientPolygon(@Arg(name = "points") Object points, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return addShapeInGroup(
            0,
            GlassesObjectEntry.GRADIENT_POLYGON,
            parsePoints(points),
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    @ScriptCallable(name = "addLineStrip", description = "Add a solid line strip.", returnTypes = {})
    public ShapeObject addLineStrip(@Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        return addShapeInGroup(
            0,
            GlassesObjectEntry.LINE_STRIP,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(name = "addGradientLineStrip", description = "Add a gradient line strip.", returnTypes = {})
    public ShapeObject addGradientLineStrip(@Arg(name = "points") Object points, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return addShapeInGroup(
            0,
            GlassesObjectEntry.GRADIENT_LINE_STRIP,
            parsePoints(points),
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    @ScriptCallable(name = "addFluidIcon", description = "Add a fluid swatch.", returnTypes = {})
    public FluidIconObject addFluidIcon(@Arg(name = "x") double x, @Arg(name = "y") double y,
        @Arg(name = "width") double width, @Arg(name = "height") double height, @Arg(name = "fluidId") String fluidId,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return addFluidIconInGroup(0, x, y, width, height, fluidId, color);
    }

    FluidIconObject addFluidIconInGroup(int parentId, double x, double y, double width, double height, String fluidId,
        Integer color) throws LuaException {
        validatePosition(x, y);
        if (fluidId == null || fluidId.trim()
            .isEmpty()) {
            throw new LuaException("Fluid id cannot be empty");
        }
        if (!isFinite(width) || !isFinite(height) || width < 0 || height < 0) {
            throw new LuaException("Fluid icon size must be finite and non-negative");
        }
        if (fluidId.length() > 256) {
            throw new LuaException("Fluid id is too long");
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.FLUID_ICON);
            FluidIconObject object = new FluidIconObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                fluidId.trim(),
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(name = "addTexture", description = "Add a texture drawable to this surface.", returnTypes = {})
    public TextureObject addTexture(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y, @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "texture", description = "Texture as namespace:textures/... .png") String texture)
        throws LuaException {
        return addTextureInGroup(0, x, y, width, height, texture);
    }

    TextureObject addTextureInGroup(int parentId, double x, double y, double width, double height, String texture)
        throws LuaException {
        validatePosition(x, y);
        TextureObject.validateSize(width, height);
        String textureId = TextureObject.validateTextureId(texture);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.TEXTURE);
            TextureObject object = new TextureObject(
                this,
                allocateId(),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                textureId,
                0xFFFFFF);
            objects.put(object.getId(), object);
            return object;
        }
    }

    ShapeObject addTriangleInGroup(int parentId, double x1, double y1, double x2, double y2, double x3, double y3,
        Integer color) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    ShapeObject addGradientTriangleInGroup(int parentId, double x1, double y1, double x2, double y2, double x3,
        double y3, int color, int color2, Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.GRADIENT_TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    ShapeObject addQuadInGroup(int parentId, double x1, double y1, double x2, double y2, double x3, double y3,
        double x4, double y4, Integer color) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    ShapeObject addGradientQuadInGroup(int parentId, double x1, double y1, double x2, double y2, double x3, double y3,
        double x4, double y4, int color, int color2, Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.GRADIENT_QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    ShapeObject addPolygonInGroup(int parentId, Object points, Integer color) throws LuaException {
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.POLYGON,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    ShapeObject addGradientPolygonInGroup(int parentId, Object points, int color, int color2, Double opacity2)
        throws LuaException {
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.GRADIENT_POLYGON,
            parsePoints(points),
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    ShapeObject addLineStripInGroup(int parentId, Object points, Integer color) throws LuaException {
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.LINE_STRIP,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    ShapeObject addGradientLineStripInGroup(int parentId, Object points, int color, int color2, Double opacity2)
        throws LuaException {
        return addShapeInGroup(
            parentId,
            GlassesObjectEntry.GRADIENT_LINE_STRIP,
            parsePoints(points),
            color,
            color2,
            opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2)),
            1);
    }

    private ShapeObject addShapeInGroup(int parentId, int type, float[] points, int color, int color2, float opacity2,
        int gradient) throws LuaException {
        if (points.length < 4 || points.length % 2 != 0) {
            throw new LuaException("Shape needs at least two x/y points");
        }
        if (points.length / 2 > Config.glassesMaxPolygonPoints) {
            throw new LuaException("Shape has too many points");
        }
        for (float point : points) {
            if (Float.isNaN(point) || Float.isInfinite(point)) {
                throw new LuaException("Shape coordinates must be finite");
            }
        }
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(type, points.length / 2);
            ShapeObject object = new ShapeObject(
                this,
                allocateId(),
                parentId,
                type,
                points,
                color,
                color2,
                opacity2,
                gradient);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static float[] parsePoints(Object value) throws LuaException {
        java.util.List<Object> list = new java.util.ArrayList<>();
        if (isTable(value)) {
            int length = tableLength(value);
            for (int i = 1; i <= length; i++) {
                list.add(tableGet(value, i));
            }
        } else if (value instanceof java.util.Collection) {
            list.addAll((java.util.Collection<?>) value);
        } else {
            throw new LuaException("Points must be a table");
        }
        if (list.size() < 2) {
            throw new LuaException("Points must contain at least two x/y points");
        }
        float[] result = new float[list.size() * 2];
        for (int i = 0; i < list.size(); i++) {
            Object point = list.get(i);
            if (!isTable(point)) {
                throw new LuaException("Each point must be an {x=, y=} table");
            }
            Object x = tableGet(point, "x");
            Object y = tableGet(point, "y");
            if (x == null) {
                x = tableGet(point, 1);
            }
            if (y == null) {
                y = tableGet(point, 2);
            }
            if (!(x instanceof Number) || !(y instanceof Number)) {
                throw new LuaException("Point coordinates must be numbers");
            }
            double pointX = ((Number) x).doubleValue();
            double pointY = ((Number) y).doubleValue();
            if (!isFinite(pointX) || !isFinite(pointY)) {
                throw new LuaException("Shape coordinates must be finite");
            }
            result[i * 2] = clampCoordinate(pointX);
            result[i * 2 + 1] = clampCoordinate(pointY);
        }
        return result;
    }

    private static boolean isTable(Object value) {
        return value instanceof Map || isLuaTable(value);
    }

    private static boolean isLuaTable(Object value) {
        return value != null && value.getClass()
            .getName()
            .endsWith(".LuaTable");
    }

    private static int tableLength(Object value) {
        if (value instanceof Map) {
            return ((Map<?, ?>) value).size();
        }
        if (isLuaTable(value)) {
            Object length = invoke(value, "length", new Class<?>[0]);
            return length instanceof Number ? ((Number) length).intValue() : 0;
        }
        return 0;
    }

    private static Object tableGet(Object value, Object key) {
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (map.containsKey(key)) {
                return map.get(key);
            }
            if (key instanceof Number) {
                double wanted = ((Number) key).doubleValue();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (entry.getKey() instanceof Number && ((Number) entry.getKey()).doubleValue() == wanted) {
                        return entry.getValue();
                    }
                }
            }
            return null;
        }
        if (isLuaTable(value)) {
            Object raw;
            if (key instanceof Number) {
                raw = invoke(value, "rawget", new Class<?>[] { int.class }, ((Number) key).intValue());
            } else {
                raw = invoke(value, "rawget", new Class<?>[] { String.class }, String.valueOf(key));
            }
            return luaValueToJava(raw);
        }
        return null;
    }

    private static Object luaValueToJava(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (Boolean.TRUE.equals(invoke(value, "isNil", new Class<?>[0]))) {
                return null;
            }
            if (isLuaTable(value)) {
                return value;
            }
            if (Boolean.TRUE.equals(invoke(value, "isNumber", new Class<?>[0]))) {
                return invoke(value, "toDouble", new Class<?>[0]);
            }
            if (Boolean.TRUE.equals(invoke(value, "isString", new Class<?>[0]))) {
                return value.toString();
            }
            return value.toString();
        } catch (RuntimeException e) {
            return value.toString();
        }
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) {
        try {
            Method method = target.getClass()
                .getMethod(name, types);
            return method.invoke(target, args);
        } catch (Exception e) {
            return null;
        }
    }

    private int allocateId() throws LuaException {
        if (nextId <= 0 || nextId > Config.glassesMaxId) {
            throw new LuaException("Surface has reached its object id limit");
        }
        return nextId++;
    }

    private void validateChildParent(int parentId) throws LuaException {
        if (parentId == 0) {
            return;
        }
        GlassesObject parent = objects.get(parentId);
        if (!(parent instanceof GroupObject)) {
            throw new LuaException("Parent " + parentId + " is not a group");
        }
        if (countChildren(parentId) >= Config.glassesMaxChildrenPerGroup) {
            throw new LuaException("Group has reached its child limit");
        }
    }

    private void validateGroupParent(int parentId) throws LuaException {
        validateChildParent(parentId);
        if (parentId != 0 && groupDepth(parentId) + 1 > Config.glassesMaxGroupDepth) {
            throw new LuaException("Group nesting exceeds " + Config.glassesMaxGroupDepth + " levels");
        }
    }

    private int groupDepth(int groupId) {
        int depth = 0;
        int current = groupId;
        while (current != 0) {
            GlassesObject object = objects.get(current);
            if (!(object instanceof GroupObject)) {
                break;
            }
            depth++;
            current = object.getParentId();
        }
        return depth;
    }

    private int countChildren(int parentId) {
        int count = 0;
        for (GlassesObject object : objects.values()) {
            if (object.getParentId() == parentId) {
                count++;
            }
        }
        return count;
    }

    private void checkGroupCap() throws LuaException {
        int groups = 0;
        for (GlassesObject object : objects.values()) {
            if (object instanceof GroupObject) {
                groups++;
            }
        }
        if (groups >= Config.glassesMaxGroups) {
            throw new LuaException("Surface has reached its group limit");
        }
    }

    private void checkObjectCap(int type) throws LuaException {
        checkObjectCap(type, 0);
    }

    private void checkObjectCap(int type, int pendingLineSegments) throws LuaException {
        if (objects.size() >= Config.glassesMaxObjects) {
            throw new LuaException("Surface has reached its object limit");
        }
        int pendingLines = type == GlassesObjectEntry.LINE ? 1
            : type == GlassesObjectEntry.LINE_STRIP || type == GlassesObjectEntry.GRADIENT_LINE_STRIP
                ? Math.max(0, pendingLineSegments)
                : 0;
        if (pendingLines > 0) {
            int lines = 0;
            for (GlassesObject object : objects.values()) {
                if (object.getType() == GlassesObjectEntry.LINE) {
                    lines++;
                } else if (object instanceof ShapeObject) {
                    int shapeType = object.getType();
                    if (shapeType == GlassesObjectEntry.LINE_STRIP
                        || shapeType == GlassesObjectEntry.GRADIENT_LINE_STRIP) {
                        lines += ((ShapeObject) object).getPoints().length / 2;
                    }
                }
            }
            if (lines + pendingLines > Config.glassesMaxLines) {
                throw new LuaException("Surface has reached its line limit");
            }
        } else if (type == GlassesObjectEntry.ITEM_ICON) {
            int icons = 0;
            for (GlassesObject object : objects.values()) {
                if (object.getType() == GlassesObjectEntry.ITEM_ICON) {
                    icons++;
                }
            }
            if (icons >= Config.glassesMaxItemIcons) {
                throw new LuaException("Surface has reached its item-icon limit");
            }
        } else if (type == GlassesObjectEntry.FLUID_ICON) {
            int fluids = 0;
            for (GlassesObject object : objects.values()) {
                if (object.getType() == GlassesObjectEntry.FLUID_ICON) {
                    fluids++;
                }
            }
            if (fluids >= Config.glassesMaxFluidIcons) {
                throw new LuaException("Surface has reached its fluid-icon limit");
            }
        } else if (type == GlassesObjectEntry.TEXTURE) {
            int textures = 0;
            for (GlassesObject object : objects.values()) {
                if (object.getType() == GlassesObjectEntry.TEXTURE) {
                    textures++;
                }
            }
            if (textures >= Config.glassesMaxTextureObjects) {
                throw new LuaException("Surface has reached its texture limit");
            }
        }
        dirty = true;
    }

    private static void validateCoordinates(double... coordinates) throws LuaException {
        for (double coordinate : coordinates) {
            if (!isFinite(coordinate)) {
                throw new LuaException("Shape coordinates must be finite");
            }
        }
    }

    private static void validatePosition(double x, double y) throws LuaException {
        if (!isFinite(x) || !isFinite(y)) {
            throw new LuaException("Position must be finite");
        }
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static float clampCoordinate(double value) {
        double limit = Math.min(32768.0D, Config.glassesMaxComposedCoordinate);
        return (float) Math.max(-limit, Math.min(limit, value));
    }
}
