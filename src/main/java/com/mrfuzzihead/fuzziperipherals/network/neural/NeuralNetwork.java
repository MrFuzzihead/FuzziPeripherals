package com.mrfuzzihead.fuzziperipherals.network.neural;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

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
    private static volatile NeuralKineticClientSink kineticClientSink;
    private static volatile AttachmentClientSink attachmentClientSink;

    public interface AttachmentClientSink {

        void setAttachment(int entityId, boolean attached);
    }

    private NeuralNetwork() {}

    public static void init() {
        if (channel != null) {
            return;
        }
        SimpleNetworkWrapper created = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
        created.registerMessage(OpenRequestHandler.class, NeuralOpenRequestMessage.class, 0, Side.SERVER);
        created.registerMessage(KineticFeedbackHandler.class, NeuralKineticFeedbackMessage.class, 1, Side.CLIENT);
        created.registerMessage(AttachmentSyncHandler.class, NeuralAttachmentSyncMessage.class, 2, Side.CLIENT);
        channel = created;
    }

    public static void setKineticClientSink(NeuralKineticClientSink sink) {
        kineticClientSink = sink;
    }

    public static void setAttachmentClientSink(AttachmentClientSink sink) {
        attachmentClientSink = sink;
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

    /** S2C owner-only visual feedback for a server-authorized kinetic swing/use lifecycle event. */
    public static void sendKineticFeedback(EntityPlayerMP player, int action, int duration) {
        if (player == null || player.playerNetServerHandler == null) {
            return;
        }
        if (channel == null) {
            init();
        }
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendTo(new NeuralKineticFeedbackMessage(action, duration), player);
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

    public static final class KineticFeedbackHandler
        implements IMessageHandler<NeuralKineticFeedbackMessage, IMessage> {

        @Override
        public IMessage onMessage(NeuralKineticFeedbackMessage message, MessageContext context) {
            if (message == null || context == null || context.side != Side.CLIENT) {
                return null;
            }
            NeuralKineticClientSink sink = kineticClientSink;
            if (sink == null) {
                return null;
            }
            switch (message.getAction()) {
                case NeuralKineticFeedbackMessage.ACTION_SWING:
                    sink.swing();
                    break;
                case NeuralKineticFeedbackMessage.ACTION_USE:
                    sink.startUse(message.getDuration());
                    break;
                case NeuralKineticFeedbackMessage.ACTION_STOP_USE:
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
