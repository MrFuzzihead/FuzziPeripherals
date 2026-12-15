package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/** An interactive button widget. Its inherited color/background is the button background. */
@ScriptObject
public final class ButtonObject extends WidgetObject {

    public static final int DEFAULT_BACKGROUND = 0x404040;

    @Property(readOnly = true, getterDesc = "Button label")
    private volatile String label;

    ButtonObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        String label, int background, boolean disabled) {
        super(surface, id, parentId, x, y, width, height, background);
        this.label = label;
        if (disabled) {
            setDisabled(true);
        }
    }

    public String getLabel() {
        return label;
    }

    public String getText() {
        return label;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.BUTTON;
    }

    @ScriptCallable(name = "setLabel", description = "Set the button label.")
    public void setLabel(@Arg(name = "label", description = "Button label") String value) throws LuaException {
        String normalized = validateWidgetText(value, Math.max(1, Config.glassesMaxWidgetLabelLength), "Button label");
        synchronized (surface) {
            label = normalized;
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setText", description = "Alias for setLabel.")
    public void setText(@Arg(name = "text", description = "Button label") String value) throws LuaException {
        setLabel(value);
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return widgetEntry(getX(), getY(), getWidth(), getHeight(), label, isDisabled(), 0);
    }

    void applyState(float newX, float newY, float newWidth, float newHeight, String newLabel, int newBackground) {
        synchronized (surface) {
            label = newLabel;
            applyGeometry(newX, newY, newWidth, newHeight, newBackground, isDisabled());
        }
    }
}
