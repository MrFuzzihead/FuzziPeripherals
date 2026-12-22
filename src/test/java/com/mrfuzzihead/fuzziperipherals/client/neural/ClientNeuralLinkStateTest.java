package com.mrfuzzihead.fuzziperipherals.client.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;

class ClientNeuralLinkStateTest {

    @AfterEach
    void clear() {
        ClientNeuralLinkState.clear();
    }

    @Test
    void storesUpdatesAndClearsSnapshot() {
        assertNull(ClientNeuralLinkState.getSnapshot());
        assertEquals(-1, ClientNeuralLinkState.getRevision());

        NeuralLinkSnapshot first = new NeuralLinkSnapshot(1, null, null);
        ClientNeuralLinkState.setSnapshot(first);
        assertSame(first, ClientNeuralLinkState.getSnapshot());
        assertEquals(1, ClientNeuralLinkState.getRevision());

        NeuralLinkSnapshot second = new NeuralLinkSnapshot(4, null, null);
        ClientNeuralLinkState.setSnapshot(second);
        assertSame(second, ClientNeuralLinkState.getSnapshot());
        assertEquals(4, ClientNeuralLinkState.getRevision());

        ClientNeuralLinkState.clear();
        assertNull(ClientNeuralLinkState.getSnapshot());
        assertEquals(-1, ClientNeuralLinkState.getRevision());
    }
}
