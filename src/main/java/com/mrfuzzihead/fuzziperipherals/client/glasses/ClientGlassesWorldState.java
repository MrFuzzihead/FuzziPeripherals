package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldInterpolation;

/**
 * Client-side world snapshot transition and interpolation store, keyed by terminal id and surface type. Network-thread
 * safe; renderer reads immutable interpolated lists.
 */
public final class ClientGlassesWorldState {

    public static final int TTL_TICKS = 120;
    public static final long MILLIS_PER_TICK = 50L;

    public interface Clock {

        long millis();
    }

    private static final Clock SYSTEM_CLOCK = System::currentTimeMillis;

    private static final Map<SurfaceKey, SurfaceState> SURFACES = new HashMap<>();
    private static Clock clock = SYSTEM_CLOCK;
    private static int ticks;

    private ClientGlassesWorldState() {}

    public static synchronized void setClock(Clock newClock) {
        clock = newClock == null ? SYSTEM_CLOCK : newClock;
    }

    public static synchronized void resetClock() {
        clock = SYSTEM_CLOCK;
    }

    public static synchronized long nowMillis() {
        return clock.millis();
    }

    private static boolean worldActive() {
        return Config.glassesEnabled && Config.glassesWorldEnabled;
    }

    /** Integrate a decoded typed snapshot transition. */
    public static synchronized void acceptSnapshot(GlassesTypedSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        if (!worldActive()) {
            clearAll();
            return;
        }
        SurfaceKey key = new SurfaceKey(
            snapshot.terminalId,
            snapshot.surfaceType == null ? GlassesSurfaceType.GLOBAL.ordinal() : snapshot.surfaceType.ordinal());
        long now = clock.millis();
        SurfaceState existing = SURFACES.get(key);
        Map<Integer, GlassesWorldEntry> oldCurrent = existing == null ? Collections.emptyMap() : existing.current;
        Map<Integer, GlassesWorldEntry> newCurrent = new LinkedHashMap<>();
        for (GlassesWorldEntry entry : snapshot.worldObjects) {
            if (entry != null) {
                newCurrent.put(entry.id, entry);
            }
        }
        Map<Integer, Transition> transitions = new HashMap<>();
        for (Map.Entry<Integer, GlassesWorldEntry> newEntry : newCurrent.entrySet()) {
            int id = newEntry.getKey();
            GlassesWorldEntry target = newEntry.getValue();
            GlassesWorldEntry previousRaw = oldCurrent.get(id);
            if (previousRaw != null && previousRaw.type == target.type) {
                GlassesWorldEntry from = sampleExisting(existing, id, previousRaw, now);
                long duration = Math.max(0, target.interpolationTicks) * MILLIS_PER_TICK;
                transitions.put(id, new Transition(from, target, now, duration));
            } else {
                transitions.put(id, new Transition(target, target, now, 0L));
            }
        }
        SURFACES.put(
            key,
            new SurfaceState(
                snapshot.terminalId,
                key.surfaceType,
                snapshot.revision,
                ticks,
                oldCurrent,
                newCurrent,
                transitions));
    }

    private static GlassesWorldEntry sampleExisting(SurfaceState existing, int id, GlassesWorldEntry fallback,
        long now) {
        if (existing == null) {
            return fallback;
        }
        Transition transition = existing.transitions.get(id);
        if (transition == null) {
            return fallback;
        }
        return sampleTransition(transition, now);
    }

    private static GlassesWorldEntry sampleTransition(Transition transition, long now) {
        if (transition == null) {
            return null;
        }
        long elapsed = now - transition.startMillis;
        if (transition.durationMillis <= 0L || elapsed >= transition.durationMillis) {
            return transition.to;
        }
        if (elapsed <= 0L) {
            return transition.from;
        }
        float alpha = Math.max(0.0F, Math.min(1.0F, elapsed / (float) transition.durationMillis));
        return GlassesWorldInterpolation.interpolate(transition.from, transition.to, alpha);
    }

    private static SurfaceKey key(long terminalId, GlassesSurfaceType type) {
        return new SurfaceKey(terminalId, type == null ? GlassesSurfaceType.GLOBAL.ordinal() : type.ordinal());
    }

