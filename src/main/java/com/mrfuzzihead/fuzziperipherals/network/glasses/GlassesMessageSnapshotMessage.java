package com.mrfuzzihead.fuzziperipherals.network.glasses;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.Config;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * Dedicated S2C snapshot for the passive HUD message queue. The payload is capped by message count and by total UTF-8
 * bytes so a queue can never produce an unbounded packet.
 */
public final class GlassesMessageSnapshotMessage implements IMessage {

    private static final int HEADER_BYTES = 16;
    private static final int ENTRY_OVERHEAD_BYTES = 18;
    private static final int MAX_UTF8_BYTES_PER_CHAR = 4;

    private long terminalId;
    private int revision;
    private List<Entry> messages = Collections.emptyList();

    public GlassesMessageSnapshotMessage() {}

    public GlassesMessageSnapshotMessage(long terminalId, int revision, List<Entry> messages) {
        this.terminalId = terminalId;
        this.revision = revision;
        this.messages = messages == null ? Collections.<Entry>emptyList() : new ArrayList<>(messages);
    }

    public long getTerminalId() {
        return terminalId;
    }

    public int getRevision() {
        return revision;
    }

    public List<Entry> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        int maxCount = Math.max(0, Config.glassesMaxMessages);
        int maxLength = Math.max(0, Config.glassesMaxMessageLength);
        int maxTextBytes = maxLength * MAX_UTF8_BYTES_PER_CHAR;
        int remaining = Math.max(0, Config.glassesMaxMessageBytes);

        ByteBuf body = Unpooled.buffer();
        try {
            int count = 0;
            for (Entry entry : messages) {
                if (count >= maxCount || entry == null) {
                    break;
                }
                String text = truncateChars(entry.text == null ? "" : entry.text, maxLength);
                byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
                textBytes = truncateBytes(textBytes, Math.min(textBytes.length, maxTextBytes));
                if (remaining < ENTRY_OVERHEAD_BYTES) {
                    break;
                }
                textBytes = truncateBytes(textBytes, remaining - ENTRY_OVERHEAD_BYTES);
                int entryBytes = ENTRY_OVERHEAD_BYTES + textBytes.length;
                body.writeInt(entry.id);
                body.writeInt(entry.createdTick);
                body.writeInt(entry.color & 0xFFFFFF);
                body.writeFloat(entry.alpha);
                body.writeShort(textBytes.length);
                body.writeBytes(textBytes);
                remaining -= entryBytes;
                count++;
            }
            buffer.writeLong(terminalId);
            buffer.writeInt(revision);
            buffer.writeInt(count);
            buffer.writeBytes(body);
        } finally {
            body.release();
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        if (buffer.readableBytes() < HEADER_BYTES) {
            throw new IllegalArgumentException("truncated glasses message snapshot header");
        }
        terminalId = buffer.readLong();
        revision = buffer.readInt();
        int count = buffer.readInt();
        if (terminalId <= 0L) {
            throw new IllegalArgumentException("invalid glasses message terminal");
        }
        int maxCount = Math.max(0, Config.glassesMaxMessages);
        if (count < 0 || count > maxCount) {
            throw new IllegalArgumentException("invalid glasses message count " + count);
        }
        int maxLength = Math.max(0, Config.glassesMaxMessageLength);
        int maxTextBytes = maxLength * MAX_UTF8_BYTES_PER_CHAR;
        int maxBytes = Math.max(0, Config.glassesMaxMessageBytes);
        int total = HEADER_BYTES;
        List<Entry> decoded = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (buffer.readableBytes() < ENTRY_OVERHEAD_BYTES) {
                throw new IllegalArgumentException("truncated glasses message entry " + i);
            }
            int id = buffer.readInt();
            int createdTick = buffer.readInt();
            int color = buffer.readInt();
            float alpha = buffer.readFloat();
            int length = buffer.readUnsignedShort();
            if (length > maxTextBytes) {
                throw new IllegalArgumentException("glasses message text is too long");
            }
            if (buffer.readableBytes() < length) {
                throw new IllegalArgumentException("truncated glasses message text");
            }
            total += ENTRY_OVERHEAD_BYTES + length;
            if (total > maxBytes) {
                throw new IllegalArgumentException("glasses message snapshot is too large");
            }
            byte[] textBytes = new byte[length];
            buffer.readBytes(textBytes);
            String text = decodeUtf8(textBytes);
            if (text.codePointCount(0, text.length()) > maxLength) {
                throw new IllegalArgumentException("glasses message text exceeds the length cap");
            }
            decoded.add(new Entry(id, createdTick, color, alpha, text));
        }
        messages = decoded;
    }

    private static String truncateChars(String text, int maxLength) {
        if (text.codePointCount(0, text.length()) <= maxLength) {
            return text;
        }
        int end = text.offsetByCodePoints(0, maxLength);
        return text.substring(0, end);
    }

    private static byte[] truncateBytes(byte[] bytes, int allowed) {
        if (allowed < 0 || bytes.length <= allowed) {
            return bytes;
        }
        int end = allowed;
        while (end > 0 && (bytes[end] & 0xC0) == 0x80) {
            end--;
        }
        return Arrays.copyOf(bytes, end);
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("malformed UTF-8 glasses message", e);
        }
    }

    /** One immutable message entry on the wire. */
    public static final class Entry {

        private final int id;
        private final int createdTick;
        private final int color;
        private final float alpha;
        private final String text;

        public Entry(int id, int createdTick, int color, float alpha, String text) {
            this.id = id;
            this.createdTick = createdTick;
            this.color = color & 0xFFFFFF;
            this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
            this.text = text == null ? "" : text;
        }

        public int getId() {
            return id;
        }

        public int getCreatedTick() {
            return createdTick;
        }

        public int getColor() {
            return color;
        }

        public float getAlpha() {
            return alpha;
        }

        public String getText() {
            return text;
        }
    }
}
