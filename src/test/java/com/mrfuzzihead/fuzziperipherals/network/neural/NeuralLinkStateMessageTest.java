package com.mrfuzzihead.fuzziperipherals.network.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.INetHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralLinkStateMessageTest {

    @AfterEach
    void tearDown() {
        NeuralNetwork.setLinkStateClientSink(null);
    }

    @Test
    void roundTripsMultipleLinksCandidatesStatusesAndUtf8Names() {
        UUID linkA = new UUID(0x0102030405060708L, 0x1112131415161718L);
        UUID endpointA = new UUID(0x2122232425262728L, 0x3132333435363738L);
        UUID linkB = new UUID(0x4142434445464748L, 0x5152535455565758L);
        UUID endpointB = new UUID(0x6162636465666768L, 0x7172737475767778L);
        List<NeuralLinkSnapshot.LinkedHost> linked = Arrays.asList(
            new NeuralLinkSnapshot.LinkedHost(
                linkA,
                endpointA,
                -1,
                NeuralLinkSnapshot.STATUS_UNLOADED,
                "Wolf \u03B1 \u732B"),
            new NeuralLinkSnapshot.LinkedHost(linkB, endpointB, 12345, NeuralLinkSnapshot.STATUS_READY, "Zombie Host"),
            new NeuralLinkSnapshot.LinkedHost(
                linkB,
                endpointB,
                7,
                NeuralLinkSnapshot.STATUS_UNAVAILABLE,
                "Missing Host"));
        List<NeuralLinkSnapshot.NearbyHost> nearby = Arrays.asList(
            new NeuralLinkSnapshot.NearbyHost(5, "Cow \u00E9"),
            new NeuralLinkSnapshot.NearbyHost(9, "Skeleton"));
        NeuralLinkSnapshot snapshot = new NeuralLinkSnapshot(17, linked, nearby);
        NeuralLinkStateMessage out = new NeuralLinkStateMessage(snapshot);

        ByteBuf buffer = Unpooled.buffer();
        NeuralLinkStateMessage decoded = new NeuralLinkStateMessage();
        try {
            out.toBytes(buffer);
            assertFalse(decoded.isValid());
            decoded.fromBytes(buffer);
            assertTrue(decoded.isValid());
            assertTrue(decoded.isSupportedVersion());
            assertEquals(NeuralLinkStateMessage.PROTOCOL_VERSION, decoded.getVersion());
            assertEquals(0, buffer.readableBytes());
            assertEquals(
                17,
                decoded.getSnapshot()
                    .getRevision());
            assertEquals(
                3,
                decoded.getSnapshot()
                    .getLinkedHosts()
                    .size());
            for (int i = 0; i < linked.size(); i++) {
                NeuralLinkSnapshot.LinkedHost expected = linked.get(i);
                NeuralLinkSnapshot.LinkedHost actual = decoded.getSnapshot()
                    .getLinkedHosts()
                    .get(i);
                assertEquals(expected.getLinkId(), actual.getLinkId());
                assertEquals(expected.getEndpointUuid(), actual.getEndpointUuid());
                assertEquals(expected.getEntityId(), actual.getEntityId());
                assertEquals(expected.getStatus(), actual.getStatus());
                assertEquals(expected.getName(), actual.getName());
            }
            assertEquals(
                2,
                decoded.getSnapshot()
                    .getNearbyHosts()
                    .size());
            assertEquals(
                5,
                decoded.getSnapshot()
                    .getNearbyHosts()
                    .get(0)
                    .getEntityId());
            assertEquals(
                "Cow \u00E9",
                decoded.getSnapshot()
                    .getNearbyHosts()
                    .get(0)
                    .getName());
            assertEquals(
                9,
                decoded.getSnapshot()
                    .getNearbyHosts()
                    .get(1)
                    .getEntityId());
        } finally {
            buffer.release();
        }
    }

    @Test
    void roundTripsEmptySnapshotAndMaxLinks() {
        NeuralLinkSnapshot empty = new NeuralLinkSnapshot(0, null, null);
        ByteBuf small = Unpooled.buffer();
        try {
            new NeuralLinkStateMessage(empty).toBytes(small);
            NeuralLinkStateMessage decoded = new NeuralLinkStateMessage();
            decoded.fromBytes(small);
            assertTrue(decoded.isValid());
            assertEquals(
                0,
                decoded.getSnapshot()
                    .getRevision());
            assertTrue(
                decoded.getSnapshot()
                    .getLinkedHosts()
                    .isEmpty());
            assertTrue(
                decoded.getSnapshot()
                    .getNearbyHosts()
                    .isEmpty());
        } finally {
            small.release();
        }

        List<NeuralLinkSnapshot.LinkedHost> linked = new ArrayList<>();
        for (int i = 0; i < NeuralLinkSnapshot.MAX_LINKS; i++) {
            linked.add(
                new NeuralLinkSnapshot.LinkedHost(
                    new UUID(1L, i + 1L),
                    new UUID(2L, i + 1L),
                    i + 1,
                    i % 3,
                    "Host " + i));
        }
        ByteBuf max = Unpooled.buffer();
        try {
            new NeuralLinkStateMessage(new NeuralLinkSnapshot(5, linked, null)).toBytes(max);
            NeuralLinkStateMessage decoded = new NeuralLinkStateMessage();
            decoded.fromBytes(max);
            assertTrue(decoded.isValid());
            assertEquals(
                NeuralLinkSnapshot.MAX_LINKS,
                decoded.getSnapshot()
                    .getLinkedHosts()
                    .size());
        } finally {
            max.release();
        }
    }

    @Test
    void rejectsUnsupportedVersionAndOutOfRangeCounts() {
        assertInvalid(
            Unpooled.buffer()
                .writeByte(2));
        assertInvalid(contextWithCounts(33, 0));
        assertInvalid(contextWithCounts(0, 9));
        assertInvalid(
            Unpooled.buffer()
                .writeByte(1));
    }

    @Test
    void rejectsInvalidNamesStatusAndTrailingBytes() {
        // Empty linked name.
        assertInvalid(linkedWithName(new byte[0]));
        // Name over MAX_NAME_BYTES.
        byte[] tooLong = new byte[NeuralLinkSnapshot.MAX_NAME_BYTES + 1];
        Arrays.fill(tooLong, (byte) 'a');
        assertInvalid(linkedWithName(tooLong));
        // Malformed UTF-8.
        assertInvalid(linkedWithName(new byte[] { (byte) 0xC3, 0x28 }));

        ByteBuf statusBuffer = Unpooled.buffer();
        statusBuffer.writeByte(1)
            .writeInt(1)
            .writeByte(1)
            .writeLong(1L)
            .writeLong(2L)
            .writeLong(3L)
            .writeLong(4L)
            .writeInt(9)
            .writeByte(3)
            .writeShort(1)
            .writeByte('A')
            .writeByte(0);
        assertInvalid(statusBuffer);

        ByteBuf zeroLink = Unpooled.buffer();
        zeroLink.writeByte(1)
            .writeInt(1)
            .writeByte(1)
            .writeLong(0L)
            .writeLong(0L)
            .writeLong(3L)
            .writeLong(4L)
            .writeInt(9)
            .writeByte(0)
            .writeShort(1)
            .writeByte('A')
            .writeByte(0);
        assertInvalid(zeroLink);

        ByteBuf trailing = minimalSnapshot(0);
        trailing.writeByte(0);
        assertInvalid(trailing);

        ByteBuf truncated = minimalSnapshot(0);
        truncated.writerIndex(truncated.writerIndex() - 1);
        assertInvalid(truncated);
    }

    @Test
    void rejectsInvalidNearbyEntityIdsAndTruncatedNames() {
        ByteBuf zeroNearby = Unpooled.buffer();
        zeroNearby.writeByte(1)
            .writeInt(1)
            .writeByte(0)
            .writeByte(1)
            .writeInt(0)
            .writeShort(1)
            .writeByte('A');
        assertInvalid(zeroNearby);

        ByteBuf zeroName = Unpooled.buffer();
        zeroName.writeByte(1)
            .writeInt(1)
            .writeByte(0)
            .writeByte(1)
            .writeInt(4)
            .writeShort(0);
        assertInvalid(zeroName);

        ByteBuf truncatedName = Unpooled.buffer();
        truncatedName.writeByte(1)
            .writeInt(1)
            .writeByte(0)
            .writeByte(1)
            .writeInt(4)
            .writeShort(5)
            .writeByte('A');
        assertInvalid(truncatedName);

        assertThrows(IllegalArgumentException.class, () -> new NeuralLinkStateMessage().toBytes(null));
        ByteBuf buffer = Unpooled.buffer();
        try {
            assertThrows(IllegalArgumentException.class, () -> new NeuralLinkStateMessage().toBytes(buffer));
            assertThrows(IllegalArgumentException.class, () -> new NeuralLinkStateMessage(null));
        } finally {
            buffer.release();
        }
    }

    @Test
    void stateHandlerDispatchesOnlyValidClientSnapshots() throws Exception {
        final List<NeuralLinkSnapshot> received = new ArrayList<>();
        NeuralNetwork.setLinkStateClientSink(new NeuralNetwork.LinkStateClientSink() {

            @Override
            public void setSnapshot(NeuralLinkSnapshot snapshot) {
                received.add(snapshot);
            }
        });
        NeuralNetwork.LinkStateHandler handler = new NeuralNetwork.LinkStateHandler();
        NeuralLinkStateMessage valid = new NeuralLinkStateMessage(new NeuralLinkSnapshot(3, null, null));
        NeuralLinkStateMessage invalid = new NeuralLinkStateMessage();

        assertNull(handler.onMessage(valid, newContext(Side.CLIENT)));
        assertEquals(1, received.size());
        assertEquals(
            3,
            received.get(0)
                .getRevision());

        assertNull(handler.onMessage(invalid, newContext(Side.CLIENT)));
        assertNull(handler.onMessage(valid, newContext(Side.SERVER)));
        assertNull(handler.onMessage(valid, null));
        assertNull(handler.onMessage(null, newContext(Side.CLIENT)));
        assertEquals(1, received.size());

        NeuralNetwork.setLinkStateClientSink(null);
        assertNull(handler.onMessage(valid, newContext(Side.CLIENT)));
        assertEquals(1, received.size());
    }

    private static ByteBuf minimalSnapshot(int revision) {
        return Unpooled.buffer()
            .writeByte(1)
            .writeInt(revision)
            .writeByte(0)
            .writeByte(0);
    }

    private static ByteBuf contextWithCounts(int linkedCount, int candidateCount) {
        return Unpooled.buffer()
            .writeByte(1)
            .writeInt(1)
            .writeByte(linkedCount)
            .writeByte(candidateCount);
    }

    private static ByteBuf linkedWithName(byte[] nameBytes) {
        return Unpooled.buffer()
            .writeByte(1)
            .writeInt(1)
            .writeByte(1)
            .writeLong(1L)
            .writeLong(2L)
            .writeLong(3L)
            .writeLong(4L)
            .writeInt(9)
            .writeByte(0)
            .writeShort(nameBytes.length)
            .writeBytes(nameBytes)
            .writeByte(0);
    }

    private static void assertInvalid(ByteBuf buffer) {
        try {
            NeuralLinkStateMessage message = new NeuralLinkStateMessage();
            message.fromBytes(buffer);
            assertFalse(message.isValid());
            assertNull(message.getSnapshot());
        } finally {
            if (buffer != null) {
                buffer.release();
            }
        }
    }

    private static MessageContext newContext(Side side) throws Exception {
        Constructor<MessageContext> constructor = MessageContext.class
            .getDeclaredConstructor(INetHandler.class, Side.class);
        constructor.setAccessible(true);
        return constructor.newInstance(null, side);
    }
}
