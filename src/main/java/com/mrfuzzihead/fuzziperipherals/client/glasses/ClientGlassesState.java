package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.HashMap;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Client-side snapshot reassembly. Network-thread safe; rendering reads only immutable snapshots. */
public final class ClientGlassesState {

    private static final int PENDING_TTL_TICKS = 100;
    private static final int SNAPSHOT_TTL_TICKS = 120;
    private static final Map<Long, Pending> PENDING = new HashMap<>();
    private static final Map<Long, TrackedSnapshot> SNAPSHOTS = new HashMap<>();
    private static final Map<Long, Integer> LATEST_REVISIONS = new HashMap<>();
    private static final Map<SurfaceKey, TypedPending> TYPED_PENDING = new HashMap<>();
    private static final Map<SurfaceKey, TypedTracked> TYPED_SNAPSHOTS = new HashMap<>();
    private static final Map<SurfaceKey, Integer> TYPED_LATEST = new HashMap<>();
    private static int ticks;

    private ClientGlassesState() {}

    public static synchronized void accept(GlassesSnapshotMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        long terminalId = message.getTerminalId();
        Integer latest = LATEST_REVISIONS.get(terminalId);
        if (latest != null && message.getRevision() <= latest) {
            return;
        }
        if (message.getChunkCount() <= 0 || message.getChunkCount() > Config.glassesMaxSnapshotChunks
            || message.getChunkIndex() < 0
            || message.getChunkIndex() >= message.getChunkCount()
            || message.getTotalLength() < 0
            || message.getTotalLength() > Config.glassesMaxSnapshotChunks * Config.glassesSnapshotChunkBytes
            || message.getPayload().length > Config.glassesSnapshotChunkBytes) {
            return;
        }
        Pending pending = PENDING.get(terminalId);
        if (pending == null || pending.revision != message.getRevision()
            || pending.chunkCount != message.getChunkCount()) {
            pending = new Pending(message.getRevision(), message.getChunkCount(), ticks);
            PENDING.put(terminalId, pending);
        }
        pending.lastTick = ticks;
        if (pending.received[message.getChunkIndex()]) {
            return;
        }
        pending.received[message.getChunkIndex()] = true;
        pending.chunks[message.getChunkIndex()] = message.getPayload();
        pending.length += message.getPayload().length;
        pending.receivedCount++;
        if (pending.receivedCount < pending.chunkCount) {
            return;
        }
        byte[] payload = new byte[pending.length];
        int offset = 0;
        for (byte[] chunk : pending.chunks) {
            if (chunk == null) {
                PENDING.remove(terminalId);
                return;
            }
            System.arraycopy(chunk, 0, payload, offset, chunk.length);
            offset += chunk.length;
        }
        PENDING.remove(terminalId);
        if (payload.length != message.getTotalLength()) {
            return;
        }
        try {
            ByteBuf buffer = Unpooled.wrappedBuffer(payload);
            GlassesSnapshot snapshot = GlassesSnapshotCodec.decode(buffer);
            if (snapshot.terminalId == terminalId) {
                SNAPSHOTS.put(terminalId, new TrackedSnapshot(snapshot, ticks));
                LATEST_REVISIONS.put(terminalId, message.getRevision());
            }
        } catch (RuntimeException ignored) {
            // A malformed snapshot is dropped; the next heartbeat will replace it.
        }
    }

    public static synchronized void acceptTyped(GlassesTypedSnapshotMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        SurfaceKey key = new SurfaceKey(message.getTerminalId(), message.getSurfaceType());
        Integer latest = TYPED_LATEST.get(key);
        if (latest != null && message.getRevision() <= latest) {
            return;
        }
        if (message.getChunkCount() <= 0 || message.getChunkCount() > Config.glassesMaxSnapshotChunks
            || message.getChunkIndex() < 0
            || message.getChunkIndex() >= message.getChunkCount()
            || message.getTotalLength() < 0
            || message.getTotalLength() > Config.glassesMaxSnapshotChunks * Config.glassesSnapshotChunkBytes
            || message.getPayload().length > Config.glassesSnapshotChunkBytes) {
            return;
        }
        TypedPending pending = TYPED_PENDING.get(key);
        if (pending == null || pending.revision != message.getRevision()
            || pending.chunkCount != message.getChunkCount()) {
            pending = new TypedPending(message.getRevision(), message.getChunkCount(), ticks);
            TYPED_PENDING.put(key, pending);
        }
        pending.lastTick = ticks;
        if (pending.received[message.getChunkIndex()]) {
            return;
        }
        pending.received[message.getChunkIndex()] = true;
        pending.chunks[message.getChunkIndex()] = message.getPayload();
        pending.length += message.getPayload().length;
        pending.receivedCount++;
        if (pending.receivedCount < pending.chunkCount) {
            return;
        }
        byte[] payload = new byte[pending.length];
        int offset = 0;
        for (byte[] chunk : pending.chunks) {
            if (chunk == null) {
                TYPED_PENDING.remove(key);
                return;
            }
            System.arraycopy(chunk, 0, payload, offset, chunk.length);
            offset += chunk.length;
        }
        TYPED_PENDING.remove(key);
        if (payload.length != message.getTotalLength()) {
            return;
        }
        try {
            GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(Unpooled.wrappedBuffer(payload));
            if (snapshot.terminalId == message.getTerminalId()
                && snapshot.surfaceType.ordinal() == message.getSurfaceType()) {
                TYPED_SNAPSHOTS.put(key, new TypedTracked(snapshot, ticks));
                TYPED_LATEST.put(key, message.getRevision());
                ClientGlassesWorldState.acceptSnapshot(snapshot);
            }
        } catch (RuntimeException ignored) {
            // Malformed typed snapshot: keep the last good surface.
        }
    }

