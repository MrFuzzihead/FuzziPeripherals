package com.mrfuzzihead.fuzziperipherals.network.neural;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/**
 * S2C bounded snapshot for the worn Neural Links screen. Invalid or truncated payloads decode as invalid so the
 * client handler never exposes a malformed snapshot.
 */
public final class NeuralLinkStateMessage implements IMessage {

    public static final int PROTOCOL_VERSION = 1;

    private int version = PROTOCOL_VERSION;
    private NeuralLinkSnapshot snapshot;
    private boolean supportedVersion = true;
    private boolean valid;

    public NeuralLinkStateMessage() {}

    public NeuralLinkStateMessage(NeuralLinkSnapshot snapshot) {
        if (snapshot == null) {
            throw new IllegalArgumentException("Neural link snapshot is required");
        }
        this.version = PROTOCOL_VERSION;
        this.snapshot = snapshot;
        this.supportedVersion = true;
        this.valid = true;
    }

    public int getVersion() {
        return version;
    }

    public NeuralLinkSnapshot getSnapshot() {
        return snapshot;
    }

    public boolean isSupportedVersion() {
        return supportedVersion;
    }

    public boolean isValid() {
        return valid;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        valid = false;
        supportedVersion = false;
        snapshot = null;
        if (buffer == null || buffer.readableBytes() < 1) {
            return;
        }
        try {
            int decodedVersion = buffer.readUnsignedByte();
            version = decodedVersion;
            if (decodedVersion != PROTOCOL_VERSION) {
                return;
            }
            supportedVersion = true;
            requireReadable(buffer, 5);
            int revision = buffer.readInt();
            int linkCount = buffer.readUnsignedByte();
            if (linkCount > NeuralLinkSnapshot.MAX_LINKS) {
                return;
            }
            List<NeuralLinkSnapshot.LinkedHost> linked = new ArrayList<>(linkCount);
            for (int i = 0; i < linkCount; i++) {
                linked.add(readLinkedHost(buffer));
            }
            requireReadable(buffer, 1);
            int candidateCount = buffer.readUnsignedByte();
            if (candidateCount > NeuralLinkSnapshot.MAX_CANDIDATES) {
                return;
            }
            List<NeuralLinkSnapshot.NearbyHost> nearby = new ArrayList<>(candidateCount);
            for (int i = 0; i < candidateCount; i++) {
                nearby.add(readNearbyHost(buffer));
            }
            if (buffer.readableBytes() != 0) {
                return;
            }
            snapshot = new NeuralLinkSnapshot(revision, linked, nearby);
            valid = true;
        } catch (RuntimeException ignored) {
            valid = false;
            snapshot = null;
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (buffer == null) {
            throw new IllegalArgumentException("neural link state buffer is null");
        }
        if (snapshot == null) {
            throw new IllegalArgumentException("neural link state snapshot is null");
        }
        List<NeuralLinkSnapshot.LinkedHost> linked = snapshot.getLinkedHosts();
        List<NeuralLinkSnapshot.NearbyHost> nearby = snapshot.getNearbyHosts();
        if (linked.size() > NeuralLinkSnapshot.MAX_LINKS || nearby.size() > NeuralLinkSnapshot.MAX_CANDIDATES) {
            throw new IllegalArgumentException("neural link snapshot exceeds wire limits");
        }
        buffer.writeByte(PROTOCOL_VERSION);
        buffer.writeInt(snapshot.getRevision());
        buffer.writeByte(linked.size());
        for (NeuralLinkSnapshot.LinkedHost entry : linked) {
            UUID linkId = entry.getLinkId();
            UUID endpointUuid = entry.getEndpointUuid();
            buffer.writeLong(linkId.getMostSignificantBits());
            buffer.writeLong(linkId.getLeastSignificantBits());
            buffer.writeLong(endpointUuid.getMostSignificantBits());
            buffer.writeLong(endpointUuid.getLeastSignificantBits());
            buffer.writeInt(entry.getEntityId());
            buffer.writeByte(entry.getStatus());
            byte[] name = encodeName(entry.getName());
            buffer.writeShort(name.length);
            buffer.writeBytes(name);
        }
        buffer.writeByte(nearby.size());
        for (NeuralLinkSnapshot.NearbyHost entry : nearby) {
            buffer.writeInt(entry.getEntityId());
            byte[] name = encodeName(entry.getName());
            buffer.writeShort(name.length);
            buffer.writeBytes(name);
        }
    }

    private static NeuralLinkSnapshot.LinkedHost readLinkedHost(ByteBuf buffer) {
        requireReadable(buffer, 16 + 16 + 4 + 1 + 2);
        long linkMost = buffer.readLong();
        long linkLeast = buffer.readLong();
        long endpointMost = buffer.readLong();
        long endpointLeast = buffer.readLong();
        if ((linkMost == 0L && linkLeast == 0L) || (endpointMost == 0L && endpointLeast == 0L)) {
            throw new IllegalArgumentException("neural link entry contains a zero id");
        }
        int entityId = buffer.readInt();
        int status = buffer.readUnsignedByte();
        if (status < NeuralLinkSnapshot.STATUS_READY || status > NeuralLinkSnapshot.STATUS_UNAVAILABLE) {
            throw new IllegalArgumentException("unknown neural link status " + status);
        }
        String name = readName(buffer);
        return new NeuralLinkSnapshot.LinkedHost(
            new UUID(linkMost, linkLeast),
            new UUID(endpointMost, endpointLeast),
            entityId,
            status,
            name);
    }

    private static NeuralLinkSnapshot.NearbyHost readNearbyHost(ByteBuf buffer) {
        requireReadable(buffer, 4 + 2);
        int entityId = buffer.readInt();
        if (entityId <= 0) {
            throw new IllegalArgumentException("invalid nearby host entity id " + entityId);
        }
        String name = readName(buffer);
        return new NeuralLinkSnapshot.NearbyHost(entityId, name);
    }

    private static String readName(ByteBuf buffer) {
        int length = buffer.readUnsignedShort();
        if (length <= 0 || length > NeuralLinkSnapshot.MAX_NAME_BYTES) {
            throw new IllegalArgumentException("invalid neural link name length " + length);
        }
        requireReadable(buffer, length);
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return decodeUtf8(bytes);
    }

    private static void requireReadable(ByteBuf buffer, int bytes) {
        if (bytes < 0 || buffer.readableBytes() < bytes) {
            throw new IllegalArgumentException("truncated neural link state payload");
        }
    }

    private static byte[] encodeName(String name) {
        String safe = name == null ? "" : name;
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0) {
            return new byte[] { '?' };
        }
        if (bytes.length <= NeuralLinkSnapshot.MAX_NAME_BYTES) {
            return bytes;
        }
        int end = NeuralLinkSnapshot.MAX_NAME_BYTES;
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
            throw new IllegalArgumentException("malformed UTF-8 neural link name", e);
        }
    }
}
