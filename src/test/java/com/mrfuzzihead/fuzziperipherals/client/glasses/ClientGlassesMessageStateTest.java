package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    private static GlassesMessageSnapshotMessage snapshot(long terminalId, int revision,
        GlassesMessageSnapshotMessage.Entry... entries) {
        return new GlassesMessageSnapshotMessage(terminalId, revision, Arrays.asList(entries));
    }

    private static GlassesMessageSnapshotMessage.Entry entry(int id, String text) {
        return new GlassesMessageSnapshotMessage.Entry(id, id * 10, 0xFFFFFF, 1.0F, text);
    }
}
