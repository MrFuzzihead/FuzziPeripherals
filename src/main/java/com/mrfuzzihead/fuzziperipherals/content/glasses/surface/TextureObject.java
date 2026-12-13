package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;

import dan200.computercraft.api.lua.LuaException;

/**
 * A passive texture drawable. Only {@code namespace:textures/... .png} resource locations are accepted; URLs,
 * filesystem paths, registry names and arbitrary bytes are rejected.
 */
@ScriptObject
public final class TextureObject extends GlassesObject {

    /** Lowercase resource location with a mandatory {@code textures/} prefix and {@code .png} suffix. */
    private static final Pattern TEXTURE_ID = Pattern.compile("^([a-z0-9_.-]+):textures/[a-z0-9_./-]+\\.png$");

    @Property(readOnly = true, getterDesc = "Texture X")
    private volatile float x;
    @Property(readOnly = true, getterDesc = "Texture Y")
    private volatile float y;
    @Property(readOnly = true, getterDesc = "Width")
    private volatile float width;
    @Property(readOnly = true, getterDesc = "Height")
    private volatile float height;
    @Property(readOnly = true, getterDesc = "Texture resource location")
    private volatile String textureId;

    TextureObject(GlassesSurface surface, int id, float x, float y, float width, float height, String textureId,
        int color) {
        this(surface, id, 0, x, y, width, height, textureId, color);
    }

    TextureObject(GlassesSurface surface, int id, int parentId, float x, float y, float width, float height,
        String textureId, int color) {
        super(surface, id, parentId);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.textureId = textureId;
        setColor(color);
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

    public String getTextureId() {
        return textureId;
    }

    @Override
    public int getType() {
        return GlassesObjectEntry.TEXTURE;
    }

    @ScriptCallable(name = "setPosition", description = "Move the texture drawable.")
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

    @ScriptCallable(name = "setSize", description = "Set the texture drawable size.")
    public void setSize(@Arg(name = "width", description = "Width") double w,
        @Arg(name = "height", description = "Height") double h) throws LuaException {
        validateSize(w, h);
        synchronized (surface) {
            width = clampCoordinate(w);
            height = clampCoordinate(h);
            surface.markDirty();
        }
    }

    @ScriptCallable(name = "setTexture", description = "Set the texture resource location.")
    public void setTexture(@Arg(name = "texture", description = "namespace:textures/... .png") String texture)
        throws LuaException {
        String normalized = validateTextureId(texture);
        synchronized (surface) {
            textureId = normalized;
            surface.markDirty();
        }
    }

    @Override
    public GlassesObjectEntry toEntry() {
        return entry(x, y, width, height, 0, 0, null, null, 0, getColor(), getOpacity(), 0, null, null, textureId);
    }

    /** Replace the drawable state for an explicit-id upsert; the object instance never changes. */
    void applyState(float newX, float newY, float newWidth, float newHeight, String newTextureId, int newColor) {
        synchronized (surface) {
            x = newX;
            y = newY;
            width = newWidth;
            height = newHeight;
            textureId = newTextureId;
            refreshColor(newColor);
            surface.markDirty();
        }
    }

    /** Validate width/height against the finiteness, non-negativity and size caps. */
    static void validateSize(double width, double height) throws LuaException {
        if (!isFinite(width) || !isFinite(height) || width < 0.0D || height < 0.0D) {
            throw new LuaException("Texture size must be finite and non-negative");
        }
        if (width > Config.glassesMaxTextureSize || height > Config.glassesMaxTextureSize) {
            throw new LuaException("Texture size must not exceed " + Config.glassesMaxTextureSize);
        }
    }

    /**
     * Validate and normalize a texture resource location.
     *
     * @return the trimmed resource location
     */
    static String validateTextureId(String texture) throws LuaException {
        if (texture == null) {
            throw new LuaException("Texture id cannot be empty");
        }
        String normalized = texture.trim();
        if (normalized.isEmpty()) {
            throw new LuaException("Texture id cannot be empty");
        }
        if (normalized.length() > Config.glassesMaxTexturePathLength) {
            throw new LuaException("Texture id exceeds " + Config.glassesMaxTexturePathLength + " characters");
        }
        if (normalized.indexOf('\\') >= 0) {
            throw new LuaException("Texture id must not contain backslashes");
        }
        if (normalized.contains("..")) {
            throw new LuaException("Texture id must not contain '..'");
        }
        for (int i = 0; i < normalized.length(); i++) {
            char character = normalized.charAt(i);
            if (character <= 0x20 || character == 0x7F) {
                throw new LuaException("Texture id must not contain whitespace or control characters");
            }
        }
        Matcher matcher = TEXTURE_ID.matcher(normalized);
        if (!matcher.matches()) {
            throw new LuaException("Texture id must be namespace:textures/... .png");
        }
        if (!isNamespaceAllowed(matcher.group(1))) {
            throw new LuaException("Texture namespace is not allowed");
        }
        return normalized;
    }

    /** Whether the namespace appears in the comma-separated {@code glassesTextureNamespaces} allowlist. */
    static boolean isNamespaceAllowed(String namespace) {
        String configured = Config.glassesTextureNamespaces;
        if (configured == null || namespace == null) {
            return false;
        }
        for (String candidate : configured.split(",")) {
            if (candidate.trim()
                .equals(namespace)) {
                return true;
            }
        }
        return false;
    }
}
