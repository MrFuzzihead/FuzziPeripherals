package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** Triangle, quad, polygon or line strip. Points are flat x/y pairs. */
@ScriptObject
public final class ShapeObject extends GlassesObject {

    private final int shapeType;
    @Property(readOnly = true, getterDesc = "Flat x/y point list")
    private volatile float[] points;
    @Property(readOnly = true, getterDesc = "Second colour")
    private volatile int color2;
    @Property(readOnly = true, getterDesc = "Second opacity")
    private volatile float opacity2 = 1.0F;
    @Property(readOnly = true, getterDesc = "Gradient direction")
    private volatile int gradient;

    ShapeObject(GlassesSurface surface, int id, int shapeType, float[] points, int color, int color2, float opacity2,
        int gradient) {
        this(surface, id, 0, shapeType, points, color, color2, opacity2, gradient);
    }

    ShapeObject(GlassesSurface surface, int id, int parentId, int shapeType, float[] points, int color, int color2,
        float opacity2, int gradient) {
        super(surface, id, parentId);
        this.shapeType = shapeType;
        this.points = points.clone();
        this.color2 = color2 & 0xFFFFFF;
        this.opacity2 = opacity2;
        this.gradient = gradient;
        setColor(color);
    }

    public float[] getPoints() {
        return points.clone();
    }

    public int getColor2() {
        return color2;
    }

    public float getOpacity2() {
        return opacity2;
    }

    public int getGradient() {
        return gradient;
    }

    @Override
    public int getType() {
        return shapeType;
    }

    @ScriptCallable(name = "getPoint", description = "Get a 1-based x/y point.")
    public Object[] getPoint(@Arg(name = "index", description = "1-based point index") int index) throws LuaException {
        int offset = (index - 1) * 2;
        if (offset < 0 || offset + 1 >= points.length) {
            throw new LuaException("Point index out of range");
        }
        return new Object[] { points[offset], points[offset + 1] };
    }

    @ScriptCallable(name = "setPoint", description = "Set a 1-based x/y point.")
    public void setPoint(@Arg(name = "index", description = "1-based point index") int index,
        @Arg(name = "x", description = "X") double x, @Arg(name = "y", description = "Y") double y)
        throws LuaException {
        int offset = (index - 1) * 2;
        if (offset < 0 || offset + 1 >= points.length) {
            throw new LuaException("Point index out of range");
        }
        if (!isFinite(x) || !isFinite(y)) {
            throw new LuaException("Point must be finite");
        }
        synchronized (surface) {
            points[offset] = clampCoordinate(x);
            points[offset + 1] = clampCoordinate(y);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(0, 0, 0, 0, 0, 0, null, null, 0, color2, opacity2, gradient, points, null);
    }

    /** Replace the drawable state for an explicit-id upsert; the shape type and instance never change. */
    void applyState(float[] newPoints, int newColor, int newColor2, float newOpacity2, int newGradient) {
        synchronized (surface) {
            points = newPoints.clone();
            color2 = newColor2 & 0xFFFFFF;
            opacity2 = newOpacity2;
            gradient = newGradient;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
