package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.List;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;

import dan200.computercraft.api.lua.LuaException;

/**
 * Shared state for world-space objects. Deliberately does not extend {@link GlassesObject}: 2D screen-space methods
 * and fields never leak into the world model.
 */
public abstract class GlassesWorldObject {

    protected final GlassesSurface surface;
    private final int id;
    private final int parentId;
    private final int type;

    @Property(readOnly = true, getterDesc = "Draw order; higher values render above lower ones")
    private volatile float order;
    @Property(readOnly = true, getterDesc = "Whether the object is rendered")
    private volatile boolean visible = true;
    @Property(readOnly = true, getterDesc = "Background colour as 0xRRGGBB")
    private volatile int color = 0xFFFFFF;
    @Property(readOnly = true, getterDesc = "Frame text colour as 0xRRGGBB")
    private volatile int color2 = 0xFFFFFF;
    @Property(readOnly = true, getterDesc = "Opacity from 0 to 1")
    private volatile float opacity = 1.0F;
    @Property(readOnly = true, getterDesc = "Whether depth testing is enabled")
    private volatile boolean depthTested = true;
    @Property(readOnly = true, getterDesc = "Interpolation window in ticks")
    private volatile int interpolationTicks;
    @Property(readOnly = true, getterDesc = "World dimension for an anchor; 0 for other objects")
    private volatile int dimension;
    @Property(readOnly = true, getterDesc = "Horizontal anchor: 0 left, 1 center, 2 right")
    private volatile int anchorX;
    @Property(readOnly = true, getterDesc = "Vertical anchor: 0 top, 1 middle, 2 bottom")
    private volatile int anchorY;
    @Property(readOnly = true, getterDesc = "Depth anchor: 0 near, 1 center, 2 far")
    private volatile int anchorZ;
    @Property(readOnly = true, getterDesc = "X position")
    private volatile double x;
    @Property(readOnly = true, getterDesc = "Y position")
    private volatile double y;
    @Property(readOnly = true, getterDesc = "Z position")
    private volatile double z;
    @Property(readOnly = true, getterDesc = "Line end X")
    private volatile double x2;
    @Property(readOnly = true, getterDesc = "Line end Y")
    private volatile double y2;
    @Property(readOnly = true, getterDesc = "Line end Z")
    private volatile double z2;
    @Property(readOnly = true, getterDesc = "Yaw in degrees")
    private volatile float yaw;
    @Property(readOnly = true, getterDesc = "Pitch in degrees")
    private volatile float pitch;
    @Property(readOnly = true, getterDesc = "Roll in degrees")
    private volatile float roll;
    @Property(readOnly = true, getterDesc = "Uniform scale")
    private volatile float scale = 1.0F;
    @Property(readOnly = true, getterDesc = "Box width, or frame pixel width")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Box height, or frame pixel height")
    private volatile float height;
    @Property(readOnly = true, getterDesc = "Box depth")
    private volatile float depth;
    @Property(readOnly = true, getterDesc = "Line thickness")
    private volatile float thickness;
    @Property(readOnly = true, getterDesc = "Frame texture resource location")
    private volatile String textureId;
    @Property(readOnly = true, getterDesc = "Frame text")
    private volatile String text;
    @Property(readOnly = true, getterDesc = "Frame billboard mode: 0 fixed, 1 camera billboard")
    private volatile int billboardMode;

    protected GlassesWorldObject(GlassesSurface surface, int id, int parentId, int type, double x, double y, double z) {
        this.surface = surface;
        this.id = id;
        this.parentId = parentId;
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.interpolationTicks = defaultInterpolationTicks();
    }

    public int getId() {
        return id;
    }

    public int getParentId() {
        return parentId;
    }

    public abstract int getType();

    public float getOrder() {
        return order;
    }

    public float getZOrder() {
        return order;
    }

    public boolean getVisible() {
        return visible;
    }

    public boolean isVisible() {
        return visible;
    }

    public int getColor() {
        return color;
    }

    public int getColor2() {
        return color2;
    }

    public float getOpacity() {
        return opacity;
    }

    public boolean getDepthTested() {
        return depthTested;
    }

    public boolean isDepthTested() {
        return depthTested;
    }

    public int getInterpolationTicks() {
        return interpolationTicks;
    }

