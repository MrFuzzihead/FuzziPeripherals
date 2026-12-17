package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Constructor;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;

/** Pure handler/guard coverage that does not require a live Forge channel. */
class GlassesNetworkHandlersTest {

    @AfterEach
    void clearSink() {
        GlassesNetwork.setClientSink(null);
    }

    @Test
    void snapshotHandlerForwardsToTheClientSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesSnapshotMessage message = new GlassesSnapshotMessage(7L, 1, 0, 1, 1, new byte[] { 1 });

        assertNull(new GlassesNetwork.SnapshotHandler().onMessage(message, context(Side.CLIENT)));
        assertSame(message, sink.lastSnapshot);
        assertNull(sink.lastTyped);
        assertNull(sink.lastClear);
    }

    @Test
    void typedSnapshotHandlerForwardsToTheClientSink() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesTypedSnapshotMessage message = new GlassesTypedSnapshotMessage(
            7L,
            GlassesSurfaceType.PRIVATE.ordinal(),
            2,
            0,
            1,
            1,
            new byte[] { 1 });

        assertNull(new GlassesNetwork.TypedSnapshotHandler().onMessage(message, context(Side.CLIENT)));
        assertSame(message, sink.lastTyped);
        assertNull(sink.lastSnapshot);
        assertNull(sink.lastClear);
    }

    @Test
    void clearHandlerForwardsTheTerminalId() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);
        GlassesClearMessage message = new GlassesClearMessage(123L);

        assertNull(new GlassesNetwork.ClearHandler().onMessage(message, context(Side.CLIENT)));
        assertEquals(123L, sink.lastClear);
    }

    @Test
    void serverSideMessagesAreNotForwarded() {
        RecordingSink sink = new RecordingSink();
        GlassesNetwork.setClientSink(sink);

        new GlassesNetwork.SnapshotHandler()
            .onMessage(new GlassesSnapshotMessage(7L, 1, 0, 1, 1, new byte[0]), context(Side.SERVER));
        new GlassesNetwork.TypedSnapshotHandler()
            .onMessage(new GlassesTypedSnapshotMessage(7L, 0, 1, 0, 1, 0, new byte[0]), context(Side.SERVER));
        new GlassesNetwork.MessageSnapshotHandler()
            .onMessage(new GlassesMessageSnapshotMessage(7L, 1, null), context(Side.SERVER));
        new GlassesNetwork.HudConfigHandler()
            .onMessage(new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1), context(Side.SERVER));
        new GlassesNetwork.ClearHandler().onMessage(new GlassesClearMessage(7L), context(Side.SERVER));

        assertNull(sink.lastSnapshot);
        assertNull(sink.lastTyped);
        assertNull(sink.lastMessages);
        assertNull(sink.lastHud);
        assertNull(sink.lastClear);
    }

    @Test
    void missingSinkIsIgnored() {
        GlassesNetwork.setClientSink(null);

        assertNull(
            new GlassesNetwork.SnapshotHandler()
                .onMessage(new GlassesSnapshotMessage(7L, 1, 0, 1, 1, new byte[0]), context(Side.CLIENT)));
        assertNull(
            new GlassesNetwork.TypedSnapshotHandler()
                .onMessage(new GlassesTypedSnapshotMessage(7L, 0, 1, 0, 1, 0, new byte[0]), context(Side.CLIENT)));
        assertNull(new GlassesNetwork.ClearHandler().onMessage(new GlassesClearMessage(7L), context(Side.CLIENT)));
        assertNull(
            new GlassesNetwork.MessageSnapshotHandler()
                .onMessage(new GlassesMessageSnapshotMessage(7L, 1, null), context(Side.CLIENT)));
        assertNull(
            new GlassesNetwork.HudConfigHandler().onMessage(
                new GlassesHudConfigMessage(7L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1),
                context(Side.CLIENT)));
    }

    @Test
    void sendHelpersIgnoreMissingTargetsWithoutTouchingTheChannel() {
        GlassesSurface surface = new GlassesSurface(1L);
        EntityPlayerMP player = org.mockito.Mockito.mock(EntityPlayerMP.class);

        // Every call must return before channel() initializes the Forge network wrapper.
        GlassesNetwork.sendSnapshot(null, 1L, 1, surface);
        GlassesNetwork.sendSnapshot(player, 1L, 1, null);
        GlassesNetwork.sendTypedSnapshot(null, 1L, GlassesSurfaceType.GLOBAL, 1, surface);
        GlassesNetwork.sendTypedSnapshot(player, 1L, GlassesSurfaceType.GLOBAL, 1, null);
        GlassesNetwork.sendClear(null, 1L);
        GlassesNetwork.sendClear(player, 0L);
        GlassesNetwork.sendClear(player, -1L);
        GlassesNetwork.sendMessages(null, 1L, 1, java.util.Collections.emptyList());
        GlassesNetwork.sendMessages(player, 1L, 1, null);
        GlassesNetwork.sendHudConfig(null, 1L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1);
        GlassesNetwork.sendHudConfig(player, 0L, GlassesHudConfigMessage.VISIBLE, 0, 0, 1);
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

        private GlassesSnapshotMessage lastSnapshot;
        private GlassesTypedSnapshotMessage lastTyped;
        private GlassesMessageSnapshotMessage lastMessages;
        private GlassesHudConfigMessage lastHud;
        private Long lastClear;

        @Override
        public void accept(GlassesSnapshotMessage message) {
            lastSnapshot = message;
        }

        @Override
        public void accept(GlassesTypedSnapshotMessage message) {
            lastTyped = message;
        }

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
        public void clear(long terminalId) {
            lastClear = terminalId;
        }
    }
}