    /** Immutable interpolated entries for one surface at the current clock time. */
    public static synchronized List<GlassesWorldEntry> getInterpolated(long terminalId, GlassesSurfaceType type) {
        if (!worldActive()) {
            clearAll();
            return Collections.emptyList();
        }
        SurfaceState state = SURFACES.get(key(terminalId, type));
        if (state == null) {
            return Collections.emptyList();
        }
        return sampleState(state, clock.millis());
    }

    /** Immutable interpolated entries at an explicit clock timestamp (useful for tests). */
    public static synchronized List<GlassesWorldEntry> getInterpolatedAt(long terminalId, GlassesSurfaceType type,
        long nowMillis) {
        if (!worldActive()) {
            clearAll();
            return Collections.emptyList();
        }
        SurfaceState state = SURFACES.get(key(terminalId, type));
        return state == null ? Collections.emptyList() : sampleState(state, nowMillis);
    }

    private static List<GlassesWorldEntry> sampleState(SurfaceState state, long now) {
        if (state.current.isEmpty()) {
            return Collections.emptyList();
        }
        List<GlassesWorldEntry> result = new ArrayList<>(state.current.size());
        for (GlassesWorldEntry currentEntry : state.current.values()) {
            Transition transition = state.transitions.get(currentEntry.id);
            result.add(transition == null ? currentEntry : sampleTransition(transition, now));
        }
        return Collections.unmodifiableList(result);
    }

    public static synchronized GlassesWorldEntry getInterpolatedEntry(long terminalId, GlassesSurfaceType type,
        int id) {
        for (GlassesWorldEntry entry : getInterpolated(terminalId, type)) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    /** Immutable map of the previous snapshot's entries for a surface. */
    public static synchronized Map<Integer, GlassesWorldEntry> getPrevious(long terminalId, GlassesSurfaceType type) {
        SurfaceState state = SURFACES.get(key(terminalId, type));
        if (state == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(state.previous));
    }

    /** Immutable map of the current (target) snapshot's entries for a surface. */
    public static synchronized Map<Integer, GlassesWorldEntry> getCurrent(long terminalId, GlassesSurfaceType type) {
        SurfaceState state = SURFACES.get(key(terminalId, type));
        if (state == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(state.current));
    }

    public static synchronized List<GlassesWorldEntry> getPreviousEntries(long terminalId, GlassesSurfaceType type) {
        return new ArrayList<>(getPrevious(terminalId, type).values());
    }

    public static synchronized List<GlassesWorldEntry> getCurrentEntries(long terminalId, GlassesSurfaceType type) {
        return new ArrayList<>(getCurrent(terminalId, type).values());
    }

    public static synchronized void clear(long terminalId) {
        SURFACES.keySet()
            .removeIf(key -> key.terminalId == terminalId);
    }

    public static synchronized void clearAll() {
        SURFACES.clear();
    }

    public static synchronized void tick() {
        if (!worldActive()) {
            clearAll();
            return;
        }
        ticks++;
        SURFACES.entrySet()
            .removeIf(entry -> ticks - entry.getValue().lastTick > TTL_TICKS);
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

    private static final class Transition {

        private final GlassesWorldEntry from;
        private final GlassesWorldEntry to;
        private final long startMillis;
        private final long durationMillis;

        private Transition(GlassesWorldEntry from, GlassesWorldEntry to, long startMillis, long durationMillis) {
            this.from = from;
            this.to = to;
            this.startMillis = startMillis;
            this.durationMillis = durationMillis;
        }
    }

    private static final class SurfaceState {

        private final long terminalId;
        private final int surfaceType;
        private final int revision;
        private final int lastTick;
        private final Map<Integer, GlassesWorldEntry> previous;
        private final Map<Integer, GlassesWorldEntry> current;
        private final Map<Integer, Transition> transitions;

        private SurfaceState(long terminalId, int surfaceType, int revision, int lastTick,
            Map<Integer, GlassesWorldEntry> previous, Map<Integer, GlassesWorldEntry> current,
            Map<Integer, Transition> transitions) {
            this.terminalId = terminalId;
            this.surfaceType = surfaceType;
            this.revision = revision;
            this.lastTick = lastTick;
            this.previous = Collections.unmodifiableMap(new LinkedHashMap<>(previous));
            this.current = Collections.unmodifiableMap(new LinkedHashMap<>(current));
            this.transitions = transitions;
        }
    }
}
