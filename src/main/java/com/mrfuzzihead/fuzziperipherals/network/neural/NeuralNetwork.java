package com.mrfuzzihead.fuzziperipherals.network.neural;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralTerminalService;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/** Network channel for the neural terminal open request. */
public final class NeuralNetwork {

    private static final String CHANNEL_NAME = "fuzzip_neural";
    private static volatile SimpleNetworkWrapper channel;
    private static volatile NeuralControlClientSink neuralControlClientSink;
    private static volatile AttachmentClientSink attachmentClientSink;
    private static volatile LinkStateClientSink linkStateClientSink;

    public interface AttachmentClientSink {

        void setAttachment(int entityId, boolean attached);
    }

    public interface LinkStateClientSink {

        void setSnapshot(NeuralLinkSnapshot snapshot);
    }

    private NeuralNetwork() {}

    public static synchronized void init() {
        if (channel != null) {
            return;
        }
        SimpleNetworkWrapper created = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
        created.registerMessage(OpenRequestHandler.class, NeuralOpenRequestMessage.class, 0, Side.SERVER);
        created.registerMessage(NeuralControlFeedbackHandler.class, NeuralControlFeedbackMessage.class, 1, Side.CLIENT);
        created.registerMessage(AttachmentSyncHandler.class, NeuralAttachmentSyncMessage.class, 2, Side.CLIENT);
        created.registerMessage(LinkActionHandler.class, NeuralLinkActionMessage.class, 3, Side.SERVER);
        created.registerMessage(LinkStateHandler.class, NeuralLinkStateMessage.class, 4, Side.CLIENT);
        channel = created;
    }

    public static void setNeuralControlClientSink(NeuralControlClientSink sink) {
        neuralControlClientSink = sink;
    }

    public static void setAttachmentClientSink(AttachmentClientSink sink) {
        attachmentClientSink = sink;
    }

    public static void setLinkStateClientSink(LinkStateClientSink sink) {
        linkStateClientSink = sink;
    }

    public static void sendAttachmentSync(EntityPlayerMP player, int entityId, boolean attached) {
        if (player == null || player.playerNetServerHandler == null) {
            return;
        }
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendTo(new NeuralAttachmentSyncMessage(entityId, attached), player);
        }
    }

    /** S2C owner-only visual feedback for a server-authorized neural control swing/use lifecycle event. */
    public static void sendNeuralControlFeedback(EntityPlayerMP player, int action, int duration) {
        if (player == null || player.playerNetServerHandler == null) {
            return;
        }
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendTo(new NeuralControlFeedbackMessage(action, duration), player);
        }
    }

    public static void sendOpenRequest() {
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendToServer(new NeuralOpenRequestMessage());
        }
    }

    public static void sendLinksOpenRequest() {
        sendAction(NeuralLinkActionMessage.open());
    }

    public static void sendLinkPair(int entityId) {
        if (entityId <= 0) {
            return;
        }
        sendAction(NeuralLinkActionMessage.pair(entityId));
    }

    public static void sendLinkUnpair(UUID linkId) {
        if (linkId == null) {
            return;
        }
        sendAction(NeuralLinkActionMessage.unpair(linkId));
    }

    public static void sendRemoteTerminalOpen(UUID linkId) {
        if (linkId == null) {
            return;
        }
        sendAction(NeuralLinkActionMessage.openTerminal(linkId));
    }

    private static void sendAction(NeuralLinkActionMessage message) {
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendToServer(message);
        }
    }

    public static void sendLinkState(EntityPlayerMP player, NeuralLinkSnapshot snapshot) {
        if (player == null || player.playerNetServerHandler == null || snapshot == null) {
            return;
        }
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendTo(new NeuralLinkStateMessage(snapshot), player);
        }
    }

    public static final class NeuralControlFeedbackHandler
        implements IMessageHandler<NeuralControlFeedbackMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralControlFeedbackMessage message, MessageContext context) {
            if (message == null || context == null || context.side != Side.CLIENT) {
                return null;
            }
            NeuralControlClientSink sink = neuralControlClientSink;
            if (sink == null) {
                return null;
            }
            switch (message.getAction()) {
                case NeuralControlFeedbackMessage.ACTION_SWING:
                    sink.swing();
                    break;
                case NeuralControlFeedbackMessage.ACTION_USE:
                    sink.startUse(message.getDuration());
                    break;
                case NeuralControlFeedbackMessage.ACTION_STOP_USE:
                    sink.stopUse();
                    break;
                default:
                    break;
            }
            return null;
        }
    }

    public static final class AttachmentSyncHandler implements IMessageHandler<NeuralAttachmentSyncMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralAttachmentSyncMessage message, MessageContext context) {
            if (message == null || context == null || context.side != Side.CLIENT || !message.isSupportedVersion()) {
                return null;
            }
            AttachmentClientSink sink = attachmentClientSink;
            if (sink != null) {
                sink.setAttachment(message.getEntityId(), message.isAttached());
            }
            return null;
        }
    }

    public static final class LinkActionHandler implements IMessageHandler<NeuralLinkActionMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralLinkActionMessage message, MessageContext context) {
            if (message == null || context == null
                || context.side != Side.SERVER
                || !message.isValid()
                || !message.isSupportedVersion()) {
                return null;
            }
            NetHandlerPlayServer handler = context.getServerHandler();
            if (handler != null && handler.playerEntity != null) {
                NeuralLinkService.handleAction(
                    handler.playerEntity,
                    message.getAction(),
                    message.getEntityId(),
                    message.getLinkId());
            }
            return null;
        }
    }

    public static final class LinkStateHandler implements IMessageHandler<NeuralLinkStateMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralLinkStateMessage message, MessageContext context) {
            if (message == null || context == null
                || context.side != Side.CLIENT
                || !message.isValid()
                || !message.isSupportedVersion()) {
                return null;
            }
            NeuralLinkSnapshot snapshot = message.getSnapshot();
            if (snapshot == null) {
                return null;
            }
            LinkStateClientSink sink = linkStateClientSink;
            if (sink != null) {
                sink.setSnapshot(snapshot);
            }
            return null;
        }
    }

    public static final class OpenRequestHandler implements IMessageHandler<NeuralOpenRequestMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralOpenRequestMessage message, MessageContext context) {
            if (message == null || context == null || context.side != Side.SERVER || !message.isSupportedVersion()) {
                return null;
            }
            NetHandlerPlayServer handler = context.getServerHandler();
            if (handler != null && handler.playerEntity != null) {
                NeuralTerminalService.handleOpenRequest(handler.playerEntity);
            }
            return null;
        }
    }
}
