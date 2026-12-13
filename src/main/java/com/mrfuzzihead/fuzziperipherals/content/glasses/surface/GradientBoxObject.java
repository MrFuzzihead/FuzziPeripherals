package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A box with two colours. */
@ScriptObject
public final class GradientBoxObject extends BoxObject {

    @Property(readOnly = true, getterDesc = "Second colour")
    private volatile int color2;
    @Property(readOnly = true, getterDesc = "Second opacity")
    private volatile float opacity2 = 1.0F;
    @Property(readOnly = true, getterDesc = "Gradient direction: 1 horizontal, 2 vertical")
    private volatile int gradient = 1;

    GradientBoxObject(GlassesSurface surface, int id, float x, float y, float width, float height, int color,
        int color2, float opacity2, int gradient) {
        this(surface, id, 0, x, y, width, height, color, color2, opacity2, gradient);
    }

    GradientBoxObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        int color, int color2, float opacity2, int gradient) {
        super(surface, id, parentId, x, y, width, height, color);
        this.color2 = color2 & 0xFFFFFF;
        this.opacity2 = opacity2;
        this.gradient = gradient;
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
        return GlassesObjectEntry.GRADIENT_BOX;
    }

    @ScriptCallable(name = "setColor2", description = "Set the second gradient colour.")
    public void setColor2(@Arg(name = "color", description = "Colour") int value) {
        synchronized (surface) {
            color2 = value & 0xFFFFFF;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setOpacity2", description = "Set the second opacity.")
    public void setOpacity2(@Arg(name = "opacity", description = "Opacity 0..1") double value) throws LuaException {
        if (!isFinite(value) || value < 0.0D || value > 1.0D) {
            throw new LuaException("Opacity must be between 0 and 1");
        }
        synchronized (surface) {
            opacity2 = (float) value;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setGradient", description = "Set gradient direction: 1 horizontal, 2 vertical.")
    public void setGradient(@Arg(name = "direction", description = "1 or 2") int value) throws LuaException {
        if (value != 1 && value != 2) {
            throw new LuaException("Gradient must be 1 or 2");
        }
        synchronized (surface) {
            gradient = value;
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(
            getX(),
            getY(),
            getWidth(),
            getHeight(),
            0,
            0,
            null,
            null,
            0,
            color2,
            opacity2,
            gradient,
            null,
            null);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, float newWidth, float newHeight, int newColor, int newColor2,
        float newOpacity2, int newGradient) {
        synchronized (surface) {
            super.applyState(newX, newY, newWidth, newHeight, newColor);
            color2 = newColor2 & 0xFFFFFF;
            opacity2 = newOpacity2;
            gradient = newGradient;
            surface.markDirty();
        }
    }
}
