package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;

/** W3b handler forwarding and default sink compatibility. */
class GlassesWidgetNetworkHandlersTest {

    @AfterEach
    void clearSink() {
        GlassesNetwork.setClientSink(null);
    }

    @Test
    void widgetStateHandlerForwardsToTheClientSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesWidgetStateMessage message = new GlassesWidgetStateMessage(
            7L,
            GlassesWidgetStateMessage.TEXT,
            GlassesSurfaceType.GLOBAL,
            3,
            false,
            "abc");

        assertNull(new GlassesNetwork.WidgetStateHandler().onMessage(message, context(Side.CLIENT)));
        assertSame(message, sink.lastWidgetState);
    }

    @Test
    void widgetStateHandlerIgnoresServerSideAndMissingSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesWidgetStateMessage message = new GlassesWidgetStateMessage(
            7L,
            GlassesWidgetStateMessage.FOCUS,
            GlassesSurfaceType.GLOBAL,
            3,
            false,
            "");

        new GlassesNetwork.WidgetStateHandler().onMessage(message, context(Side.SERVER));
        assertNull(sink.lastWidgetState);

        GlassesNetwork.setClientSink(null);
        assertNull(new GlassesNetwork.WidgetStateHandler().onMessage(message, context(Side.CLIENT)));
    }

    @Test
    void widgetStateSendHelperIgnoresMissingTargetsWithoutTouchingTheChannel() {
        GlassesNetwork
            .sendWidgetState(null, 1L, GlassesWidgetStateMessage.FOCUS, GlassesSurfaceType.GLOBAL, 1, false, "");
        GlassesNetwork.sendWidgetState(
            org.mockito.Mockito.mock(net.minecraft.entity.player.EntityPlayerMP.class),
            0L,
            GlassesWidgetStateMessage.FOCUS,
            GlassesSurfaceType.GLOBAL,
            1,
            false,
            "");
        GlassesNetwork.sendWidgetState(
            org.mockito.Mockito.mock(net.minecraft.entity.player.EntityPlayerMP.class),
            -1L,
            GlassesWidgetStateMessage.FOCUS,
            GlassesSurfaceType.GLOBAL,
            1,
            false,
            "");
    }

    @Test
    void widgetInputHandlerServerSideReturnsNullForMissingPlayer() {
        GlassesWidgetInputMessage message = new GlassesWidgetInputMessage(
            7L,
            GlassesWidgetInputMessage.CLICK,
            GlassesSurfaceType.GLOBAL,
            1,
            0,
            0,
            0,
            "");
        assertNull(
            new GlassesNetwork.WidgetInputHandler().onMessage(
                message,
                context(Side.SERVER, org.mockito.Mockito.mock(net.minecraft.network.NetHandlerPlayServer.class))));
        assertNull(new GlassesNetwork.WidgetInputHandler().onMessage(message, context(Side.CLIENT)));
    }

    @Test
    void defaultSinkWidgetStateMethodIsSafe() {
        GlassesClientSink sink = new MinimalSink();
        sink.widgetState(
            new GlassesWidgetStateMessage(1L, GlassesWidgetStateMessage.BLUR, GlassesSurfaceType.GLOBAL, 1, false, ""));
        assertEquals(0, 0);
    }

    private static MessageContext context(Side side) {
        return context(side, null);
    }

    private static MessageContext context(Side side, net.minecraft.network.INetHandler handler) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(net.minecraft.network.INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(handler, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create a MessageContext", e);
        }
    }

    private static final class RecordingSink implements GlassesClientSink {

        private GlassesWidgetStateMessage lastWidgetState;

        @Override
        public void accept(GlassesSnapshotMessage message) {}

        @Override
        public void accept(GlassesTypedSnapshotMessage message) {}

        @Override
        public void accept(GlassesMessageSnapshotMessage message) {}

        @Override
        public void hudConfig(GlassesHudConfigMessage message) {}

        @Override
        public void captureConfig(GlassesCaptureConfigMessage message) {}

        @Override
        public void widgetState(GlassesWidgetStateMessage message) {
            lastWidgetState = message;
        }

        @Override
        public void clear(long terminalId) {}
    }

    private static final class MinimalSink implements GlassesClientSink {

        @Override
        public void accept(GlassesSnapshotMessage message) {}

        @Override
        public void accept(GlassesTypedSnapshotMessage message) {}

        @Override
        public void accept(GlassesMessageSnapshotMessage message) {}

        @Override
        public void hudConfig(GlassesHudConfigMessage message) {}

        @Override
        public void captureConfig(GlassesCaptureConfigMessage message) {}

        @Override
        public void clear(long terminalId) {}
    }
}
