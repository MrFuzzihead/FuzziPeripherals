package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.network.ComputerCraftPacket;

/**
 * Item-hosted neural interface computer. It is a normal CC Advanced computer (39x13) tied to one persistent item
 * identity and owner. N2 adds owner-only packet/state behavior and deterministic registry lifecycle.
 */
public final class NeuralComputer extends ServerComputer {

    public static final int TERMINAL_WIDTH = 39;
    public static final int TERMINAL_HEIGHT = 13;

    interface PacketSender {

        void sendState(NeuralComputer computer, EntityPlayerMP owner);

        void sendDelete(NeuralComputer computer, EntityPlayerMP owner);
    }

    private static final PacketSender DEFAULT_PACKET_SENDER = new PacketSender() {

        @Override
        public void sendState(NeuralComputer computer, EntityPlayerMP owner) {
            computer.sendStateRaw(owner);
        }

        @Override
        public void sendDelete(NeuralComputer computer, EntityPlayerMP owner) {
            computer.sendDeleteRaw(owner);
        }
    };

    private static volatile PacketSender packetSender = DEFAULT_PACKET_SENDER;

    private final UUID hostId;
    private final UUID ownerUuid;

    public NeuralComputer(World world, int computerId, String label, int instanceId, UUID hostId, UUID owner) {
        super(world, computerId, label, instanceId, ComputerFamily.Advanced, TERMINAL_WIDTH, TERMINAL_HEIGHT);
        if (computerId <= 0) {
            throw new IllegalArgumentException("Neural computer id must be positive");
        }
        if (instanceId < 0) {
            throw new IllegalArgumentException("Neural instance id must be non-negative");
        }
        if (hostId == null || owner == null) {
            throw new IllegalArgumentException("Neural host and owner identities are required");
        }
        this.hostId = hostId;
        this.ownerUuid = owner;
    }

    public UUID getHostUuid() {
        return hostId;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getHostId() {
        return hostId.toString();
    }

    public boolean isOwner(EntityPlayer player) {
        return player != null && player.getUniqueID() != null && ownerUuid.equals(player.getUniqueID());
    }

    public boolean matchesIdentity(UUID expectedHostId, UUID expectedOwner, int expectedComputerId) {
        return hostId.equals(expectedHostId) && ownerUuid.equals(expectedOwner) && getID() == expectedComputerId;
    }

    @Override
    public void handlePacket(ComputerCraftPacket packet, EntityPlayer sender) {
        if (packet == null) {
            return;
        }
        if (!NeuralHostManager.isAuthorizedPacketSender(this, sender)) {
            NeuralHostManager.auditDenied(
                ownerUuid,
                "packet-denied",
                sender == null || sender.getUniqueID() == null ? "null"
                    : sender.getUniqueID()
                        .toString());
            return;
        }
        super.handlePacket(packet, sender);
    }

    static void setPacketSenderForTest(PacketSender sender) {
        packetSender = sender == null ? DEFAULT_PACKET_SENDER : sender;
    }

    static void resetPacketSenderForTest() {
        packetSender = DEFAULT_PACKET_SENDER;
    }

    @Override
    public void sendState(EntityPlayer player) {
        if (player instanceof EntityPlayerMP && isOwner(player)) {
            packetSender.sendState(this, (EntityPlayerMP) player);
        }
    }

    @Override
    public void broadcastState() {
        EntityPlayerMP owner = NeuralHostManager.activeOwnerFor(this);
        if (owner != null) {
            packetSender.sendState(this, owner);
        }
    }

    @Override
    public void broadcastDelete() {
        EntityPlayerMP owner = NeuralHostManager.onlineOwner(ownerUuid);
        if (owner != null) {
            packetSender.sendDelete(this, owner);
        }
    }

    private void sendStateRaw(EntityPlayerMP player) {
        if (player == null || player.playerNetServerHandler == null) {
            return;
        }
        try {
            super.sendState(player);
        } catch (RuntimeException ignored) {
            // A disconnected/embedded test environment may have no live CC network channel.
        }
    }

    private void sendDeleteRaw(EntityPlayerMP owner) {
        if (owner == null || owner.playerNetServerHandler == null) {
            return;
        }
        ComputerCraftPacket packet = new ComputerCraftPacket();
        packet.m_packetType = ComputerCraftPacket.ComputerDeleted;
        packet.m_dataInt = new int[] { getInstanceID() };
        try {
            ComputerCraft.sendToPlayer(owner, packet);
        } catch (RuntimeException ignored) {
            // A disconnected/embedded test environment may have no live CC network channel.
        }
    }
}
