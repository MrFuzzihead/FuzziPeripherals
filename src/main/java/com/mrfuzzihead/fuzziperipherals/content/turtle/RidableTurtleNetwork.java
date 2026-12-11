package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/** Network channel for Ridable turtle movement requests. */
public final class RidableTurtleNetwork {

    private static final String CHANNEL_NAME = "fuzzip_ridable";
    private static SimpleNetworkWrapper channel;

    private RidableTurtleNetwork() {}

    public static void init() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
        channel.registerMessage(Handler.class, RidableTurtlePacket.class, 0, Side.SERVER);
    }

    public static void sendToServer(int entityId, int action, int dimension) {
        if (channel != null) {
            channel.sendToServer(new RidableTurtlePacket(entityId, action, dimension));
        }
    }

    public static final class Handler implements IMessageHandler<RidableTurtlePacket, IMessage> {

        @Override
        public IMessage onMessage(RidableTurtlePacket message, MessageContext context) {
            if (context.side == Side.SERVER) {
                EntityPlayerMP player = context.getServerHandler().playerEntity;
                if (player != null) {
                    RidableTurtleEvents
                        .enqueue(player, message.getDimension(), message.getEntityId(), message.getAction());
                }
            }
            return null;
        }
    }
}
