package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A fluid swatch. */
@ScriptObject
public final class FluidIconObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Icon X")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Icon Y")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Fluid registry name")
    private volatile String fluidId;
    @Property(readOnly = true, getterDesc = "Width")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Height")
    private volatile float height;

    FluidIconObject(GlassesSurface surface, int id, float x, float y, float width, float height, String fluidId,
        int color) {
        this(surface, id, 0, x, y, width, height, fluidId, color);
    }

    FluidIconObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        String fluidId, int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.fluidId = fluidId;
        setColor(color);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public String getFluidId() {
        return fluidId;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.FLUID_ICON;
    }

    @ScriptCallable(name = "setPosition", description = "Move the fluid icon.")
    public void setPosition(@Arg(name = "x", description = "X") double newX,
        @Arg(name = "y", description = "Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Position must be finite");
        }
        synchronized (surface) {
            x = clampCoordinate(newX);
            y = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setFluid", description = "Set the fluid registry name.")
    public void setFluid(@Arg(name = "fluidId", description = "Fluid registry name") String value) throws LuaException {
        if (value == null || value.trim()
            .isEmpty()) {
            throw new LuaException("Fluid id cannot be empty");
        }
        synchronized (surface) {
            fluidId = value.trim();
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setSize", description = "Set the fluid swatch size.")
    public void setSize(@Arg(name = "width", description = "Width") double w,
        @Arg(name = "height", description = "Height") double h) throws LuaException {
        if (!isFinite(w) || !isFinite(h) || w < 0 || h < 0) {
            throw new LuaException("Size must be finite and non-negative");
        }
        synchronized (surface) {
            width = clampCoordinate(w);
            height = clampCoordinate(h);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, width, height, 0, 0, null, null, 0, getColor(), getOpacity(), 0, null, fluidId);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, float newWidth, float newHeight, String newFluidId, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            width = newWidth;
            height = newHeight;
            fluidId = newFluidId;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
