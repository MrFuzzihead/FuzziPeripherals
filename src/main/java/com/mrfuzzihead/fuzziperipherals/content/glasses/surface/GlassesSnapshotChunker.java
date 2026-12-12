package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Splits a snapshot payload into bounded chunks. */
public final class GlassesSnapshotChunker {

    private GlassesSnapshotChunker() {}

    public static List<byte[]> split(byte[] payload, int chunkBytes) {
        if (payload == null) {
            throw new IllegalArgumentException("payload cannot be null");
        }
        if (chunkBytes <= 0) {
            throw new IllegalArgumentException("chunkBytes must be positive");
        }
        if (payload.length == 0) {
            return Arrays.asList(new byte[0]);
        }
        List<byte[]> chunks = new ArrayList<>();
        for (int offset = 0; offset < payload.length; offset += chunkBytes) {
            int length = Math.min(chunkBytes, payload.length - offset);
            chunks.add(Arrays.copyOfRange(payload, offset, offset + length));
        }
        return chunks;
    }

    public static byte[] join(List<byte[]> chunks, int totalLength) {
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException("no chunks");
        }
        if (totalLength < 0) {
            throw new IllegalArgumentException("totalLength cannot be negative");
        }
        byte[] result = new byte[totalLength];
        int offset = 0;
        for (byte[] chunk : chunks) {
            if (chunk == null || offset + chunk.length > totalLength) {
                throw new IllegalArgumentException("chunk exceeds total length");
            }
            System.arraycopy(chunk, 0, result, offset, chunk.length);
            offset += chunk.length;
        }
        if (offset != totalLength) {
            throw new IllegalArgumentException("chunks do not fill total length");
        }
        return result;
    }
}
