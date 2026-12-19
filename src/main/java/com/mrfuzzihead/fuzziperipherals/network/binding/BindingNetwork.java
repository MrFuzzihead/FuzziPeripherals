package com.mrfuzzihead.fuzziperipherals.network.binding;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/** C2S transport for held-binding requests that vanilla does not packetize, such as empty-hand right-click air. */
public final class BindingNetwork {

    private static final String CHANNEL_NAME = "fuzzip_binding";
    private static volatile SimpleNetworkWrapper channel;

    private BindingNetwork() {}

    public static void init() {
        if (channel != null) {
            return;
        }
        SimpleNetworkWrapper created = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
        created.registerMessage(WornBindingRequestHandler.class, WornBindingRequestMessage.class, 0, Side.SERVER);
        channel = created;
    }

    public static void sendWornBindingRequest() {
        SimpleNetworkWrapper current = channel;
        if (current != null) {
            current.sendToServer(new WornBindingRequestMessage());
        }
    }

    public static final class WornBindingRequestHandler
        implements IMessageHandler<WornBindingRequestMessage, IMessage> {

        @Override
        public IMessage onMessage(WornBindingRequestMessage message, MessageContext context) {
            if (message == null || context == null || context.side != Side.SERVER || !message.isSupportedVersion()) {
                return null;
            }
            NetHandlerPlayServer handler = context.getServerHandler();
            if (handler != null && handler.playerEntity != null) {
                EntityPlayerMP player = handler.playerEntity;
                if (HeldBindings.shouldRequestWornPair(player)) {
                    HeldBindings.tryPair(player, player.worldObj);
                }
            }
            return null;
        }
    }
}
