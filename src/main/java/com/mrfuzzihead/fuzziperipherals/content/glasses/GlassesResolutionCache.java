package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** Per-player, per-terminal cached client GUI resolution. */
public final class GlassesResolutionCache {

    public enum Result {
        ACCEPTED,
        STALE,
        WRONG_TERMINAL,
        RATE_LIMITED,
        INVALID
    }

    private static final Map<Key, Entry> ENTRIES = new HashMap<>();

    private GlassesResolutionCache() {}

    public static int request(DisplayHost host, EntityPlayerMP player) {
        if (host == null || player == null) {
            return 0;
        }
        return requestForTerminal(player, host.getTerminalId());
    }

    /**
     * Queue a resolution request for the server tick. Used by {@code waitForResolution}, which is called on a
     * computer worker thread and must not send packets directly.
     */
    public static void requestLater(DisplayHost host, EntityPlayerMP player) {
        if (host == null || player == null) {
            return;
        }
        final long terminalId = host.getTerminalId();
        if (terminalId <= 0L) {
            return;
        }
        final EntityPlayerMP target = player;
        GlassesServerEvents.enqueueTask(new Runnable() {

            @Override
            public void run() {
                requestForTerminal(target, terminalId);
            }
        });
    }

    private static synchronized int requestForTerminal(EntityPlayerMP player, long terminalId) {
        if (player == null || terminalId <= 0L) {
            return 0;
        }
        Key key = new Key(player.getUniqueID(), terminalId);
        Entry entry = ENTRIES.computeIfAbsent(key, ignored -> new Entry());
        entry.sequence++;
        entry.pendingSequence = entry.sequence;
        entry.requestedAt = System.currentTimeMillis();
        if (player.playerNetServerHandler != null) {
            GlassesNetwork.sendResolutionRequest(player, terminalId, entry.pendingSequence);
        }
        return entry.pendingSequence;
    }

    static synchronized int markRequestForTest(EntityPlayerMP player, long terminalId) {
        if (player == null || terminalId <= 0L) {
            return 0;
        }
        Key key = new Key(player.getUniqueID(), terminalId);
        Entry entry = ENTRIES.computeIfAbsent(key, ignored -> new Entry());
        entry.sequence++;
        entry.pendingSequence = entry.sequence;
        entry.requestedAt = System.currentTimeMillis();
        return entry.pendingSequence;
    }

    public static synchronized Result accept(EntityPlayerMP player, GlassesResolutionReplyMessage message) {
        if (player == null || player.worldObj == null || message == null || message.getTerminalId() <= 0L) {
            return Result.INVALID;
        }
        if (GlassesSlots.terminalId(player) != message.getTerminalId()) {
            return Result.WRONG_TERMINAL;
        }
        if (message.getWidth() <= 0 || message.getHeight() <= 0
            || message.getWidth() > Config.glassesMaxResolution
            || message.getHeight() > Config.glassesMaxResolution) {
            return Result.INVALID;
        }
        Key key = new Key(player.getUniqueID(), message.getTerminalId());
        Entry entry = ENTRIES.computeIfAbsent(key, ignored -> new Entry());
        long now = System.currentTimeMillis();
        if (message.getSequence() != 0) {
            if (entry.pendingSequence <= 0 || entry.pendingSequence != message.getSequence()
                || now - entry.requestedAt > Config.glassesResolutionTimeoutMillis) {
                return Result.STALE;
            }
        }
        if (now - entry.rateStart >= 1000L) {
            entry.rateStart = now;
            entry.repliesInWindow = 0;
        }
        if (entry.repliesInWindow >= Config.glassesMaxResolutionRepliesPerSecond) {
            return Result.RATE_LIMITED;
        }
        entry.repliesInWindow++;
        entry.width = message.getWidth();
        entry.height = message.getHeight();
        entry.pendingSequence = 0;
        return Result.ACCEPTED;
    }

    public static synchronized int[] get(EntityPlayerMP player, long terminalId) {
        if (player == null || terminalId <= 0L) {
            return null;
        }
        Entry entry = ENTRIES.get(new Key(player.getUniqueID(), terminalId));
        return entry == null || entry.width <= 0 || entry.height <= 0 ? null : new int[] { entry.width, entry.height };
    }

    public static synchronized void clear(EntityPlayerMP player, long terminalId) {
        if (player != null) {
            ENTRIES.remove(new Key(player.getUniqueID(), terminalId));
        }
    }

    public static synchronized void clearTerminal(long terminalId) {
        Iterator<Map.Entry<Key, Entry>> iterator = ENTRIES.entrySet()
            .iterator();
        while (iterator.hasNext()) {
            if (iterator.next()
                .getKey().terminalId == terminalId) {
                iterator.remove();
            }
        }
    }

    public static synchronized void clearAll() {
        ENTRIES.clear();
    }

    private static final class Entry {

        private int sequence;
        private int pendingSequence;
        private long requestedAt;
        private long rateStart;
        private int repliesInWindow;
        private int width;
        private int height;
    }

    private static final class Key {

        private final UUID playerId;
        private final long terminalId;

        private Key(UUID playerId, long terminalId) {
            this.playerId = playerId;
            this.terminalId = terminalId;
        }

        @Override
        public int hashCode() {
            return 31 * playerId.hashCode() + Long.hashCode(terminalId);
        }

        @Override
        public boolean equals(Object object) {
            if (!(object instanceof Key)) {
                return false;
            }
            Key other = (Key) object;
            return terminalId == other.terminalId && playerId.equals(other.playerId);
        }
    }
}
