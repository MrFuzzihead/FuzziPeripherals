package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotChunker;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClearMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * Game-test-only network probe. It swaps the static {@link GlassesNetwork} channel for a recording wrapper so
 * dedicated-server checks can observe real snapshot chunks without a live client.
 */
final class GlassesNetworkProbe extends SimpleNetworkWrapper implements AutoCloseable {

    private static final Field CHANNEL_FIELD = channelField();
    private static int sequence;

    private final Object previousChannel;
    private final List<Sent> sent = Collections.synchronizedList(new ArrayList<>());
    private final List<IMessage> toServer = Collections.synchronizedList(new ArrayList<>());

    GlassesNetworkProbe() {
        super("fuzzip_glasses_probe_" + (++sequence));
        try {
            previousChannel = CHANNEL_FIELD.get(null);
            CHANNEL_FIELD.set(null, this);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not install network probe", e);
        }
    }

    /** Remove the test-only handler after a probe scenario so later sends stay no-ops. */
    static void detach(EntityPlayerMP player) {
        if (player != null && player.playerNetServerHandler instanceof NetHandlerPlayServer) {
            player.playerNetServerHandler = null;
        }
    }

    /** Give a fake player a non-null handler so GlassesHostState lets snapshot sends reach this probe. */
    static void ensureSendable(EntityPlayerMP player) {
        if (player == null || player.playerNetServerHandler != null) {
            return;
        }
        NetworkManager manager = new NetworkManager(false);
        new NetHandlerPlayServer(MinecraftServer.getServer(), manager, player);
    }

    @Override
    public void sendTo(IMessage message, EntityPlayerMP player) {
        if (message != null) {
            sent.add(new Sent(message, player));
        }
    }

    @Override
    public void sendToServer(IMessage message) {
        if (message != null) {
            toServer.add(message);
        }
    }

    void clear() {
        sent.clear();
        toServer.clear();
    }

    List<IMessage> messagesTo(EntityPlayerMP player) {
        List<IMessage> result = new ArrayList<>();
        synchronized (sent) {
            for (Sent entry : sent) {
                if (entry.player == player) {
                    result.add(entry.message);
                }
            }
        }
        return result;
    }

    List<GlassesTypedSnapshot> typedSnapshots(EntityPlayerMP player, long terminalId) {
        List<GlassesTypedSnapshotMessage> chunks = new ArrayList<>();
        synchronized (sent) {
            for (Sent entry : sent) {
                if (entry.player == player && entry.message instanceof GlassesTypedSnapshotMessage) {
                    GlassesTypedSnapshotMessage message = (GlassesTypedSnapshotMessage) entry.message;
                    if (message.getTerminalId() == terminalId) {
                        chunks.add(message);
                    }
                }
            }
        }
        Map<String, List<GlassesTypedSnapshotMessage>> grouped = new LinkedHashMap<>();
        for (GlassesTypedSnapshotMessage message : chunks) {
            String key = message.getSurfaceType() + ":"
                + message.getRevision()
                + ":"
                + message.getChunkCount()
                + ":"
                + message.getTotalLength();
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>())
                .add(message);
        }
        List<GlassesTypedSnapshot> result = new ArrayList<>();
        for (List<GlassesTypedSnapshotMessage> group : grouped.values()) {
            if (group.isEmpty()) {
                continue;
            }
            group.sort(Comparator.comparingInt(GlassesTypedSnapshotMessage::getChunkIndex));
            GlassesTypedSnapshotMessage first = group.get(0);
            if (group.size() != first.getChunkCount()) {
                continue;
            }
            boolean complete = true;
            List<byte[]> payloads = new ArrayList<>(group.size());
            for (int i = 0; i < group.size(); i++) {
                GlassesTypedSnapshotMessage chunk = group.get(i);
                if (chunk.getChunkIndex() != i || chunk.getTotalLength() != first.getTotalLength()) {
                    complete = false;
                    break;
                }
                payloads.add(chunk.getPayload());
            }
            if (!complete) {
                continue;
            }
            byte[] joined = GlassesSnapshotChunker.join(payloads, first.getTotalLength());
            ByteBuf buffer = Unpooled.wrappedBuffer(joined);
            try {
                result.add(GlassesTypedSnapshotCodec.decode(buffer));
            } finally {
                buffer.release();
            }
        }
        return result;
    }

    List<GlassesSnapshot> textSnapshots(EntityPlayerMP player, long terminalId) {
        List<GlassesSnapshotMessage> chunks = new ArrayList<>();
        synchronized (sent) {
            for (Sent entry : sent) {
                if (entry.player == player && entry.message instanceof GlassesSnapshotMessage) {
                    GlassesSnapshotMessage message = (GlassesSnapshotMessage) entry.message;
                    if (message.getTerminalId() == terminalId) {
                        chunks.add(message);
                    }
                }
            }
        }
        Map<String, List<GlassesSnapshotMessage>> grouped = new LinkedHashMap<>();
        for (GlassesSnapshotMessage message : chunks) {
            String key = message.getRevision() + ":" + message.getChunkCount() + ":" + message.getTotalLength();
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>())
                .add(message);
        }
        List<GlassesSnapshot> result = new ArrayList<>();
        for (List<GlassesSnapshotMessage> group : grouped.values()) {
            if (group.isEmpty()) {
                continue;
            }
            group.sort(Comparator.comparingInt(GlassesSnapshotMessage::getChunkIndex));
            GlassesSnapshotMessage first = group.get(0);
            if (group.size() != first.getChunkCount()) {
                continue;
            }
            List<byte[]> payloads = new ArrayList<>(group.size());
            for (int i = 0; i < group.size(); i++) {
                GlassesSnapshotMessage chunk = group.get(i);
                if (chunk.getChunkIndex() != i) {
                    payloads.clear();
                    break;
                }
                payloads.add(chunk.getPayload());
            }
            if (payloads.isEmpty()) {
                continue;
            }
            byte[] joined = GlassesSnapshotChunker.join(payloads, first.getTotalLength());
            ByteBuf buffer = Unpooled.wrappedBuffer(joined);
            try {
                result.add(GlassesSnapshotCodec.decode(buffer));
            } finally {
                buffer.release();
            }
        }
        return result;
    }

    List<GlassesClearMessage> clearsTo(EntityPlayerMP player, long terminalId) {
        List<GlassesClearMessage> result = new ArrayList<>();
        synchronized (sent) {
            for (Sent entry : sent) {
                if (entry.player == player && entry.message instanceof GlassesClearMessage) {
                    GlassesClearMessage message = (GlassesClearMessage) entry.message;
                    if (message.getTerminalId() == terminalId) {
                        result.add(message);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public void close() {
        try {
            CHANNEL_FIELD.set(null, previousChannel);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not restore glasses network channel", e);
        }
    }

    private static Field channelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not resolve GlassesNetwork.channel", e);
        }
    }

    private static final class Sent {

        private final IMessage message;
        private final EntityPlayerMP player;

        private Sent(IMessage message, EntityPlayerMP player) {
            this.message = message;
            this.player = player;
        }
    }
}