    public int getDimension() {
        return dimension;
    }

    public int getAnchorX() {
        return anchorX;
    }

    public int getAnchorY() {
        return anchorY;
    }

    public int getAnchorZ() {
        return anchorZ;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getX2() {
        return x2;
    }

    public double getY2() {
        return y2;
    }

    public double getZ2() {
        return z2;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public float getRoll() {
        return roll;
    }

    public float getScale() {
        return scale;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public float getDepth() {
        return depth;
    }

    public float getThickness() {
        return thickness;
    }

    public String getTextureId() {
        return textureId;
    }

    public String getText() {
        return text;
    }

    public int getBillboardMode() {
        return billboardMode;
    }

    @ScriptCallable(name = "getId", description = "Get the stable world object id.", returnTypes = {})
    public int scriptGetId() {
        return id;
    }

    @ScriptCallable(name = "getChildren", description = "Get direct world children in draw order.", returnTypes = {})
    public List<GlassesWorldObject> getChildren() {
        return surface.getWorldChildren(getId());
    }

    @ScriptCallable(name = "clear", description = "Remove every direct world child, including descendants.")
    public void clear() {
        for (GlassesWorldObject child : surface.getWorldChildren(getId())) {
            surface.remove(child.getId());
        }
    }

    @ScriptCallable(name = "delete", description = "Remove this world object and any descendants from its surface.")
    public void delete() {
        surface.remove(getId());
    }

    @ScriptCallable(name = "setZ", description = "Set draw order.")
    public void setZ(@Arg(name = "z", description = "Draw order") double value) throws LuaException {
        validateOrder(value);
        synchronized (surface) {
            order = (float) value;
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

    @ScriptCallable(name = "setDepthTest", description = "Enable or disable depth testing.")
    public void setDepthTest(@Arg(name = "depthTested", description = "Depth testing") boolean value) {
        synchronized (surface) {
            depthTested = value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setInterpolation", description = "Set the interpolation window in ticks.")
    public void setInterpolation(@Arg(name = "ticks", description = "Interpolation ticks") int ticks)
        throws LuaException {
        validateInterpolation(ticks);
        synchronized (surface) {
            interpolationTicks = ticks;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setColor", description = "Set background colour as 0xRRGGBB.")
    public void setColor(@Arg(name = "color", description = "Colour as 0xRRGGBB") int value) {
        synchronized (surface) {
            color = normalizeColor(value);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setBackground", description = "Set background colour as 0xRRGGBB.")
    public void setBackground(@Arg(name = "color", description = "Colour as 0xRRGGBB") int value) throws LuaException {
        setColor(value);
    }

    @ScriptCallable(name = "setTextColor", description = "Set frame text colour as 0xRRGGBB.")
    public void setTextColor(@Arg(name = "color", description = "Colour as 0xRRGGBB") int value) {
        synchronized (surface) {
            color2 = normalizeColor(value);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setOpacity", description = "Set opacity from 0 to 1.")
    public void setOpacity(@Arg(name = "opacity", description = "Opacity 0..1") double value) throws LuaException {
        validateOpacity(value);
        synchronized (surface) {
            opacity = (float) value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setAnchor", description = "Set horizontal, vertical and depth anchors.")
    public void setAnchor(@Arg(name = "horizontal", description = "0 left, 1 center, 2 right") int horizontal,
        @Arg(name = "vertical", description = "0 top, 1 middle, 2 bottom") int vertical,
        @Arg(name = "depth", description = "0 near, 1 center, 2 far") int depthAnchor) throws LuaException {
        validateAnchor(horizontal, "Horizontal anchor");
        validateAnchor(vertical, "Vertical anchor");
        validateAnchor(depthAnchor, "Depth anchor");
        synchronized (surface) {
            anchorX = horizontal;
            anchorY = vertical;
            anchorZ = depthAnchor;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setPosition", description = "Set the world or local position.")
    public void setPosition(@Arg(name = "x", description = "X") double newX,
        @Arg(name = "y", description = "Y") double newY, @Arg(name = "z", description = "Z") double newZ)
        throws LuaException {
        if (type == GlassesWorldEntry.WORLD_ANCHOR) {
            validateWorldCoordinate(newX, "X");
            validateWorldCoordinate(newY, "Y");
            validateWorldCoordinate(newZ, "Z");
        } else {
            validateLocalCoordinate(newX, "X");
            validateLocalCoordinate(newY, "Y");
            validateLocalCoordinate(newZ, "Z");
        }
        synchronized (surface) {
            x = newX;
            y = newY;
            z = newZ;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setRotation", description = "Set yaw, pitch and roll in degrees.")
    public void setRotation(@Arg(name = "yaw", description = "Yaw") double newYaw,
        @Arg(name = "pitch", description = "Pitch") double newPitch,
        @Arg(name = "roll", description = "Roll") double newRoll) throws LuaException {
        validateRotation(newYaw, "Yaw");
        validateRotation(newPitch, "Pitch");
        validateRotation(newRoll, "Roll");
        synchronized (surface) {
            yaw = (float) newYaw;
            pitch = (float) newPitch;
            roll = (float) newRoll;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setScale", description = "Set the uniform scale.")
    public void setScale(@Arg(name = "scale", description = "Scale") double value) throws LuaException {
        validateScale(value);
        synchronized (surface) {
            scale = (float) value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setThickness", description = "Set line thickness in blocks.")
    public void setThickness(@Arg(name = "thickness", description = "Thickness") double value) throws LuaException {
        validateThickness(value);
        synchronized (surface) {
            thickness = (float) value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setTexture", description = "Set the frame texture resource location.")
    public void setTexture(@Arg(name = "texture", description = "namespace:textures/... .png") String value)
        throws LuaException {
        if (value == null) {
            throw new LuaException("Texture id cannot be empty");
        }
        String normalized = validateTexture(value);
        synchronized (surface) {
            textureId = normalized;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setText", description = "Set the frame text.")
    public void setText(@Arg(name = "text", description = "Frame text") String value) throws LuaException {
        String normalized = validateText(value);
        synchronized (surface) {
            text = normalized;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setBillboardMode", description = "Set frame billboard mode: 0 fixed, 1 camera billboard.")
    public void setBillboardMode(@Arg(name = "mode", description = "0 fixed, 1 camera billboard") int mode)
        throws LuaException {
        validateBillboard(mode);
        synchronized (surface) {
            billboardMode = mode;
            surface.markDirty();
        }
    }

    public GlassesWorldEntry toEntry() {
        return new GlassesWorldEntry(
            getType(),
            id,
            parentId,
            order,
            visible,
            color,
            color2,
            opacity,
            depthTested,
            interpolationTicks,
            dimension,
            anchorX,
            anchorY,
            anchorZ,
            x,
            y,
            z,
            x2,
            y2,
            z2,
            yaw,
            pitch,
            roll,
            scale,
            width,
            height,
            depth,
            thickness,
            textureId,
            text,
            billboardMode);
    }

    protected final void setInitialColor(int value) {
        color = value;
    }

    protected final void setInitialOpacity(double value) {
        opacity = (float) value;
    }

    protected final void setInitialWidthHeight(double newWidth, double newHeight) {
        width = (float) newWidth;
        height = (float) newHeight;
    }

    protected final void setInitialDepth(double value) {
        depth = (float) value;
    }

    protected final void setInitialLineEnd(double newX2, double newY2, double newZ2) {
        x2 = newX2;
        y2 = newY2;
        z2 = newZ2;
    }

    protected final void setInitialThickness(double value) {
        thickness = (float) value;
    }

    protected final void setInitialScale(double value) {
        scale = (float) value;
    }

    protected final void setInitialDimension(int value) {
        dimension = value;
    }

    protected final void setInitialText(String value) {
        text = value;
    }

    protected final void setInitialTexture(String value) {
        textureId = value;
    }

    protected final void setInitialColor2(int value) {
        color2 = value;
    }

    protected final void setInitialBillboardMode(int value) {
        billboardMode = value;
    }

    protected final void applyPosition(double newX, double newY, double newZ) {
        x = newX;
        y = newY;
        z = newZ;
    }

    protected final void applyColor(int value) {
        color = value;
    }

    protected final void applyOpacity(double value) {
        opacity = (float) value;
    }

    protected final void applySize(double newWidth, double newHeight, double newDepth) {
        width = (float) newWidth;
        height = (float) newHeight;
        depth = (float) newDepth;
    }

    protected final void applyLineEnd(double newX2, double newY2, double newZ2) {
        x2 = newX2;
        y2 = newY2;
        z2 = newZ2;
    }

    protected final void applyThickness(double value) {
        thickness = (float) value;
    }

    protected final void applyScale(double value) {
        scale = (float) value;
    }

    protected final void applyDimension(int value) {
        dimension = value;
    }

    static int defaultInterpolationTicks() {
        int maximum = Math.max(0, Config.glassesMaxWorldInterpolationTicks);
        return Math.max(0, Math.min(maximum, Config.glassesWorldDefaultInterpolationTicks));
    }

    static int normalizeColor(int value) {
        return value & 0xFFFFFF;
    }

    static void validateOpacity(double value) throws LuaException {
        if (!isFinite(value) || value < 0.0D || value > 1.0D) {
            throw new LuaException("Opacity must be between 0 and 1");
        }
    }

    static void validateAnchor(int value, String field) throws LuaException {
        if (value < 0 || value > 2) {
            throw new LuaException(field + " must be between 0 and 2");
        }
    }

    static void validateInterpolation(int ticks) throws LuaException {
        int maximum = Math.max(0, Config.glassesMaxWorldInterpolationTicks);
        if (ticks < 0 || ticks > maximum) {
            throw new LuaException("Interpolation must be between 0 and " + maximum + " ticks");
        }
    }

    static void validateBillboard(int mode) throws LuaException {
        if (mode != 0 && mode != 1) {
            throw new LuaException("Billboard mode must be 0 or 1");
        }
    }

    static void validateDimension(int value) throws LuaException {
        if (value < -128 || value > 127) {
            throw new LuaException("Dimension must be between -128 and 127");
        }
    }

    static void validateOrder(double value) throws LuaException {
        if (!isFinite(value) || !Float.isFinite((float) value)) {
            throw new LuaException("Order must be finite");
        }
    }

    static void validateRotation(double value, String field) throws LuaException {
        if (!isFinite(value) || !Float.isFinite((float) value)) {
            throw new LuaException(field + " must be finite");
        }
    }

    static void validateWorldCoordinate(double value, String field) throws LuaException {
        if (!isFinite(value)) {
            throw new LuaException(field + " must be finite");
        }
    }

    static void validateLocalCoordinate(double value, String field) throws LuaException {
        if (!isFinite(value)) {
            throw new LuaException(field + " must be finite");
        }
        if (Math.abs(value) > Config.glassesMaxWorldExtent) {
            throw new LuaException(field + " must not exceed extent " + Config.glassesMaxWorldExtent);
        }
    }

    static void validateNonNegativeExtent(double value, String field) throws LuaException {
        if (!isFinite(value) || value < 0.0D) {
            throw new LuaException(field + " must be finite and non-negative");
        }
        if (value > Config.glassesMaxWorldExtent) {
            throw new LuaException(field + " must not exceed extent " + Config.glassesMaxWorldExtent);
        }
    }

    static void validateScale(double value) throws LuaException {
        if (!isFinite(value) || value <= 0.0D || !Float.isFinite((float) value)) {
            throw new LuaException("Scale must be finite and positive");
        }
        if (value > Config.glassesMaxWorldExtent) {
            throw new LuaException("Scale must not exceed extent " + Config.glassesMaxWorldExtent);
        }
    }

    static void validateThickness(double value) throws LuaException {
        if (!isFinite(value) || value <= 0.0D || !Float.isFinite((float) value)) {
            throw new LuaException("Thickness must be finite and positive");
        }
        if (value > Config.glassesMaxWorldExtent) {
            throw new LuaException("Thickness must not exceed extent " + Config.glassesMaxWorldExtent);
        }
    }

    static void validateFrameSize(double width, double height) throws LuaException {
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Frame size must be finite and non-negative");
        }
        if (width > Config.glassesMaxWorldFrameSize || height > Config.glassesMaxWorldFrameSize) {
            throw new LuaException("Frame size must not exceed " + Config.glassesMaxWorldFrameSize + " pixels");
        }
    }

    static String validateText(String value) throws LuaException {
        String normalized = value == null ? "" : value;
        if (normalized.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        return normalized;
    }

    static String validateTexture(String value) throws LuaException {
        if (value == null) {
            return null;
        }
        return TextureObject.validateTextureId(value);
    }

    static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }
}
