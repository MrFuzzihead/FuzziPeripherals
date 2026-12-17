package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;

import dan200.computercraft.api.lua.LuaException;

/** Shared drawable state. Concrete types add geometry and are marked @ScriptObject. */
public abstract class GlassesObject {

    protected final GlassesSurface surface;
    private final int id;
    @Property(readOnly = true, getterDesc = "Parent object id; 0 is a root object")
    private final int parentId;

    @Property(readOnly = true, getterDesc = "Draw order; higher values render above lower ones")
    private volatile float z;
    @Property(readOnly = true, getterDesc = "Whether the object is drawn")
    private volatile boolean visible = true;
    @Property(readOnly = true, getterDesc = "Colour as 0xRRGGBB")
    private volatile int color = 0xFFFFFF;
    @Property(readOnly = true, getterDesc = "Opacity from 0 to 1")
    private volatile float opacity = 1.0F;
    @Property(readOnly = true, getterDesc = "Horizontal anchor: 0 left, 1 center, 2 right")
    private volatile int anchorX;
    @Property(readOnly = true, getterDesc = "Vertical anchor: 0 top, 1 middle, 2 bottom")
    private volatile int anchorY;
    @Property(readOnly = true, getterDesc = "Rotation in degrees")
    private volatile float rotation;
    @Property(readOnly = true, getterDesc = "Whether mouse hit-testing may select this object")
    private volatile boolean clickable = true;
    @Property(type = ArgType.OBJECT, nullable = true, readOnly = true, getterDesc = "Server-only script userdata")
    private volatile Object userdata;

    protected GlassesObject(GlassesSurface surface, int id) {
        this(surface, id, 0);
    }

    protected GlassesObject(GlassesSurface surface, int id, int parentId) {
        this.surface = surface;
        this.id = id;
        this.parentId = parentId;
    }

    public int getId() {
        return id;
    }

    public int getParentId() {
        return parentId;
    }

    public float getZ() {
        return z;
    }

    public boolean getVisible() {
        return visible;
    }

    public int getColor() {
        return color;
    }

    public float getOpacity() {
        return opacity;
    }

    public int getAnchorX() {
        return anchorX;
    }

    public int getAnchorY() {
        return anchorY;
    }

    public float getRotation() {
        return rotation;
    }

    public boolean getClickable() {
        return clickable;
    }

    public Object getUserdata() {
        return userdata;
    }

    @ScriptCallable(name = "getId", description = "Get the stable drawable id.", returnTypes = {})
    public int scriptGetId() {
        return id;
    }

