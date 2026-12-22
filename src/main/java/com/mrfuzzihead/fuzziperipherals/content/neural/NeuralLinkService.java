package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralLinkActionMessage;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * Server-authoritative owner-only Neural Link service. A worn player interface links to attached mob interfaces
 * through reciprocal records stored in each interface's {@code fuzziperipherals:neural_link} module data.
 */
public final class NeuralLinkService {

    public static final int GUI_ID = 54;
    public static final String MODULE_ID = NeuralLinkModuleDefinition.ID;

    private static final AtomicInteger REVISION = new AtomicInteger();

    private NeuralLinkService() {}

    public static void reset() {
        REVISION.set(0);
    }

    public static void resetForTest() {
        reset();
    }

    public static boolean isEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled && Config.neuralLinkEnabled;
    }

    /** Whether the player currently wears an active, owner-authorized interface with an active Link Module. */
    public static boolean canUseLinks(EntityPlayer player) {
        return isControllerReady(player);
    }

    /** Handles the keybind/refresh request to open the worn Neural Links GUI. */
    public static boolean handleOpenRequest(EntityPlayerMP player) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote || !isEnabled()) {
            auditDenied(player, "links-open-denied", "invalid-or-disabled");
            return false;
        }
        if (player.isDead || !player.isEntityAlive()) {
            auditDenied(player, "links-open-denied", "player-inactive");
            return false;
        }
        Controller controller = prepareController(player);
        if (controller == null) {
            auditDenied(player, "links-open-denied", "no-controller-module");
            sendChat(player, "Wear an active Neural Interface with a Neural Link Module to manage remote links.");
            return false;
        }
        if (player.openContainer instanceof ContainerNeuralLinks) {
            sendState(player);
            return true;
        }
        player.openGui(FuzziPeripherals.instance, GUI_ID, player.worldObj, 0, 0, 0);
        sendState(player);
        return true;
    }

    /** Server container factory used by FuzziGuiHandler. */
    public static ContainerNeuralLinks createServerContainer(EntityPlayer player, int x, int y, int z) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote || !canUseLinks(player)) {
            return null;
        }
        return new ContainerNeuralLinks(player);
    }

    /** Handles a validated client action packet. All effects are revalidated server-side. */
    public static void handleAction(EntityPlayerMP player, int action, int entityId, UUID linkId) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        switch (action) {
            case NeuralLinkActionMessage.ACTION_OPEN:
                handleOpenRequest(player);
                return;
            case NeuralLinkActionMessage.ACTION_PAIR:
                pair(player, entityId);
                sendState(player);
                return;
            case NeuralLinkActionMessage.ACTION_UNPAIR:
                unpair(player, linkId);
                sendState(player);
                return;
            case NeuralLinkActionMessage.ACTION_OPEN_TERMINAL:
                NeuralMobTerminalService.openRemoteTerminal(player, linkId);
                return;
            default:
                auditDenied(player, "link-action-denied", "unknown-action");
                break;
        }
    }

    /** Sends the latest bounded link snapshot to the controller's open links screen. */
    public static void sendState(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || !isEnabled()) {
            return;
        }
        NeuralLinkSnapshot snapshot = buildSnapshot(player);
        NeuralNetwork.sendLinkState((EntityPlayerMP) player, snapshot);
    }

    /** Builds a bounded, server-authoritative UI snapshot without mutating hosts. */
    public static NeuralLinkSnapshot buildSnapshot(EntityPlayer player) {
        int revision = REVISION.incrementAndGet();
        Controller controller = resolveController(player);
        if (controller == null) {
            return new NeuralLinkSnapshot(
                revision,
                Collections.<NeuralLinkSnapshot.LinkedHost>emptyList(),
                Collections.<NeuralLinkSnapshot.NearbyHost>emptyList());
        }
        List<NeuralLinkStorage.LinkRecord> records = NeuralLinkStorage.readLinks(controller.worn);
        List<NeuralLinkSnapshot.LinkedHost> linked = new ArrayList<>();
        for (NeuralLinkStorage.LinkRecord record : records) {
            if (record == null) {
                continue;
            }
            Entity target = findEntityByUuid(player.worldObj, record.getEndpointUuid());
            if (target == null) {
                linked.add(
                    new NeuralLinkSnapshot.LinkedHost(
                        record.getLinkId(),
                        record.getEndpointUuid(),
                        0,
                        NeuralLinkSnapshot.STATUS_UNLOADED,
                        record.getName()));
                continue;
            }
            boolean ready = resolveRemoteHost(player, controller, record, target, false) != null;
            linked.add(
                new NeuralLinkSnapshot.LinkedHost(
                    record.getLinkId(),
                    record.getEndpointUuid(),
                    target.getEntityId(),
                    ready ? NeuralLinkSnapshot.STATUS_READY : NeuralLinkSnapshot.STATUS_UNAVAILABLE,
                    record.getName()));
        }
        return new NeuralLinkSnapshot(revision, linked, scanNearbyHosts(player, records));
    }

    /** Locates and validates a paired endpoint for opening or live validation. */
    static RemoteHost resolveRemoteHost(EntityPlayer player, UUID linkId, boolean notify) {
        if (!isEnabled() || player == null
            || linkId == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || !player.isEntityAlive()
            || player.getUniqueID() == null) {
            if (notify) {
                auditDenied(player, "link-open-denied", "invalid-or-disabled");
            }
            return null;
        }
        Controller controller = resolveController(player);
        if (controller == null) {
            if (notify) {
                auditDenied(player, "link-open-denied", "no-controller-module");
                sendChat(player, "Wear an active Neural Interface with a Neural Link Module to open remote hosts.");
            }
            return null;
        }
        NeuralLinkStorage.LinkRecord link = findLink(controller.worn, linkId);
        if (link == null) {
            if (notify) {
                auditDenied(player, "link-open-denied", "link-missing");
                sendChat(player, "That Neural Link is no longer paired.");
            }
            return null;
        }
        Entity target = findEntityByUuid(player.worldObj, link.getEndpointUuid());
        if (target == null) {
            if (notify) {
                auditDenied(player, "link-open-denied", "endpoint-unloaded");
                sendChat(player, "That paired neural host is not loaded in your dimension.");
            }
            return null;
        }
        return resolveRemoteHost(player, controller, link, target, notify);
    }

    /** Live validation used by the generalized mob terminal session service. */
    static boolean validateRemoteSession(EntityPlayer player, UUID linkId, UUID controllerHostId, Entity target,
        MobNeuralHost mobHost, NeuralComputer computer) {
        if (linkId == null || controllerHostId == null || target == null || mobHost == null || computer == null) {
            return false;
        }
        Controller controller = resolveController(player);
        if (controller == null || !controllerHostId.equals(controller.host.getHostUuid())) {
            return false;
        }
        NeuralLinkStorage.LinkRecord link = findLink(controller.worn, linkId);
        if (link == null) {
            return false;
        }
        RemoteHost resolved = resolveRemoteHost(player, controller, link, target, false);
        return resolved != null && resolved.mobHost == mobHost
            && resolved.computer == computer
            && resolved.controllerHost == controller.host
            && resolved.target.getUniqueID() != null
            && resolved.target.getUniqueID()
                .equals(target.getUniqueID());
    }

    /** Pairs the worn controller with a nearby owned mob host; replacing a stale link for that mob is allowed. */
    public static boolean pair(EntityPlayer player, int entityId) {
        if (!isEnabled() || player == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || !player.isEntityAlive()
            || player.getUniqueID() == null
            || entityId <= 0) {
            auditDenied(player, "link-pair-denied", "invalid-or-disabled");
            return false;
        }
        Controller controller = prepareController(player);
        if (controller == null) {
            auditDenied(player, "link-pair-denied", "no-controller-module");
            sendChat(player, "Wear an active Neural Interface with a Neural Link Module to pair remote hosts.");
            return false;
        }
        Entity target = player.worldObj.getEntityByID(entityId);
        if (target == null || target == player
            || !MobNeuralSlot.isEligible(target)
            || target.worldObj != player.worldObj
            || target.isDead
            || !isAlive(target)
            || target.getUniqueID() == null) {
            auditDenied(player, "link-pair-denied", "invalid-target");
            sendChat(player, "That neural host is not available for pairing.");
            return false;
        }
        if (!MobNeuralSlot.has(target) || !MobNeuralSlot.isOwnerCompatible(target, player)
            || !MobNeuralSlot.isControlledBy(target, player)) {
            auditDenied(player, "link-pair-denied", "not-owner");
            sendChat(player, "You do not control this neural host.");
            return false;
        }
        double range = Math.max(0.0F, Config.neuralLinkPairRange);
        double distanceSq = player.getDistanceSqToEntity(target);
        if (!(distanceSq <= range * range)) {
            auditDenied(player, "link-pair-denied", "out-of-range");
            sendChat(player, "Move closer to pair that neural host.");
            return false;
        }
        NeuralHostManager.refreshMobHost(target);
        MobNeuralHost mobHost = NeuralHostManager.getActiveMobHost(target);
        NeuralComputer mobComputer = NeuralHostManager.getActiveMobComputer(target);
        if (mobHost == null || mobComputer == null
            || !mobHost.isActive()
            || mobHost.getComputer() != mobComputer
            || mobHost.getOwnerUuid() == null
            || !mobHost.getOwnerUuid()
                .equals(player.getUniqueID())
            || mobHost.getHostUuid() == null
            || mobHost.getComputerId() <= 0
            || !NeuralHostManager.isAuthorizedMobOwner(mobComputer, player)) {
            auditDenied(player, "link-pair-denied", "endpoint-host-inactive");
            sendChat(player, "That neural host is not active.");
            return false;
        }
        ItemStack endpointStack = mobHost.getLiveStack();
        if (endpointStack == null || !NeuralLinkStorage.hasPhysicalModule(endpointStack)
            || !NeuralHostManager.hasModule(mobHost, MODULE_ID)) {
            auditDenied(player, "link-pair-denied", "endpoint-module-required");
            sendChat(player, "Install a Neural Link Module in that mob's Neural Interface first.");
            return false;
        }
        if (!mobHost.getHostUuid()
            .equals(NeuralNbt.getHostId(endpointStack))
            || mobHost.getComputerId() != NeuralNbt.getComputerId(endpointStack)) {
            auditDenied(player, "link-pair-denied", "endpoint-identity-mismatch");
            return false;
        }
        List<NeuralLinkStorage.LinkRecord> existing = NeuralLinkStorage.readLinks(controller.worn);
        List<NeuralLinkStorage.LinkRecord> updated = new ArrayList<>();
        for (NeuralLinkStorage.LinkRecord record : existing) {
            if (record != null && !target.getUniqueID()
                .equals(record.getEndpointUuid())) {
                updated.add(record);
            }
        }
        if (updated.size() >= NeuralLinkStorage.maxEndpoints()) {
            auditDenied(player, "link-pair-denied", "controller-full");
            sendChat(
                player,
                "This Neural Link Module is full (" + NeuralLinkStorage.maxEndpoints() + " paired hosts maximum).");
            return false;
        }
        UUID linkId = UUID.randomUUID();
        Set<UUID> used = new HashSet<>();
        for (NeuralLinkStorage.LinkRecord record : existing) {
            if (record != null) {
                used.add(record.getLinkId());
            }
        }
        while (used.contains(linkId)) {
            linkId = UUID.randomUUID();
        }
        String name = NeuralLinkStorage.sanitizeLinkName(targetName(target));
        NeuralLinkStorage.LinkRecord newLink = new NeuralLinkStorage.LinkRecord(
            linkId,
            target.getUniqueID(),
            mobHost.getHostUuid(),
            mobHost.getComputerId(),
            name);
        updated.add(newLink);
        NBTTagCompound controllerData = NeuralLinkStorage.encodeLinks(updated);
        NeuralLinkStorage.EndpointRecord endpoint = new NeuralLinkStorage.EndpointRecord(
            linkId,
            mobHost.getHostUuid(),
            player.getUniqueID(),
            controller.host.getHostUuid(),
            controller.host.getComputerId());
        NBTTagCompound endpointData = NeuralLinkStorage.encodeEndpoint(endpoint);
        if (controllerData == null || endpointData == null) {
            auditDenied(player, "link-pair-denied", "encode-failed");
            sendChat(player, "The Neural Link could not be paired.");
            return false;
        }
        NBTTagCompound previousControllerData = NeuralModuleStorage.getData(controller.worn, MODULE_ID);
        if (!NeuralHostManager.setActiveModuleData(controller.host, MODULE_ID, controllerData)) {
            auditDenied(player, "link-pair-denied", "controller-write-failed");
            sendChat(player, "The Neural Link could not be paired.");
            return false;
        }
        if (!NeuralHostManager.setActiveModuleData(mobHost, MODULE_ID, endpointData)) {
            try {
                NeuralHostManager.setActiveModuleData(controller.host, MODULE_ID, previousControllerData);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural Link controller rollback failed", e);
            }
            auditDenied(player, "link-pair-denied", "endpoint-write-failed");
            sendChat(player, "The Neural Link could not be paired.");
            return false;
        }
        NeuralMobTerminalService.closeRemoteSessionsForController(player.getUniqueID());
        NeuralHostManager.auditLink("link-pair", player.getUniqueID(), linkId.toString());
        sendChat(player, "Paired Neural Link with " + name + ".");
        return true;
    }

    /** Removes a controller link, clears its loaded reciprocal endpoint record and closes any live session. */
    public static boolean unpair(EntityPlayer player, UUID linkId) {
        if (!isEnabled() || player == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || !player.isEntityAlive()
            || player.getUniqueID() == null
            || linkId == null) {
            auditDenied(player, "link-unpair-denied", "invalid-or-disabled");
            return false;
        }
        Controller controller = prepareController(player);
        if (controller == null) {
            auditDenied(player, "link-unpair-denied", "no-controller-module");
            sendChat(player, "Wear an active Neural Interface with a Neural Link Module to manage remote links.");
            return false;
        }
        List<NeuralLinkStorage.LinkRecord> existing = NeuralLinkStorage.readLinks(controller.worn);
        List<NeuralLinkStorage.LinkRecord> remaining = new ArrayList<>();
        NeuralLinkStorage.LinkRecord removed = null;
        for (NeuralLinkStorage.LinkRecord record : existing) {
            if (record != null && linkId.equals(record.getLinkId())) {
                removed = record;
            } else if (record != null) {
                remaining.add(record);
            }
        }
        if (removed == null) {
            auditDenied(player, "link-unpair-denied", "link-missing");
            sendChat(player, "That Neural Link is not paired.");
            return false;
        }
        NBTTagCompound controllerData = remaining.isEmpty() ? null : NeuralLinkStorage.encodeLinks(remaining);
        if (!remaining.isEmpty() && controllerData == null) {
            auditDenied(player, "link-unpair-denied", "encode-failed");
            return false;
        }
        if (!NeuralHostManager.setActiveModuleData(controller.host, MODULE_ID, controllerData)) {
            auditDenied(player, "link-unpair-denied", "controller-write-failed");
            return false;
        }
        clearLoadedEndpoint(player, removed);
        NeuralMobTerminalService.closeRemoteSessionsForLink(player.getUniqueID(), linkId);
        NeuralHostManager.auditLink("link-unpair", player.getUniqueID(), linkId.toString());
        sendChat(player, "Unpaired Neural Link with " + removed.getName() + ".");
        return true;
    }

    private static void clearLoadedEndpoint(EntityPlayer player, NeuralLinkStorage.LinkRecord removed) {
        Entity target = findEntityByUuid(player.worldObj, removed.getEndpointUuid());
        if (target == null) {
            // Unloaded endpoints keep at most a harmless stale reciprocal record; the controller record is gone.
            return;
        }
        MobNeuralHost mobHost = NeuralHostManager.getActiveMobHost(target);
        if (mobHost != null && mobHost.isActive()) {
            ItemStack live = mobHost.getLiveStack();
            if (live != null && removed.getEndpointHostId()
                .equals(NeuralNbt.getHostId(live))) {
                NeuralLinkStorage.EndpointRecord record = NeuralLinkStorage.readEndpoint(live);
                if (record != null && removed.getLinkId()
                    .equals(record.getLinkId())
                    && removed.getEndpointHostId()
                        .equals(record.getEndpointHostId())) {
                    NeuralHostManager.setActiveModuleData(mobHost, MODULE_ID, null);
                }
            }
            return;
        }
        ItemStack attached = MobNeuralSlot.get(target);
        if (attached == null || !removed.getEndpointHostId()
            .equals(NeuralNbt.getHostId(attached))) {
            return;
        }
        NeuralLinkStorage.EndpointRecord record = NeuralLinkStorage.readEndpoint(attached);
        if (record == null || !removed.getLinkId()
            .equals(record.getLinkId())
            || !removed.getEndpointHostId()
                .equals(record.getEndpointHostId())) {
            return;
        }
        if (NeuralModuleStorage.setData(attached, MODULE_ID, null)) {
            MobNeuralSlot.save(target, attached);
        }
    }

    private static RemoteHost resolveRemoteHost(EntityPlayer player, Controller controller,
        NeuralLinkStorage.LinkRecord link, Entity target, boolean notify) {
        if (controller == null || link == null || target == null) {
            return null;
        }
        if (!MobNeuralSlot.isEligible(target) || target == player
            || target.worldObj != player.worldObj
            || target.isDead
            || !isAlive(target)
            || target.getUniqueID() == null
            || !target.getUniqueID()
                .equals(link.getEndpointUuid())) {
            if (notify) {
                auditDenied(player, "link-open-denied", "invalid-endpoint");
                sendChat(player, "That paired neural host is not available.");
            }
            return null;
        }
        if (!MobNeuralSlot.isOwnerCompatible(target, player) || !MobNeuralSlot.isControlledBy(target, player)) {
            if (notify) {
                auditDenied(player, "link-open-denied", "not-owner");
                sendChat(player, "You do not control this neural host.");
            }
            return null;
        }
        MobNeuralHost mobHost = NeuralHostManager.getActiveMobHost(target);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(target);
        if (mobHost == null || computer == null
            || !mobHost.isActive()
            || mobHost.getComputer() != computer
            || mobHost.getOwnerUuid() == null
            || !mobHost.getOwnerUuid()
                .equals(player.getUniqueID())
            || mobHost.getHostUuid() == null
            || !mobHost.getHostUuid()
                .equals(link.getEndpointHostId())
            || mobHost.getComputerId() != link.getEndpointComputerId()
            || !NeuralHostManager.isAuthorizedMobOwner(computer, player)
            || !NeuralHostManager.hasModule(mobHost, MODULE_ID)) {
            if (notify) {
                auditDenied(player, "link-open-denied", "endpoint-host-inactive");
                sendChat(player, "That paired neural host is not active.");
            }
            return null;
        }
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.get(computer.getInstanceID());
        if (live != computer) {
            if (notify) {
                auditDenied(player, "link-open-denied", "computer-not-live");
                sendChat(player, "That neural computer is not active.");
            }
            return null;
        }
        ItemStack endpointStack = mobHost.getLiveStack();
        if (endpointStack == null || !NeuralLinkStorage.hasPhysicalModule(endpointStack)
            || !mobHost.getHostUuid()
                .equals(NeuralNbt.getHostId(endpointStack))
            || mobHost.getComputerId() != NeuralNbt.getComputerId(endpointStack)) {
            if (notify) {
                auditDenied(player, "link-open-denied", "endpoint-module-missing");
                sendChat(player, "That mob no longer has a valid Neural Link Module.");
            }
            return null;
        }
        NeuralLinkStorage.EndpointRecord endpoint = NeuralLinkStorage.readEndpoint(endpointStack);
        if (endpoint == null || !link.getLinkId()
            .equals(endpoint.getLinkId())
            || !link.getEndpointHostId()
                .equals(endpoint.getEndpointHostId())
            || !player.getUniqueID()
                .equals(endpoint.getControllerOwner())
            || !controller.host.getHostUuid()
                .equals(endpoint.getControllerHostId())
            || controller.host.getComputerId() != endpoint.getControllerComputerId()) {
            if (notify) {
                auditDenied(player, "link-open-denied", "reciprocal-link-mismatch");
                sendChat(player, "That Neural Link is no longer reciprocal. Unpair and pair it again.");
            }
            return null;
        }
        return new RemoteHost(target, mobHost, computer, controller.host, link);
    }

    private static List<NeuralLinkSnapshot.NearbyHost> scanNearbyHosts(EntityPlayer player,
        List<NeuralLinkStorage.LinkRecord> records) {
        List<Candidate> candidates = new ArrayList<>();
        World world = player.worldObj;
        if (world == null || world.loadedEntityList == null) {
            return Collections.emptyList();
        }
        double range = Math.max(0.0F, Config.neuralLinkPairRange);
        double rangeSq = range * range;
        Set<UUID> seen = new HashSet<>();
        for (Object object : world.loadedEntityList) {
            if (!(object instanceof Entity)) {
                continue;
            }
            Entity target = (Entity) object;
            if (target == player || !MobNeuralSlot.isEligible(target)
                || target.worldObj != world
                || target.isDead
                || !isAlive(target)
                || target.getUniqueID() == null
                || !seen.add(target.getUniqueID())) {
                continue;
            }
            if (!MobNeuralSlot.has(target) || !MobNeuralSlot.isOwnerCompatible(target, player)
                || !MobNeuralSlot.isControlledBy(target, player)) {
                continue;
            }
            ItemStack attached = MobNeuralSlot.get(target);
            if (attached == null || !NeuralLinkStorage.hasPhysicalModule(attached)) {
                continue;
            }
            UUID endpointHostId = NeuralNbt.getHostId(attached);
            if (endpointHostId == null || isFullyPaired(records, target.getUniqueID(), endpointHostId)) {
                continue;
            }
            double distanceSq = player.getDistanceSqToEntity(target);
            if (!(distanceSq <= rangeSq)) {
                continue;
            }
            candidates.add(new Candidate(target, distanceSq, NeuralLinkStorage.sanitizeLinkName(targetName(target))));
        }
        Collections.sort(candidates, new Comparator<Candidate>() {

            @Override
            public int compare(Candidate left, Candidate right) {
                int distance = Double.compare(left.distanceSq, right.distanceSq);
                if (distance != 0) {
                    return distance;
                }
                return Integer.compare(left.target.getEntityId(), right.target.getEntityId());
            }
        });
        List<NeuralLinkSnapshot.NearbyHost> result = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (result.size() >= NeuralLinkSnapshot.MAX_CANDIDATES) {
                break;
            }
            result.add(new NeuralLinkSnapshot.NearbyHost(candidate.target.getEntityId(), candidate.name));
        }
        return result;
    }

    private static boolean isFullyPaired(List<NeuralLinkStorage.LinkRecord> records, UUID endpointUuid,
        UUID endpointHostId) {
        if (records == null || endpointUuid == null || endpointHostId == null) {
            return false;
        }
        for (NeuralLinkStorage.LinkRecord record : records) {
            if (record != null && endpointUuid.equals(record.getEndpointUuid())
                && endpointHostId.equals(record.getEndpointHostId())) {
                return true;
            }
        }
        return false;
    }

    private static Controller prepareController(EntityPlayer player) {
        if (player == null || player.worldObj == null
            || player.worldObj.isRemote
            || !isEnabled()
            || !player.isEntityAlive()
            || player.getUniqueID() == null) {
            return null;
        }
        if (!isControllerReady(player)) {
            NeuralHostManager.refreshPlayerHost(player);
        }
        return resolveController(player);
    }

    private static Controller resolveController(EntityPlayer player) {
        if (!isControllerReady(player)) {
            return null;
        }
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(player.getUniqueID());
        if (host == null) {
            return null;
        }
        ItemStack worn = NeuralSlots.worn(player);
        return worn == null ? null : new Controller(worn, host);
    }

    private static boolean isControllerReady(EntityPlayer player) {
        if (!isEnabled() || player == null
            || player.getUniqueID() == null
            || player.worldObj == null
            || player.worldObj.isRemote
            || !player.isEntityAlive()) {
            return false;
        }
        ItemStack worn = NeuralSlots.worn(player);
        if (worn == null || !(worn.getItem() instanceof ItemNeuralInterface) || worn.stackSize != 1) {
            return false;
        }
        if (!player.getUniqueID()
            .equals(NeuralNbt.getOwner(worn))) {
            return false;
        }
        UUID hostId = NeuralNbt.getHostId(worn);
        int computerId = NeuralNbt.getComputerId(worn);
        if (hostId == null || computerId <= 0 || !NeuralLinkStorage.hasPhysicalModule(worn)) {
            return false;
        }
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(player.getUniqueID());
        if (host == null || !host.isActive()
            || host.getHostUuid() == null
            || !hostId.equals(host.getHostUuid())
            || computerId != host.getComputerId()) {
            return false;
        }
        return NeuralHostManager.isHostWorn(host) && NeuralHostManager.hasModule(host, MODULE_ID);
    }

    private static NeuralLinkStorage.LinkRecord findLink(ItemStack worn, UUID linkId) {
        if (worn == null || linkId == null) {
            return null;
        }
        for (NeuralLinkStorage.LinkRecord record : NeuralLinkStorage.readLinks(worn)) {
            if (record != null && linkId.equals(record.getLinkId())) {
                return record;
            }
        }
        return null;
    }

    private static Entity findEntityByUuid(World world, UUID entityUuid) {
        if (world == null || entityUuid == null || world.loadedEntityList == null) {
            return null;
        }
        for (Object object : world.loadedEntityList) {
            if (object instanceof Entity) {
                Entity entity = (Entity) object;
                if (entity.getUniqueID() != null && entityUuid.equals(entity.getUniqueID())) {
                    return entity;
                }
            }
        }
        return null;
    }

    private static String targetName(Entity target) {
        if (target == null) {
            return "Host";
        }
        String name = null;
        try {
            name = target.getCommandSenderName();
        } catch (RuntimeException ignored) {
            // Fall through to the entity id label.
        }
        if (name == null || name.trim()
            .isEmpty()) {
            try {
                name = target.getClass()
                    .getSimpleName();
            } catch (RuntimeException ignored) {
                // Fall back to a generic label.
            }
        }
        return NeuralLinkStorage.sanitizeLinkName(name);
    }

    private static boolean isAlive(Entity entity) {
        return !(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).isEntityAlive();
    }

    private static void auditDenied(EntityPlayer player, String reason, String detail) {
        UUID owner = player == null ? null : player.getUniqueID();
        NeuralHostManager.auditDenied(owner, reason, detail);
        if (Config.neuralAuditLog) {
            FuzziPeripherals.LOG.info("[neural-link] denied reason={} player={} detail={}", reason, owner, detail);
        }
    }

    private static void sendChat(EntityPlayer player, String message) {
        if (player != null) {
            player.addChatMessage(new ChatComponentText(message));
        }
    }

    private static final class Controller {

        private final ItemStack worn;
        private final PlayerNeuralHost host;

        private Controller(ItemStack worn, PlayerNeuralHost host) {
            this.worn = worn;
            this.host = host;
        }
    }

    private static final class Candidate {

        private final Entity target;
        private final double distanceSq;
        private final String name;

        private Candidate(Entity target, double distanceSq, String name) {
            this.target = target;
            this.distanceSq = distanceSq;
            this.name = name;
        }
    }

    static final class RemoteHost {

        final Entity target;
        final MobNeuralHost mobHost;
        final NeuralComputer computer;
        final PlayerNeuralHost controllerHost;
        final NeuralLinkStorage.LinkRecord link;

        private RemoteHost(Entity target, MobNeuralHost mobHost, NeuralComputer computer,
            PlayerNeuralHost controllerHost, NeuralLinkStorage.LinkRecord link) {
            this.target = target;
            this.mobHost = mobHost;
            this.computer = computer;
            this.controllerHost = controllerHost;
            this.link = link;
        }
    }
}