    public static synchronized GlassesTypedSnapshot getTyped(long terminalId, GlassesSurfaceType type) {
        TypedTracked tracked = TYPED_SNAPSHOTS
            .get(new SurfaceKey(terminalId, type == null ? GlassesSurfaceType.GLOBAL.ordinal() : type.ordinal()));
        return tracked == null ? null : tracked.snapshot;
    }

    public static synchronized GlassesSnapshot get(long terminalId) {
        TrackedSnapshot tracked = SNAPSHOTS.get(terminalId);
        return tracked == null ? null : tracked.snapshot;
    }

    public static synchronized void clear(long terminalId) {
        ClientGlassesWidgetState.clear(terminalId);
        PENDING.remove(terminalId);
        SNAPSHOTS.remove(terminalId);
        LATEST_REVISIONS.remove(terminalId);
        TYPED_PENDING.keySet()
            .removeIf(key -> key.terminalId == terminalId);
        TYPED_SNAPSHOTS.keySet()
            .removeIf(key -> key.terminalId == terminalId);
        TYPED_LATEST.keySet()
            .removeIf(key -> key.terminalId == terminalId);
        ClientGlassesWorldState.clear(terminalId);
    }

    public static synchronized void clearAll() {
        ClientGlassesWidgetState.clearAll();
        PENDING.clear();
        SNAPSHOTS.clear();
        LATEST_REVISIONS.clear();
        TYPED_PENDING.clear();
        TYPED_SNAPSHOTS.clear();
        TYPED_LATEST.clear();
        ClientGlassesWorldState.clearAll();
    }

    public static synchronized void tick() {
        ticks++;
        PENDING.entrySet()
            .removeIf(entry -> ticks - entry.getValue().lastTick > PENDING_TTL_TICKS);
        SNAPSHOTS.entrySet()
            .removeIf(entry -> ticks - entry.getValue().lastTick > SNAPSHOT_TTL_TICKS);
        TYPED_PENDING.entrySet()
            .removeIf(entry -> ticks - entry.getValue().lastTick > PENDING_TTL_TICKS);
        TYPED_SNAPSHOTS.entrySet()
            .removeIf(entry -> ticks - entry.getValue().lastTick > SNAPSHOT_TTL_TICKS);
        ClientGlassesWorldState.tick();
    }

    private static final class Pending {

        private final int revision;
        private final int chunkCount;
        private final byte[][] chunks;
        private final boolean[] received;
        private int receivedCount;
        private int length;
        private int lastTick;

        private Pending(int revision, int chunkCount, int lastTick) {
            this.revision = revision;
            this.chunkCount = chunkCount;
            this.chunks = new byte[chunkCount][];
            this.received = new boolean[chunkCount];
            this.lastTick = lastTick;
        }
    }

    private static final class TrackedSnapshot {

        private final GlassesSnapshot snapshot;
        private final int lastTick;

        private TrackedSnapshot(GlassesSnapshot snapshot, int lastTick) {
            this.snapshot = snapshot;
            this.lastTick = lastTick;
        }
    }

    private static final class SurfaceKey {

        private final long terminalId;
        private final int surfaceType;

        private SurfaceKey(long terminalId, int surfaceType) {
            this.terminalId = terminalId;
            this.surfaceType = surfaceType;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof SurfaceKey)) {
                return false;
            }
            SurfaceKey key = (SurfaceKey) other;
            return terminalId == key.terminalId && surfaceType == key.surfaceType;
        }

        @Override
        public int hashCode() {
            return (int) (terminalId ^ (terminalId >>> 32)) * 31 + surfaceType;
        }
    }

    private static final class TypedPending {

        private final int revision;
        private final int chunkCount;
        private final byte[][] chunks;
        private final boolean[] received;
        private int receivedCount;
        private int length;
        private int lastTick;

        private TypedPending(int revision, int chunkCount, int lastTick) {
            this.revision = revision;
            this.chunkCount = chunkCount;
            this.chunks = new byte[chunkCount][];
            this.received = new boolean[chunkCount];
            this.lastTick = lastTick;
        }
    }

    private static final class TypedTracked {

        private final GlassesTypedSnapshot snapshot;
        private final int lastTick;

        private TypedTracked(GlassesTypedSnapshot snapshot, int lastTick) {
            this.snapshot = snapshot;
            this.lastTick = lastTick;
        }
    }
}
