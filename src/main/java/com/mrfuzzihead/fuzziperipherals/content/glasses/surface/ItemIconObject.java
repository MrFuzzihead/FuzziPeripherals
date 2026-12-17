package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** A 16px item icon. */
@ScriptObject
public final class ItemIconObject extends GlassesObject {

    @Property(readOnly = true, getterDesc = "Icon X position")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Icon Y position")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Item registry name")
    private volatile String itemId;
    @Property(readOnly = true, getterDesc = "Item damage/meta")
    private volatile int damage;

    ItemIconObject(GlassesSurface surface, int id, float x, float y, String itemId, int damage, int color) {
        this(surface, id, 0, x, y, itemId, damage, color);
    }

    ItemIconObject(GlassesSurface surface, int id, int parentId, float x, float y, String itemId, int damage,
        int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.itemId = itemId;
        this.damage = damage;
        setColor(color);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public String getItemId() {
        return itemId;
    }

    public int getDamage() {
        return damage;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.ITEM_ICON;
    }

    @ScriptCallable(name = "setPosition", description = "Move the item icon.")
    public void setPosition(@Arg(name = "x", description = "Screen X") double newX,
        @Arg(name = "y", description = "Screen Y") double newY) throws LuaException {
        if (!isFinite(newX) || !isFinite(newY)) {
            throw new LuaException("Position must be finite");
        }
        synchronized (surface) {
            x = clampCoordinate(newX);
            y = clampCoordinate(newY);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setItem", description = "Set the displayed item registry name and damage.")
    public void setItem(@Arg(name = "itemId", description = "Registry name") String value,
        @Optionals @Arg(name = "damage", description = "Item damage/meta") Integer newDamage) throws LuaException {
        if (value == null || value.trim()
            .isEmpty()) {
            throw new LuaException("Item id cannot be empty");
        }
        synchronized (surface) {
            itemId = value.trim();
            damage = newDamage == null ? 0 : Math.max(0, newDamage);
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, 0, 0, 0, 0, null, itemId, damage);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, String newItemId, int newDamage, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            itemId = newItemId;
            damage = newDamage;
            refreshColor(newColor);
            surface.markDirty();
        }
    }
}