    @ScriptCallable(name = "setZ", description = "Set draw order.")
    public void setZ(@Arg(name = "z", description = "Draw order") double value) throws LuaException {
        if (!isFinite(value)) {
            throw new LuaException("Z must be finite");
        }
        synchronized (surface) {
            z = clamp(value);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setVisible", description = "Show or hide the object.")
    public void setVisible(@Arg(name = "visible", description = "Visibility") boolean value) {
        synchronized (surface) {
            visible = value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setColor", description = "Set colour as 0xRRGGBB.")
    public void setColor(@Arg(name = "color", description = "Colour as 0xRRGGBB") int value) {
        synchronized (surface) {
            color = value & 0xFFFFFF;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setOpacity", description = "Set opacity from 0 to 1.")
    public void setOpacity(@Arg(name = "opacity", description = "Opacity 0..1") double value) throws LuaException {
        if (!isFinite(value) || value < 0.0D || value > 1.0D) {
            throw new LuaException("Opacity must be between 0 and 1");
        }
        synchronized (surface) {
            opacity = (float) value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setAnchor", description = "Set horizontal and vertical anchors.")
    public void setAnchor(@Arg(name = "horizontal", description = "0 left, 1 center, 2 right") int horizontal,
        @Arg(name = "vertical", description = "0 top, 1 middle, 2 bottom") int vertical) throws LuaException {
        if (horizontal < 0 || horizontal > 2 || vertical < 0 || vertical > 2) {
            throw new LuaException("Anchor must be between 0 and 2");
        }
        synchronized (surface) {
            anchorX = horizontal;
            anchorY = vertical;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setRotation", description = "Set rotation in degrees.")
    public void setRotation(@Arg(name = "degrees", description = "Rotation in degrees") double value)
        throws LuaException {
        if (!isFinite(value)) {
            throw new LuaException("Rotation must be finite");
        }
        synchronized (surface) {
            rotation = (float) (value % 360.0D);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setClickable", description = "Allow or deny mouse hit-testing.")
    public void setClickable(@Arg(name = "clickable", description = "Clickable") boolean value) {
        synchronized (surface) {
            clickable = value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setUserdata", description = "Set server-only userdata.")
    public void setUserdata(@Arg(name = "data", description = "Arbitrary Lua value") Object value) {
        synchronized (surface) {
            userdata = value;
        }
    }

    @ScriptCallable(name = "delete", description = "Remove this object from its surface.")
    public void delete() {
        surface.remove(id);
    }

    /** Overwrite the colour without marking the surface dirty; callers already hold the surface lock. */
    protected final void refreshColor(int value) {
        color = value & 0xFFFFFF;
    }

    public abstract int getType();

    public abstract GlassesObjectEntry toEntry();

    protected GlassesObjectEntry entry(float x, float y, float width, float height, float x2, float y2, String text,
        String itemId, int damage) {
        return entry(x, y, width, height, x2, y2, text, itemId, damage, color, opacity, 0, null, null);
    }

    protected GlassesObjectEntry entry(float x, float y, float width, float height, float x2, float y2, String text,
        String itemId, int damage, int color2, float opacity2, int gradient, float[] points, String fluidId) {
        return entry(
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            color2,
            opacity2,
            gradient,
            points,
            fluidId,
            null);
    }

    protected GlassesObjectEntry entry(float x, float y, float width, float height, float x2, float y2, String text,
        String itemId, int damage, int color2, float opacity2, int gradient, float[] points, String fluidId,
        String textureId) {
        return new GlassesObjectEntry(
            getType(),
            id,
            z,
            visible,
            color,
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            x2,
            y2,
            text,
            itemId,
            damage,
            rotation,
            clickable,
            color2,
            opacity2,
            gradient,
            points,
            fluidId,
            textureId,
            parentId,
            false);
    }

    protected GlassesObjectEntry widgetEntry(float x, float y, float width, float height, String text, boolean disabled,
        int maxLength) {
        return new GlassesObjectEntry(
            getType(),
            id,
            z,
            visible,
            getColor(),
            opacity,
            anchorX,
            anchorY,
            x,
            y,
            width,
            height,
            0,
            0,
            text,
            null,
            0,
            rotation,
            clickable,
            getColor(),
            opacity,
            0,
            null,
            null,
            null,
            parentId,
            false,
            disabled,
            maxLength);
    }

    protected GlassesObjectEntry groupEntry(float x, float y, float width, float height, boolean clip) {
        return new GlassesObjectEntry(
            getType(),
            id,
            getZ(),
            getVisible(),
            getColor(),
            getOpacity(),
            getAnchorX(),
            getAnchorY(),
            x,
            y,
            width,
            height,
            0,
            0,
            null,
            null,
            0,
            getRotation(),
            getClickable(),
            getColor(),
            getOpacity(),
            0,
            null,
            null,
            null,
            parentId,
            clip);
    }

    protected static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    protected static float clamp(double value) {
        return (float) Math.max(-32768.0D, Math.min(32768.0D, value));
    }

    protected static float clampCoordinate(double value) {
        double limit = Math.min(32768.0D, com.mrfuzzihead.fuzziperipherals.Config.glassesMaxComposedCoordinate);
        return (float) Math.max(-limit, Math.min(limit, value));
    }
}
