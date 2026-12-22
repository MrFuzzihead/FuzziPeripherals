package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldStack;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputer;

/** Server-authoritative debug connector terminal access for mob host owners. */
public final class NeuralMobTerminalService {

    public static final int GUI_ID = 53;
    public static final double MAX_RANGE_SQUARED = 64.0D;

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private enum SessionKind {
        CONNECTOR,
        REMOTE_LINK
    }

    private NeuralMobTerminalService() {}

    public static void reset() {
        SESSIONS.clear();
    }

    public static boolean isEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled;
    }

    /** Whether the debug-only connector terminal path is enabled by the opt-in debugging config. */
    public static boolean isConnectorEnabled() {
        return isEnabled() && Config.neuralDebugConnectorEnabled;
    }

    public static boolean isConnectorHeld(EntityPlayer player) {
        if (!isConnectorEnabled() || player == null || player.worldObj == null) {
            return false;
        }
        for (HeldStack held : HeldHands.heldStacks(player)) {
            ItemStack stack = held.getStack();
            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemNeuralDebugConnector) {
                return true;
            }
        }
        return false;
    }

    public static boolean openTerminal(EntityPlayer player, Entity target) {
        if (player == null || target == null || player.worldObj == null || player.worldObj.isRemote || !isEnabled()) {
            logDenied(player, target, "invalid-or-disabled");
            return false;
        }
        if (!Config.neuralDebugConnectorEnabled) {
            logDenied(player, target, "debug-connector-disabled");
            player.addChatMessage(
                new ChatComponentText(
                    "The Neural Debug Connector is disabled. Enable [neural] debugConnectorEnabled=true (debugging only) and restart."));
            return false;
        }
        if (!isConnectorHeld(player)) {
            logDenied(player, target, "connector-not-held");
            return false;
        }
        if (!MobNeuralSlot.isEligible(target)) {
            logDenied(player, target, "target-ineligible");
            return false;
        }
        if (!player.isEntityAlive() || target.isDead || !isAlive(target)) {
            logDenied(player, target, "host-inactive");
            player.addChatMessage(new ChatComponentText("That neural host is not active."));
            return false;
        }
        if (target.worldObj != player.worldObj || player.getDistanceSqToEntity(target) > MAX_RANGE_SQUARED) {
            logDenied(player, target, "out-of-range-or-dimension");
            player.addChatMessage(new ChatComponentText("Move closer to the neural host to connect."));
            return false;
        }
        if (!MobNeuralSlot.isOwnerCompatible(target, player) || !MobNeuralSlot.isControlledBy(target, player)) {
            logDenied(player, target, "not-owner-or-tamed-owner");
            player.addChatMessage(new ChatComponentText("You do not control this neural host."));
            return false;
        }
        NeuralHostManager.refreshMobHost(target);
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(target);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(target);
        if (host == null || !host.isActive()
            || computer == null
            || !host.getOwnerUuid()
                .equals(player.getUniqueID())
            || !NeuralHostManager.isAuthorizedMobOwner(computer, player)) {
            logDenied(player, target, "inactive-host-or-owner");
            player.addChatMessage(new ChatComponentText("That entity does not have an active Neural Interface."));
            return false;
        }
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.get(computer.getInstanceID());
        if (live != computer) {
            logDenied(player, target, "computer-not-live");
            player.addChatMessage(new ChatComponentText("That neural computer is not active."));
            return false;
        }
        Session previous = SESSIONS.put(
            player.getUniqueID(),
            new Session(
                computer.getInstanceID(),
                computer.getID(),
                target.getEntityId(),
                target.getUniqueID(),
                player.worldObj.provider.dimensionId,
                null,
                null,
                SessionKind.CONNECTOR));
        if (previous == null || previous.computerId != computer.getID()) {
            computer.turnOn();
        }
        computer.sendState(player);
        FuzziPeripherals.LOG.info(
            "[neural-connector] opened player={} target={} computer={} instance={} entityId={}",
            player.getUniqueID(),
            target.getUniqueID(),
            computer.getID(),
            computer.getInstanceID(),
            target.getEntityId());
        player.openGui(
            FuzziPeripherals.instance,
            GUI_ID,
            player.worldObj,
            computer.getInstanceID(),
            computer.getID(),
            target.getEntityId());
        return true;
    }

    /** Opens a paired mob-host terminal through the owner's worn Neural Link Module without a range limit. */
    public static boolean openRemoteTerminal(EntityPlayer player, UUID linkId) {
        if (!isEnabled() || !Config.neuralLinkEnabled
            || player == null
            || linkId == null
            || player.worldObj == null
            || player.worldObj.isRemote) {
            logLinkDenied(player, linkId, "invalid-or-disabled");
            return false;
        }
        if (!player.isEntityAlive() || player.getUniqueID() == null) {
            logLinkDenied(player, linkId, "player-inactive");
            return false;
        }
        NeuralHostManager.refreshPlayerHost(player);
        NeuralLinkService.RemoteHost resolved = NeuralLinkService.resolveRemoteHost(player, linkId, true);
        if (resolved == null) {
            return false;
        }
        NeuralComputer computer = resolved.computer;
        Entity target = resolved.target;
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.get(computer.getInstanceID());
        if (live != computer) {
            logLinkDenied(player, linkId, "computer-not-live");
            player.addChatMessage(new ChatComponentText("That neural computer is not active."));
            return false;
        }
        Session previous = SESSIONS.put(
            player.getUniqueID(),
            new Session(
                computer.getInstanceID(),
                computer.getID(),
                target.getEntityId(),
                target.getUniqueID(),
                player.worldObj.provider.dimensionId,
                linkId,
                resolved.controllerHost.getHostUuid(),
                SessionKind.REMOTE_LINK));
        if (previous == null || previous.computerId != computer.getID()) {
            computer.turnOn();
        }
        computer.sendState(player);
        FuzziPeripherals.LOG.info(
            "[neural-link] opened player={} target={} link={} computer={} instance={} entityId={}",
            player.getUniqueID(),
            target.getUniqueID(),
            linkId,
            computer.getID(),
            computer.getInstanceID(),
            target.getEntityId());
        player.openGui(
            FuzziPeripherals.instance,
            GUI_ID,
            player.worldObj,
            computer.getInstanceID(),
            computer.getID(),
            target.getEntityId());
        return true;
    }

    private static void logLinkDenied(EntityPlayer player, UUID linkId, String reason) {
        FuzziPeripherals.LOG.info(
            "[neural-link] denied reason={} player={} link={}",
            reason,
            player == null ? null : player.getUniqueID(),
            linkId);
    }

    private static void logDenied(EntityPlayer player, Entity target, String reason) {
        FuzziPeripherals.LOG.info(
            "[neural-connector] denied reason={} player={} target={}",
            reason,
            player == null ? null : player.getUniqueID(),
            target == null ? null : target.getUniqueID());
    }

    public static ContainerMobNeuralComputer createServerContainer(EntityPlayer player, int instanceId, int computerId,
        int entityId) {
        if (!canUseContainer(player, instanceId, computerId, entityId)) {
            return null;
        }
        return new ContainerMobNeuralComputer(player, instanceId, computerId, entityId);
    }

    public static boolean canUseContainer(EntityPlayer player, int instanceId, int computerId, int entityId) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }
        Session session = SESSIONS.get(player.getUniqueID());
        if (session == null || session.instanceId != instanceId
            || session.computerId != computerId
            || session.entityId != entityId) {
            return false;
        }
        return validateSession(player, session, true);
    }

    public static void closeSession(EntityPlayer player) {
        if (player != null && player.getUniqueID() != null) {
            SESSIONS.remove(player.getUniqueID());
        }
    }

    /** Closes any terminal sessions bound to a neural computer that has been deactivated. */
    public static void closeForComputer(int computerId) {
        if (computerId <= 0) {
            return;
        }
        List<UUID> removed = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : new ArrayList<>(SESSIONS.entrySet())) {
            Session session = entry.getValue();
            if (session != null && session.computerId == computerId && SESSIONS.remove(entry.getKey(), session)) {
                removed.add(entry.getKey());
            }
        }
        closeViewers(removed);
    }

    /** Closes remote-link sessions controlled by the given player, leaving debug-connector sessions unchanged. */
    public static void closeRemoteSessionsForController(UUID controllerUuid) {
        if (controllerUuid == null) {
            return;
        }
        List<UUID> removed = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : new ArrayList<>(SESSIONS.entrySet())) {
            Session session = entry.getValue();
            if (session != null && session.kind == SessionKind.REMOTE_LINK
                && controllerUuid.equals(entry.getKey())
                && SESSIONS.remove(entry.getKey(), session)) {
                removed.add(entry.getKey());
            }
        }
        closeViewers(removed);
    }

    /** Closes remote-link sessions viewing the given mob computer, leaving debug-connector sessions unchanged. */
    public static void closeRemoteSessionsForComputer(int computerId) {
        if (computerId <= 0) {
            return;
        }
        List<UUID> removed = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : new ArrayList<>(SESSIONS.entrySet())) {
            Session session = entry.getValue();
            if (session != null && session.kind == SessionKind.REMOTE_LINK
                && session.computerId == computerId
                && SESSIONS.remove(entry.getKey(), session)) {
                removed.add(entry.getKey());
            }
        }
        closeViewers(removed);
    }

    /** Closes a remote-link session for one player/link pair, leaving any other session untouched. */
    public static void closeRemoteSessionsForLink(UUID playerUuid, UUID linkId) {
        if (playerUuid == null || linkId == null) {
            return;
        }
        Session session = SESSIONS.get(playerUuid);
        if (session != null && session.kind == SessionKind.REMOTE_LINK
            && linkId.equals(session.linkId)
            && SESSIONS.remove(playerUuid, session)) {
            closeViewers(java.util.Collections.singletonList(playerUuid));
        }
    }

    private static void closeViewers(List<UUID> playerUuids) {
        if (playerUuids == null || playerUuids.isEmpty()) {
            return;
        }
        for (UUID playerUuid : playerUuids) {
            EntityPlayer player = findOnlinePlayer(playerUuid);
            if (!(player instanceof EntityPlayerMP)) {
                continue;
            }
            EntityPlayerMP viewer = (EntityPlayerMP) player;
            if (viewer.openContainer instanceof ContainerMobNeuralComputer) {
                try {
                    viewer.closeContainer();
                } catch (RuntimeException ignored) {
                    // The session was already removed; the container is closing or already closed.
                }
            }
        }
    }

    public static boolean isAuthorizedPacketSender(EntityPlayer player, NeuralComputer computer) {
        return isViewing(player, computer) && NeuralHostManager.isAuthorizedMobOwner(computer, player);
    }

    public static boolean isViewing(EntityPlayer player, NeuralComputer computer) {
        if (player == null || computer == null || player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }
        Session session = SESSIONS.get(player.getUniqueID());
        if (session == null || session.instanceId != computer.getInstanceID()
            || session.computerId != computer.getID()) {
            return false;
        }
        return validateSession(player, session, true);
    }

    /** Closes live sessions whose connector, range, dimension, owner, host or connector contract is no longer valid. */
    static void validateActiveSessions() {
        if (SESSIONS.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Session> entry : new java.util.ArrayList<>(SESSIONS.entrySet())) {
            Session session = entry.getValue();
            EntityPlayer player = findOnlinePlayer(entry.getKey());
            if (!(player instanceof EntityPlayerMP)) {
                // Logout/host teardown removes sessions through deactivate/closeForComputer; skip unresolved players.
                continue;
            }
            if (validateSession(player, session, true)) {
                continue;
            }
            FuzziPeripherals.LOG.info(
                "[neural-connector] session invalidated player={} computer={} kind={} connectorHeld={}",
                entry.getKey(),
                session.computerId,
                session.kind,
                isConnectorHeld(player));
            EntityPlayerMP viewer = (EntityPlayerMP) player;
            if (viewer.openContainer instanceof ContainerMobNeuralComputer) {
                try {
                    viewer.closeContainer();
                } catch (RuntimeException ignored) {
                    // Session invalidation still stands if the container is already closing.
                }
            }
        }
    }

    public static void sendStateToViewers(NeuralComputer computer) {
        if (computer == null) {
            return;
        }
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            if (entry.getValue().computerId != computer.getID()) {
                continue;
            }
            EntityPlayer player = findOnlinePlayer(entry.getKey());
            if (player instanceof EntityPlayerMP && validateSession(player, entry.getValue(), true)) {
                computer.sendState(player);
            }
        }
    }

    private static boolean validateSession(EntityPlayer player, Session session, boolean requireConnector) {
        if (!isEnabled() || player == null
            || player.getUniqueID() == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || !player.isEntityAlive()
            || session == null) {
            removeSession(player, session);
            return false;
        }
        if (session.kind == SessionKind.REMOTE_LINK) {
            if (!Config.neuralLinkEnabled) {
                removeSession(player, session);
                return false;
            }
        } else if (!isConnectorEnabled() || (requireConnector && !isConnectorHeld(player))) {
            removeSession(player, session);
            return false;
        }
        if (player.worldObj.provider == null || player.worldObj.provider.dimensionId != session.dimension) {
            removeSession(player, session);
            return false;
        }
        Entity target = player.worldObj.getEntityByID(session.entityId);
        if (!(target instanceof Entity) || !MobNeuralSlot.isEligible(target)
            || target.isDead
            || !isAlive(target)
            || target.getUniqueID() == null
            || !target.getUniqueID()
                .equals(session.entityUuid)) {
            removeSession(player, session);
            return false;
        }
        if (!MobNeuralSlot.isOwnerCompatible(target, player) || !MobNeuralSlot.isControlledBy(target, player)) {
            removeSession(player, session);
            return false;
        }
        if (session.kind == SessionKind.CONNECTOR && requireConnector
            && player.getDistanceSqToEntity(target) > MAX_RANGE_SQUARED) {
            removeSession(player, session);
            return false;
        }
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.get(session.instanceId);
        if (!(live instanceof NeuralComputer) || live.getID() != session.computerId) {
            removeSession(player, session);
            return false;
        }
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(target);
        NeuralComputer computer = (NeuralComputer) live;
        if (host == null || !host.isActive()
            || host.getComputer() != computer
            || NeuralHostManager.getActiveMobComputer(target) != computer
            || !NeuralHostManager.isAuthorizedMobOwner(computer, player)) {
            removeSession(player, session);
            return false;
        }
        if (session.kind == SessionKind.REMOTE_LINK) {
            return NeuralLinkService
                .validateRemoteSession(player, session.linkId, session.controllerHostId, target, host, computer);
        }
        return true;
    }

    private static void removeSession(EntityPlayer player, Session session) {
        if (player != null && player.getUniqueID() != null) {
            SESSIONS.remove(player.getUniqueID(), session);
        }
    }

    private static EntityPlayer findOnlinePlayer(UUID uuid) {
        for (EntityPlayer player : NeuralHostManager.onlinePlayerList()) {
            if (player != null && player.getUniqueID() != null
                && player.getUniqueID()
                    .equals(uuid)) {
                return player;
            }
        }
        return null;
    }

    private static java.util.List<EntityPlayer> onlinePlayers() {
        return NeuralHostManager.onlinePlayerList();
    }

    private static boolean isAlive(Entity entity) {
        return !(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).isEntityAlive();
    }

    private static final class Session {

        private final int instanceId;
        private final int computerId;
        private final int entityId;
        private final UUID entityUuid;
        private final int dimension;
        private final UUID linkId;
        private final UUID controllerHostId;
        private final SessionKind kind;

        private Session(int instanceId, int computerId, int entityId, UUID entityUuid, int dimension, UUID linkId,
            UUID controllerHostId, SessionKind kind) {
            this.instanceId = instanceId;
            this.computerId = computerId;
            this.entityId = entityId;
            this.entityUuid = entityUuid;
            this.dimension = dimension;
            this.linkId = linkId;
            this.controllerHostId = controllerHostId;
            this.kind = kind == null ? SessionKind.CONNECTOR : kind;
        }
    }
}
