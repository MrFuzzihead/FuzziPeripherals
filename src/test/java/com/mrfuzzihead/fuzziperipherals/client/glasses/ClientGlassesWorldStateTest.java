package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** Client world snapshot transitions, interpolation, clock rebasing, TTL and cleanup integration. */
class ClientGlassesWorldStateTest {

    private boolean oldEnabled;
    private boolean oldWorldEnabled;
    private final long[] now = { 1000L };

    @BeforeEach
    void setup() {
        oldEnabled = Config.glassesEnabled;
        oldWorldEnabled = Config.glassesWorldEnabled;
        Config.glassesEnabled = true;
        Config.glassesWorldEnabled = true;
        now[0] = 1000L;
        ClientGlassesWorldState.setClock(() -> now[0]);
        ClientGlassesWorldState.clearAll();
    }

    @AfterEach
    void restore() {
        ClientGlassesState.clearAll();
        ClientGlassesWorldState.clearAll();
        ClientGlassesWorldState.resetClock();
        Config.glassesEnabled = oldEnabled;
        Config.glassesWorldEnabled = oldWorldEnabled;
    }

    @Test
    void acceptTypedIntegratesTransferAndInterpolation() throws Exception {
        GlassesSurface surface = new GlassesSurface(55L, GlassesSurfaceType.GLOBAL, null);
        com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldRoot root = surface
            .addWorldRootWithId(1, 0, 0, 0, 0xFFFFFF);
        com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldBox worldBox = root
            .addBoxWithId(2, 0, 0, 0, 1, 1, 1, 0xFFFFFF, 1.0D);
        worldBox.setInterpolation(4);
        acceptTyped(surface, 1);
        assertEquals(
            2,
            ClientGlassesWorldState.getInterpolated(55L, GlassesSurfaceType.GLOBAL)
                .size());
        assertEquals(
            2,
            ClientGlassesWorldState.getCurrent(55L, GlassesSurfaceType.GLOBAL)
                .size());
        assertEquals(0.0D, sample(55L, 2).x, 1.0E-9D);

        worldBox.setPosition(10, 0, 0);
        acceptTyped(surface, 2);
        assertEquals(
            2,
            ClientGlassesWorldState.getPrevious(55L, GlassesSurfaceType.GLOBAL)
                .size());
        assertEquals(
            10.0D,
            ClientGlassesWorldState.getCurrent(55L, GlassesSurfaceType.GLOBAL)
                .get(2).x,
            1.0E-9D);
        assertEquals(0.0D, sample(55L, 2).x, 1.0E-9D);

        now[0] = 1100L;
        assertEquals(5.0D, sample(55L, 2).x, 1.0E-9D);
        now[0] = 1200L;
        assertEquals(10.0D, sample(55L, 2).x, 1.0E-9D);
        now[0] = 5000L;
        assertEquals(10.0D, sample(55L, 2).x, 1.0E-9D);
    }

