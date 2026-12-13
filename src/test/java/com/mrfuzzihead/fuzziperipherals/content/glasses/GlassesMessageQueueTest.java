package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;

/** Host-level queue caps, eviction, validation and revision behavior. */
class GlassesMessageQueueTest {

    private int maxMessages;
    private int maxLength;

    @BeforeEach
    void captureConfig() {
        maxMessages = Config.glassesMaxMessages;
        maxLength = Config.glassesMaxMessageLength;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxMessages = maxMessages;
        Config.glassesMaxMessageLength = maxLength;
    }

    @Test
    void addsMessagesWithIncreasingIdsAndRevision() {
        GlassesMessageQueue queue = new GlassesMessageQueue();

        int first = queue.add("one", 0x112233, 0.5F, 10);
        int second = queue.add("two", 0xAABBCC, 1.0F, 11);

        assertEquals(1, first);
        assertEquals(2, second);
        assertEquals(2, queue.size());
        assertEquals(2, queue.getRevision());
        List<GlassesMessage> messages = queue.snapshot();
        assertEquals(2, messages.size());
        assertEquals(first, messages.get(0).id);
        assertEquals("one", messages.get(0).text);
        assertEquals(0x112233, messages.get(0).color);
        assertEquals(0.5F, messages.get(0).alpha);
        assertEquals(10, messages.get(0).createdTick);
    }

    @Test
    void evictsTheOldestMessageWhenTheCapIsReached() {
        Config.glassesMaxMessages = 2;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        queue.add("one", 0xFFFFFF, 1.0F, 1);
        queue.add("two", 0xFFFFFF, 1.0F, 2);
        queue.add("three", 0xFFFFFF, 1.0F, 3);

        List<GlassesMessage> messages = queue.snapshot();
        assertEquals(2, queue.size());
        assertEquals("two", messages.get(0).text);
        assertEquals("three", messages.get(1).text);
        assertEquals(3, messages.get(1).id);
    }

    @Test
    void rejectsEmptyAndOversizedTextWithoutChangingRevision() {
        Config.glassesMaxMessageLength = 4;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        assertEquals(0, queue.add(null, 0xFFFFFF, 1.0F, 0));
        assertEquals(0, queue.add("", 0xFFFFFF, 1.0F, 0));
        assertEquals(0, queue.add("abcde", 0xFFFFFF, 1.0F, 0));
        assertEquals(0, queue.size());
        assertEquals(0, queue.getRevision());

        assertEquals(1, queue.add("abcd", 0xFFFFFF, 1.0F, 0));
        assertEquals(1, queue.size());
        assertEquals(1, queue.getRevision());
    }

    @Test
    void countsCodePointsRatherThanUtf16Units() {
        Config.glassesMaxMessageLength = 2;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        assertEquals(1, queue.add("\uD83D\uDE00\uD83D\uDE01", 0xFFFFFF, 1.0F, 0));
        assertEquals(0, queue.add("\uD83D\uDE00\uD83D\uDE01\uD83D\uDE02", 0xFFFFFF, 1.0F, 0));
    }

    @Test
    void clearBumpsRevisionOnlyWhenMessagesExisted() {
        GlassesMessageQueue queue = new GlassesMessageQueue();
        int revision = queue.getRevision();

        queue.clear();
        assertEquals(revision, queue.getRevision());

        queue.add("one", 0xFFFFFF, 1.0F, 0);
        int afterAdd = queue.getRevision();
        queue.clear();
        assertEquals(afterAdd + 1, queue.getRevision());
        assertTrue(
            queue.snapshot()
                .isEmpty());
    }

    @Test
    void snapshotIsAnImmutableCopy() {
        GlassesMessageQueue queue = new GlassesMessageQueue();
        queue.add("one", 0xFFFFFF, 1.0F, 1);
        List<GlassesMessage> snapshot = queue.snapshot();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.clear());
        queue.add("two", 0xFFFFFF, 1.0F, 2);
        assertEquals(1, snapshot.size());
    }

    @Test
    void alphaIsClamped() {
        GlassesMessageQueue queue = new GlassesMessageQueue();
        queue.add("one", 0xFFFFFF, 4.0F, 0);
        queue.add("two", 0xFFFFFF, -2.0F, 0);

        List<GlassesMessage> messages = queue.snapshot();
        assertEquals(1.0F, messages.get(0).alpha);
        assertEquals(0.0F, messages.get(1).alpha);
    }

    @Test
    void nanAlphaIsNormalizedToTransparent() {
        GlassesMessageQueue queue = new GlassesMessageQueue();

        queue.add("one", 0xFFFFFF, Float.NaN, 0);

        assertEquals(
            0.0F,
            queue.snapshot()
                .get(0).alpha);
    }

    @Test
    void colorIsMaskedToRgb() {
        GlassesMessageQueue queue = new GlassesMessageQueue();

        queue.add("one", 0xFF112233, 1.0F, 0);

        assertEquals(
            0x112233,
            queue.snapshot()
                .get(0).color);
    }

    @Test
    void nonPositiveCapsAreFlooredToOne() {
        Config.glassesMaxMessages = 0;
        Config.glassesMaxMessageLength = 0;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        assertEquals(0, queue.add("ab", 0xFFFFFF, 1.0F, 0));
        assertEquals(1, queue.add("a", 0xFFFFFF, 1.0F, 1));
        assertEquals(2, queue.add("b", 0xFFFFFF, 1.0F, 2));

        List<GlassesMessage> messages = queue.snapshot();
        assertEquals(1, queue.size());
        assertEquals("b", messages.get(0).text);
        assertEquals(2, messages.get(0).id);
    }

    @Test
    void idsKeepIncreasingAcrossEvictionAndClear() {
        Config.glassesMaxMessages = 2;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        assertEquals(1, queue.add("one", 0xFFFFFF, 1.0F, 1));
        assertEquals(2, queue.add("two", 0xFFFFFF, 1.0F, 2));
        assertEquals(3, queue.add("three", 0xFFFFFF, 1.0F, 3));
        queue.clear();
        assertEquals(4, queue.add("four", 0xFFFFFF, 1.0F, 4));

        assertEquals(
            4,
            queue.snapshot()
                .get(0).id);
    }

    @Test
    void revisionTracksAcceptedAddsAndClearsOnly() {
        Config.glassesMaxMessageLength = 2;
        GlassesMessageQueue queue = new GlassesMessageQueue();

        assertEquals(0, queue.add("abc", 0xFFFFFF, 1.0F, 0));
        assertEquals(0, queue.getRevision());

        queue.add("ab", 0xFFFFFF, 1.0F, 1);
        queue.add("cd", 0xFFFFFF, 1.0F, 2);
        assertEquals(2, queue.getRevision());

        queue.clear();
        assertEquals(3, queue.getRevision());
        queue.clear();
        assertEquals(3, queue.getRevision(), "clearing an empty queue must not bump the revision");
    }

    @Test
    void snapshotPreservesFifoOrder() {
        GlassesMessageQueue queue = new GlassesMessageQueue();

        queue.add("one", 0xFFFFFF, 1.0F, 1);
        queue.add("two", 0xFFFFFF, 1.0F, 2);
        queue.add("three", 0xFFFFFF, 1.0F, 3);

        List<GlassesMessage> messages = queue.snapshot();
        assertEquals("one", messages.get(0).text);
        assertEquals("two", messages.get(1).text);
        assertEquals("three", messages.get(2).text);
    }
}
