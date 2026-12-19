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

import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralKineticClientSink;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralKineticFeedbackMessage;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class NeuralKineticFeedbackTest {

    @AfterEach
    void tearDown() {
        NeuralNetwork.setKineticClientSink(null);
    }

    @Test
    void messageRoundTripsEveryActionAndValidatesPayload() {
        assertRoundTrip(NeuralKineticFeedbackMessage.ACTION_SWING, 0);
        assertRoundTrip(NeuralKineticFeedbackMessage.ACTION_USE, 40);
        assertRoundTrip(NeuralKineticFeedbackMessage.ACTION_USE, NeuralKineticFeedbackMessage.MAX_DURATION);
        assertRoundTrip(NeuralKineticFeedbackMessage.ACTION_STOP_USE, 0);

        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralKineticFeedbackMessage(NeuralKineticFeedbackMessage.ACTION_USE, 0));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralKineticFeedbackMessage(
                NeuralKineticFeedbackMessage.ACTION_USE,
                NeuralKineticFeedbackMessage.MAX_DURATION + 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralKineticFeedbackMessage(NeuralKineticFeedbackMessage.ACTION_SWING, 1));
        assertThrows(IllegalArgumentException.class, () -> new NeuralKineticFeedbackMessage(3, 0));
        assertThrows(
            IllegalArgumentException.class,
            () -> new NeuralKineticFeedbackMessage(NeuralKineticFeedbackMessage.ACTION_SWING, 0).toBytes(null));

        ByteBuf shortBuffer = Unpooled.buffer(4);
        shortBuffer.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralKineticFeedbackMessage().fromBytes(shortBuffer));
        shortBuffer.release();

        ByteBuf badAction = Unpooled.buffer(5);
        badAction.writeByte(9);
        badAction.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralKineticFeedbackMessage().fromBytes(badAction));
        badAction.release();

        ByteBuf badDuration = Unpooled.buffer(5);
        badDuration.writeByte(NeuralKineticFeedbackMessage.ACTION_USE);
        badDuration.writeInt(0);
        assertThrows(IllegalArgumentException.class, () -> new NeuralKineticFeedbackMessage().fromBytes(badDuration));
        badDuration.release();
        assertEquals(0, shortBuffer.refCnt());
    }

    @Test
    void clientHandlerDispatchesOnlyClientFacingFeedback() throws Exception {
        RecordingSink sink = new RecordingSink();
        NeuralNetwork.setKineticClientSink(sink);
        NeuralNetwork.KineticFeedbackHandler handler = new NeuralNetwork.KineticFeedbackHandler();
        NeuralKineticFeedbackMessage swing = new NeuralKineticFeedbackMessage(
            NeuralKineticFeedbackMessage.ACTION_SWING,
            0);
        NeuralKineticFeedbackMessage use = new NeuralKineticFeedbackMessage(
            NeuralKineticFeedbackMessage.ACTION_USE,
            25);
        NeuralKineticFeedbackMessage stop = new NeuralKineticFeedbackMessage(
            NeuralKineticFeedbackMessage.ACTION_STOP_USE,
            0);

        assertNull(handler.onMessage(swing, context(Side.CLIENT)));
        assertNull(handler.onMessage(use, context(Side.CLIENT)));
        assertNull(handler.onMessage(stop, context(Side.CLIENT)));
        assertEquals(Arrays.asList("swing", "use:25", "stop"), sink.events);

        assertNull(handler.onMessage(null, context(Side.CLIENT)));
        assertNull(handler.onMessage(swing, null));
        assertNull(handler.onMessage(swing, context(Side.SERVER)));
        assertEquals(3, sink.events.size());

        NeuralNetwork.setKineticClientSink(null);
        assertNull(handler.onMessage(swing, context(Side.CLIENT)));
    }

    @Test
    void serverFeedbackSendIsSafeForMissingPlayersAndNullHandlers() {
        NeuralNetwork.sendKineticFeedback(null, NeuralKineticFeedbackMessage.ACTION_SWING, 0);
        NeuralNetwork.sendKineticFeedback(
            mock(net.minecraft.entity.player.EntityPlayerMP.class),
            NeuralKineticFeedbackMessage.ACTION_SWING,
            0);
    }

    private static void assertRoundTrip(int action, int duration) {
        ByteBuf buffer = Unpooled.buffer(5);
        try {
            NeuralKineticFeedbackMessage out = new NeuralKineticFeedbackMessage(action, duration);
            out.toBytes(buffer);
            assertEquals(5, buffer.readableBytes());
            NeuralKineticFeedbackMessage in = new NeuralKineticFeedbackMessage();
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

    private static final class RecordingSink implements NeuralKineticClientSink {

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