    @Test
    void rebaseMidInterpolationStartsFromCurrentPose() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 0)));
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 10)));
        now[0] += 100L;
        assertEquals(5.0D, sample(1L, 1).x, 1.0E-9D);

        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 3, boxEntry(1, 20)));
        assertEquals(5.0D, sample(1L, 1).x, 1.0E-9D);
        now[0] += 100L;
        assertEquals(12.5D, sample(1L, 1).x, 1.0E-9D);
        now[0] += 100L;
        assertEquals(20.0D, sample(1L, 1).x, 1.0E-9D);
    }

    @Test
    void newRemovedAndTypeChangedIdsSnap() {
        GlassesWorldEntry first = boxEntry(1, 0.0D);
        GlassesWorldEntry second = boxEntry(2, 0.0D);
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, first, second));

        GlassesWorldEntry moved = boxEntry(1, 10.0D);
        GlassesWorldEntry changedType = line(2, 0.0D);
        GlassesWorldEntry added = boxEntry(3, 100.0D);
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, moved, changedType, added));

        List<GlassesWorldEntry> atStart = ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL);
        assertEquals(3, atStart.size());
        assertEquals(GlassesWorldEntry.WORLD_LINE, find(atStart, 2).type);
        assertEquals(100.0D, find(atStart, 3).x, 1.0E-9D);
        assertEquals(0.0D, find(atStart, 1).x, 1.0E-9D);

        now[0] += 100L;
        List<GlassesWorldEntry> atMid = ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL);
        assertEquals(5.0D, find(atMid, 1).x, 1.0E-9D);
        assertEquals(100.0D, find(atMid, 3).x, 1.0E-9D);
        assertEquals(GlassesWorldEntry.WORLD_LINE, find(atMid, 2).type);

        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 3, moved, added));
        List<GlassesWorldEntry> afterRemoval = ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL);
        assertEquals(2, afterRemoval.size());
        assertNull(find(afterRemoval, 2));
    }

    @Test
    void zeroInterpolationTicksSnapsImmediately() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 0.0D, 0)));
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 42.0D, 0)));
        assertEquals(42.0D, sample(1L, 1).x, 1.0E-9D);
    }

    @Test
    void surfacesAndTerminalsAreIsolated() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 1.0D)));
        accept(snapshot(1L, GlassesSurfaceType.PRIVATE, 1, boxEntry(1, 2.0D)));
        accept(snapshot(2L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 3.0D)));
        assertEquals(1.0D, sample(1L, 1).x, 1.0E-9D);
        assertEquals(2.0D, sample(1L, 1, GlassesSurfaceType.PRIVATE).x, 1.0E-9D);
        assertEquals(3.0D, sample(2L, 1).x, 1.0E-9D);

        ClientGlassesState.clear(1L);
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.PRIVATE)
                .isEmpty());
        assertEquals(3.0D, sample(2L, 1).x, 1.0E-9D);
        assertNotNull(
            ClientGlassesWorldState.getCurrent(2L, GlassesSurfaceType.GLOBAL)
                .get(1));
    }

    @Test
    void expiresAfterOneHundredTwentyTicksAndClearsAll() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 1.0D)));
        accept(snapshot(1L, GlassesSurfaceType.PRIVATE, 1, boxEntry(1, 2.0D)));
        for (int i = 0; i < 120; i++) {
            ClientGlassesState.tick();
        }
        assertTrue(
            !ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        ClientGlassesState.tick();
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.PRIVATE)
                .isEmpty());

        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 1.0D)));
        ClientGlassesState.clearAll();
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
    }

    @Test
    void configDisableClearsStoredWorldSurfaces() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 1.0D)));
        assertTrue(
            !ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());

        Config.glassesWorldEnabled = false;
        ClientGlassesState.tick();
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());

        Config.glassesWorldEnabled = true;
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 1.0D)));
        assertTrue(
            !ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        Config.glassesEnabled = false;
        assertTrue(
            ClientGlassesWorldState.getInterpolated(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
    }

    @Test
    void nullSnapshotsDisabledConfigAndDirectClearKeepStoreConsistent() {
        ClientGlassesWorldState.acceptSnapshot(null);
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());

        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 1.0D), null));
        assertEquals(
            1,
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .size());
        ClientGlassesWorldState.acceptSnapshot(null);
        assertEquals(
            1,
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .size());

        accept(snapshot(1L, GlassesSurfaceType.PRIVATE, 1, boxEntry(1, 2.0D)));
        accept(snapshot(2L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 3.0D)));
        ClientGlassesWorldState.clear(1L);
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        assertTrue(
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.PRIVATE)
                .isEmpty());
        assertEquals(
            1,
            ClientGlassesWorldState.getCurrent(2L, GlassesSurfaceType.GLOBAL)
                .size());

        Config.glassesWorldEnabled = false;
        ClientGlassesWorldState.acceptSnapshot(snapshot(2L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 9.0D)));
        assertTrue(
            ClientGlassesWorldState.getCurrent(2L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
        Config.glassesWorldEnabled = true;
        accept(snapshot(3L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 4.0D)));
        ClientGlassesWorldState.clearAll();
        assertTrue(
            ClientGlassesWorldState.getCurrent(3L, GlassesSurfaceType.GLOBAL)
                .isEmpty());
    }

    @Test
    void explicitClockQueriesBackwardClockAndImmutableMapsAreStable() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 0.0D)));
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 10.0D)));
        now[0] = 1000L;
        assertEquals(
            0.0D,
            ClientGlassesWorldState.getInterpolatedAt(1L, GlassesSurfaceType.GLOBAL, 900L)
                .get(0).x,
            0.0D);
        assertEquals(
            2.5D,
            ClientGlassesWorldState.getInterpolatedAt(1L, GlassesSurfaceType.GLOBAL, 1050L)
                .get(0).x,
            1.0E-9D);
        assertEquals(
            10.0D,
            ClientGlassesWorldState.getInterpolatedAt(1L, GlassesSurfaceType.GLOBAL, 1200L)
                .get(0).x,
            0.0D);
        assertEquals(
            10.0D,
            ClientGlassesWorldState.getInterpolatedAt(1L, GlassesSurfaceType.GLOBAL, 1500L)
                .get(0).x,
            0.0D);
        assertEquals(0.0D, sample(1L, 1).x, 0.0D);
        now[0] = 1100L;
        assertEquals(5.0D, ClientGlassesWorldState.getInterpolatedEntry(1L, GlassesSurfaceType.GLOBAL, 1).x, 1.0E-9D);
        assertNull(ClientGlassesWorldState.getInterpolatedEntry(1L, GlassesSurfaceType.GLOBAL, 99));

        assertEquals(
            0.0D,
            ClientGlassesWorldState.getPrevious(1L, GlassesSurfaceType.GLOBAL)
                .get(1).x,
            0.0D);
        assertEquals(
            10.0D,
            ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .get(1).x,
            0.0D);
        assertEquals(
            1,
            ClientGlassesWorldState.getPreviousEntries(1L, GlassesSurfaceType.GLOBAL)
                .size());
        assertEquals(
            1,
            ClientGlassesWorldState.getCurrentEntries(1L, GlassesSurfaceType.GLOBAL)
                .size());
        assertThrows(
            UnsupportedOperationException.class,
            () -> ClientGlassesWorldState.getCurrent(1L, GlassesSurfaceType.GLOBAL)
                .put(2, boxEntry(2, 0.0D)));
        assertThrows(
            UnsupportedOperationException.class,
            () -> ClientGlassesWorldState.getPrevious(1L, GlassesSurfaceType.GLOBAL)
                .clear());
        ClientGlassesWorldState.setClock(null);
        assertTrue(ClientGlassesWorldState.nowMillis() > 0L);
        ClientGlassesWorldState.resetClock();
    }

    @Test
    void negativeTicksSnapAndSingleTickInterpolatesThroughoutTheWindow() {
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 0.0D, 4)));
        accept(snapshot(1L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 10.0D, -1)));
        assertEquals(10.0D, sample(1L, 1).x, 0.0D);

        accept(snapshot(2L, GlassesSurfaceType.GLOBAL, 1, boxEntry(1, 0.0D, 1)));
        accept(snapshot(2L, GlassesSurfaceType.GLOBAL, 2, boxEntry(1, 10.0D, 1)));
        now[0] += 25L;
        assertEquals(5.0D, sample(2L, 1).x, 1.0E-9D);
        now[0] += 25L;
        assertEquals(10.0D, sample(2L, 1).x, 0.0D);

        GlassesTypedSnapshot nullType = new GlassesTypedSnapshot(
            3L,
            null,
            1,
            Collections.emptyList(),
            Arrays.asList(boxEntry(5, 1.0D)));
        accept(nullType);
        assertEquals(
            1.0D,
            ClientGlassesWorldState.getCurrent(3L, GlassesSurfaceType.GLOBAL)
                .get(5).x,
            0.0D);
    }

    private static void acceptTyped(GlassesSurface surface, int revision) {
        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, revision, buffer);
        byte[] payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
        ClientGlassesState.acceptTyped(
            new GlassesTypedSnapshotMessage(
                surface.getTerminalId(),
                surface.getType()
                    .ordinal(),
                revision,
                0,
                1,
                payload.length,
                payload));
    }

    private static void accept(GlassesTypedSnapshot snapshot) {
        ClientGlassesWorldState.acceptSnapshot(snapshot);
    }

    private static GlassesWorldEntry sample(long terminal, int id) {
        return sample(terminal, id, GlassesSurfaceType.GLOBAL);
    }

    private static GlassesWorldEntry sample(long terminal, int id, GlassesSurfaceType type) {
        for (GlassesWorldEntry entry : ClientGlassesWorldState.getInterpolated(terminal, type)) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static GlassesWorldEntry find(List<GlassesWorldEntry> entries, int id) {
        for (GlassesWorldEntry entry : entries) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static GlassesTypedSnapshot snapshot(long terminal, GlassesSurfaceType type, int revision,
        GlassesWorldEntry... entries) {
        return new GlassesTypedSnapshot(terminal, type, revision, Collections.emptyList(), Arrays.asList(entries));
    }

    private static GlassesWorldEntry boxEntry(int id, double x) {
        return boxEntry(id, x, 4);
    }

    private static GlassesWorldEntry boxEntry(int id, double x, int interpolationTicks) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_BOX,
            id,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            interpolationTicks,
            0,
            0,
            0,
            0,
            x,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            0.0F,
            null,
            null,
            0);
    }

    private static GlassesWorldEntry line(int id, double x) {
        return new GlassesWorldEntry(
            GlassesWorldEntry.WORLD_LINE,
            id,
            0,
            0.0F,
            true,
            0xFFFFFF,
            0xFFFFFF,
            1.0F,
            true,
            4,
            0,
            0,
            0,
            0,
            x,
            0.0D,
            0.0D,
            1.0D,
            0.0D,
            0.0D,
            0.0F,
            0.0F,
            0.0F,
            1.0F,
            0.0F,
            0.0F,
            0.0F,
            0.1F,
            null,
            null,
            0);
    }
}
