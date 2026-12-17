package com.mrfuzzihead.fuzziperipherals.network.neural;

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

    private NeuralNetwork() {}

    public static void init() {
        if (channel != null) {
            return;
        }
        SimpleNetworkWrapper created = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
        created.registerMessage(OpenRequestHandler.class, NeuralOpenRequestMessage.class, 0, Side.SERVER);
        channel = created;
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
