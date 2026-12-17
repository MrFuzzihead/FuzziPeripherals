package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;

/** Client forwarding for the W3a passive message snapshot and HUD config handlers. */
class GlassesNetworkPassiveHandlersTest {

    @AfterEach
    void clearSink() {
        GlassesNetwork.setClientSink(null);
    }

    @Test
    void messageSnapshotHandlerForwardsToTheClientSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesMessageSnapshotMessage message = new GlassesMessageSnapshotMessage(7L, 3, null);

        assertNull(new GlassesNetwork.MessageSnapshotHandler().onMessage(message, context(Side.CLIENT)));
        assertSame(message, sink.lastMessages);
        assertNull(sink.lastHud);
    }

    @Test
    void hudConfigHandlerForwardsToTheClientSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesHudConfigMessage message = new GlassesHudConfigMessage(
            7L,
            GlassesHudConfigMessage.BACKGROUND,
            0x112233,
            255,
            0);

        assertNull(new GlassesNetwork.HudConfigHandler().onMessage(message, context(Side.CLIENT)));
        assertSame(message, sink.lastHud);
        assertNull(sink.lastMessages);
    }

    @Test
    void passiveHandlersIgnoreServerSideAndMissingSinks() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesMessageSnapshotMessage snapshot = new GlassesMessageSnapshotMessage(7L, 1, null);
        GlassesHudConfigMessage config = new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1);

        new GlassesNetwork.MessageSnapshotHandler().onMessage(snapshot, context(Side.SERVER));
        new GlassesNetwork.HudConfigHandler().onMessage(config, context(Side.SERVER));
        assertNull(sink.lastMessages);
        assertNull(sink.lastHud);

        GlassesNetwork.setClientSink(null);
        assertNull(new GlassesNetwork.MessageSnapshotHandler().onMessage(snapshot, context(Side.CLIENT)));
        assertNull(new GlassesNetwork.HudConfigHandler().onMessage(config, context(Side.CLIENT)));
    }

    private static MessageContext context(Side side) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(net.minecraft.network.INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(null, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create a MessageContext", e);
        }
    }

    private static final class RecordingSink implements GlassesClientSink {

        private GlassesMessageSnapshotMessage lastMessages;
        private GlassesHudConfigMessage lastHud;

        @Override
        public void accept(GlassesSnapshotMessage message) {}

        @Override
        public void accept(GlassesTypedSnapshotMessage message) {}

        @Override
        public void accept(GlassesMessageSnapshotMessage message) {
            lastMessages = message;
        }

        @Override
        public void hudConfig(GlassesHudConfigMessage message) {
            lastHud = message;
        }

        @Override
        public void captureConfig(GlassesCaptureConfigMessage message) {}

        @Override
        public void clear(long terminalId) {}
    }
}
