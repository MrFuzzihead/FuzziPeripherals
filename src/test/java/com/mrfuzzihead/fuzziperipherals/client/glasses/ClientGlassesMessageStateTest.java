package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;

/** Client message cache revision ordering and lifecycle clear behavior. */
class ClientGlassesMessageStateTest {

    @BeforeEach
    @AfterEach
    void reset() {
        ClientGlassesMessageState.clearAll();
    }

    @Test
    void storesMessagesForTheTerminal() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "hello")));

        List<GlassesMessage> messages = ClientGlassesMessageState.get(7L);
        assertEquals(1, messages.size());
        assertEquals(1, messages.get(0).id);
        assertEquals("hello", messages.get(0).text);
        assertEquals(1, ClientGlassesMessageState.getRevision(7L));
        assertTrue(
            ClientGlassesMessageState.get(8L)
                .isEmpty());
    }

    @Test
    void ignoresAnOlderOrEqualRevision() {
        ClientGlassesMessageState.accept(snapshot(7L, 2, entry(2, "new")));
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "old")));
        ClientGlassesMessageState.accept(snapshot(7L, 2, entry(3, "same")));

        List<GlassesMessage> messages = ClientGlassesMessageState.get(7L);
        assertEquals(1, messages.size());
        assertEquals("new", messages.get(0).text);
        assertEquals(2, ClientGlassesMessageState.getRevision(7L));
    }

    @Test
    void aNewerRevisionReplacesTheWholeList() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "one")));
        ClientGlassesMessageState.accept(snapshot(7L, 2, entry(2, "two"), entry(3, "three")));

        List<GlassesMessage> messages = ClientGlassesMessageState.get(7L);
        assertEquals(2, messages.size());
        assertEquals("two", messages.get(0).text);
        assertEquals("three", messages.get(1).text);
        assertEquals(2, ClientGlassesMessageState.getRevision(7L));
    }

    @Test
    void terminalsStayIndependent() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "seven")));
        ClientGlassesMessageState.accept(snapshot(8L, 1, entry(2, "eight")));

        assertEquals(
            "seven",
            ClientGlassesMessageState.get(7L)
                .get(0).text);
        assertEquals(
            "eight",
            ClientGlassesMessageState.get(8L)
                .get(0).text);
    }

    @Test
    void clearRemovesOnlyOneTerminal() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "seven")));
        ClientGlassesMessageState.accept(snapshot(8L, 1, entry(2, "eight")));

        ClientGlassesMessageState.clear(7L);

        assertTrue(
            ClientGlassesMessageState.get(7L)
                .isEmpty());
        assertEquals(0, ClientGlassesMessageState.getRevision(7L));
        assertEquals(
            1,
            ClientGlassesMessageState.get(8L)
                .size());
    }

    @Test
    void clearAllRemovesEveryTerminal() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "seven")));
        ClientGlassesMessageState.accept(snapshot(8L, 1, entry(2, "eight")));

        ClientGlassesMessageState.clearAll();

        assertTrue(
            ClientGlassesMessageState.get(7L)
                .isEmpty());
        assertTrue(
            ClientGlassesMessageState.get(8L)
                .isEmpty());
    }

    @Test
    void ignoresInvalidSnapshots() {
        ClientGlassesMessageState.accept(null);
        ClientGlassesMessageState.accept(snapshot(0L, 1, entry(1, "bad")));

        assertTrue(
            ClientGlassesMessageState.get(0L)
                .isEmpty());
        assertEquals(0, ClientGlassesMessageState.getRevision(0L));
    }

    @Test
    void newerEmptyRevisionClearsMessages() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "one")));
        ClientGlassesMessageState.accept(snapshot(7L, 2));

        assertTrue(
            ClientGlassesMessageState.get(7L)
                .isEmpty());
        assertEquals(2, ClientGlassesMessageState.getRevision(7L));
    }

    @Test
    void returnedListIsUnmodifiable() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "one")));

        assertThrows(
            UnsupportedOperationException.class,
            () -> ClientGlassesMessageState.get(7L)
                .clear());
    }

    @Test
    void multibyteTextIsPreserved() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "\u65E5\u672C\u8A9E \uD83D\uDE00")));

        assertEquals(
            "\u65E5\u672C\u8A9E \uD83D\uDE00",
            ClientGlassesMessageState.get(7L)
                .get(0).text);
    }

    @Test
    void entryColorAndAlphaAreNormalized() {
        ClientGlassesMessageState.accept(
            new GlassesMessageSnapshotMessage(
                7L,
                1,
                Arrays.asList(new GlassesMessageSnapshotMessage.Entry(1, 0, 0xFF112233, 4.0F, "one"))));

        GlassesMessage message = ClientGlassesMessageState.get(7L)
            .get(0);
        assertEquals(0x112233, message.color);
        assertEquals(1.0F, message.alpha);
    }

    @Test
    void sourceEntryListIsCopied() {
        List<GlassesMessageSnapshotMessage.Entry> entries = new ArrayList<>();
        entries.add(entry(1, "one"));
        ClientGlassesMessageState.accept(new GlassesMessageSnapshotMessage(7L, 1, entries));

        entries.clear();

        assertEquals(
            1,
            ClientGlassesMessageState.get(7L)
                .size());
    }

    @Test
    void revisionZeroIsAcceptedOnce() {
        ClientGlassesMessageState.accept(snapshot(7L, 0, entry(1, "first")));
        ClientGlassesMessageState.accept(snapshot(7L, 0, entry(2, "second")));

        List<GlassesMessage> messages = ClientGlassesMessageState.get(7L);
        assertEquals(1, messages.size());
        assertEquals("first", messages.get(0).text);
        assertEquals(0, ClientGlassesMessageState.getRevision(7L));
    }

    @Test
    void terminalRevisionsAreIndependent() {
        ClientGlassesMessageState.accept(snapshot(7L, 5, entry(1, "seven")));
        ClientGlassesMessageState.accept(snapshot(8L, 1, entry(2, "eight")));

        assertEquals(5, ClientGlassesMessageState.getRevision(7L));
        assertEquals(1, ClientGlassesMessageState.getRevision(8L));
        assertEquals(
            "eight",
            ClientGlassesMessageState.get(8L)
                .get(0).text);
    }

    @Test
    void clearOfAnotherTerminalKeepsState() {
        ClientGlassesMessageState.accept(snapshot(7L, 1, entry(1, "seven")));

        ClientGlassesMessageState.clear(8L);

        assertEquals(
            1,
            ClientGlassesMessageState.get(7L)
                .size());
    }

    @Test
    void clearAllowsTheSameRevisionToReplay() {
        ClientGlassesMessageState.accept(snapshot(7L, 2, entry(1, "old")));
        ClientGlassesMessageState.clear(7L);

        ClientGlassesMessageState.accept(snapshot(7L, 2, entry(2, "new")));

        assertEquals(
            "new",
            ClientGlassesMessageState.get(7L)
                .get(0).text);
    }

    private static GlassesMessageSnapshotMessage snapshot(long terminalId, int revision,
        GlassesMessageSnapshotMessage.Entry... entries) {
        return new GlassesMessageSnapshotMessage(terminalId, revision, Arrays.asList(entries));
    }

    private static GlassesMessageSnapshotMessage.Entry entry(int id, String text) {
        return new GlassesMessageSnapshotMessage.Entry(id, id * 10, 0xFFFFFF, 1.0F, text);
    }
}
