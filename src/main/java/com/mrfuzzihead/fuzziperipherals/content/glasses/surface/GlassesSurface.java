package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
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
    private final Map<Integer, GlassesWorldObject> worldObjects = new LinkedHashMap<>();
    private java.util.function.IntConsumer removalListener;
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

    /** Register a callback notified after a widget object is removed from this surface. */
    public synchronized void setRemovalListener(java.util.function.IntConsumer listener) {
        removalListener = listener;
    }

    /** Virtual canvas width from the codec header; 0 when relative mode is off. */
    public int getRelativeWidth() {
        return relativeWidth;
    }

    /** Virtual canvas height from the codec header; 0 when relative mode is off. */
    public int getRelativeHeight() {
        return relativeHeight;
    }

    /** Whether a virtual canvas is configured. */
    public boolean isRelativeModeEnabled() {
        return GlassesCoordinates.hasCanvas(relativeWidth, relativeHeight);
    }

    /**
     * Enable the virtual canvas used by relative mode, or disable it.
     *
     * <p>
     * Passing no arguments, {@code nil, nil} or {@code 0, 0} disables relative mode. Any other pair must be two
     * positive integers no larger than {@code glassesMaxRelativeDimension}; anything else raises a Lua error and
     * leaves the previous canvas untouched. Disabling also clears the persisted canvas dimensions on the next
     * snapshot.
     * </p>
     */
    @ScriptCallable(
        name = "setRelativeMode",
        description = "Enable a virtual canvas of width x height, or pass 0,0 / nil,nil to disable it.")
    public void setRelativeMode(@Optionals @Arg(name = "width", description = "Virtual canvas width") Integer width,
        @Optionals @Arg(name = "height", description = "Virtual canvas height") Integer height) throws LuaException {
        boolean disable = (width == null || width == 0) && (height == null || height == 0);
        if (disable) {
            synchronized (this) {
                if (relativeWidth != 0 || relativeHeight != 0) {
                    relativeWidth = 0;
                    relativeHeight = 0;
                    markDirty();
                }
            }
            return;
        }
        if (width == null || height == null) {
            throw new LuaException("Relative mode needs both a width and a height");
        }
        if (width <= 0 || height <= 0) {
            throw new LuaException("Relative canvas dimensions must be positive");
        }
        if (width > Config.glassesMaxRelativeDimension || height > Config.glassesMaxRelativeDimension) {
            throw new LuaException("Relative canvas dimensions must not exceed " + Config.glassesMaxRelativeDimension);
        }
        synchronized (this) {
            relativeWidth = width;
            relativeHeight = height;
            markDirty();
        }
    }

    /** Lua-visible relative mode state: {@code false} or {@code true, width, height}. */
    @MultipleReturn
    @ScriptCallable(
        name = "isRelativeMode",
        description = "Return false, or true plus the virtual canvas width and height.",
        returnTypes = { com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType.BOOLEAN,
            com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType.NUMBER,
            com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType.NUMBER },
        validateReturn = false)
    public Object[] isRelativeMode() {
        synchronized (this) {
            if (!GlassesCoordinates.hasCanvas(relativeWidth, relativeHeight)) {
                return new Object[] { Boolean.FALSE };
            }
            return new Object[] { Boolean.TRUE, relativeWidth, relativeHeight };
        }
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
        return createText(0, parentId, x, y, text, color);
    }

    @ScriptCallable(
        name = "addTextWithId",
        description = "Add or update a text object by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public TextObject addTextWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "text", description = "Text to draw") String text,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        validatePosition(x, y);
        String value = validateTextValue(text);
        synchronized (this) {
            TextObject existing = existingAs(id, GlassesObjectEntry.TEXT, TextObject.class);
            if (existing != null) {
                existing.applyState(clampCoordinate(x), clampCoordinate(y), value, color == null ? 0xFFFFFF : color);
                return existing;
            }
        }
        return createText(id, 0, x, y, value, color);
    }

    private TextObject createText(int id, int parentId, double x, double y, String text, Integer color)
        throws LuaException {
        validatePosition(x, y);
        String value = validateTextValue(text);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(0);
            TextObject object = new TextObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                value,
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static String validateTextValue(String text) throws LuaException {
        String value = text == null ? "" : text;
        if (value.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        return value;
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
        return createBox(0, parentId, x, y, width, height, color);
    }

    @ScriptCallable(
        name = "addBoxWithId",
        description = "Add or update a box by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public BoxObject addBoxWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        validatePosition(x, y);
        validateBoxSize(width, height);
        synchronized (this) {
            BoxObject existing = existingAs(id, GlassesObjectEntry.BOX, BoxObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    color == null ? 0xFFFFFF : color);
                return existing;
            }
        }
        return createBox(id, 0, x, y, width, height, color);
    }

    private BoxObject createBox(int id, int parentId, double x, double y, double width, double height, Integer color)
        throws LuaException {
        validatePosition(x, y);
        validateBoxSize(width, height);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(0);
            BoxObject object = new BoxObject(
                this,
                allocateId(id),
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

    private static void validateBoxSize(double width, double height) throws LuaException {
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Box size must be finite and non-negative");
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
        return createLine(0, parentId, x1, y1, x2, y2, color);
    }

    @ScriptCallable(
        name = "addLineWithId",
        description = "Add or update a line by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public LineObject addLineWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x1", description = "Start X") double x1, @Arg(name = "y1", description = "Start Y") double y1,
        @Arg(name = "x2", description = "End X") double x2, @Arg(name = "y2", description = "End Y") double y2,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        validatePosition(x1, y1);
        validatePosition(x2, y2);
        synchronized (this) {
            LineObject existing = existingAs(id, GlassesObjectEntry.LINE, LineObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x1),
                    clampCoordinate(y1),
                    clampCoordinate(x2),
                    clampCoordinate(y2),
                    color == null ? 0xFFFFFF : color);
                return existing;
            }
        }
        return createLine(id, 0, x1, y1, x2, y2, color);
    }

    private LineObject createLine(int id, int parentId, double x1, double y1, double x2, double y2, Integer color)
        throws LuaException {
        validatePosition(x1, y1);
        validatePosition(x2, y2);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.LINE, 1);
            LineObject object = new LineObject(
                this,
                allocateId(id),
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
        return createItemIcon(0, parentId, x, y, itemId, damage, color);
    }

    @ScriptCallable(
        name = "addItemIconWithId",
        description = "Add or update an item icon by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ItemIconObject addItemIconWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "itemId", description = "Item registry name") String itemId,
        @Optionals @Arg(name = "damage", description = "Item damage/meta") Integer damage,
        @Optionals @Arg(name = "color", description = "Tint colour") Integer color) throws LuaException {
        validatePosition(x, y);
        String normalized = validateItemId(itemId);
        synchronized (this) {
            ItemIconObject existing = existingAs(id, GlassesObjectEntry.ITEM_ICON, ItemIconObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    normalized,
                    damage == null ? 0 : Math.max(0, damage),
                    color == null ? 0xFFFFFF : color);
                return existing;
            }
        }
        return createItemIcon(id, 0, x, y, normalized, damage, color);
    }

    private ItemIconObject createItemIcon(int id, int parentId, double x, double y, String itemId, Integer damage,
        Integer color) throws LuaException {
        validatePosition(x, y);
        String normalized = validateItemId(itemId);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.ITEM_ICON);
            ItemIconObject object = new ItemIconObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                normalized,
                damage == null ? 0 : Math.max(0, damage),
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static String validateItemId(String itemId) throws LuaException {
        if (itemId == null || itemId.trim()
            .isEmpty()) {
            throw new LuaException("Item id cannot be empty");
        }
        if (itemId.length() > 256) {
            throw new LuaException("Item id is too long");
        }
        return itemId.trim();
    }

    @ScriptCallable(name = "addGroup", description = "Add a transform-only group to this surface.", returnTypes = {})
    public GroupObject addGroup(@Arg(name = "x", description = "Parent-local X") double x,
        @Arg(name = "y", description = "Parent-local Y") double y) throws LuaException {
        return addGroupInGroup(0, x, y);
    }

    GroupObject addGroupInGroup(int parentId, double x, double y) throws LuaException {
        return createGroup(0, parentId, x, y, 0, 0, false);
    }

    @ScriptCallable(
        name = "addGroupWithId",
        description = "Add or update a transform-only group by id; a frame id becomes a plain group.",
        returnTypes = {})
    public GroupObject addGroupWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Parent-local X") double x,
        @Arg(name = "y", description = "Parent-local Y") double y) throws LuaException {
        validatePosition(x, y);
        synchronized (this) {
            GroupObject existing = existingAs(id, GlassesObjectEntry.GROUP, GroupObject.class);
            if (existing != null) {
                existing.applyState(clampCoordinate(x), clampCoordinate(y), 0, 0, false);
                return existing;
            }
        }
        return createGroup(id, 0, x, y, 0, 0, false);
    }

    private GroupObject createGroup(int id, int parentId, double x, double y, double width, double height, boolean clip)
        throws LuaException {
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Frame size must be finite and non-negative");
        }
        synchronized (this) {
            validateGroupParent(parentId);
            if (clip && hasRotatedAncestor(parentId)) {
                // Rendering scissors the frame as an axis-aligned box while hit-testing would use the rotated rect.
                throw new LuaException("Clipped frames cannot be nested under a rotated group");
            }
            checkObjectCap(GlassesObjectEntry.GROUP);
            checkGroupCap();
            GroupObject object = new GroupObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                clip);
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
        return createGroup(0, parentId, x, y, width, height, true);
    }

    @ScriptCallable(
        name = "addFrameWithId",
        description = "Add or update a clipped frame by id; a group id becomes a clipped frame.",
        returnTypes = {})
    public GroupObject addFrameWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Parent-local X") double x,
        @Arg(name = "y", description = "Parent-local Y") double y,
        @Arg(name = "width", description = "Clip width") double width,
        @Arg(name = "height", description = "Clip height") double height) throws LuaException {
        validatePosition(x, y);
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Frame size must be finite and non-negative");
        }
        synchronized (this) {
            GroupObject existing = existingAs(id, GlassesObjectEntry.GROUP, GroupObject.class);
            if (existing != null) {
                if (existing.getRotation() % 360.0F != 0.0F) {
                    // The codec rejects a clipped frame that is rotated, so never convert a rotated group in place.
                    throw new LuaException("Clipped frames cannot rotate");
                }
                if (hasRotatedAncestor(existing.getParentId())) {
                    throw new LuaException("Clipped frames cannot be nested under a rotated group");
                }
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    true);
                return existing;
            }
        }
        return createGroup(id, 0, x, y, width, height, true);
    }

    @ScriptCallable(name = "addButton", description = "Add an interactive button to this surface.", returnTypes = {})
    public ButtonObject addButton(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y, @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "label", description = "Button label") String label,
        @Optionals @Arg(name = "background", description = "Background color as 0xRRGGBB") Integer background)
        throws LuaException {
        return addButtonInGroup(0, x, y, width, height, label, background);
    }

    ButtonObject addButtonInGroup(int parentId, double x, double y, double width, double height, String label,
        Integer background) throws LuaException {
        return createButton(0, parentId, x, y, width, height, label, background);
    }

    @ScriptCallable(
        name = "addButtonWithId",
        description = "Add or update a button by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ButtonObject addButtonWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "label", description = "Button label") String label,
        @Optionals @Arg(name = "background", description = "Background color as 0xRRGGBB") Integer background)
        throws LuaException {
        requireWidgetsEnabled();
        WidgetObject.validatePosition(x, y);
        WidgetObject.validateSize(width, height);
        String normalized = validateButtonLabel(label);
        int color = background == null ? ButtonObject.DEFAULT_BACKGROUND : background;
        synchronized (this) {
            ButtonObject existing = existingAs(id, GlassesObjectEntry.BUTTON, ButtonObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    normalized,
                    color);
                return existing;
            }
        }
        return createButton(id, 0, x, y, width, height, normalized, color);
    }

    private ButtonObject createButton(int id, int parentId, double x, double y, double width, double height,
        String label, Integer background) throws LuaException {
        requireWidgetsEnabled();
        WidgetObject.validatePosition(x, y);
        WidgetObject.validateSize(width, height);
        String normalized = validateButtonLabel(label);
        int color = background == null ? ButtonObject.DEFAULT_BACKGROUND : background;
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.BUTTON);
            checkWidgetCap();
            ButtonObject object = new ButtonObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                normalized,
                color,
                false);
            objects.put(object.getId(), object);
            return object;
        }
    }

    @ScriptCallable(
        name = "addTextField",
        description = "Add an interactive text field to this surface.",
        returnTypes = {})
    public TextFieldObject addTextField(@Arg(name = "x", description = "Screen X") double x,
        @Arg(name = "y", description = "Screen Y") double y, @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "text", description = "Initial text") String text,
        @Optionals @Arg(name = "maxLength", description = "Maximum code points") Integer maxLength,
        @Optionals @Arg(name = "background", description = "Background color as 0xRRGGBB") Integer background)
        throws LuaException {
        return addTextFieldInGroup(0, x, y, width, height, text, maxLength, background);
    }

    TextFieldObject addTextFieldInGroup(int parentId, double x, double y, double width, double height, String text,
        Integer maxLength, Integer background) throws LuaException {
        return createTextField(0, parentId, x, y, width, height, text, maxLength, background);
    }

    @ScriptCallable(
        name = "addTextFieldWithId",
        description = "Add or update a text field by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public TextFieldObject addTextFieldWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "text", description = "Initial text") String text,
        @Optionals @Arg(name = "maxLength", description = "Maximum code points") Integer maxLength,
        @Optionals @Arg(name = "background", description = "Background color as 0xRRGGBB") Integer background)
        throws LuaException {
        requireWidgetsEnabled();
        WidgetObject.validatePosition(x, y);
        WidgetObject.validateSize(width, height);
        int limit = WidgetObject.validateMaxLength(maxLength, "Text field");
        String normalized = WidgetObject.validateWidgetText(text, limit, "Text field text");
        int color = background == null ? TextFieldObject.DEFAULT_BACKGROUND : background;
        synchronized (this) {
            TextFieldObject existing = existingAs(id, GlassesObjectEntry.TEXT_FIELD, TextFieldObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    normalized,
                    limit,
                    color);
                return existing;
            }
        }
        return createTextField(id, 0, x, y, width, height, normalized, limit, color);
    }

    private TextFieldObject createTextField(int id, int parentId, double x, double y, double width, double height,
        String text, Integer maxLength, Integer background) throws LuaException {
        requireWidgetsEnabled();
        WidgetObject.validatePosition(x, y);
        WidgetObject.validateSize(width, height);
        int limit = WidgetObject.validateMaxLength(maxLength, "Text field");
        String normalized = WidgetObject.validateWidgetText(text, limit, "Text field text");
        int color = background == null ? TextFieldObject.DEFAULT_BACKGROUND : background;
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.TEXT_FIELD);
            checkWidgetCap();
            TextFieldObject object = new TextFieldObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                normalized,
                limit,
                color,
                false);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static void requireWidgetsEnabled() throws LuaException {
        if (!Config.glassesWidgetsEnabled) {
            throw new LuaException("Glasses widgets are disabled");
        }
    }

    private static String validateButtonLabel(String label) throws LuaException {
        return WidgetObject.validateWidgetText(label, Math.max(1, Config.glassesMaxWidgetLabelLength), "Button label");
    }

    private void checkWidgetCap() throws LuaException {
        int widgets = 0;
        for (GlassesObject object : objects.values()) {
            if (object instanceof WidgetObject) {
                widgets++;
            }
        }
        if (widgets >= Config.glassesMaxWidgets) {
            throw new LuaException("Surface has reached its widget limit");
        }
    }

    @ScriptCallable(name = "clear", description = "Remove every object from this surface.")
    public void clear() {
        synchronized (this) {
            List<Integer> widgets = new ArrayList<>();
            for (GlassesObject object : objects.values()) {
                if (object instanceof WidgetObject) {
                    widgets.add(object.getId());
                }
            }
            objects.clear();
            worldObjects.clear();
            dirty = true;
            if (removalListener != null) {
                for (Integer widgetId : widgets) {
                    removalListener.accept(widgetId);
                }
            }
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
                GlassesWorldObject worldObject = worldObjects.get(id);
                if (worldObject == null) {
                    return false;
                }
                List<Integer> removedWorld = new ArrayList<>();
                collectWorldSubtree(id, removedWorld);
                for (Integer removedId : removedWorld) {
                    worldObjects.remove(removedId);
                }
                dirty = true;
                return true;
            }
            List<Integer> removed = new ArrayList<>();
            collectSubtree(id, removed);
            List<Integer> removedWidgets = new ArrayList<>();
            for (Integer removedId : removed) {
                GlassesObject removedObject = objects.remove(removedId);
                if (removedObject instanceof WidgetObject) {
                    removedWidgets.add(removedId);
                }
            }
            dirty = true;
            if (removalListener != null) {
                for (Integer widgetId : removedWidgets) {
                    removalListener.accept(widgetId);
                }
            }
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

    private void collectWorldSubtree(int id, List<Integer> out) {
        out.add(id);
        for (GlassesWorldObject candidate : worldObjects.values()) {
            if (candidate.getParentId() == id) {
                collectWorldSubtree(candidate.getId(), out);
            }
        }
    }

    @ScriptCallable(
        name = "clearElement",
        description = "Remove one object and any group descendants by id.",
        returnTypes = { com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType.BOOLEAN })
    public boolean clearElement(@Arg(name = "id", description = "Object id") int id) {
        return remove(id);
    }

    @ScriptCallable(name = "getById", description = "Get an object by id.", returnTypes = {})
    public GlassesObject getById(@Arg(name = "id", description = "Object id") int id) {
        synchronized (this) {
            return objects.get(id);
        }
    }

    @ScriptCallable(name = "getAllIds", description = "Get all 2D and world object ids.", returnTypes = {})
    public List<Integer> getAllIds() {
        synchronized (this) {
            List<Integer> ids = new ArrayList<>(objects.size() + worldObjects.size());
            ids.addAll(objects.keySet());
            ids.addAll(worldObjects.keySet());
            return ids;
        }
    }

    @ScriptCallable(name = "getWorldById", description = "Get a world object by id.", returnTypes = {})
    public GlassesWorldObject getWorldById(@Arg(name = "id", description = "World object id") int id) {
        synchronized (this) {
            return worldObjects.get(id);
        }
    }

    public synchronized List<GlassesWorldObject> getWorldObjects() {
        return new ArrayList<>(worldObjects.values());
    }

    public synchronized List<GlassesWorldObject> getWorldChildren(int parentId) {
        List<GlassesWorldObject> children = new ArrayList<>();
        for (GlassesWorldObject object : worldObjects.values()) {
            if (object.getParentId() == parentId) {
                children.add(object);
            }
        }
        children.sort(
            (first, second) -> GlassesDrawOrder
                .compareDrawn(first.getOrder(), first.getId(), second.getOrder(), second.getId()));
        return children;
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
     * Topmost clickable object at a screen point. Traversal mirrors rendering exactly: a depth-first walk in the same
     * {@code (z, id)} draw order defined by {@link GlassesDrawOrder#OBJECT_ORDER}, with group translation/rotation and
     * frame clipping applied. The last visually drawn matching object wins, so a group's subtree paints at the
     * group's own order position instead of being reordered by a descendant's {@code z}.
     *
     * <p>
     * Deliberate W4a tie-break: for equal-{@code z} flat objects the higher id is drawn last and therefore wins the
     * hit. W2 returned the first inserted object; that contradicted the renderer and is replaced by draw order.
     * </p>
     */
    public synchronized GlassesObject findHit(float screenX, float screenY) {
        return findHit(screenX, screenY, 0, 0);
    }

    /**
     * Topmost clickable object at an actual client point.
     *
     * <p>
     * When relative mode is on and both actual dimensions are known, the point is converted into virtual canvas space
     * before the hierarchy is walked. Unknown actual dimensions ({@code 0}) fall back to treating the point as already
     * virtual, which keeps flat surfaces and unresolved terminals working.
     * </p>
     */
    public synchronized GlassesObject findHit(float screenX, float screenY, int actualWidth, int actualHeight) {
        float x = GlassesCoordinates.toVirtualX(screenX, relativeWidth, actualWidth);
        float y = GlassesCoordinates.toVirtualY(screenY, relativeHeight, actualHeight);
        GlassesObject[] best = new GlassesObject[1];
        for (GlassesObject object : sortedChildren(0)) {
            GlassesObjectEntry entry = GlassesCoordinates
                .resolveRootEntry(object.toEntry(), relativeWidth, relativeHeight);
            hitTest(object, entry, x, y, best);
        }
        return best[0];
    }

    /** Walk the subtree in draw order and remember the last match, which is the topmost painted object. */
    private void hitTest(GlassesObject object, GlassesObjectEntry entry, float x, float y, GlassesObject[] best) {
        if (!entry.visible) {
            return;
        }
        if (object instanceof GroupObject) {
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
            for (GlassesObject child : sortedChildren(entry.id)) {
                hitTest(child, child.toEntry(), (float) rotatedX, (float) rotatedY, best);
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
            best[0] = object;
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
            (first, second) -> GlassesDrawOrder
                .compareDrawn(first.getZ(), first.getId(), second.getZ(), second.getId()));
        return children;
    }

    /**
     * Whether any ancestor group of {@code objectId} is rotated, which makes AABB frame clipping disagree with hits.
     */
    boolean hasRotatedAncestor(int parentId) {
        int current = parentId;
        while (current != 0) {
            GlassesObject object = objects.get(current);
            if (object == null) {
                return false;
            }
            if (object.getRotation() % 360.0F != 0.0F) {
                return true;
            }
            current = object.getParentId();
        }
        return false;
    }

    /** Whether any group below {@code groupId} is a clipped frame. */
    boolean hasClippedDescendant(int groupId) {
        for (GlassesObject object : objects.values()) {
            if (object.getParentId() != groupId) {
                continue;
            }
            if (object instanceof GroupObject) {
                if (((GroupObject) object).isClip() || hasClippedDescendant(object.getId())) {
                    return true;
                }
            }
        }
        return false;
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

    public synchronized List<GlassesWorldEntry> snapshotWorldEntries() {
        List<GlassesWorldEntry> result = new ArrayList<>(worldObjects.size());
        for (GlassesWorldObject object : worldObjects.values()) {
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
        return createGradientBox(0, parentId, x, y, width, height, color, color2, opacity2, gradient);
    }

    @ScriptCallable(
        name = "addGradientBoxWithId",
        description = "Add or update a two-colour box by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public GradientBoxObject addGradientBoxWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "width") double width,
        @Arg(name = "height") double height, @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2, @Optionals @Arg(name = "gradient") Integer gradient)
        throws LuaException {
        validatePosition(x, y);
        validateBoxSize(width, height);
        synchronized (this) {
            GradientBoxObject existing = existingAs(id, GlassesObjectEntry.GRADIENT_BOX, GradientBoxObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    color,
                    color2,
                    normalizeOpacity2(opacity2),
                    gradient == null ? 1 : gradient);
                return existing;
            }
        }
        return createGradientBox(id, 0, x, y, width, height, color, color2, opacity2, gradient);
    }

    private GradientBoxObject createGradientBox(int id, int parentId, double x, double y, double width, double height,
        int color, int color2, Double opacity2, Integer gradient) throws LuaException {
        validatePosition(x, y);
        validateBoxSize(width, height);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.GRADIENT_BOX);
            GradientBoxObject object = new GradientBoxObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                color,
                color2,
                normalizeOpacity2(opacity2),
                gradient == null ? 1 : gradient);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static float normalizeOpacity2(Double opacity2) {
        return opacity2 == null ? 1.0F : (float) Math.max(0, Math.min(1, opacity2));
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

    @ScriptCallable(
        name = "addTriangleWithId",
        description = "Add or update a solid triangle by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addTriangleWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Arg(name = "x3") double x3, @Arg(name = "y3") double y3,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return upsertShape(
            id,
            GlassesObjectEntry.TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(
        name = "addGradientTriangleWithId",
        description = "Add or update a gradient triangle by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addGradientTriangleWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Arg(name = "x3") double x3, @Arg(name = "y3") double y3,
        @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3);
        return upsertShape(
            id,
            GlassesObjectEntry.GRADIENT_TRIANGLE,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3) },
            color,
            color2,
            normalizeOpacity2(opacity2),
            1);
    }

    @ScriptCallable(
        name = "addQuadWithId",
        description = "Add or update a solid quad by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addQuadWithId(@Arg(name = "id", description = "Object id") int id, @Arg(name = "x1") double x1,
        @Arg(name = "y1") double y1, @Arg(name = "x2") double x2, @Arg(name = "y2") double y2,
        @Arg(name = "x3") double x3, @Arg(name = "y3") double y3, @Arg(name = "x4") double x4,
        @Arg(name = "y4") double y4, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return upsertShape(
            id,
            GlassesObjectEntry.QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(
        name = "addGradientQuadWithId",
        description = "Add or update a gradient quad by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addGradientQuadWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Arg(name = "x3") double x3, @Arg(name = "y3") double y3,
        @Arg(name = "x4") double x4, @Arg(name = "y4") double y4, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        validateCoordinates(x1, y1, x2, y2, x3, y3, x4, y4);
        return upsertShape(
            id,
            GlassesObjectEntry.GRADIENT_QUAD,
            new float[] { clampCoordinate(x1), clampCoordinate(y1), clampCoordinate(x2), clampCoordinate(y2),
                clampCoordinate(x3), clampCoordinate(y3), clampCoordinate(x4), clampCoordinate(y4) },
            color,
            color2,
            normalizeOpacity2(opacity2),
            1);
    }

    @ScriptCallable(
        name = "addPolygonWithId",
        description = "Add or update a solid polygon by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addPolygonWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return upsertShape(
            id,
            GlassesObjectEntry.POLYGON,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(
        name = "addGradientPolygonWithId",
        description = "Add or update a gradient polygon by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addGradientPolygonWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "points") Object points, @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return upsertShape(
            id,
            GlassesObjectEntry.GRADIENT_POLYGON,
            parsePoints(points),
            color,
            color2,
            normalizeOpacity2(opacity2),
            1);
    }

    @ScriptCallable(
        name = "addLineStripWithId",
        description = "Add or update a solid line strip by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addLineStripWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return upsertShape(
            id,
            GlassesObjectEntry.LINE_STRIP,
            parsePoints(points),
            color == null ? 0xFFFFFF : color,
            0xFFFFFF,
            1.0F,
            0);
    }

    @ScriptCallable(
        name = "addGradientLineStripWithId",
        description = "Add or update a gradient line strip by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public ShapeObject addGradientLineStripWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "points") Object points, @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return upsertShape(
            id,
            GlassesObjectEntry.GRADIENT_LINE_STRIP,
            parsePoints(points),
            color,
            color2,
            normalizeOpacity2(opacity2),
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
        return createFluidIcon(0, parentId, x, y, width, height, fluidId, color);
    }

    @ScriptCallable(
        name = "addFluidIconWithId",
        description = "Add or update a fluid swatch by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public FluidIconObject addFluidIconWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "width") double width,
        @Arg(name = "height") double height, @Arg(name = "fluidId") String fluidId,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        validatePosition(x, y);
        String normalized = validateFluidId(fluidId);
        validateFluidSize(width, height);
        synchronized (this) {
            FluidIconObject existing = existingAs(id, GlassesObjectEntry.FLUID_ICON, FluidIconObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    normalized,
                    color == null ? 0xFFFFFF : color);
                return existing;
            }
        }
        return createFluidIcon(id, 0, x, y, width, height, normalized, color);
    }

    private FluidIconObject createFluidIcon(int id, int parentId, double x, double y, double width, double height,
        String fluidId, Integer color) throws LuaException {
        validatePosition(x, y);
        String normalized = validateFluidId(fluidId);
        validateFluidSize(width, height);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.FLUID_ICON);
            FluidIconObject object = new FluidIconObject(
                this,
                allocateId(id),
                parentId,
                clampCoordinate(x),
                clampCoordinate(y),
                clampCoordinate(width),
                clampCoordinate(height),
                normalized,
                color == null ? 0xFFFFFF : color);
            objects.put(object.getId(), object);
            return object;
        }
    }

    private static String validateFluidId(String fluidId) throws LuaException {
        if (fluidId == null || fluidId.trim()
            .isEmpty()) {
            throw new LuaException("Fluid id cannot be empty");
        }
        if (fluidId.length() > 256) {
            throw new LuaException("Fluid id is too long");
        }
        return fluidId.trim();
    }

    private static void validateFluidSize(double width, double height) throws LuaException {
        if (!isFinite(width) || !isFinite(height) || width < 0 || height < 0) {
            throw new LuaException("Fluid icon size must be finite and non-negative");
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
        return createTexture(0, parentId, x, y, width, height, texture);
    }

    @ScriptCallable(
        name = "addTextureWithId",
        description = "Add or update a texture drawable by id, keeping its identity, userdata and children.",
        returnTypes = {})
    public TextureObject addTextureWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Screen X") double x, @Arg(name = "y", description = "Screen Y") double y,
        @Arg(name = "width", description = "Width") double width,
        @Arg(name = "height", description = "Height") double height,
        @Arg(name = "texture", description = "Texture as namespace:textures/... .png") String texture)
        throws LuaException {
        validatePosition(x, y);
        TextureObject.validateSize(width, height);
        String textureId = TextureObject.validateTextureId(texture);
        synchronized (this) {
            TextureObject existing = existingAs(id, GlassesObjectEntry.TEXTURE, TextureObject.class);
            if (existing != null) {
                existing.applyState(
                    clampCoordinate(x),
                    clampCoordinate(y),
                    clampCoordinate(width),
                    clampCoordinate(height),
                    textureId,
                    0xFFFFFF);
                return existing;
            }
        }
        return createTexture(id, 0, x, y, width, height, textureId);
    }

    private TextureObject createTexture(int id, int parentId, double x, double y, double width, double height,
        String texture) throws LuaException {
        validatePosition(x, y);
        TextureObject.validateSize(width, height);
        String textureId = TextureObject.validateTextureId(texture);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(GlassesObjectEntry.TEXTURE);
            TextureObject object = new TextureObject(
                this,
                allocateId(id),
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
        return createShape(0, parentId, type, points, color, color2, opacity2, gradient);
    }

    private ShapeObject createShape(int id, int parentId, int type, float[] points, int color, int color2,
        float opacity2, int gradient) throws LuaException {
        validateShapePoints(points);
        synchronized (this) {
            validateChildParent(parentId);
            checkObjectCap(type, points.length / 2);
            ShapeObject object = new ShapeObject(
                this,
                allocateId(id),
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

    private ShapeObject upsertShape(int id, int type, float[] points, int color, int color2, float opacity2,
        int gradient) throws LuaException {
        validateShapePoints(points);
        synchronized (this) {
            ShapeObject existing = existingAs(id, type, ShapeObject.class);
            if (existing != null) {
                existing.applyState(points, color, color2, opacity2, gradient);
                return existing;
            }
        }
        return createShape(id, 0, type, points, color, color2, opacity2, gradient);
    }

    private static void validateShapePoints(float[] points) throws LuaException {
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

    @ScriptCallable(name = "addWorldRoot", description = "Add a wearer-relative world root.", returnTypes = {})
    public WorldRoot addWorldRoot(@Arg(name = "x", description = "Eye-relative X") double x,
        @Arg(name = "y", description = "Eye-relative Y") double y,
        @Arg(name = "z", description = "Eye-relative Z") double z,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        requireWorldEnabled();
        validateWorldRootArgs(x, y, z);
        int resolvedColor = resolveWorldColor(color);
        return createWorldRoot(0, x, y, z, resolvedColor);
    }

    @ScriptCallable(
        name = "addWorldRootWithId",
        description = "Add or update a world root by id, keeping its identity and children.",
        returnTypes = {})
    public WorldRoot addWorldRootWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "Eye-relative X") double x,
        @Arg(name = "y", description = "Eye-relative Y") double y,
        @Arg(name = "z", description = "Eye-relative Z") double z,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        requireWorldEnabled();
        validateWorldRootArgs(x, y, z);
        int resolvedColor = resolveWorldColor(color);
        synchronized (this) {
            WorldRoot existing = existingAsWorld(id, GlassesWorldEntry.WORLD_ROOT, WorldRoot.class);
            if (existing != null) {
                existing.applyState(x, y, z, resolvedColor);
                return existing;
            }
        }
        return createWorldRoot(id, x, y, z, resolvedColor);
    }

    @ScriptCallable(
        name = "addWorldAnchor",
        description = "Add a dimension-bound absolute world anchor.",
        returnTypes = {})
    public WorldAnchor addWorldAnchor(@Arg(name = "x", description = "World X") double x,
        @Arg(name = "y", description = "World Y") double y, @Arg(name = "z", description = "World Z") double z,
        @Arg(name = "dimension", description = "Dimension -128..127") int dimension,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        requireWorldEnabled();
        validateWorldAnchorArgs(x, y, z, dimension);
        int resolvedColor = resolveWorldColor(color);
        return createWorldAnchor(0, x, y, z, dimension, resolvedColor);
    }

    @ScriptCallable(
        name = "addWorldAnchorWithId",
        description = "Add or update a world anchor by id, keeping its identity and children.",
        returnTypes = {})
    public WorldAnchor addWorldAnchorWithId(@Arg(name = "id", description = "Object id") int id,
        @Arg(name = "x", description = "World X") double x, @Arg(name = "y", description = "World Y") double y,
        @Arg(name = "z", description = "World Z") double z,
        @Arg(name = "dimension", description = "Dimension -128..127") int dimension,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color) throws LuaException {
        requireWorldEnabled();
        validateWorldAnchorArgs(x, y, z, dimension);
        int resolvedColor = resolveWorldColor(color);
        synchronized (this) {
            WorldAnchor existing = existingAsWorld(id, GlassesWorldEntry.WORLD_ANCHOR, WorldAnchor.class);
            if (existing != null) {
                existing.applyState(x, y, z, dimension, resolvedColor);
                return existing;
            }
        }
        return createWorldAnchor(id, x, y, z, dimension, resolvedColor);
    }

    WorldGroup addWorldGroupInParent(int parentId, double x, double y, double z) throws LuaException {
        requireWorldEnabled();
        validateWorldLocalPosition(x, y, z);
        return createWorldGroup(0, parentId, x, y, z);
    }

    WorldGroup upsertWorldGroupInParent(int parentId, int id, double x, double y, double z) throws LuaException {
        requireWorldEnabled();
        validateWorldLocalPosition(x, y, z);
        synchronized (this) {
            WorldGroup existing = existingAsWorld(id, GlassesWorldEntry.WORLD_GROUP, WorldGroup.class);
            if (existing != null) {
                existing.applyState(x, y, z);
                return existing;
            }
        }
        return createWorldGroup(id, parentId, x, y, z);
    }

    WorldBox addWorldBoxInParent(int parentId, double x, double y, double z, double width, double height, double depth,
        Integer color, Double opacity) throws LuaException {
        requireWorldEnabled();
        validateWorldBoxArgs(x, y, z, width, height, depth);
        int resolvedColor = resolveWorldColor(color);
        double resolvedOpacity = resolveWorldOpacity(opacity);
        return createWorldBox(0, parentId, x, y, z, width, height, depth, resolvedColor, resolvedOpacity);
    }

    WorldBox upsertWorldBoxInParent(int parentId, int id, double x, double y, double z, double width, double height,
        double depth, Integer color, Double opacity) throws LuaException {
        requireWorldEnabled();
        validateWorldBoxArgs(x, y, z, width, height, depth);
        int resolvedColor = resolveWorldColor(color);
        double resolvedOpacity = resolveWorldOpacity(opacity);
        synchronized (this) {
            WorldBox existing = existingAsWorld(id, GlassesWorldEntry.WORLD_BOX, WorldBox.class);
            if (existing != null) {
                existing.applyState(x, y, z, width, height, depth, resolvedColor, resolvedOpacity);
                return existing;
            }
        }
        return createWorldBox(id, parentId, x, y, z, width, height, depth, resolvedColor, resolvedOpacity);
    }

    WorldLine addWorldLineInParent(int parentId, double x1, double y1, double z1, double x2, double y2, double z2,
        Integer color, Double thickness) throws LuaException {
        requireWorldEnabled();
        validateWorldLineArgs(x1, y1, z1, x2, y2, z2);
        int resolvedColor = resolveWorldColor(color);
        double resolvedThickness = resolveWorldThickness(thickness);
        return createWorldLine(0, parentId, x1, y1, z1, x2, y2, z2, resolvedColor, resolvedThickness);
    }

    WorldLine upsertWorldLineInParent(int parentId, int id, double x1, double y1, double z1, double x2, double y2,
        double z2, Integer color, Double thickness) throws LuaException {
        requireWorldEnabled();
        validateWorldLineArgs(x1, y1, z1, x2, y2, z2);
        int resolvedColor = resolveWorldColor(color);
        double resolvedThickness = resolveWorldThickness(thickness);
        synchronized (this) {
            WorldLine existing = existingAsWorld(id, GlassesWorldEntry.WORLD_LINE, WorldLine.class);
            if (existing != null) {
                existing.applyState(x1, y1, z1, x2, y2, z2, resolvedColor, resolvedThickness);
                return existing;
            }
        }
        return createWorldLine(id, parentId, x1, y1, z1, x2, y2, z2, resolvedColor, resolvedThickness);
    }

    WorldFrame addWorldFrameInParent(int parentId, double x, double y, double z, double widthPx, double heightPx,
        Double scale, Integer color, Double opacity) throws LuaException {
        requireWorldEnabled();
        validateWorldFrameArgs(x, y, z, widthPx, heightPx);
        int resolvedColor = resolveWorldColor(color);
        double resolvedOpacity = resolveWorldOpacity(opacity);
        double resolvedScale = resolveWorldScale(scale);
        return createWorldFrame(0, parentId, x, y, z, widthPx, heightPx, resolvedScale, resolvedColor, resolvedOpacity);
    }

    WorldFrame upsertWorldFrameInParent(int parentId, int id, double x, double y, double z, double widthPx,
        double heightPx, Double scale, Integer color, Double opacity) throws LuaException {
        requireWorldEnabled();
        validateWorldFrameArgs(x, y, z, widthPx, heightPx);
        int resolvedColor = resolveWorldColor(color);
        double resolvedOpacity = resolveWorldOpacity(opacity);
        double resolvedScale = resolveWorldScale(scale);
        synchronized (this) {
            WorldFrame existing = existingAsWorld(id, GlassesWorldEntry.WORLD_FRAME, WorldFrame.class);
            if (existing != null) {
                existing.applyState(x, y, z, widthPx, heightPx, resolvedScale, resolvedColor, resolvedOpacity);
                return existing;
            }
        }
        return createWorldFrame(
            id,
            parentId,
            x,
            y,
            z,
            widthPx,
            heightPx,
            resolvedScale,
            resolvedColor,
            resolvedOpacity);
    }

    private WorldRoot createWorldRoot(int id, double x, double y, double z, int color) throws LuaException {
        synchronized (this) {
            validateWorldRootDepth();
            checkWorldCap();
            int objectId = allocateId(id);
            WorldRoot object = new WorldRoot(this, objectId, x, y, z, color);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private WorldAnchor createWorldAnchor(int id, double x, double y, double z, int dimension, int color)
        throws LuaException {
        synchronized (this) {
            validateWorldRootDepth();
            checkWorldCap();
            int objectId = allocateId(id);
            WorldAnchor object = new WorldAnchor(this, objectId, x, y, z, dimension, color);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private WorldGroup createWorldGroup(int id, int parentId, double x, double y, double z) throws LuaException {
        synchronized (this) {
            validateWorldParent(parentId);
            checkWorldCap();
            int objectId = allocateId(id);
            WorldGroup object = new WorldGroup(this, objectId, parentId, x, y, z);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private WorldBox createWorldBox(int id, int parentId, double x, double y, double z, double width, double height,
        double depth, int color, double opacity) throws LuaException {
        synchronized (this) {
            validateWorldParent(parentId);
            checkWorldCap();
            int objectId = allocateId(id);
            WorldBox object = new WorldBox(this, objectId, parentId, x, y, z, width, height, depth, color, opacity);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private WorldLine createWorldLine(int id, int parentId, double x1, double y1, double z1, double x2, double y2,
        double z2, int color, double thickness) throws LuaException {
        synchronized (this) {
            validateWorldParent(parentId);
            checkWorldCap();
            int objectId = allocateId(id);
            WorldLine object = new WorldLine(this, objectId, parentId, x1, y1, z1, x2, y2, z2, color, thickness);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private WorldFrame createWorldFrame(int id, int parentId, double x, double y, double z, double widthPx,
        double heightPx, double scale, int color, double opacity) throws LuaException {
        synchronized (this) {
            validateWorldParent(parentId);
            checkWorldCap();
            int objectId = allocateId(id);
            WorldFrame object = new WorldFrame(
                this,
                objectId,
                parentId,
                x,
                y,
                z,
                widthPx,
                heightPx,
                scale,
                color,
                opacity);
            worldObjects.put(objectId, object);
            dirty = true;
            return object;
        }
    }

    private static void requireWorldEnabled() throws LuaException {
        if (!Config.glassesWorldEnabled) {
            throw new LuaException("Glasses world objects are disabled");
        }
    }

    private static void validateWorldRootArgs(double x, double y, double z) throws LuaException {
        validateWorldLocalPosition(x, y, z);
    }

    private static void validateWorldAnchorArgs(double x, double y, double z, int dimension) throws LuaException {
        GlassesWorldObject.validateWorldCoordinate(x, "X");
        GlassesWorldObject.validateWorldCoordinate(y, "Y");
        GlassesWorldObject.validateWorldCoordinate(z, "Z");
        GlassesWorldObject.validateDimension(dimension);
    }

    private static void validateWorldLocalPosition(double x, double y, double z) throws LuaException {
        GlassesWorldObject.validateLocalCoordinate(x, "X");
        GlassesWorldObject.validateLocalCoordinate(y, "Y");
        GlassesWorldObject.validateLocalCoordinate(z, "Z");
    }

    private static void validateWorldBoxArgs(double x, double y, double z, double width, double height, double depth)
        throws LuaException {
        validateWorldLocalPosition(x, y, z);
        GlassesWorldObject.validateNonNegativeExtent(width, "Width");
        GlassesWorldObject.validateNonNegativeExtent(height, "Height");
        GlassesWorldObject.validateNonNegativeExtent(depth, "Depth");
    }

    private static void validateWorldLineArgs(double x1, double y1, double z1, double x2, double y2, double z2)
        throws LuaException {
        validateWorldLocalPosition(x1, y1, z1);
        validateWorldLocalPosition(x2, y2, z2);
    }

    private static void validateWorldFrameArgs(double x, double y, double z, double widthPx, double heightPx)
        throws LuaException {
        validateWorldLocalPosition(x, y, z);
        GlassesWorldObject.validateFrameSize(widthPx, heightPx);
    }

    private static int resolveWorldColor(Integer color) {
        int value = color == null ? 0xFFFFFF : color;
        return GlassesWorldObject.normalizeColor(value);
    }

    private static double resolveWorldOpacity(Double opacity) throws LuaException {
        double value = opacity == null ? 1.0D : opacity;
        GlassesWorldObject.validateOpacity(value);
        return value;
    }

    private static double resolveWorldScale(Double scale) throws LuaException {
        double value = scale == null ? 1.0D : scale;
        GlassesWorldObject.validateScale(value);
        return value;
    }

    private static double resolveWorldThickness(Double thickness) throws LuaException {
        double value = thickness == null ? 1.0D : thickness;
        GlassesWorldObject.validateThickness(value);
        return value;
    }

    private static void validateWorldRootDepth() throws LuaException {
        if (Config.glassesMaxWorldDepth < 1) {
            throw new LuaException("World nesting exceeds " + Config.glassesMaxWorldDepth + " levels");
        }
    }

    private void checkWorldCap() throws LuaException {
        if (objects.size() + worldObjects.size() >= Config.glassesMaxObjects) {
            throw new LuaException("Surface has reached its object limit");
        }
        if (worldObjects.size() >= Config.glassesMaxWorldObjects) {
            throw new LuaException("Surface has reached its world object limit");
        }
    }

    private void validateWorldParent(int parentId) throws LuaException {
        GlassesWorldObject parent = worldObjects.get(parentId);
        if (!(parent instanceof WorldContainer)) {
            throw new LuaException("Parent " + parentId + " is not a world container");
        }
        if (countWorldChildren(parentId) >= Config.glassesMaxChildrenPerGroup) {
            throw new LuaException("World parent has reached its child limit");
        }
        int depth = worldDepth(parentId) + 1;
        if (depth > Config.glassesMaxWorldDepth) {
            throw new LuaException("World nesting exceeds " + Config.glassesMaxWorldDepth + " levels");
        }
    }

    private int worldDepth(int objectId) {
        int depth = 0;
        int current = objectId;
        while (current != 0) {
            GlassesWorldObject object = worldObjects.get(current);
            if (object == null) {
                break;
            }
            depth++;
            current = object.getParentId();
        }
        return depth;
    }

    private int countWorldChildren(int parentId) {
        int count = 0;
        for (GlassesWorldObject object : worldObjects.values()) {
            if (object.getParentId() == parentId) {
                count++;
            }
        }
        return count;
    }

    private <T extends GlassesWorldObject> T existingAsWorld(int id, int type, Class<T> expected) throws LuaException {
        validateExplicitId(id);
        if (objects.containsKey(id)) {
            throw new LuaException("Object id " + id + " is already used by a different object type");
        }
        GlassesWorldObject existing = worldObjects.get(id);
        if (existing == null) {
            return null;
        }
        if (existing.getType() != type || !expected.isInstance(existing)) {
            throw new LuaException("Object id " + id + " is already used by a different object type");
        }
        return expected.cast(existing);
    }

    private int allocateId(int explicitId) throws LuaException {
        if (explicitId == 0) {
            if (nextId <= 0 || nextId > Config.glassesMaxId) {
                throw new LuaException("Surface has reached its object id limit");
            }
            return nextId++;
        }
        if (explicitId < 0) {
            throw new LuaException("Object id must be positive");
        }
        if (explicitId > Config.glassesMaxId) {
            throw new LuaException("Object id must not exceed " + Config.glassesMaxId);
        }
        if (objects.containsKey(explicitId) || worldObjects.containsKey(explicitId)) {
            throw new LuaException("Object id " + explicitId + " is already in use");
        }
        if (explicitId >= nextId) {
            nextId = explicitId + 1;
        }
        return explicitId;
    }

    /**
     * Look up an object for an in-place update. A missing id returns {@code null} (create path); an id owned by another
     * type raises without touching the surface.
     */
    private <T extends GlassesObject> T existingAs(int id, int type, Class<T> expected) throws LuaException {
        validateExplicitId(id);
        GlassesObject existing = objects.get(id);
        if (existing == null) {
            if (worldObjects.containsKey(id)) {
                throw new LuaException("Object id " + id + " is already used by a different object type");
            }
            return null;
        }
        if (existing.getType() != type || !expected.isInstance(existing)) {
            throw new LuaException("Object id " + id + " is already used by a different object type");
        }
        return expected.cast(existing);
    }

    private static void validateExplicitId(int id) throws LuaException {
        if (id <= 0) {
            throw new LuaException("Object id must be positive");
        }
        if (id > Config.glassesMaxId) {
            throw new LuaException("Object id must not exceed " + Config.glassesMaxId);
        }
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
        if (objects.size() + worldObjects.size() >= Config.glassesMaxObjects) {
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
