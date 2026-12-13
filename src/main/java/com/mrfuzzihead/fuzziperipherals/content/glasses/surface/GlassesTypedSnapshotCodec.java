package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;

/** Versioned typed-object snapshot codec for W1. */
public final class GlassesTypedSnapshotCodec {

    public static final int MAGIC = 0x474C5432; // GLT2
    public static final int VERSION = 1;
    private static final int MAX_ITEM_ID_BYTES = 256;

    private GlassesTypedSnapshotCodec() {}

    public static void encode(GlassesSurface surface, int revision, ByteBuf out) {
        List<GlassesObjectEntry> objects = surface.snapshotObjects();
        out.writeInt(MAGIC);
        out.writeShort(VERSION);
        out.writeLong(surface.getTerminalId());
        out.writeByte(
            surface.getType()
                .ordinal());
        out.writeInt(revision);
        out.writeInt(objects.size());
        for (GlassesObjectEntry object : objects) {
            out.writeByte(object.type);
            out.writeInt(object.id);
            out.writeFloat(object.z);
            out.writeBoolean(object.visible);
            out.writeInt(object.color);
            out.writeFloat(object.opacity);
            out.writeByte(object.anchorX);
            out.writeByte(object.anchorY);
            if (object.type == GlassesObjectEntry.TEXT) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                writeString(out, object.text == null ? "" : object.text);
            } else if (object.type == GlassesObjectEntry.BOX) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
            } else if (object.type == GlassesObjectEntry.LINE) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.x2);
                out.writeFloat(object.y2);
            } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                writeString(out, object.itemId == null ? "" : object.itemId);
                out.writeInt(object.damage);
            } else if (object.type == GlassesObjectEntry.GRADIENT_BOX) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                out.writeInt(object.color2);
                out.writeFloat(object.opacity2);
                out.writeInt(object.gradient);
            } else if (isShape(object.type)) {
                out.writeInt(object.points == null ? 0 : object.points.length);
                if (object.points != null) {
                    for (float point : object.points) {
                        out.writeFloat(point);
                    }
                }
                if (isGradientShape(object.type)) {
                    out.writeInt(object.color2);
                    out.writeFloat(object.opacity2);
                    out.writeInt(object.gradient);
                }
            } else if (object.type == GlassesObjectEntry.FLUID_ICON) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                writeString(out, object.fluidId == null ? "" : object.fluidId);
            } else if (object.type == GlassesObjectEntry.TEXTURE) {
                out.writeFloat(object.x);
                out.writeFloat(object.y);
                out.writeFloat(object.width);
                out.writeFloat(object.height);
                writeString(out, object.textureId == null ? "" : object.textureId);
            } else {
                throw new IllegalArgumentException("unknown glasses object type " + object.type);
            }
            out.writeFloat(object.rotation);
            out.writeBoolean(object.clickable);
        }
    }

    public static GlassesTypedSnapshot decode(ByteBuf in) {
        if (in.readableBytes() < 4) {
            throw new IllegalArgumentException("typed snapshot is too short");
        }
        if (in.readInt() != MAGIC) {
            throw new IllegalArgumentException("bad typed snapshot magic");
        }
        if (in.readableBytes() < 2) {
            throw new IllegalArgumentException("typed snapshot has no version");
        }
        int version = in.readUnsignedShort();
        if (version != VERSION) {
            throw new IllegalArgumentException("unsupported typed snapshot version " + version);
        }
        if (in.readableBytes() < 17) {
            throw new IllegalArgumentException("truncated typed snapshot header");
        }
        long terminalId = in.readLong();
        int typeOrdinal = in.readUnsignedByte();
        GlassesSurfaceType type = typeOrdinal == GlassesSurfaceType.PRIVATE.ordinal() ? GlassesSurfaceType.PRIVATE
            : GlassesSurfaceType.GLOBAL;
        int revision = in.readInt();
        int count = in.readInt();
        if (count < 0 || count > Config.glassesMaxObjects) {
            throw new IllegalArgumentException("bad typed object count " + count);
        }
        List<GlassesObjectEntry> objects = new ArrayList<>(count);
        int lines = 0;
        int icons = 0;
        int textures = 0;
        for (int i = 0; i < count; i++) {
            if (in.readableBytes() < 20) {
                throw new IllegalArgumentException("truncated typed object");
            }
            int objectType = in.readUnsignedByte();
            int id = in.readInt();
            float z = in.readFloat();
            boolean visible = in.readBoolean();
            int color = in.readInt();
            float opacity = in.readFloat();
            int anchorX = in.readUnsignedByte();
            int anchorY = in.readUnsignedByte();
            float x = 0;
            float y = 0;
            float width = 0;
            float height = 0;
            float x2 = 0;
            float y2 = 0;
            String text = null;
            String itemId = null;
            int damage = 0;
            int color2 = color;
            float opacity2 = opacity;
            int gradient = 0;
            float[] points = null;
            String fluidId = null;
            String textureId = null;
            if (objectType == GlassesObjectEntry.TEXT) {
                require(in, 8);
                x = in.readFloat();
                y = in.readFloat();
                text = readString(in, Config.glassesMaxTextLength);
            } else if (objectType == GlassesObjectEntry.BOX) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
            } else if (objectType == GlassesObjectEntry.LINE) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                x2 = in.readFloat();
                y2 = in.readFloat();
                if (++lines > Config.glassesMaxLines) {
                    throw new IllegalArgumentException("typed line cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.ITEM_ICON) {
                require(in, 8);
                x = in.readFloat();
                y = in.readFloat();
                itemId = readString(in, MAX_ITEM_ID_BYTES);
                require(in, 4);
                damage = in.readInt();
                if (++icons > Config.glassesMaxItemIcons) {
                    throw new IllegalArgumentException("typed item-icon cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.GRADIENT_BOX) {
                require(in, 24);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                color2 = in.readInt();
                opacity2 = in.readFloat();
                gradient = in.readInt();
            } else if (isShape(objectType)) {
                require(in, 4);
                int pointCount = in.readInt();
                if (pointCount < 4 || pointCount % 2 != 0 || pointCount / 2 > Config.glassesMaxPolygonPoints) {
                    throw new IllegalArgumentException("bad typed shape point count");
                }
                require(in, pointCount * 4);
                points = new float[pointCount];
                for (int p = 0; p < pointCount; p++) {
                    points[p] = in.readFloat();
                }
                if (isGradientShape(objectType)) {
                    require(in, 12);
                    color2 = in.readInt();
                    opacity2 = in.readFloat();
                    gradient = in.readInt();
                }
                if (objectType == GlassesObjectEntry.LINE_STRIP
                    || objectType == GlassesObjectEntry.GRADIENT_LINE_STRIP) {
                    lines += pointCount / 2;
                    if (lines > Config.glassesMaxLines) {
                        throw new IllegalArgumentException("typed line cap exceeded");
                    }
                }
            } else if (objectType == GlassesObjectEntry.FLUID_ICON) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                fluidId = readString(in, MAX_ITEM_ID_BYTES);
                if (++icons > Config.glassesMaxFluidIcons) {
                    throw new IllegalArgumentException("typed fluid-icon cap exceeded");
                }
            } else if (objectType == GlassesObjectEntry.TEXTURE) {
                require(in, 16);
                x = in.readFloat();
                y = in.readFloat();
                width = in.readFloat();
                height = in.readFloat();
                textureId = readString(in, Config.glassesMaxTexturePathLength);
                try {
                    textureId = TextureObject.validateTextureId(textureId);
                } catch (dan200.computercraft.api.lua.LuaException e) {
                    throw new IllegalArgumentException("invalid typed texture id", e);
                }
                if (width < 0.0F || height < 0.0F
                    || width > Config.glassesMaxTextureSize
                    || height > Config.glassesMaxTextureSize) {
                    throw new IllegalArgumentException("invalid typed texture size");
                }
                if (++textures > Config.glassesMaxTextureObjects) {
                    throw new IllegalArgumentException("typed texture cap exceeded");
                }
            } else {
                throw new IllegalArgumentException("unknown typed object " + objectType);
            }
            if (!finite(z) || !finite(opacity)
                || !finite(x)
                || !finite(y)
                || !finite(width)
                || !finite(height)
                || !finite(x2)
                || !finite(y2)
                || !finite(opacity2)) {
                throw new IllegalArgumentException("non-finite typed object field");
            }
            if (points != null) {
                for (float point : points) {
                    if (!finite(point)) {
                        throw new IllegalArgumentException("non-finite typed shape point");
                    }
                }
            }
            require(in, 5);
            float rotation = in.readFloat();
            if (!finite(rotation)) {
                throw new IllegalArgumentException("non-finite typed rotation");
            }
            boolean clickable = in.readBoolean();
            objects.add(
                new GlassesObjectEntry(
                    objectType,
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
                    textureId));
        }
        if (in.isReadable()) {
            throw new IllegalArgumentException("trailing typed snapshot bytes");
        }
        return new GlassesTypedSnapshot(terminalId, type, revision, objects);
    }

    private static boolean isShape(int type) {
        return type >= GlassesObjectEntry.TRIANGLE && type <= GlassesObjectEntry.GRADIENT_LINE_STRIP;
    }

    private static boolean isGradientShape(int type) {
        return type == GlassesObjectEntry.GRADIENT_TRIANGLE || type == GlassesObjectEntry.GRADIENT_QUAD
            || type == GlassesObjectEntry.GRADIENT_POLYGON
            || type == GlassesObjectEntry.GRADIENT_LINE_STRIP;
    }

    private static boolean finite(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private static void require(ByteBuf in, int bytes) {
        if (in.readableBytes() < bytes) {
            throw new IllegalArgumentException("truncated typed snapshot body");
        }
    }

    private static void writeString(ByteBuf out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.writeBytes(bytes);
    }

    private static String readString(ByteBuf in, int maxChars) {
        require(in, 4);
        int length = in.readInt();
        if (length < 0 || length > maxChars * 4 + 16) {
            throw new IllegalArgumentException("bad typed string length " + length);
        }
        require(in, length);
        byte[] bytes = new byte[length];
        in.readBytes(bytes);
        String value = new String(bytes, StandardCharsets.UTF_8);
        if (value.length() > maxChars) {
            throw new IllegalArgumentException("typed string is too long");
        }
        return value;
    }
}
