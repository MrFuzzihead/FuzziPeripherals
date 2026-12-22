package com.mrfuzzihead.fuzziperipherals.network.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.INetHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralAttachmentSyncMessageTest {

    @AfterEach
    void tearDown() {
        NeuralNetwork.setAttachmentClientSink(null);
    }

    @Test
    void codecRoundTripsAttachedAndDetachedStatesInSixBytes() {
        assertRoundTrip(42, true);
        assertRoundTrip(-1, false);
        assertRoundTrip(0, true);

        NeuralAttachmentSyncMessage message = new NeuralAttachmentSyncMessage(7, true);
        assertTrue(message.isSupportedVersion());
        assertThrows(IllegalArgumentException.class, () -> message.toBytes(null));
        assertThrows(IllegalArgumentException.class, () -> new NeuralAttachmentSyncMessage().fromBytes(null));

        ByteBuf shortBuffer = Unpooled.buffer(5);
        shortBuffer.writeInt(1);
        shortBuffer.writeByte(1);
        assertThrows(IllegalArgumentException.class, () -> new NeuralAttachmentSyncMessage().fromBytes(shortBuffer));
        shortBuffer.release();

        ByteBuf longBuffer = Unpooled.buffer(7);
        longBuffer.writeByte(1);
        longBuffer.writeInt(1);
        longBuffer.writeByte(1);
        longBuffer.writeByte(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralAttachmentSyncMessage().fromBytes(longBuffer));
        longBuffer.release();

        ByteBuf badVersion = Unpooled.buffer(6);
        badVersion.writeByte(2);
        badVersion.writeInt(1);
        badVersion.writeByte(1);
        assertThrows(IllegalArgumentException.class, () -> new NeuralAttachmentSyncMessage().fromBytes(badVersion));
        badVersion.release();

        ByteBuf nonzero = Unpooled.buffer(6);
        nonzero.writeByte(NeuralAttachmentSyncMessage.PROTOCOL_VERSION);
        nonzero.writeInt(9);
        nonzero.writeByte(2);
        NeuralAttachmentSyncMessage decoded = new NeuralAttachmentSyncMessage();
        decoded.fromBytes(nonzero);
        assertEquals(9, decoded.getEntityId());
        assertTrue(decoded.isAttached());
        nonzero.release();
    }

    @Test
    void clientHandlerDispatchesOnlyClientSideMessages() throws Exception {
        List<String> events = new ArrayList<>();
        NeuralNetwork.setAttachmentClientSink(new NeuralNetwork.AttachmentClientSink() {

            @Override
            public void setAttachment(int entityId, boolean attached) {
                events.add(entityId + ":" + attached);
            }
        });
        NeuralNetwork.AttachmentSyncHandler handler = new NeuralNetwork.AttachmentSyncHandler();
        NeuralAttachmentSyncMessage attached = new NeuralAttachmentSyncMessage(12, true);
        NeuralAttachmentSyncMessage detached = new NeuralAttachmentSyncMessage(12, false);

        assertNull(handler.onMessage(attached, context(Side.CLIENT)));
        assertNull(handler.onMessage(detached, context(Side.CLIENT)));
        assertEquals(java.util.Arrays.asList("12:true", "12:false"), events);

        assertNull(handler.onMessage(null, context(Side.CLIENT)));
        assertNull(handler.onMessage(attached, null));
        assertNull(handler.onMessage(attached, context(Side.SERVER)));
        assertEquals(2, events.size());

        NeuralNetwork.setAttachmentClientSink(null);
        assertNull(handler.onMessage(attached, context(Side.CLIENT)));
    }

    private static void assertRoundTrip(int entityId, boolean attached) {
        ByteBuf buffer = Unpooled.buffer(6);
        try {
            NeuralAttachmentSyncMessage out = new NeuralAttachmentSyncMessage(entityId, attached);
            out.toBytes(buffer);
            assertEquals(6, buffer.readableBytes());
            NeuralAttachmentSyncMessage in = new NeuralAttachmentSyncMessage();
            in.fromBytes(buffer);
            assertEquals(NeuralAttachmentSyncMessage.PROTOCOL_VERSION, in.isSupportedVersion() ? 1 : -1);
            assertEquals(entityId, in.getEntityId());
            assertEquals(attached, in.isAttached());
        } finally {
            buffer.release();
        }
    }

    private static MessageContext context(Side side) throws Exception {
        Constructor<MessageContext> constructor = MessageContext.class
            .getDeclaredConstructor(INetHandler.class, Side.class);
        constructor.setAccessible(true);
        return constructor.newInstance(null, side);
    }
}
