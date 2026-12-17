package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.List;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/**
 * A transform-only group, optionally clipped as a frame. Children use parent-local coordinates; the parent is fixed
 * at creation and is never changed.
 */
@ScriptObject
public final class GroupObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Group X position in its parent")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Group Y position in its parent")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Frame clip width; 0 for a plain group")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Frame clip height; 0 for a plain group")
    private volatile float height;
    @Property(readOnly = true, getterDesc = "Whether children are clipped to the frame bounds")
    private volatile boolean clip;

    GroupObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        boolean clip) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.clip = clip;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public boolean isClip() {
        return clip;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.GROUP;
    }

    @ScriptCallable(name = "getChildren", description = "Get direct children in draw order.", returnTypes = {})
    public List<GlassesObject> getChildren() {
        return surface.getDirectChildren(getId());
    }

    @ScriptCallable(name = "clear", description = "Remove every direct child, including descendants.")
    public synchronized void clear() {
        for (GlassesObject child : surface.getDirectChildren(getId())) {
            surface.remove(child.getId());
        }
    }

    @ScriptCallable(name = "setPosition", description = "Move the group in its parent.")
    public void setPosition(@Arg(name = "x", description = "Parent-local X") double newX,
        @Arg(name = "y", description = "Parent-local Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Position must be finite");
        }
        synchronized (surface) {
            x = clampCoordinate(newX);
            y = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setSize", description = "Set clip bounds for a frame.")
    public void setSize(@Arg(name = "width", description = "Width") double newWidth,
        @Arg(name = "height", description = "Height") double newHeight) throws LuaException {
        if (!clip) {
            throw new LuaException("Only frames have clip bounds");
        }
        if (!isFinite(newWidth) || !isFinite(newHeight) || newWidth < 0.0D || newHeight < 0.0D) {
            throw new LuaException("Frame size must be finite and non-negative");
        }
        synchronized (surface) {
            width = clampCoordinate(newWidth);
            height = clampCoordinate(newHeight);
            surface.markDirty();
        }
    }

    @Override
    @ScriptCallable(name = "setRotation", description = "Set rotation in degrees.")
    public void setRotation(@Arg(name = "degrees", description = "Rotation in degrees") double value)
        throws LuaException {
        if (isFinite(value) && value % 360.0D != 0.0D) {
            if (clip) {
                throw new LuaException("Clipped frames cannot rotate");
            }
            if (surface.hasClippedDescendant(getId())) {
                // An axis-aligned scissor cannot follow a rotated frame descendant, so reject the rotation instead.
                throw new LuaException("Groups containing clipped frames cannot rotate");
            }
        }
        super.setRotation(value);
    }

    @ScriptCallable(name = "addGroup", description = "Add a nested group.", returnTypes = {})
    public GroupObject addGroup(@Arg(name = "x") double childX, @Arg(name = "y") double childY) throws LuaException {
        return surface.addGroupInGroup(getId(), childX, childY);
    }

    @ScriptCallable(name = "addFrame", description = "Add a nested clipped frame.", returnTypes = {})
    public GroupObject addFrame(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight) throws LuaException {
        return surface.addFrameInGroup(getId(), childX, childY, childWidth, childHeight);
    }

    @ScriptCallable(name = "addText", description = "Add a child text object.", returnTypes = {})
    public TextObject addText(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "text") String text, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addTextInGroup(getId(), childX, childY, text, color);
    }

    @ScriptCallable(name = "addBox", description = "Add a child box.", returnTypes = {})
    public BoxObject addBox(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addBoxInGroup(getId(), childX, childY, childWidth, childHeight, color);
    }

    @ScriptCallable(name = "addLine", description = "Add a child line.", returnTypes = {})
    public LineObject addLine(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addLineInGroup(getId(), x1, y1, x2, y2, color);
    }

    @ScriptCallable(name = "addItemIcon", description = "Add a child item icon.", returnTypes = {})
    public ItemIconObject addItemIcon(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "itemId") String itemId, @Optionals @Arg(name = "damage") Integer damage,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addItemIconInGroup(getId(), childX, childY, itemId, damage, color);
    }

    @ScriptCallable(name = "addGradientBox", description = "Add a child gradient box.", returnTypes = {})
    public GradientBoxObject addGradientBox(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2, @Optionals @Arg(name = "gradient") Integer gradient)
        throws LuaException {
        return surface
            .addGradientBoxInGroup(getId(), childX, childY, childWidth, childHeight, color, color2, opacity2, gradient);
    }

    @ScriptCallable(name = "addTriangle", description = "Add a child triangle.", returnTypes = {})
    public ShapeObject addTriangle(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addTriangleInGroup(getId(), x1, y1, x2, y2, x3, y3, color);
    }

    @ScriptCallable(name = "addGradientTriangle", description = "Add a child gradient triangle.", returnTypes = {})
    public ShapeObject addGradientTriangle(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return surface.addGradientTriangleInGroup(getId(), x1, y1, x2, y2, x3, y3, color, color2, opacity2);
    }

    @ScriptCallable(name = "addQuad", description = "Add a child quad.", returnTypes = {})
    public ShapeObject addQuad(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1, @Arg(name = "x2") double x2,
        @Arg(name = "y2") double y2, @Arg(name = "x3") double x3, @Arg(name = "y3") double y3,
        @Arg(name = "x4") double x4, @Arg(name = "y4") double y4, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        return surface.addQuadInGroup(getId(), x1, y1, x2, y2, x3, y3, x4, y4, color);
    }

    @ScriptCallable(name = "addGradientQuad", description = "Add a child gradient quad.", returnTypes = {})
    public ShapeObject addGradientQuad(@Arg(name = "x1") double x1, @Arg(name = "y1") double y1,
        @Arg(name = "x2") double x2, @Arg(name = "y2") double y2, @Arg(name = "x3") double x3,
        @Arg(name = "y3") double y3, @Arg(name = "x4") double x4, @Arg(name = "y4") double y4,
        @Arg(name = "color") int color, @Arg(name = "color2") int color2,
        @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return surface.addGradientQuadInGroup(getId(), x1, y1, x2, y2, x3, y3, x4, y4, color, color2, opacity2);
    }

    @ScriptCallable(name = "addPolygon", description = "Add a child polygon.", returnTypes = {})
    public ShapeObject addPolygon(@Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        return surface.addPolygonInGroup(getId(), points, color);
    }

    @ScriptCallable(name = "addGradientPolygon", description = "Add a child gradient polygon.", returnTypes = {})
    public ShapeObject addGradientPolygon(@Arg(name = "points") Object points, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return surface.addGradientPolygonInGroup(getId(), points, color, color2, opacity2);
    }

    @ScriptCallable(name = "addLineStrip", description = "Add a child line strip.", returnTypes = {})
    public ShapeObject addLineStrip(@Arg(name = "points") Object points, @Optionals @Arg(name = "color") Integer color)
        throws LuaException {
        return surface.addLineStripInGroup(getId(), points, color);
    }

    @ScriptCallable(name = "addGradientLineStrip", description = "Add a child gradient line strip.", returnTypes = {})
    public ShapeObject addGradientLineStrip(@Arg(name = "points") Object points, @Arg(name = "color") int color,
        @Arg(name = "color2") int color2, @Optionals @Arg(name = "opacity2") Double opacity2) throws LuaException {
        return surface.addGradientLineStripInGroup(getId(), points, color, color2, opacity2);
    }

    @ScriptCallable(name = "addFluidIcon", description = "Add a child fluid icon.", returnTypes = {})
    public FluidIconObject addFluidIcon(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Arg(name = "fluidId") String fluidId, @Optionals @Arg(name = "color") Integer color) throws LuaException {
        return surface.addFluidIconInGroup(getId(), childX, childY, childWidth, childHeight, fluidId, color);
    }

    @ScriptCallable(name = "addTexture", description = "Add a child texture.", returnTypes = {})
    public TextureObject addTexture(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Arg(name = "texture") String texture) throws LuaException {
        return surface.addTextureInGroup(getId(), childX, childY, childWidth, childHeight, texture);
    }

    @ScriptCallable(name = "addButton", description = "Add a child button widget.", returnTypes = {})
    public ButtonObject addButton(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Arg(name = "label") String label, @Optionals @Arg(name = "background") Integer background)
        throws LuaException {
        return surface.addButtonInGroup(getId(), childX, childY, childWidth, childHeight, label, background);
    }

    @ScriptCallable(name = "addTextField", description = "Add a child text field widget.", returnTypes = {})
    public TextFieldObject addTextField(@Arg(name = "x") double childX, @Arg(name = "y") double childY,
        @Arg(name = "width") double childWidth, @Arg(name = "height") double childHeight,
        @Arg(name = "text") String text, @Optionals @Arg(name = "maxLength") Integer maxLength,
        @Optionals @Arg(name = "background") Integer background) throws LuaException {
        return surface
            .addTextFieldInGroup(getId(), childX, childY, childWidth, childHeight, text, maxLength, background);
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return groupEntry(x, y, width, height, clip);
    }

    /**
     * Replace the group state for an explicit-id upsert. Groups and frames share one object type, so an upsert may
     * switch between the two; the object instance, its userdata and its children are preserved.
     */
    void applyState(float newX, float newY, float newWidth, float newHeight, boolean newClip) {
        synchronized (surface) {
            x = newX;
            y = newY;
            width = newWidth;
            height = newHeight;
            clip = newClip;
            surface.markDirty();
        }
    }
}
