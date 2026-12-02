package com.mrfuzzihead.fuzziperipherals.content.tool;

import java.net.SocketAddress;

import javax.crypto.SecretKey;

import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.network.play.client.C10PacketCreativeInventoryAction;
import net.minecraft.network.play.client.C11PacketEnchantItem;
import net.minecraft.network.play.client.C12PacketUpdateSign;
import net.minecraft.network.play.client.C13PacketPlayerAbilities;
import net.minecraft.network.play.client.C14PacketTabComplete;
import net.minecraft.network.play.client.C15PacketClientSettings;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.common.FMLCommonHandler;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.concurrent.GenericFutureListener;

/**
 * No-op network handler for the tool-host fake player.
 *
 * <p>
 * Forge's fake player has a null {@code playerNetServerHandler}; vanilla item and block code can
 * still try to send inventory/state packets. This handler absorbs them instead of crashing.
 * Adapted in spirit from CCTweaks' fake handler (MIT); see NOTICE.
 * </p>
 */
final class ToolHostNetHandler extends NetHandlerPlayServer {

    private static final class FakeNetworkManager extends NetworkManager {

        private FakeNetworkManager() {
            super(false);
        }

        @Override
        public void channelActive(ChannelHandlerContext context) {}

        @Override
        public void setConnectionState(EnumConnectionState state) {}

        @Override
        public void channelInactive(ChannelHandlerContext context) {}

        @Override
        public void exceptionCaught(ChannelHandlerContext context, Throwable throwable) {}

        @Override
        public void setNetHandler(INetHandler handler) {}

        @Override
        @SuppressWarnings("rawtypes")
        public void scheduleOutboundPacket(Packet packet, GenericFutureListener... listeners) {}

        @Override
        public void processReceivedPackets() {}

        @Override
        public SocketAddress getSocketAddress() {
            return null;
        }

        @Override
        public void closeChannel(IChatComponent reason) {}

        @Override
        public boolean isLocalChannel() {
            return false;
        }

        @Override
        public void enableEncryption(SecretKey key) {}

        @Override
        public boolean isChannelOpen() {
            return false;
        }

        @Override
        public INetHandler getNetHandler() {
            return null;
        }

        @Override
        public IChatComponent getExitMessage() {
            return null;
        }

        @Override
        public void disableAutoRead() {}

        @Override
        public Channel channel() {
            return null;
        }
    }

    ToolHostNetHandler(FakePlayer player) {
        super(
            FMLCommonHandler.instance()
                .getMinecraftServerInstance(),
            new FakeNetworkManager(),
            player);
    }

    ToolHostNetHandler(MinecraftServer server, FakePlayer player) {
        super(server, new FakeNetworkManager(), player);
    }

    @Override
    public void onNetworkTick() {}

    @Override
    public void kickPlayerFromServer(String reason) {}

    @Override
    public void processInput(C0CPacketInput packet) {}

    @Override
    public void processPlayer(C03PacketPlayer packet) {}

    @Override
    public void setPlayerLocation(double x, double y, double z, float yaw, float pitch) {}

    @Override
    public void processPlayerDigging(C07PacketPlayerDigging packet) {}

    @Override
    public void processPlayerBlockPlacement(C08PacketPlayerBlockPlacement packet) {}

    @Override
    public void onDisconnect(IChatComponent reason) {}

    @Override
    public void sendPacket(Packet packet) {}

    @Override
    public void processHeldItemChange(C09PacketHeldItemChange packet) {}

    @Override
    public void processChatMessage(C01PacketChatMessage packet) {}

    @Override
    public void processAnimation(C0APacketAnimation packet) {}

    @Override
    public void processEntityAction(C0BPacketEntityAction packet) {}

    @Override
    public void processUseEntity(C02PacketUseEntity packet) {}

    @Override
    public void processClientStatus(C16PacketClientStatus packet) {}

    @Override
    public void processCloseWindow(C0DPacketCloseWindow packet) {}

    @Override
    public void processClickWindow(C0EPacketClickWindow packet) {}

    @Override
    public void processEnchantItem(C11PacketEnchantItem packet) {}

    @Override
    public void processCreativeInventoryAction(C10PacketCreativeInventoryAction packet) {}

    @Override
    public void processConfirmTransaction(C0FPacketConfirmTransaction packet) {}

    @Override
    public void processUpdateSign(C12PacketUpdateSign packet) {}

    @Override
    public void processKeepAlive(C00PacketKeepAlive packet) {}

    @Override
    public void processPlayerAbilities(C13PacketPlayerAbilities packet) {}

    @Override
    public void processTabComplete(C14PacketTabComplete packet) {}

    @Override
    public void processClientSettings(C15PacketClientSettings packet) {}

    @Override
    public void processVanilla250Packet(C17PacketCustomPayload packet) {}

    @Override
    public void onConnectionStateTransition(EnumConnectionState oldState, EnumConnectionState newState) {}
}
