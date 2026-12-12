package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.Config;

import io.netty.buffer.ByteBuf;

/** Versioned, pure ByteBuf snapshot codec. */
public final class GlassesSnapshotCodec {

    public static final int MAGIC = 0x474C5331; // GLS1
    public static final int VERSION = 1;

    private GlassesSnapshotCodec() {}

    public static void encode(GlassesSurface surface, int revision, ByteBuf out) {
        List<GlassesTextEntry> entries = surface.snapshotTexts();
        out.writeInt(MAGIC);
        out.writeShort(VERSION);
        out.writeLong(surface.getTerminalId());
        out.writeInt(revision);
        out.writeInt(entries.size());
        for (GlassesTextEntry entry : entries) {
            out.writeInt(entry.id);
            out.writeFloat(entry.x);
            out.writeFloat(entry.y);
            out.writeInt(entry.color);
            out.writeBoolean(entry.visible);
            writeString(out, entry.text == null ? "" : entry.text);
        }
    }

    public static GlassesSnapshot decode(ByteBuf in) {
        if (in.readableBytes() < 4) {
            throw new IllegalArgumentException("snapshot is too short");
        }
        int magic = in.readInt();
        if (magic != MAGIC) {
            throw new IllegalArgumentException("bad snapshot magic");
        }
        if (in.readableBytes() < 2) {
            throw new IllegalArgumentException("snapshot has no version");
        }
        int version = in.readUnsignedShort();
        if (version != VERSION) {
            throw new IllegalArgumentException("unsupported snapshot version " + version);
        }
        if (in.readableBytes() < 16) {
            throw new IllegalArgumentException("truncated snapshot header");
        }
        long terminalId = in.readLong();
        int revision = in.readInt();
        int count = in.readInt();
        if (count < 0 || count > Config.glassesMaxObjects) {
            throw new IllegalArgumentException("bad text count " + count);
        }
        List<GlassesTextEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (in.readableBytes() < 21) {
                throw new IllegalArgumentException("truncated text entry");
            }
            int id = in.readInt();
            float x = in.readFloat();
            float y = in.readFloat();
            int color = in.readInt();
            boolean visible = in.readBoolean();
            String text = readString(in);
            if (text.length() > Config.glassesMaxTextLength) {
                throw new IllegalArgumentException("text entry is too long");
            }
            entries.add(new GlassesTextEntry(id, x, y, color, visible, text));
        }
        if (in.isReadable()) {
            throw new IllegalArgumentException("trailing snapshot bytes");
        }
        return new GlassesSnapshot(terminalId, revision, entries);
    }

    private static void writeString(ByteBuf out, String value) {
        byte[] bytes = value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.writeBytes(bytes);
    }

    private static String readString(ByteBuf in) {
        if (in.readableBytes() < 4) {
            throw new IllegalArgumentException("truncated string length");
        }
        int length = in.readInt();
        if (length < 0 || length > Config.glassesMaxTextLength * 4 + 16) {
            throw new IllegalArgumentException("bad string length " + length);
        }
        byte[] bytes = new byte[length];
        in.readBytes(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

}
