package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.NeuralComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

/**
 * Server-thread owner of item-hosted neural host lifecycles. One scan per server tick resolves worn Neural
 * Interfaces, claims their persistent owner/hostId on first wear, validates unique persistent computer IDs and
 * creates/keeps/removes the live NeuralComputer and PlayerNeuralHost.
 */
public final class NeuralHostManager {

    public interface ComputerIdAllocator {

        /** Returns a fresh positive persistent computer id, or <= 0 on failure. */
        int allocate(World world);
    }

    public interface PlayerSource {

        List<? extends EntityPlayer> online();
    }

    public interface MobSource {

        List<? extends Entity> loaded();
    }

    private static final ComputerIdAllocator DEFAULT_ID_ALLOCATOR = new ComputerIdAllocator() {

        @Override
        public int allocate(World world) {
            if (world == null) {
                return -1;
            }
            int id = ComputerCraftAPI.createUniqueNumberedSaveDir(world, "computer");
            if (id <= 0) {
                return -1;
            }
            if (ComputerCraftAPI.createSaveDirMount(world, "computer/" + id, ComputerCraft.computerSpaceLimit)
                == null) {
                return -1;
            }
            return id;
        }
    };

    private static final PlayerSource SERVER_SOURCE = new PlayerSource() {

        @Override
        public List<? extends EntityPlayer> online() {
            List<EntityPlayer> result = new ArrayList<>();
            MinecraftServer server = MinecraftServer.getServer();
            if (server == null || server.getConfigurationManager() == null) {
                return result;
            }
            for (Object object : server.getConfigurationManager().playerEntityList) {
                if (object instanceof EntityPlayerMP) {
                    result.add((EntityPlayerMP) object);
                }
            }
            return result;
        }
    };

    private static final MobSource SERVER_MOB_SOURCE = new MobSource() {

        @Override
        public List<? extends Entity> loaded() {
            List<Entity> result = new ArrayList<>();
            MinecraftServer server = MinecraftServer.getServer();
            if (server == null || server.worldServers == null) {
                return result;
            }
            for (net.minecraft.world.WorldServer world : server.worldServers) {
                if (world == null || world.loadedEntityList == null) {
                    continue;
                }
                for (Object object : world.loadedEntityList) {
                    if (object instanceof Entity && MobNeuralSlot.isEligible((Entity) object)
                        && (MobNeuralSlot.has((Entity) object)
                            || MOB_BY_ENTITY.containsKey(((Entity) object).getUniqueID()))) {
                        result.add((Entity) object);
                    }
                }
            }
            return result;
        }
    };

