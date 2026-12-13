package com.mrfuzzihead.fuzziperipherals.network.glasses;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotChunker;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** S2C-only glasses transport. Client handlers are registered from ClientProxy. */
public final class GlassesNetwork {

    private static final String CHANNEL_NAME = "fuzzip_glasses";
    private static volatile GlassesClientSink clientSink;
    private static SimpleNetworkWrapper channel;

    private GlassesNetwork() {}

    public static void init() {
        if (channel == null) {
            channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
            channel.registerMessage(SnapshotHandler.class, GlassesSnapshotMessage.class, 0, Side.CLIENT);
            channel.registerMessage(ClearHandler.class, GlassesClearMessage.class, 1, Side.CLIENT);
            channel.registerMessage(TypedSnapshotHandler.class, GlassesTypedSnapshotMessage.class, 2, Side.CLIENT);
            channel.registerMessage(CaptureHandler.class, GlassesCaptureMessage.class, 3, Side.SERVER);
            channel.registerMessage(CaptureConfigHandler.class, GlassesCaptureConfigMessage.class, 4, Side.CLIENT);
        }
    }

    public static void setClientSink(GlassesClientSink sink) {
        clientSink = sink;
    }

    public static SimpleNetworkWrapper channel() {
        if (channel == null) {
            init();
        }
        return channel;
    }

    public static void sendSnapshot(EntityPlayerMP player, long terminalId, int revision, GlassesSurface surface) {
        if (player == null || surface == null) {
            return;
        }
        ByteBuf payload = Unpooled.buffer();
        try {
            GlassesSnapshotCodec.encode(surface, revision, payload);
            byte[] bytes = new byte[payload.readableBytes()];
            payload.readBytes(bytes);
            List<byte[]> chunks = GlassesSnapshotChunker.split(bytes, Config.glassesSnapshotChunkBytes);
            if (chunks.size() > Config.glassesMaxSnapshotChunks) {
                throw new IllegalStateException(
                    "glasses snapshot needs " + chunks.size() + " chunks, max is " + Config.glassesMaxSnapshotChunks);
            }
            for (int i = 0; i < chunks.size(); i++) {
                channel().sendTo(
                    new GlassesSnapshotMessage(terminalId, revision, i, chunks.size(), bytes.length, chunks.get(i)),
                    player);
            }
        } finally {
            payload.release();
        }
    }

    public static void sendTypedSnapshot(EntityPlayerMP player, long terminalId,
        com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType surfaceType, int revision,
        GlassesSurface surface) {
        if (player == null || surface == null) {
            return;
        }
        ByteBuf payload = Unpooled.buffer();
        try {
            GlassesTypedSnapshotCodec.encode(surface, revision, payload);
            byte[] bytes = new byte[payload.readableBytes()];
            payload.readBytes(bytes);
            List<byte[]> chunks = GlassesSnapshotChunker.split(bytes, Config.glassesSnapshotChunkBytes);
            if (chunks.size() > Config.glassesMaxSnapshotChunks) {
                sendClear(player, terminalId);
                return;
            }
            for (int i = 0; i < chunks.size(); i++) {
                channel().sendTo(
                    new GlassesTypedSnapshotMessage(
                        terminalId,
                        surfaceType.ordinal(),
                        revision,
                        i,
                        chunks.size(),
                        bytes.length,
                        chunks.get(i)),
                    player);
            }
        } finally {
            payload.release();
        }
    }

    public static void sendCapture(long terminalId, int type, int key, int character, int mouseX, int mouseY, int wheel,
        int button) {
        channel()
            .sendToServer(new GlassesCaptureMessage(terminalId, type, key, character, mouseX, mouseY, wheel, button));
    }

    public static void sendCaptureConfig(EntityPlayerMP player, long terminalId, int type, int value, int value2) {
        if (player != null) {
            channel().sendTo(new GlassesCaptureConfigMessage(terminalId, type, value, value2), player);
        }
    }

    public static void sendClear(EntityPlayerMP player, long terminalId) {
        if (player != null && terminalId > 0L) {
            channel().sendTo(new GlassesClearMessage(terminalId), player);
        }
    }

    public static final class SnapshotHandler implements IMessageHandler<GlassesSnapshotMessage, IMessage> {

        @Override
        public IMessage onMessage(GlassesSnapshotMessage message, MessageContext context) {
            GlassesClientSink sink = clientSink;
            if (context.side == Side.CLIENT && sink != null) {
                sink.accept(message);
            }
            return null;
        }
    }

    public static final class CaptureHandler implements IMessageHandler<GlassesCaptureMessage, IMessage> {

        @Override
        public IMessage onMessage(GlassesCaptureMessage message, MessageContext context) {
            if (context.side == Side.SERVER) {
                GlassesCaptureEvents.enqueue(context.getServerHandler().playerEntity, message);
            }
            return null;
        }
    }

    public static final class CaptureConfigHandler implements IMessageHandler<GlassesCaptureConfigMessage, IMessage> {

        @Override
        public IMessage onMessage(GlassesCaptureConfigMessage message, MessageContext context) {
            GlassesClientSink sink = clientSink;
            if (context.side == Side.CLIENT && sink != null) {
                sink.captureConfig(message);
            }
            return null;
        }
    }

    public static final class TypedSnapshotHandler implements IMessageHandler<GlassesTypedSnapshotMessage, IMessage> {

        @Override
        public IMessage onMessage(GlassesTypedSnapshotMessage message, MessageContext context) {
            GlassesClientSink sink = clientSink;
            if (context.side == Side.CLIENT && sink != null) {
                sink.accept(message);
            }
            return null;
        }
    }

    public static final class ClearHandler implements IMessageHandler<GlassesClearMessage, IMessage> {

        @Override
        public IMessage onMessage(GlassesClearMessage message, MessageContext context) {
            GlassesClientSink sink = clientSink;
            if (context.side == Side.CLIENT && sink != null) {
                sink.clear(message.getTerminalId());
            }
            return null;
        }
    }
}
