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
            } else {
                throw new IllegalArgumentException("unknown glasses object type " + object.type);
            }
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
            } else {
                throw new IllegalArgumentException("unknown typed object " + objectType);
            }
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
                    damage));
        }
        if (in.isReadable()) {
            throw new IllegalArgumentException("trailing typed snapshot bytes");
        }
        return new GlassesTypedSnapshot(terminalId, type, revision, objects);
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