    private static volatile ComputerIdAllocator idAllocator = DEFAULT_ID_ALLOCATOR;
    private static volatile PlayerSource playerSource = SERVER_SOURCE;
    private static volatile MobSource mobSource = SERVER_MOB_SOURCE;
    private static final Map<UUID, ActiveHost> BY_OWNER = new ConcurrentHashMap<>();
    private static final Map<UUID, ActiveHost> MOB_BY_ENTITY = new ConcurrentHashMap<>();
    private static final Map<String, ActiveHost> BY_HOST_ID = new ConcurrentHashMap<>();
    private static final Map<Integer, ActiveHost> BY_COMPUTER_ID = new ConcurrentHashMap<>();
    private static final Set<String> DENIED_LOGGED = Collections
        .newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private static final Set<UUID> PENDING_MODULE_DIRTY = Collections
        .newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());
    private static boolean initialized;
    private static long ticks;

    private NeuralHostManager() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new ServerListener());
        MinecraftForge.EVENT_BUS.register(new WorldListener());
    }

    /** Clear live hosts and runtime state, preserving test/default source configuration. */
    public static void reset() {
        deactivateAll(true, NeuralModuleInvalidationReason.SERVER_STOP);
        BY_OWNER.clear();
        MOB_BY_ENTITY.clear();
        BY_HOST_ID.clear();
        BY_COMPUTER_ID.clear();
        DENIED_LOGGED.clear();
        PENDING_MODULE_DIRTY.clear();
        NeuralHosts.clear();
        NeuralComputers.reset();
        NeuralMobTerminalService.reset();
        NeuralLinkService.reset();
        MobNeuralHostEvents.resetInteractionDedupe();
        ticks = 0;
    }

    /** Test hook: reset live hosts, registry and injected sources. */
    public static void resetForTest() {
        reset();
        idAllocator = DEFAULT_ID_ALLOCATOR;
        playerSource = SERVER_SOURCE;
        mobSource = SERVER_MOB_SOURCE;
    }

    public static void setComputerIdAllocatorForTest(ComputerIdAllocator allocator) {
        idAllocator = allocator == null ? DEFAULT_ID_ALLOCATOR : allocator;
    }

    public static void setPlayerSourceForTest(PlayerSource source) {
        playerSource = source == null ? SERVER_SOURCE : source;
    }

    public static void setMobSourceForTest(MobSource source) {
        mobSource = source == null ? SERVER_MOB_SOURCE : source;
    }

    public static void tick() {
        if (!isEnabled()) {
            deactivateAll(true, NeuralModuleInvalidationReason.DISABLED);
            NeuralMobTerminalService.validateActiveSessions();
            return;
        }
        scanInternal(onlinePlayers(), loadedMobs());
        NeuralMobTerminalService.validateActiveSessions();
    }

    /** One server-tick scan; exposed for unit/game tests with an explicit online player list. */
    public static void scan(Collection<? extends EntityPlayer> players) {
        scanInternal(players, loadedMobs());
    }

    /** Explicit mob-source scan hook for K3 unit/game tests. */
    public static void scanMobs(Collection<? extends Entity> mobs, Collection<? extends EntityPlayer> players) {
        scanInternal(players, mobs);
    }

    private static void scanInternal(Collection<? extends EntityPlayer> players, Collection<? extends Entity> mobs) {
        if (!isEnabled()) {
            deactivateAll(true, NeuralModuleInvalidationReason.DISABLED);
            return;
        }
        List<EntityPlayer> snapshot = new ArrayList<>();
        Set<UUID> online = new HashSet<>();
        if (players != null) {
            for (EntityPlayer player : players) {
                if (player != null && player.getUniqueID() != null) {
                    snapshot.add(player);
                    online.add(player.getUniqueID());
                }
            }
        }
        List<Entity> mobSnapshot = new ArrayList<>();
        Set<UUID> loadedMobIds = new HashSet<>();
        if (mobs != null) {
            for (Entity entity : mobs) {
                if (entity != null && entity.getUniqueID() != null && !loadedMobIds.add(entity.getUniqueID())) {
                    continue;
                }
                if (entity != null) {
                    mobSnapshot.add(entity);
                }
            }
        }
        for (EntityPlayer player : snapshot) {
            try {
                processPlayer(player, snapshot);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural host scan failed for a player", e);
            }
        }
        for (Entity entity : mobSnapshot) {
            try {
                processMobHost(entity, snapshot, mobSnapshot);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural host scan failed for a mob entity", e);
            }
        }
        for (ActiveHost active : new ArrayList<>(BY_OWNER.values())) {
            if (!online.contains(active.ownerUuid)) {
                deactivate(active, true, NeuralModuleInvalidationReason.LOGOUT);
            }
        }
        for (ActiveHost active : new ArrayList<>(MOB_BY_ENTITY.values())) {
            if (!online.contains(active.ownerUuid)) {
                deactivate(active, true, NeuralModuleInvalidationReason.LOGOUT);
                continue;
            }
            if (!loadedMobIds.contains(active.entityUuid)) {
                deactivate(active, true, NeuralModuleInvalidationReason.WORLD_UNLOAD);
                continue;
            }
            if (active.host instanceof MobNeuralHost) {
                Entity entity = ((MobNeuralHost) active.host).getEntity();
                if (entity == null || entity.worldObj == null) {
                    deactivate(active, true, NeuralModuleInvalidationReason.WORLD_UNLOAD);
                } else if (entity.isDead || !isEntityAlive(entity)) {
                    deactivate(active, true, NeuralModuleInvalidationReason.DEATH);
                } else if (!MobNeuralSlot.has(entity)) {
                    deactivate(active, true, NeuralModuleInvalidationReason.REMOVED);
                }
            }
        }
        ticks++;
    }

    private static List<? extends Entity> loadedMobs() {
        MobSource source = mobSource;
        List<? extends Entity> mobs = source == null ? null : source.loaded();
        return mobs == null ? Collections.<Entity>emptyList() : mobs;
    }

    private static boolean isEntityAlive(Entity entity) {
        return !(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).isEntityAlive();
    }

    public static void onWorldUnload(World world) {
        if (world == null) {
            return;
        }
        for (ActiveHost active : allActiveHosts()) {
            if (active.world == world || active.computer != null && active.computer.getWorld() == world) {
                deactivate(active, true, NeuralModuleInvalidationReason.WORLD_UNLOAD);
            }
        }
    }

    public static boolean isEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled;
    }

    public static boolean isAuthorizedOwner(NeuralComputer computer, EntityPlayer sender) {
        if (computer == null || sender == null || !computer.isOwner(sender)) {
            return false;
        }
        ActiveHost active = BY_COMPUTER_ID.get(computer.getID());
        if (active == null || active.computer != computer || !active.ownerUuid.equals(sender.getUniqueID())) {
            return false;
        }
        if (!(active.host instanceof PlayerNeuralHost)) {
            return false;
        }
        ItemStack worn = NeuralSlots.worn(sender);
        return worn != null && active.hostId.equals(NeuralNbt.getHostId(worn))
            && active.computerId == NeuralNbt.getComputerId(worn);
    }

    /** Whether the sender is the owner of an active mob host and has an authorized connector session. */
    public static boolean isAuthorizedMobOwner(NeuralComputer computer, EntityPlayer sender) {
        if (computer == null || sender == null || !computer.isOwner(sender)) {
            return false;
        }
        ActiveHost active = BY_COMPUTER_ID.get(computer.getID());
        if (active == null || active.computer != computer || !(active.host instanceof MobNeuralHost)) {
            return false;
        }
        if (!active.ownerUuid.equals(sender.getUniqueID()) || !active.hostActive()) {
            return false;
        }
        MobNeuralHost mob = (MobNeuralHost) active.host;
        Entity entity = mob.getEntity();
        if (entity == null || entity.isDead
            || !isEntityAlive(entity)
            || !MobNeuralSlot.has(entity)
            || !MobNeuralSlot.isOwnerCompatible(entity, sender)) {
            return false;
        }
        return mob.getLiveStack() != null && active.hostId.equals(NeuralNbt.getHostId(mob.getLiveStack()))
            && active.computerId == NeuralNbt.getComputerId(mob.getLiveStack());
    }

    public static boolean isAuthorizedPacketSender(NeuralComputer computer, EntityPlayer sender) {
        if (isAuthorizedOwner(computer, sender)) {
            return true;
        }
        return sender instanceof EntityPlayerMP && isAuthorizedMobOwner(computer, sender)
            && NeuralMobTerminalService.isAuthorizedPacketSender(sender, computer);
    }

    public static EntityPlayerMP activeOwnerFor(NeuralComputer computer) {
        if (computer == null) {
            return null;
        }
        ActiveHost active = BY_COMPUTER_ID.get(computer.getID());
        if (active == null || active.computer != computer) {
            return null;
        }
        EntityPlayerMP owner = onlineOwner(active.ownerUuid);
        if (owner == null) {
            return null;
        }
        if (active.host instanceof MobNeuralHost) {
            return isAuthorizedMobOwner(computer, owner) && NeuralMobTerminalService.isViewing(owner, computer) ? owner
                : null;
        }
        return isAuthorizedOwner(computer, owner) ? owner : null;
    }

    public static EntityPlayerMP onlineOwner(UUID ownerUuid) {
        EntityPlayer player = findOnlinePlayer(ownerUuid);
        return player instanceof EntityPlayerMP ? (EntityPlayerMP) player : null;
    }

    static boolean isMobHostActive(MobNeuralHost host) {
        if (host == null || !host.isActive()) {
            return false;
        }
        ActiveHost active = activeForHost(host);
        if (active == null || active.host != host) {
            return false;
        }
        MobNeuralHost mob = (MobNeuralHost) active.host;
        Entity entity = mob.getEntity();
        return entity != null && !entity.isDead
            && isEntityAlive(entity)
            && entity.worldObj == active.world
            && active.hostId.equals(NeuralNbt.getHostId(mob.getLiveStack()))
            && active.computerId == NeuralNbt.getComputerId(mob.getLiveStack());
    }

    static boolean isHostWorn(PlayerNeuralHost host) {
        if (host == null || !host.isActive()) {
            return false;
        }
        ActiveHost active = BY_OWNER.get(host.getOwnerUuid());
        if (active == null || active.host != host) {
            return false;
        }
        EntityPlayer player = findOnlinePlayer(host.getOwnerUuid());
        if (player == null || player.isDead) {
            return false;
        }
        ItemStack worn = NeuralSlots.worn(player);
        return worn != null && host.getHostUuid()
            .equals(NeuralNbt.getHostId(worn)) && host.getComputerId() == NeuralNbt.getComputerId(worn);
    }

    static void persistMobLabel(MobNeuralHost host, String label) {
        if (host == null) {
            return;
        }
        ActiveHost active = activeForHost(host);
        if (active == null || active.host != host) {
            return;
        }
        ItemStack stack = host.getLiveStack();
        if (stack != null && !Objects.equals(NeuralNbt.getLabel(stack), label)) {
            NeuralNbt.setLabel(stack, label);
            host.persistStack();
        }
    }

    static void persistLabel(PlayerNeuralHost host, String label) {
        if (host == null) {
            return;
        }
        EntityPlayer player = findOnlinePlayer(host.getOwnerUuid());
        if (player == null) {
            return;
        }
        ItemStack worn = NeuralSlots.worn(player);
        if (!matchesHost(worn, host.getHostUuid(), host.getComputerId())) {
            return;
        }
        if (!Objects.equals(NeuralNbt.getLabel(worn), label)) {
            NeuralNbt.setLabel(worn, label);
            markDirty(player);
        }
    }

    public static void auditDenied(UUID ownerUuid, String reason, String detail) {
        if (!Config.neuralAuditLog) {
            return;
        }
        String key = String.valueOf(ownerUuid) + '|' + reason + '|' + detail;
        if (DENIED_LOGGED.add(key)) {
            FuzziPeripherals.LOG.info(
                "[neural] denied owner={} reason={} detail={}",
                ownerUuid == null ? "null" : ownerUuid.toString(),
                reason,
                detail);
        }
    }

    public static boolean hasActiveHost(UUID ownerUuid) {
        return ownerUuid != null && BY_OWNER.containsKey(ownerUuid);
    }

    public static boolean hasActiveMobHost(UUID entityUuid) {
        return entityUuid != null && MOB_BY_ENTITY.containsKey(entityUuid);
    }

    public static MobNeuralHost getActiveMobHost(Entity entity) {
        if (entity == null || entity.getUniqueID() == null) {
            return null;
        }
        ActiveHost active = MOB_BY_ENTITY.get(entity.getUniqueID());
        return active != null && active.host instanceof MobNeuralHost ? (MobNeuralHost) active.host : null;
    }

    public static MobNeuralHost getActiveMobHost(UUID entityUuid) {
        ActiveHost active = entityUuid == null ? null : MOB_BY_ENTITY.get(entityUuid);
        return active != null && active.host instanceof MobNeuralHost ? (MobNeuralHost) active.host : null;
    }

    public static NeuralComputer getActiveMobComputer(Entity entity) {
        if (entity == null || entity.getUniqueID() == null) {
            return null;
        }
        ActiveHost active = MOB_BY_ENTITY.get(entity.getUniqueID());
        return active == null ? null : active.computer;
    }

    public static NeuralComputer ensureActiveMobComputer(Entity entity) {
        if (entity == null || !isEnabled()) {
            return null;
        }
        processMobHost(entity, new ArrayList<>(onlinePlayers()), new ArrayList<>(loadedMobs()));
        return getActiveMobComputer(entity);
    }

    public static NeuralComputer getActiveHostComputer(int computerId) {
        ActiveHost active = BY_COMPUTER_ID.get(computerId);
        return active == null ? null : active.computer;
    }

    public static NeuralHost getActiveNeuralHost(int computerId) {
        ActiveHost active = BY_COMPUTER_ID.get(computerId);
        return active == null ? null : active.host;
    }

    public static NeuralComputer ensureActiveComputer(EntityPlayer player) {
        if (player == null || player.getUniqueID() == null || !isEnabled()) {
            return null;
        }
        NeuralComputer computer = getActiveComputer(player.getUniqueID());
        if (computer == null) {
            scan(onlinePlayers());
            computer = getActiveComputer(player.getUniqueID());
        }
        return computer;
    }

    public static PlayerNeuralHost getActiveHost(UUID ownerUuid) {
        ActiveHost active = ownerUuid == null ? null : BY_OWNER.get(ownerUuid);
        return active == null || !(active.host instanceof PlayerNeuralHost) ? null : (PlayerNeuralHost) active.host;
    }

    public static NeuralComputer getActiveComputer(UUID ownerUuid) {
        ActiveHost active = ownerUuid == null ? null : BY_OWNER.get(ownerUuid);
        return active == null ? null : active.computer;
    }

    public static int getActiveHostCount() {
        return BY_OWNER.size() + MOB_BY_ENTITY.size();
    }

    public static int getActiveComputerId(UUID ownerUuid) {
        ActiveHost active = ownerUuid == null ? null : BY_OWNER.get(ownerUuid);
        return active == null ? -1 : active.computerId;
    }

    /**
     * Resolve the online owner only while the neural computer is active, alive, in the matching world/dimension and
     * still wearing the matching neural interface stack. Glasses hosts use this to refuse to serve from glasses
     * alone or for a non-owner/copied glasses item.
     */
    public static EntityPlayerMP activeWornOwnerForComputer(int computerId) {
        if (computerId <= 0) {
            return null;
        }
        ActiveHost active = BY_COMPUTER_ID.get(computerId);
        if (active == null || active.computer == null || !active.hostActive() || !isRegistryEntryValid(active)) {
            return null;
        }
        if (!(active.host instanceof PlayerNeuralHost)) {
            return null;
        }
        EntityPlayerMP owner = activeOwnerFor(active.computer);
        if (owner == null || owner.isDead
            || owner.worldObj == null
            || active.world != owner.worldObj
            || active.dimension != dimensionOf(owner)) {
            return null;
        }
        return owner;
    }

    /**
     * Whether the given neural stack has another matching stack (same hostId or computerId) in any online player's
     * worn/inventory/Baubles slots. Used by glasses binding to refuse copies without allocating anything.
     */
    public static boolean isIdentityDuplicated(EntityPlayer actor, ItemStack target) {
        if (target == null || !(target.getItem() instanceof ItemNeuralInterface)) {
            return false;
        }
        UUID hostId = NeuralNbt.getHostId(target);
        int computerId = NeuralNbt.getComputerId(target);
        if (hostId == null && computerId <= 0) {
            return false;
        }
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<ItemStack, Boolean>());
        seen.add(target);
        List<EntityPlayer> players = new ArrayList<>(onlinePlayers());
        if (actor != null && !players.contains(actor)) {
            players.add(actor);
        }
        for (EntityPlayer player : players) {
            if (player == null) {
                continue;
            }
            countIdentity(NeuralSlots.worn(player), hostId, computerId, seen);
            countArray(player.inventory == null ? null : player.inventory.mainInventory, hostId, computerId, seen);
            countArray(player.inventory == null ? null : player.inventory.armorInventory, hostId, computerId, seen);
            IInventory baubles = BaublesNeuralCompat.getInventoryForScan(player);
            if (baubles != null) {
                for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
                    countIdentity(baubles.getStackInSlot(slot), hostId, computerId, seen);
                }
            }
        }
        return seen.size() > 1;
    }

    /** Whether an active host with this computer id conflicts with the actor's target stack identity. */
    public static boolean hasConflictingActiveHost(EntityPlayer actor, UUID hostId, int computerId) {
        if (computerId <= 0) {
            return false;
        }
        ActiveHost active = BY_COMPUTER_ID.get(computerId);
        if (active == null) {
            return false;
        }
        if (hostId == null || !hostId.equals(active.hostId)) {
            return true;
        }
        return actor == null || actor.getUniqueID() == null || !active.ownerUuid.equals(actor.getUniqueID());
    }

    /** Claims an unowned neural interface for the acting player; returns false for a foreign owner. */
    public static boolean ensureOwnedBy(EntityPlayer player, ItemStack stack) {
        if (player == null || player.getUniqueID() == null
            || stack == null
            || !(stack.getItem() instanceof ItemNeuralInterface)
            || stack.stackSize != 1) {
            return false;
        }
        UUID playerId = player.getUniqueID();
        UUID owner = NeuralNbt.getOwner(stack);
        String name = playerName(player);
        if (owner == null) {
            NeuralNbt.setOwner(stack, playerId);
            if (name != null) {
                NeuralNbt.setOwnerName(stack, name);
            }
            audit("claim", playerId, playerId.toString());
            return true;
        }
        if (!owner.equals(playerId)) {
            return false;
        }
        if (name != null) {
            String normalized = NeuralNbt.normalizeLabel(name);
            if (normalized != null && !Objects.equals(NeuralNbt.getOwnerName(stack), normalized)) {
                NeuralNbt.setOwnerName(stack, normalized);
            }
        }
        return true;
    }

    /** Removes and returns the exact mob-hosted interface stack, clearing runtime ids and invalidating the host. */
    public static ItemStack detachMobHost(Entity entity) {
        if (entity == null || entity.getUniqueID() == null) {
            return null;
        }
        ActiveHost active = MOB_BY_ENTITY.get(entity.getUniqueID());
        ItemStack stack = active != null && active.host instanceof MobNeuralHost
            ? ((MobNeuralHost) active.host).getLiveStack()
            : MobNeuralSlot.get(entity);
        MobNeuralSlot.clear(entity);
        if (active != null) {
            deactivate(active, false, NeuralModuleInvalidationReason.REMOVED);
        }
        if (stack == null) {
            return null;
        }
        ItemStack result = stack.copy();
        result.stackSize = 1;
        NeuralNbt.clearRuntimeIds(result);
        return result;
    }

    /** Reconciles one mob entity immediately (used after attach/remove/open interactions). */
    public static void refreshMobHost(Entity entity) {
        if (entity != null && isEnabled()) {
            processMobHost(entity, new ArrayList<>(onlinePlayers()), new ArrayList<>(loadedMobs()));
        }
    }

    /** Reconciles one player host immediately (used after worn-module/link data edits). */
    public static void refreshPlayerHost(EntityPlayer player) {
        if (player != null && isEnabled() && player.worldObj != null && !player.worldObj.isRemote) {
            List<EntityPlayer> players = new ArrayList<>(onlinePlayers());
            boolean present = false;
            for (EntityPlayer online : players) {
                if (online == player) {
                    present = true;
                    break;
                }
            }
            if (!present) {
                players.add(player);
            }
            processPlayer(player, players);
        }
    }

    /**
     * Replaces one active module's bounded data through its live context so dirty sync, mob stack persistence and
     * invalidation remain centralized.
     */
    static boolean setActiveModuleData(NeuralHost host, String moduleId, NBTTagCompound data) {
        if (host == null || !NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        ActiveHost active = activeForHost(host);
        if (active == null) {
            return false;
        }
        ActiveModule module = active.modules.get(moduleId);
        if (module == null || module.context == null || !module.context.isActive()) {
            return false;
        }
        return module.context.setData(data);
    }

    private static List<ActiveHost> allActiveHosts() {
        Set<ActiveHost> seen = Collections.newSetFromMap(new IdentityHashMap<ActiveHost, Boolean>());
        List<ActiveHost> result = new ArrayList<>();
        for (ActiveHost active : BY_OWNER.values()) {
            if (active != null && seen.add(active)) {
                result.add(active);
            }
        }
        for (ActiveHost active : MOB_BY_ENTITY.values()) {
            if (active != null && seen.add(active)) {
                result.add(active);
            }
        }
        return result;
    }

    /** Structured audit hook for glasses link changes. */
    public static void auditLink(String event, UUID ownerUuid, String detail) {
        if (!Config.neuralAuditLog) {
            return;
        }
        FuzziPeripherals.LOG
            .info("[neural] {} owner={} detail={}", event, ownerUuid == null ? "null" : ownerUuid.toString(), detail);
    }

    static List<String> listModules(NeuralHost host) {
        ActiveHost active = activeForHost(host);
        if (active == null) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (String moduleId : new ArrayList<>(active.moduleOrder)) {
            ActiveModule module = active.modules.get(moduleId);
            if (isModuleEligible(moduleId, module)) {
                result.add(moduleId);
            }
        }
        return result;
    }

    static boolean hasModule(NeuralHost host, String moduleId) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        ActiveHost active = activeForHost(host);
        if (active == null) {
            return false;
        }
        return isModuleEligible(moduleId, active.modules.get(moduleId));
    }

    static ILuaObject getModule(NeuralHost host, String moduleId, IComputerAccess computer) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return null;
        }
        ActiveHost active = activeForHost(host);
        if (active == null) {
            return null;
        }
        ActiveModule module = active.modules.get(moduleId);
        if (!isModuleEligible(moduleId, module)) {
            return null;
        }
        NeuralModuleHandle handle = module.handle;
        if (handle == null || !handle.isActive()) {
            return null;
        }
        handle.attachComputer(computer);
        return handle;
    }

    private static ActiveHost activeForHost(NeuralHost host) {
        if (host == null || host.getComputerId() <= 0) {
            return null;
        }
        if (host instanceof PlayerNeuralHost && !((PlayerNeuralHost) host).isActive()) {
            return null;
        }
        if (host instanceof MobNeuralHost && !((MobNeuralHost) host).isActive()) {
            return null;
        }
        ActiveHost active = BY_COMPUTER_ID.get(host.getComputerId());
        if (active == null || active.host != host) {
            return null;
        }
        return active;
    }

    private static boolean isModuleEligible(String moduleId, ActiveModule module) {
        if (module == null || module.context == null || !module.context.isActive()) {
            return false;
        }
        if (module.handle == null || !module.handle.isActive()) {
            return false;
        }
        NeuralModuleDefinition definition = NeuralModuleRegistry.get(moduleId);
        if (definition == null || !NeuralModuleRegistry.isAllowed(moduleId)) {
            return false;
        }
        try {
            return definition.isSupported(module.context);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void reconcileModules(ActiveHost active, ItemStack worn) {
        if (active == null || active.host == null || !active.hostActive()) {
            return;
        }
        if (worn == null) {
            invalidateAllModules(active, NeuralModuleInvalidationReason.UNWORN);
            return;
        }
        List<NeuralModuleEntry> entries = NeuralModuleStorage.readEntries(worn);
        LinkedHashMap<String, NeuralModuleEntry> desired = new LinkedHashMap<>();
        for (NeuralModuleEntry entry : entries) {
            if (entry != null && !desired.containsKey(entry.getId())) {
                desired.put(entry.getId(), entry);
            }
        }
        // Built-in config-gated modules are active without a stored slot and never rewrite item NBT. Stored slots
        // keep their deterministic order; built-in definitions absent from NBT follow in registration order.
        for (String registeredId : NeuralModuleRegistry.registeredIds()) {
            if (desired.containsKey(registeredId)) {
                continue;
            }
            NeuralModuleDefinition definition = NeuralModuleRegistry.get(registeredId);
            if (definition != null && definition.isBuiltIn()) {
                desired.put(registeredId, null);
            }
        }
        Set<String> kept = new HashSet<>();
        Set<String> unsupported = new HashSet<>();
        for (ActiveModule module : new ArrayList<>(active.modules.values())) {
            String moduleId = module.id;
            if (!desired.containsKey(moduleId)) {
                invalidateActiveModule(active, module, NeuralModuleInvalidationReason.REMOVED);
                continue;
            }
            NeuralModuleDefinition definition = NeuralModuleRegistry.get(moduleId);
            if (definition == null || !NeuralModuleRegistry.isAllowed(moduleId)) {
                invalidateActiveModule(active, module, NeuralModuleInvalidationReason.DISABLED);
                continue;
            }
            if (module.context == null || !module.context.isActive()) {
                invalidateActiveModule(active, module, NeuralModuleInvalidationReason.ERROR);
                continue;
            }
            module.context.updateItemStack(worn);
            if (!safeIsSupported(definition, module.context)) {
                invalidateActiveModule(active, module, NeuralModuleInvalidationReason.UNSUPPORTED);
                unsupported.add(moduleId);
                continue;
            }
            kept.add(moduleId);
        }
        List<String> order = new ArrayList<>();
        for (String moduleId : desired.keySet()) {
            if (kept.contains(moduleId)) {
                order.add(moduleId);
                continue;
            }
            if (unsupported.contains(moduleId) || active.modules.containsKey(moduleId)) {
                continue;
            }
            NeuralModuleDefinition definition = NeuralModuleRegistry.get(moduleId);
            if (definition == null || !NeuralModuleRegistry.isAllowed(moduleId)) {
                continue;
            }
            ActiveModule activated = activateModule(active, definition, moduleId, worn);
            if (activated != null) {
                active.modules.put(moduleId, activated);
                order.add(moduleId);
            }
        }
        active.moduleOrder.clear();
        active.moduleOrder.addAll(order);
    }

    private static void tickModules(ActiveHost active) {
        if (active == null || active.modules.isEmpty()) {
            return;
        }
        for (ActiveModule module : new ArrayList<>(active.modules.values())) {
            if (module == null || module.target == null || module.context == null || !module.context.isActive()) {
                continue;
            }
            if (!(module.target instanceof NeuralModuleTicker)) {
                continue;
            }
            try {
                ((NeuralModuleTicker) module.target).onServerTick(module.context);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural module server tick failed for {}", module.id, e);
            }
        }
    }

    private static boolean safeIsSupported(NeuralModuleDefinition definition, ActiveNeuralModuleContext context) {
        try {
            return definition.isSupported(context);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.error("Neural module support check failed for {}", definition.getId(), e);
            return false;
        }
    }

    private static ActiveModule activateModule(ActiveHost active, NeuralModuleDefinition definition, String moduleId,
        ItemStack worn) {
        ActiveNeuralModuleContext context = new ActiveNeuralModuleContext(
            active.host,
            active.world,
            active.computer,
            worn,
            moduleId,
            new ActiveNeuralModuleContext.DataChangeListener() {

                @Override
                public void onModuleDataChanged() {
                    markHostDataDirty(active);
                }
            });
        Object target = null;
        NeuralModuleHandle handle = null;
        try {
            if (!safeIsSupported(definition, context)) {
                context.invalidate();
                return null;
            }
            target = definition.createTarget(context);
            if (target == null) {
                FuzziPeripherals.LOG.error("Neural module {} returned a null target", moduleId);
                cleanupFailedActivation(null, context, null);
                return null;
            }
            IPeripheral peripheral = AdapterRegistry.peripheralFor(target, 2);
            if (peripheral == null) {
                FuzziPeripherals.LOG.error(
                    "Neural module {} target {} has no registered adapter",
                    moduleId,
                    target.getClass()
                        .getName());
                cleanupFailedActivation(target, context, null);
                return null;
            }
            handle = new NeuralModuleHandle(moduleId, peripheral);
            if (target instanceof NeuralModuleLifecycle) {
                ((NeuralModuleLifecycle) target).onActivate(context);
            }
            return new ActiveModule(moduleId, context, target, handle);
        } catch (RuntimeException e) {
            FuzziPeripherals.LOG.error("Neural module activation failed for {}", moduleId, e);
            cleanupFailedActivation(target, context, handle);
            return null;
        }
    }

    private static void cleanupFailedActivation(Object target, ActiveNeuralModuleContext context,
        NeuralModuleHandle handle) {
        if (handle != null) {
            handle.invalidate(NeuralModuleInvalidationReason.ERROR);
        }
        if (target instanceof NeuralModuleLifecycle && context != null) {
            try {
                ((NeuralModuleLifecycle) target).onInvalidate(context, NeuralModuleInvalidationReason.ERROR);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural module cleanup failed for {}", context.getModuleId(), e);
            }
        }
        if (context != null) {
            context.invalidate();
        }
    }

    private static void invalidateActiveModule(ActiveHost active, ActiveModule module,
        NeuralModuleInvalidationReason reason) {
        if (module == null) {
            return;
        }
        active.modules.remove(module.id, module);
        active.moduleOrder.remove(module.id);
        invalidateModule(module, reason);
        closeRemoteSessionsForInvalidatedModule(active, module.id);
    }

    private static void invalidateAllModules(ActiveHost active, NeuralModuleInvalidationReason reason) {
        if (active == null) {
            return;
        }
        List<ActiveModule> modules = new ArrayList<>();
        for (String moduleId : new ArrayList<>(active.moduleOrder)) {
            ActiveModule module = active.modules.get(moduleId);
            if (module != null && !modules.contains(module)) {
                modules.add(module);
            }
        }
        for (ActiveModule module : new ArrayList<>(active.modules.values())) {
            if (!modules.contains(module)) {
                modules.add(module);
            }
        }
        active.modules.clear();
        active.moduleOrder.clear();
        for (ActiveModule module : modules) {
            invalidateModule(module, reason);
            closeRemoteSessionsForInvalidatedModule(active, module.id);
        }
    }

    /** Remote terminal sessions require an active Link Module on both ends; close them with the module. */
    private static void closeRemoteSessionsForInvalidatedModule(ActiveHost active, String moduleId) {
        if (active == null || !NeuralLinkModuleDefinition.ID.equals(moduleId)) {
            return;
        }
        if (active.host instanceof PlayerNeuralHost) {
            NeuralMobTerminalService.closeRemoteSessionsForController(active.ownerUuid);
        } else if (active.host instanceof MobNeuralHost) {
            NeuralMobTerminalService.closeRemoteSessionsForComputer(active.computerId);
        }
    }

    private static void invalidateModule(ActiveModule module, NeuralModuleInvalidationReason reason) {
        if (module == null) {
            return;
        }
        NeuralModuleHandle handle = module.handle;
        if (handle != null) {
            handle.invalidate(reason);
        }
        Object target = module.target;
        ActiveNeuralModuleContext context = module.context;
        if (target instanceof NeuralModuleLifecycle && context != null) {
            try {
                ((NeuralModuleLifecycle) target).onInvalidate(context, reason);
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Neural module invalidation failed for {}", module.id, e);
            }
        }
        if (context != null) {
            context.invalidate();
        }
        module.clearReferences();
    }

    private static void markHostDataDirty(ActiveHost active) {
        if (active == null || active.host == null) {
            return;
        }
        if (active.host instanceof MobNeuralHost) {
            ((MobNeuralHost) active.host).persistStack();
            return;
        }
        markModuleDataDirty(active.ownerUuid);
    }

    private static void markModuleDataDirty(UUID ownerUuid) {
        if (ownerUuid == null) {
            return;
        }
        EntityPlayer player = findOnlinePlayer(ownerUuid);
        if (player != null) {
            markDirty(player);
            return;
        }
        PENDING_MODULE_DIRTY.add(ownerUuid);
    }

    private static void processMobHost(Entity entity, Collection<? extends EntityPlayer> players,
        Collection<? extends Entity> mobs) {
        if (!MobNeuralSlot.isEligible(entity) || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        UUID entityUuid = entity.getUniqueID();
        if (entityUuid == null) {
            return;
        }
        ActiveHost active = MOB_BY_ENTITY.get(entityUuid);
        if (entity.isDead || !isEntityAlive(entity)) {
            if (active != null) {
                deactivate(active, true, NeuralModuleInvalidationReason.DEATH);
            }
            return;
        }
        if (active != null && !MobNeuralSlot.has(entity)) {
            deactivate(active, true, NeuralModuleInvalidationReason.REMOVED);
            active = null;
        }
        ItemStack attached = active != null && active.host instanceof MobNeuralHost
            ? ((MobNeuralHost) active.host).getLiveStack()
            : MobNeuralSlot.get(entity);
        if (attached == null || !(attached.getItem() instanceof ItemNeuralInterface) || attached.stackSize != 1) {
            if (active != null) {
                deactivate(active, true, NeuralModuleInvalidationReason.REMOVED);
            }
            return;
        }
        UUID owner = NeuralNbt.getOwner(attached);
        if (owner == null) {
            return;
        }
        if (!MobNeuralSlot.isOwnerCompatible(entity, owner)) {
            if (active != null) {
                deactivate(active, true, NeuralModuleInvalidationReason.OWNER_CHANGE);
            }
            auditDenied(owner, "entity-owner-mismatch", entityUuid.toString());
            return;
        }
        boolean dirty = false;
        UUID hostId = NeuralNbt.getHostId(attached);
        if (hostId == null) {
            hostId = UUID.randomUUID();
            NeuralNbt.setHostId(attached, hostId);
            dirty = true;
        }
        int computerId = NeuralNbt.getComputerId(attached);
        EntityPlayer ownerPlayer = findOnlinePlayer(owner);
        String ownerName = ownerPlayer == null ? NeuralNbt.getOwnerName(attached) : playerName(ownerPlayer);
        if (ownerName != null) {
            String normalized = NeuralNbt.normalizeLabel(ownerName);
            if (normalized != null && !Objects.equals(NeuralNbt.getOwnerName(attached), normalized)) {
                NeuralNbt.setOwnerName(attached, normalized);
                dirty = true;
            }
        }
        if (countAllMatchingStacks(players, mobs, hostId, computerId, entity) > 1) {
            deactivateByIdentity(hostId, computerId, NeuralModuleInvalidationReason.DUPLICATE);
            auditDenied(owner, "duplicate-stack", hostId.toString());
            if (dirty && active == null) {
                MobNeuralSlot.save(entity, attached);
            }
            return;
        }
        ActiveHost byHost = BY_HOST_ID.get(hostId.toString());
        ActiveHost byCid = computerId > 0 ? BY_COMPUTER_ID.get(computerId) : null;
        if (byHost != null && byHost != active) {
            deactivate(byHost, true, NeuralModuleInvalidationReason.DUPLICATE);
        }
        if (byCid != null && byCid != active) {
            deactivate(byCid, true, NeuralModuleInvalidationReason.DUPLICATE);
        }
        active = MOB_BY_ENTITY.get(entityUuid);
        if (active != null) {
            if (!(active.host instanceof MobNeuralHost) || !active.hostId.equals(hostId)
                || active.computerId != computerId) {
                deactivate(active, true, NeuralModuleInvalidationReason.REPLACED);
                active = null;
            } else if (active.world != entity.worldObj || active.dimension != dimensionOf(entity)) {
                deactivate(active, true, NeuralModuleInvalidationReason.DIMENSION_CHANGE);
                active = null;
            } else if (!isRegistryEntryValid(active)) {
                deactivate(active, false, NeuralModuleInvalidationReason.SERVER_STOP);
                active = null;
            } else {
                MobNeuralHost mobHost = (MobNeuralHost) active.host;
                if (dirty) {
                    mobHost.persistStack();
                }
                active.computer.keepAlive();
                syncMobLabel(active, mobHost, attached);
                reconcileModules(active, attached);
                tickModules(active);
                return;
            }
        }
        if (computerId <= 0) {
            int allocated = allocateFreshComputerId(entity.worldObj);
            if (allocated <= 0) {
                auditDenied(owner, "allocation-failed", hostId.toString());
                return;
            }
            computerId = allocated;
            NeuralNbt.setComputerId(attached, computerId);
            dirty = true;
        }
        NeuralComputer reusable = findReusableComputer(attached, hostId, owner, computerId);
        if (BY_COMPUTER_ID.containsKey(computerId) || hasForeignComputer(computerId, reusable)) {
            auditDenied(owner, "computer-id-collision", String.valueOf(computerId));
            return;
        }
        if (dirty) {
            MobNeuralSlot.save(entity, attached);
        }
        int dimension = dimensionOf(entity);
        if (reusable != null) {
            NeuralComputers.expect(computerId);
            MobNeuralHost host = new MobNeuralHost(owner, ownerName, hostId, computerId, entity, attached);
            host.attachComputer(reusable);
            NeuralHosts.register(computerId, host);
            ActiveHost adopted = new ActiveHost(
                owner,
                host,
                reusable,
                hostId,
                computerId,
                reusable.getInstanceID(),
                dimension,
                entity.worldObj,
                entityUuid);
            registerActive(adopted);
            reusable.keepAlive();
            syncMobLabel(adopted, host, attached);
            reconcileModules(adopted, attached);
            tickModules(adopted);
            audit("reuse", owner, String.valueOf(computerId));
            return;
        }
        ServerComputerRegistry registry = ComputerCraft.serverComputerRegistry;
        if (registry == null) {
            auditDenied(owner, "registry-unavailable", String.valueOf(computerId));
            return;
        }
        int instanceId = registry.getUnusedInstanceID();
        int sessionId = registry.getSessionID();
        String label = NeuralNbt.getLabel(attached);
        NeuralNbt.setInstanceId(attached, instanceId);
        NeuralNbt.setSessionId(attached, sessionId);
        MobNeuralSlot.save(entity, attached);
        MobNeuralHost host = new MobNeuralHost(owner, ownerName, hostId, computerId, entity, attached);
        NeuralComputers.expect(computerId);
        NeuralHosts.register(computerId, host);
        NeuralComputer computer = null;
        try {
            computer = new NeuralComputer(entity.worldObj, computerId, label, instanceId, hostId, owner);
            host.attachComputer(computer);
            ActiveHost activated = new ActiveHost(
                owner,
                host,
                computer,
                hostId,
                computerId,
                instanceId,
                dimension,
                entity.worldObj,
                entityUuid);
            registerActive(activated);
            registry.add(instanceId, computer);
            computer.turnOn();
            syncMobLabel(activated, host, attached);
            reconcileModules(activated, attached);
            tickModules(activated);
            audit("activate", owner, String.valueOf(computerId));
        } catch (RuntimeException e) {
            NeuralHosts.unregister(computerId, host);
            NeuralComputers.clear(computerId);
            ActiveHost partial = BY_COMPUTER_ID.get(computerId);
            if (partial != null) {
                invalidateAllModules(partial, NeuralModuleInvalidationReason.ERROR);
                unregisterActive(partial);
            }
            host.markInactive();
            if (computer != null && registry.get(instanceId) == computer) {
                try {
                    registry.remove(instanceId);
                } catch (RuntimeException ignored) {
                    // Cleanup continues below.
                }
            }
            NeuralNbt.clearRuntimeIds(attached);
            MobNeuralSlot.save(entity, attached);
            FuzziPeripherals.LOG.error("Neural mob host activation failed for computer id {}", computerId, e);
        }
    }

    private static void syncMobLabel(ActiveHost active, MobNeuralHost host, ItemStack stack) {
        String normalized = NeuralNbt.normalizeLabel(active.computer.getLabel());
        if (!Objects.equals(NeuralNbt.getLabel(stack), normalized)) {
            NeuralNbt.setLabel(stack, normalized);
            host.persistStack();
        }
    }

    private static int countAllMatchingStacks(Collection<? extends EntityPlayer> players,
        Collection<? extends Entity> mobs, UUID hostId, int computerId, Entity excludeEntity) {
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<ItemStack, Boolean>());
        if (players != null) {
            for (EntityPlayer player : players) {
                if (player == null) {
                    continue;
                }
                countIdentity(NeuralSlots.worn(player), hostId, computerId, seen);
                countArray(player.inventory == null ? null : player.inventory.mainInventory, hostId, computerId, seen);
                countArray(player.inventory == null ? null : player.inventory.armorInventory, hostId, computerId, seen);
                IInventory baubles = BaublesNeuralCompat.getInventoryForScan(player);
                if (baubles != null) {
                    for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
                        countIdentity(baubles.getStackInSlot(slot), hostId, computerId, seen);
                    }
                }
            }
        }
        if (mobs != null) {
            for (Entity entity : mobs) {
                if (entity == null || entity == excludeEntity) {
                    continue;
                }
                countIdentity(MobNeuralSlot.get(entity), hostId, computerId, seen);
            }
        }
        return seen.size();
    }

    private static int dimensionOf(Entity entity) {
        if (entity == null || entity.worldObj == null || entity.worldObj.provider == null) {
            return Integer.MIN_VALUE;
        }
        return entity.worldObj.provider.dimensionId;
    }

    private static void processPlayer(EntityPlayer player, Collection<? extends EntityPlayer> players) {
        UUID ownerId = player.getUniqueID();
        if (ownerId == null) {
            return;
        }
        ActiveHost active = BY_OWNER.get(ownerId);
        if (player.isDead || player.worldObj == null) {
            if (active != null) {
                deactivate(
                    active,
                    true,
                    player.isDead ? NeuralModuleInvalidationReason.DEATH : NeuralModuleInvalidationReason.WORLD_UNLOAD);
            }
            return;
        }
        if (PENDING_MODULE_DIRTY.remove(ownerId)) {
            markDirty(player);
        }
        ItemStack worn = NeuralSlots.worn(player);
        if (worn == null) {
            if (active != null) {
                deactivate(active, true, NeuralModuleInvalidationReason.UNWORN);
            }
            return;
        }

        boolean dirty = false;
        UUID owner = NeuralNbt.getOwner(worn);
        if (owner == null) {
            owner = ownerId;
            NeuralNbt.setOwner(worn, owner);
            dirty = true;
            audit("claim", ownerId, ownerId.toString());
        } else if (!owner.equals(ownerId)) {
            if (active != null) {
                deactivate(active, true, NeuralModuleInvalidationReason.OWNER_CHANGE);
            }
            auditDenied(ownerId, "owner-mismatch", owner.toString());
            return;
        }
        String ownerName = playerName(player);
        if (ownerName != null) {
            String normalizedOwnerName = NeuralNbt.normalizeLabel(ownerName);
            if (normalizedOwnerName != null && !Objects.equals(NeuralNbt.getOwnerName(worn), normalizedOwnerName)) {
                NeuralNbt.setOwnerName(worn, normalizedOwnerName);
                dirty = true;
            }
        }

        UUID hostId = NeuralNbt.getHostId(worn);
        if (hostId == null) {
            hostId = UUID.randomUUID();
            NeuralNbt.setHostId(worn, hostId);
            dirty = true;
        }
        int computerId = NeuralNbt.getComputerId(worn);
        if (countMatchingStacks(players, hostId, computerId) > 1) {
            deactivateByIdentity(hostId, computerId, NeuralModuleInvalidationReason.DUPLICATE);
            auditDenied(ownerId, "duplicate-stack", hostId.toString());
            if (dirty) {
                markDirty(player);
            }
            return;
        }

        ActiveHost byHost = BY_HOST_ID.get(hostId.toString());
        ActiveHost byCid = computerId > 0 ? BY_COMPUTER_ID.get(computerId) : null;
        if (byHost != null && byHost != active) {
            deactivate(byHost, true, NeuralModuleInvalidationReason.DUPLICATE);
        }
        if (byCid != null && byCid != active) {
            deactivate(byCid, true, NeuralModuleInvalidationReason.DUPLICATE);
        }
        active = BY_OWNER.get(ownerId);

        if (active != null) {
            if (!active.hostId.equals(hostId) || active.computerId != computerId) {
                deactivate(active, true, NeuralModuleInvalidationReason.REPLACED);
                active = null;
            } else if (active.world != player.worldObj || active.dimension != dimensionOf(player)) {
                deactivate(active, true, NeuralModuleInvalidationReason.DIMENSION_CHANGE);
                active = null;
            } else if (!isRegistryEntryValid(active)) {
                deactivate(active, false, NeuralModuleInvalidationReason.SERVER_STOP);
                active = null;
            } else {
                if (dirty) {
                    markDirty(player);
                }
                active.computer.keepAlive();
                syncLabel(active, player, worn);
                reconcileModules(active, worn);
                tickModules(active);
                return;
            }
        }

        if (computerId <= 0) {
            int allocated = allocateFreshComputerId(player.worldObj);
            if (allocated <= 0) {
                auditDenied(ownerId, "allocation-failed", hostId.toString());
                if (dirty) {
                    markDirty(player);
                }
                return;
            }
            computerId = allocated;
            NeuralNbt.setComputerId(worn, computerId);
            dirty = true;
        }
        NeuralComputer reusable = findReusableComputer(worn, hostId, owner, computerId);
        if (BY_COMPUTER_ID.containsKey(computerId) || hasForeignComputer(computerId, reusable)) {
            auditDenied(ownerId, "computer-id-collision", String.valueOf(computerId));
            if (dirty) {
                markDirty(player);
            }
            return;
        }
        if (dirty) {
            markDirty(player);
        }

        int dimension = dimensionOf(player);
        if (reusable != null) {
            NeuralComputers.expect(computerId);
            PlayerNeuralHost host = new PlayerNeuralHost(ownerId, hostId, computerId, playerName(player));
            host.attachComputer(reusable);
            NeuralHosts.register(computerId, host);
            ActiveHost adopted = new ActiveHost(
                ownerId,
                host,
                reusable,
                hostId,
                computerId,
                reusable.getInstanceID(),
                dimension,
                player.worldObj,
                null);
            registerActive(adopted);
            reusable.keepAlive();
            syncLabel(adopted, player, worn);
            reconcileModules(adopted, worn);
            tickModules(adopted);
            audit("reuse", ownerId, String.valueOf(computerId));
            return;
        }

        ServerComputerRegistry registry = ComputerCraft.serverComputerRegistry;
        if (registry == null) {
            auditDenied(ownerId, "registry-unavailable", String.valueOf(computerId));
            return;
        }
        int instanceId = registry.getUnusedInstanceID();
        int sessionId = registry.getSessionID();
        String label = NeuralNbt.getLabel(worn);
        NeuralNbt.setInstanceId(worn, instanceId);
        NeuralNbt.setSessionId(worn, sessionId);
        markDirty(player);

        PlayerNeuralHost host = new PlayerNeuralHost(ownerId, hostId, computerId, playerName(player));
        NeuralComputers.expect(computerId);
        NeuralHosts.register(computerId, host);
        NeuralComputer computer = null;
        try {
            computer = new NeuralComputer(player.worldObj, computerId, label, instanceId, hostId, owner);
            host.attachComputer(computer);
            ActiveHost activated = new ActiveHost(
                ownerId,
                host,
                computer,
                hostId,
                computerId,
                instanceId,
                dimension,
                player.worldObj,
                null);
            registerActive(activated);
            registry.add(instanceId, computer);
            computer.turnOn();
            syncLabel(activated, player, worn);
            reconcileModules(activated, worn);
            tickModules(activated);
            audit("activate", ownerId, String.valueOf(computerId));
        } catch (RuntimeException e) {
            NeuralHosts.unregister(computerId, host);
            NeuralComputers.clear(computerId);
            ActiveHost partial = BY_COMPUTER_ID.get(computerId);
            if (partial != null) {
                invalidateAllModules(partial, NeuralModuleInvalidationReason.ERROR);
                unregisterActive(partial);
            }
            host.markInactive();
            if (computer != null && registry.get(instanceId) == computer) {
                try {
                    registry.remove(instanceId);
                } catch (RuntimeException ignored) {
                    // Cleanup continues below.
                }
            }
            NeuralNbt.clearRuntimeIds(worn);
            markDirty(player);
            FuzziPeripherals.LOG.error("Neural host activation failed for computer id {}", computerId, e);
        }
    }

    private static void deactivateByIdentity(UUID hostId, int computerId, NeuralModuleInvalidationReason reason) {
        ActiveHost byHost = hostId == null ? null : BY_HOST_ID.get(hostId.toString());
        if (byHost != null) {
            deactivate(byHost, true, reason);
        }
        ActiveHost byCid = computerId > 0 ? BY_COMPUTER_ID.get(computerId) : null;
        if (byCid != null) {
            deactivate(byCid, true, reason);
        }
    }

    private static void deactivate(ActiveHost active, boolean clearRuntimeIds, NeuralModuleInvalidationReason reason) {
        if (active == null) {
            return;
        }
        invalidateAllModules(active, reason);
        if (active.host instanceof PlayerNeuralHost) {
            NeuralMobTerminalService.closeRemoteSessionsForController(active.ownerUuid);
        }
        NeuralMobTerminalService.closeForComputer(active.computerId);
        if (clearRuntimeIds) {
            clearRuntimeIdsForActive(active);
        }
        unregisterActive(active);
        NeuralHosts.unregister(active.computerId, active.host);
        NeuralComputers.clear(active.computerId);
        markHostInactive(active.host);
        ComputerGlassesHost glassesHost = ComputerGlassesHosts.get(active.computerId);
        if (glassesHost instanceof NeuralComputerGlassesHost) {
            ((NeuralComputerGlassesHost) glassesHost).onNeuralHostLost();
        }
        ServerComputerRegistry registry = ComputerCraft.serverComputerRegistry;
        if (registry != null && active.computer != null && registry.get(active.instanceId) == active.computer) {
            try {
                registry.remove(active.instanceId);
            } catch (RuntimeException ignored) {
                // Registry teardown must not block removing manager state.
            }
        } else if (active.computer != null) {
            try {
                active.computer.unload();
            } catch (RuntimeException ignored) {
                // Already unloaded/reset.
            }
        }
        audit("deactivate", active.ownerUuid, String.valueOf(active.computerId));
    }

    private static void deactivateAll(boolean clearRuntimeIds, NeuralModuleInvalidationReason reason) {
        for (ActiveHost active : allActiveHosts()) {
            deactivate(active, clearRuntimeIds, reason);
        }
        BY_OWNER.clear();
        MOB_BY_ENTITY.clear();
        BY_HOST_ID.clear();
        BY_COMPUTER_ID.clear();
    }

    private static void markHostInactive(NeuralHost host) {
        if (host instanceof PlayerNeuralHost) {
            ((PlayerNeuralHost) host).markInactive();
        } else if (host instanceof MobNeuralHost) {
            ((MobNeuralHost) host).markInactive();
        }
    }

    private static void clearRuntimeIdsForActive(ActiveHost active) {
        if (active == null || active.host == null) {
            return;
        }
        if (active.host instanceof MobNeuralHost) {
            MobNeuralHost mob = (MobNeuralHost) active.host;
            ItemStack stack = mob.getLiveStack();
            Entity entity = mob.getEntity();
            if (stack != null && hasRuntimeIds(stack)) {
                NeuralNbt.clearRuntimeIds(stack);
                if (entity != null && MobNeuralSlot.has(entity)) {
                    MobNeuralSlot.save(entity, stack);
                }
            }
            return;
        }
        clearRuntimeIdsFor(active.ownerUuid, active.hostId, active.computerId);
    }

    private static void registerActive(ActiveHost active) {
        if (active.host instanceof PlayerNeuralHost) {
            BY_OWNER.put(active.ownerUuid, active);
        } else if (active.host instanceof MobNeuralHost) {
            MOB_BY_ENTITY.put(active.entityUuid, active);
        }
        BY_HOST_ID.put(active.hostId.toString(), active);
        BY_COMPUTER_ID.put(active.computerId, active);
    }

    private static void unregisterActive(ActiveHost active) {
        if (active.host instanceof PlayerNeuralHost) {
            BY_OWNER.remove(active.ownerUuid, active);
        } else if (active.host instanceof MobNeuralHost) {
            MOB_BY_ENTITY.remove(active.entityUuid, active);
        }
        BY_HOST_ID.remove(active.hostId.toString(), active);
        BY_COMPUTER_ID.remove(active.computerId, active);
    }

    private static boolean isRegistryEntryValid(ActiveHost active) {
        ServerComputerRegistry registry = ComputerCraft.serverComputerRegistry;
        if (registry == null || active.computer == null) {
            return false;
        }
        ServerComputer live = registry.get(active.instanceId);
        return live == active.computer && live instanceof NeuralComputer
            && ((NeuralComputer) live).matchesIdentity(active.hostId, active.ownerUuid, active.computerId);
    }

    private static NeuralComputer findReusableComputer(ItemStack worn, UUID hostId, UUID owner, int computerId) {
        ServerComputerRegistry registry = ComputerCraft.serverComputerRegistry;
        if (registry == null || !NeuralNbt.hasSessionId(worn) || !NeuralNbt.hasInstanceId(worn)) {
            return null;
        }
        int storedSession = NeuralNbt.getSessionId(worn);
        int storedInstance = NeuralNbt.getInstanceId(worn);
        if (storedSession != registry.getSessionID() || !registry.contains(storedInstance)) {
            return null;
        }
        ServerComputer existing = registry.get(storedInstance);
        if (existing instanceof NeuralComputer) {
            NeuralComputer neural = (NeuralComputer) existing;
            if (neural.getInstanceID() == storedInstance && neural.matchesIdentity(hostId, owner, computerId)) {
                return neural;
            }
        }
        return null;
    }

    private static boolean hasForeignComputer(int computerId, NeuralComputer reusable) {
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.lookup(computerId);
        return live != null && live != reusable;
    }

    private static int allocateFreshComputerId(World world) {
        for (int attempt = 0; attempt < 3; attempt++) {
            int candidate = idAllocator.allocate(world);
            if (candidate <= 0) {
                // ComputerCraft's IDAssigner returns 0 for the first allocation in a fresh world's
                // "computer" directory; retry so the next call advances to a positive id.
                continue;
            }
            if (ComputerCraft.serverComputerRegistry == null
                || ComputerCraft.serverComputerRegistry.lookup(candidate) == null) {
                return candidate;
            }
        }
        return -1;
    }

    private static int countMatchingStacks(Collection<? extends EntityPlayer> players, UUID hostId, int computerId) {
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<ItemStack, Boolean>());
        if (players == null) {
            return 0;
        }
        for (EntityPlayer player : players) {
            if (player == null) {
                continue;
            }
            countIdentity(NeuralSlots.worn(player), hostId, computerId, seen);
            countArray(player.inventory == null ? null : player.inventory.mainInventory, hostId, computerId, seen);
            countArray(player.inventory == null ? null : player.inventory.armorInventory, hostId, computerId, seen);
            IInventory baubles = BaublesNeuralCompat.getInventoryForScan(player);
            if (baubles != null) {
                for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
                    countIdentity(baubles.getStackInSlot(slot), hostId, computerId, seen);
                }
            }
        }
        return seen.size();
    }

    private static void countArray(ItemStack[] stacks, UUID hostId, int computerId, Set<ItemStack> seen) {
        if (stacks == null) {
            return;
        }
        for (ItemStack stack : stacks) {
            countIdentity(stack, hostId, computerId, seen);
        }
    }

    private static void countIdentity(ItemStack stack, UUID hostId, int computerId, Set<ItemStack> seen) {
        if (matchesIdentity(stack, hostId, computerId)) {
            seen.add(stack);
        }
    }

    private static boolean matchesIdentity(ItemStack stack, UUID hostId, int computerId) {
        if (stack == null || !(stack.getItem() instanceof ItemNeuralInterface)) {
            return false;
        }
        UUID stackHost = NeuralNbt.getHostId(stack);
        int stackCid = NeuralNbt.getComputerId(stack);
        if (hostId != null && stackHost != null && hostId.equals(stackHost)) {
            return true;
        }
        return computerId > 0 && stackCid == computerId;
    }

    static boolean matchesHost(ItemStack stack, UUID hostId, int computerId) {
        return matchesIdentity(stack, hostId, computerId);
    }

    private static void clearRuntimeIdsFor(UUID ownerUuid, UUID hostId, int computerId) {
        EntityPlayer player = findOnlinePlayer(ownerUuid);
        if (player == null) {
            return;
        }
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<ItemStack, Boolean>());
        boolean changed = clearRuntimeStack(NeuralSlots.worn(player), hostId, computerId, seen);
        changed |= clearRuntimeInArray(
            player.inventory == null ? null : player.inventory.mainInventory,
            hostId,
            computerId,
            seen);
        changed |= clearRuntimeInArray(
            player.inventory == null ? null : player.inventory.armorInventory,
            hostId,
            computerId,
            seen);
        IInventory baubles = BaublesNeuralCompat.getInventoryForScan(player);
        if (baubles != null) {
            for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
                changed |= clearRuntimeStack(baubles.getStackInSlot(slot), hostId, computerId, seen);
            }
        }
        if (changed) {
            markDirty(player);
        }
    }

    private static boolean clearRuntimeInArray(ItemStack[] stacks, UUID hostId, int computerId, Set<ItemStack> seen) {
        boolean changed = false;
        if (stacks == null) {
            return false;
        }
        for (ItemStack stack : stacks) {
            changed |= clearRuntimeStack(stack, hostId, computerId, seen);
        }
        return changed;
    }

    private static boolean clearRuntimeStack(ItemStack stack, UUID hostId, int computerId, Set<ItemStack> seen) {
        if (!matchesIdentity(stack, hostId, computerId) || !seen.add(stack) || !hasRuntimeIds(stack)) {
            return false;
        }
        NeuralNbt.clearRuntimeIds(stack);
        return true;
    }

    private static boolean hasRuntimeIds(ItemStack stack) {
        return NeuralNbt.hasInstanceId(stack) || NeuralNbt.hasSessionId(stack);
    }

    private static void syncLabel(ActiveHost active, EntityPlayer player, ItemStack worn) {
        String normalized = NeuralNbt.normalizeLabel(active.computer.getLabel());
        if (!Objects.equals(NeuralNbt.getLabel(worn), normalized)) {
            NeuralNbt.setLabel(worn, normalized);
            markDirty(player);
        }
    }

    private static void markDirty(EntityPlayer player) {
        if (player == null || player.inventory == null) {
            return;
        }
        player.inventory.markDirty();
        IInventory baubles = BaublesNeuralCompat.getInventoryForScan(player);
        if (baubles != null) {
            try {
                baubles.markDirty();
            } catch (RuntimeException ignored) {
                // A test or optional Baubles implementation may not expose dirty sync.
            }
        }
        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.inventoryContainer != null) {
                mp.inventoryContainer.detectAndSendChanges();
            }
        }
    }

    private static int dimensionOf(EntityPlayer player) {
        if (player == null || player.worldObj == null || player.worldObj.provider == null) {
            return Integer.MIN_VALUE;
        }
        return player.worldObj.provider.dimensionId;
    }

    static List<EntityPlayer> onlinePlayerList() {
        return new ArrayList<>(onlinePlayers());
    }

    private static List<? extends EntityPlayer> onlinePlayers() {
        PlayerSource source = playerSource;
        List<? extends EntityPlayer> players = source == null ? null : source.online();
        return players == null ? Collections.<EntityPlayer>emptyList() : players;
    }

    private static EntityPlayer findOnlinePlayer(UUID ownerUuid) {
        if (ownerUuid == null) {
            return null;
        }
        for (EntityPlayer player : onlinePlayers()) {
            if (player != null && ownerUuid.equals(player.getUniqueID())) {
                return player;
            }
        }
        return null;
    }

    private static String playerName(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        try {
            String name = player.getCommandSenderName();
            if (name != null && !name.trim()
                .isEmpty()) {
                return name;
            }
        } catch (RuntimeException ignored) {
            // Fall through to the game profile name.
        }
        try {
            if (player.getGameProfile() != null) {
                return player.getGameProfile()
                    .getName();
            }
        } catch (RuntimeException ignored) {
            // No stable name is available; the tooltip falls back to the UUID.
        }
        return null;
    }

    private static void audit(String event, UUID ownerUuid, String detail) {
        if (Config.neuralAuditLog) {
            FuzziPeripherals.LOG.info(
                "[neural] {} owner={} detail={}",
                event,
                ownerUuid == null ? "null" : ownerUuid.toString(),
                detail);
        }
    }

    private static final class ActiveHost {

        private final UUID ownerUuid;
        private final NeuralHost host;
        private final NeuralComputer computer;
        private final UUID hostId;
        private final int computerId;
        private final int instanceId;
        private final int dimension;
        private final World world;
        private final UUID entityUuid;
        private final Map<String, ActiveModule> modules = new LinkedHashMap<>();
        private final List<String> moduleOrder = new ArrayList<>();

        private ActiveHost(UUID ownerUuid, NeuralHost host, NeuralComputer computer, UUID hostId, int computerId,
            int instanceId, int dimension, World world, UUID entityUuid) {
            this.ownerUuid = ownerUuid;
            this.host = host;
            this.computer = computer;
            this.hostId = hostId;
            this.computerId = computerId;
            this.instanceId = instanceId;
            this.dimension = dimension;
            this.world = world;
            this.entityUuid = entityUuid;
        }

        private boolean hostActive() {
            if (host instanceof PlayerNeuralHost) {
                return ((PlayerNeuralHost) host).isActive();
            }
            if (host instanceof MobNeuralHost) {
                return ((MobNeuralHost) host).isActive();
            }
            return false;
        }
    }

    private static final class ActiveModule {

        private final String id;
        private ActiveNeuralModuleContext context;
        private Object target;
        private NeuralModuleHandle handle;

        private ActiveModule(String id, ActiveNeuralModuleContext context, Object target, NeuralModuleHandle handle) {
            this.id = id;
            this.context = context;
            this.target = target;
            this.handle = handle;
        }

        private void clearReferences() {
            context = null;
            target = null;
            handle = null;
        }
    }

    public static final class ServerListener {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                NeuralHostManager.tick();
            }
        }
    }

    public static final class WorldListener {

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload event) {
            if (event != null) {
                NeuralHostManager.onWorldUnload(event.world);
            }
        }
    }
}
