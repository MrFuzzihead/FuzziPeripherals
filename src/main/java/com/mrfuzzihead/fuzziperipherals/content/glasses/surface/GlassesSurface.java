package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** Terminal-id-keyed drawable surface shared by all hosts. */
@ScriptObject
public final class GlassesSurface {

    private final long terminalId;
    private final Map<Integer, TextObject> texts = new LinkedHashMap<>();
    private int nextId = 1;
    private boolean dirty;

    public GlassesSurface(long terminalId) {
        this.terminalId = terminalId;
    }

    public long getTerminalId() {
        return terminalId;
    }

    @ScriptCallable(name = "addText", description = "Add a text object to this surface.", returnTypes = {})
    public TextObject addText(@Arg(name = "x") double x, @Arg(name = "y") double y, @Arg(name = "text") String text,
        @Optionals @Arg(name = "color") Integer color) throws LuaException {
        if (!isFinite(x) || !isFinite(y)) {
            throw new LuaException("Position must be finite");
        }
        if (text == null) {
            text = "";
        }
        if (text.length() > Config.glassesMaxTextLength) {
            throw new LuaException("Text is longer than " + Config.glassesMaxTextLength + " characters");
        }
        synchronized (this) {
            if (texts.size() >= Config.glassesMaxObjects) {
                throw new LuaException("Surface has reached its object limit");
            }
            TextObject object = new TextObject(
                this,
                nextId++,
                (float) x,
                (float) y,
                text,
                color == null ? 0xFFFFFF : color & 0xFFFFFF);
            texts.put(object.getId(), object);
            dirty = true;
            return object;
        }
    }

    @ScriptCallable(name = "clear", description = "Remove every object from this surface.")
    public void clear() {
        synchronized (this) {
            texts.clear();
            dirty = true;
        }
    }

    @ScriptCallable(name = "remove", description = "Remove one object by id.")
    public boolean remove(@Arg(name = "id") int id) {
        synchronized (this) {
            boolean removed = texts.remove(id) != null;
            if (removed) {
                dirty = true;
            }
            return removed;
        }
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

    public synchronized List<GlassesTextEntry> snapshotTexts() {
        List<GlassesTextEntry> result = new ArrayList<>(texts.size());
        for (TextObject object : texts.values()) {
            result.add(
                new GlassesTextEntry(
                    object.getId(),
                    object.getX(),
                    object.getY(),
                    object.getColor(),
                    object.getVisible(),
                    object.getText()));
        }
        return result;
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private static float clamp(double value) {
        double clamped = Math.max(-32768.0D, Math.min(32768.0D, value));
        return (float) clamped;
    }
}
