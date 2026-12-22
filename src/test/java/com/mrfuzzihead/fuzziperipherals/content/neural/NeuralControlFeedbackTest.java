package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.network.INetHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlClientSink;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlFeedbackMessage;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralControlFeedbackTest {

    @AfterEach
    void tearDown() {
        NeuralNetwork.setNeuralControlClientSink(null);
    }

    @Test
    void messageRoundTripsEveryActionAndValidatesPayload() {
        assertRoundTrip(NeuralControlFeedbackMessage.ACTION_SWING, 0);
        assertRoundTrip(NeuralControlFeedbackMessage.ACTION_USE, 40);
        assertRoundTrip(NeuralControlFeedbackMessage.ACTION_USE, NeuralControlFeedbackMessage.MAX_DURATION);
        assertRoundTrip(NeuralControlFeedbackMessage.ACTION_STOP_USE, 0);

        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralControlFeedbackMessage(NeuralControlFeedbackMessage.ACTION_USE, 0));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralControlFeedbackMessage(
                NeuralControlFeedbackMessage.ACTION_USE,
                NeuralControlFeedbackMessage.MAX_DURATION + 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralControlFeedbackMessage(NeuralControlFeedbackMessage.ACTION_SWING, 1));
        assertThrows(IllegalArgumentException.class, () -> new NeuralControlFeedbackMessage(3, 0));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralControlFeedbackMessage(NeuralControlFeedbackMessage.ACTION_SWING, 0).toBytes(null));

        ByteBuf shortBuffer = Unpooled.buffer(4);
        shortBuffer.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralControlFeedbackMessage().fromBytes(shortBuffer));
        shortBuffer.release();

        ByteBuf badAction = Unpooled.buffer(5);
        badAction.writeByte(9);
        badAction.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralControlFeedbackMessage().fromBytes(badAction));
        badAction.release();

        ByteBuf badDuration = Unpooled.buffer(5);
        badDuration.writeByte(NeuralControlFeedbackMessage.ACTION_USE);
        badDuration.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralControlFeedbackMessage().fromBytes(badDuration));
        badDuration.release();
        assertEquals(0, shortBuffer.refCnt());
    }

    @Test
    void clientHandlerDispatchesOnlyClientFacingFeedback() throws Exception {
        RecordingSink sink = new RecordingSink();
        NeuralNetwork.setNeuralControlClientSink(sink);
        NeuralNetwork.NeuralControlFeedbackHandler handler = new NeuralNetwork.NeuralControlFeedbackHandler();
        NeuralControlFeedbackMessage swing = new NeuralControlFeedbackMessage(
            NeuralControlFeedbackMessage.ACTION_SWING,
            0);
        NeuralControlFeedbackMessage use = new NeuralControlFeedbackMessage(
            NeuralControlFeedbackMessage.ACTION_USE,
            25);
        NeuralControlFeedbackMessage stop = new NeuralControlFeedbackMessage(
            NeuralControlFeedbackMessage.ACTION_STOP_USE,
            0);

        assertNull(handler.onMessage(swing, context(Side.CLIENT)));
        assertNull(handler.onMessage(use, context(Side.CLIENT)));
        assertNull(handler.onMessage(stop, context(Side.CLIENT)));
        assertEquals(Arrays.asList("swing", "use:25", "stop"), sink.events);

        assertNull(handler.onMessage(null, context(Side.CLIENT)));
        assertNull(handler.onMessage(swing, null));
        assertNull(handler.onMessage(swing, context(Side.SERVER)));
        assertEquals(3, sink.events.size());

        NeuralNetwork.setNeuralControlClientSink(null);
        assertNull(handler.onMessage(swing, context(Side.CLIENT)));
    }

    @Test
    void serverFeedbackSendIsSafeForMissingPlayersAndNullHandlers() {
        NeuralNetwork.sendNeuralControlFeedback(null, NeuralControlFeedbackMessage.ACTION_SWING, 0);
        NeuralNetwork.sendNeuralControlFeedback(
            mock(net.minecraft.entity.player.EntityPlayerMP.class),
            NeuralControlFeedbackMessage.ACTION_SWING,
            0);
    }

    private static void assertRoundTrip(int action, int duration) {
        ByteBuf buffer = Unpooled.buffer(5);
        try {
            NeuralControlFeedbackMessage out = new NeuralControlFeedbackMessage(action, duration);
            out.toBytes(buffer);
            assertEquals(5, buffer.readableBytes());
            NeuralControlFeedbackMessage in = new NeuralControlFeedbackMessage();
            in.fromBytes(buffer);
            assertEquals(action, in.getAction());
            assertEquals(duration, in.getDuration());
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

    private static final class RecordingSink implements NeuralControlClientSink {

        private final List<String> events = new ArrayList<>();

        @Override
        public void swing() {
            events.add("swing");
        }

        @Override
        public void startUse(int duration) {
            events.add("use:" + duration);
        }

        @Override
        public void stopUse() {
            events.add("stop");
        }
    }
}
