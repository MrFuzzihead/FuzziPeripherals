package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotChunker;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class ClientGlassesStateTest {

    @AfterEach
    void clear() {
        ClientGlassesState.clearAll();
    }

    @Test
    void reassemblesChunksAndIgnoresDuplicates() {
        GlassesSurface surface = new GlassesSurface(55L);
        try {
            surface.addText(1, 2, "hello", 0xFFFFFF);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        ByteBuf buffer = Unpooled.buffer();
        GlassesSnapshotCodec.encode(surface, 3, buffer);
        byte[] payload = new byte[buffer.readableBytes()];
        buffer.readBytes(payload);
        List<byte[]> chunks = GlassesSnapshotChunker.split(payload, 5);
        for (int i = 0; i < chunks.size(); i++) {
            ClientGlassesState
                .accept(new GlassesSnapshotMessage(55L, 3, i, chunks.size(), payload.length, chunks.get(i)));
        }
        assertNotNull(ClientGlassesState.get(55L));
        assertEquals("hello", ClientGlassesState.get(55L).texts.get(0).text);

        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 3, 0, chunks.size(), payload.length, chunks.get(0)));
        assertEquals(1, ClientGlassesState.get(55L).texts.size());
        ClientGlassesState.accept(new GlassesSnapshotMessage(55L, 2, 0, 1, payload.length, payload));
        assertEquals(3, ClientGlassesState.get(55L).revision);
    }

    @Test
    void clearRemovesSnapshot() {
        ClientGlassesState.clear(55L);
        assertNull(ClientGlassesState.get(55L));
    }
}
