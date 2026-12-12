package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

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
        validatePosition(x, y);
        if (text == null) {
            text = "";
        }
        if (text.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        synchronized (this) {
            checkObjectCap(0);
            TextObject object = new TextObject(
                this,
                nextId++,
                clamp(x),
                clamp(y),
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
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Box size must be finite and non-negative");
        }
        synchronized (this) {
            checkObjectCap(0);
            BoxObject object = new BoxObject(
                this,
                nextId++,
                clamp(x),
                clamp(y),
                clamp(width),
                clamp(height),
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
        validatePosition(x1, y1);
        validatePosition(x2, y2);
        synchronized (this) {
            checkObjectCap(GlassesObjectEntry.LINE);
            LineObject object = new LineObject(
                this,
                nextId++,
                clamp(x1),
                clamp(y1),
                clamp(x2),
                clamp(y2),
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
        validatePosition(x, y);
        if (itemId == null || itemId.trim()
            .isEmpty()) {
            throw new LuaException("Item id cannot be empty");
        }
        if (itemId.length() > 256) {
            throw new LuaException("Item id is too long");
        }
        synchronized (this) {
            checkObjectCap(GlassesObjectEntry.ITEM_ICON);
            ItemIconObject object = new ItemIconObject(
                this,
                nextId++,
                clamp(x),
                clamp(y),
                itemId.trim(),
                damage == null ? 0 : Math.max(0, damage),
                color == null ? 0xFFFFFF : color);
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

    @ScriptCallable(name = "remove", description = "Remove one object by id.", returnTypes = {})
    public boolean remove(@Arg(name = "id", description = "Object id") int id) {
        synchronized (this) {
            boolean removed = objects.remove(id) != null;
            if (removed) {
                dirty = true;
            }
            return removed;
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

    private void checkObjectCap(int type) throws LuaException {
        if (objects.size() >= Config.glassesMaxObjects) {
            throw new LuaException("Surface has reached its object limit");
        }
        if (type == GlassesObjectEntry.LINE) {
            int lines = 0;
            for (GlassesObject object : objects.values()) {
                if (object.getType() == GlassesObjectEntry.LINE) {
                    lines++;
                }
            }
            if (lines >= Config.glassesMaxLines) {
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
        }
        dirty = true;
    }

    private static void validatePosition(double x, double y) throws LuaException {
        if (!isFinite(x) || !isFinite(y)) {
            throw new LuaException("Position must be finite");
        }
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static float clamp(double value) {
        return (float) Math.max(-32768.0D, Math.min(32768.0D, value));
    }
}
