package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/**
 * Owns persisted chunk-loader tickets and validates their turtle owners.
 *
 * <p>
 * A ticket is never re-forced blindly after a world reload. The callback forces only the ticket's centre chunk so the
 * turtle tile can load, then the peripheral claims the ticket and applies the configured radius. Tickets whose owner
 * is gone are released after a short grace period.
 * </p>
 */
public final class ChunkLoaderManager {

    private static final int PENDING_GRACE_TICKS = 200;
    private static final String DIMENSION = "fuzziperipherals:dimension";
    private static final String X = "fuzziperipherals:x";
    private static final String Y = "fuzziperipherals:y";
    private static final String Z = "fuzziperipherals:z";
    private static final String SIDE = "fuzziperipherals:side";

    private static final Map<OwnerKey, Pending> PENDING = new HashMap<>();
    private static final Set<ChunkLoaderPeripheral> ACTIVE = Collections
        .newSetFromMap(new IdentityHashMap<ChunkLoaderPeripheral, Boolean>());
    private static boolean initialized;

    private ChunkLoaderManager() {}

    public static void init(Object mod) {
        if (initialized) {
            return;
        }
        initialized = true;
        ForgeChunkManager.setForcedChunkLoadingCallback(mod, new LoadingHandler());
        EventHandler handler = new EventHandler();
        FMLCommonHandler.instance()
            .bus()
            .register(handler);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(handler);
    }

    static OwnerKey key(ITurtleAccess turtle, TurtleSide side) {
        net.minecraft.util.ChunkCoordinates position = turtle.getPosition();
        return new OwnerKey(
            turtle.getWorld().provider.dimensionId,
            position.posX,
            position.posY,
            position.posZ,
            side.ordinal());
    }

    static void writeOwner(ForgeChunkManager.Ticket ticket, OwnerKey key) {
        NBTTagCompound data = ticket.getModData();
        data.setInteger(DIMENSION, key.dimension);
        data.setInteger(X, key.x);
        data.setInteger(Y, key.y);
        data.setInteger(Z, key.z);
        data.setInteger(SIDE, key.side);
    }

    static OwnerKey readOwner(ForgeChunkManager.Ticket ticket) {
        NBTTagCompound data = ticket.getModData();
        if (!data.hasKey(DIMENSION) || !data.hasKey(X) || !data.hasKey(Y) || !data.hasKey(Z) || !data.hasKey(SIDE)) {
            return null;
        }
        int side = data.getInteger(SIDE);
        if (side < 0 || side >= TurtleSide.values().length) {
            return null;
        }
        return new OwnerKey(
            data.getInteger(DIMENSION),
            data.getInteger(X),
            data.getInteger(Y),
            data.getInteger(Z),
            side);
    }

    static ForgeChunkManager.Ticket claimPending(OwnerKey key) {
        Pending pending = PENDING.remove(key);
        return pending == null ? null : pending.ticket;
    }

    static void register(ChunkLoaderPeripheral peripheral) {
        ACTIVE.add(peripheral);
    }

    static void unregister(ChunkLoaderPeripheral peripheral) {
        ACTIVE.remove(peripheral);
    }

    private static void tick() {
        Iterator<Pending> pendingIterator = PENDING.values()
            .iterator();
        while (pendingIterator.hasNext()) {
            Pending pending = pendingIterator.next();
            pending.age++;
            if (pending.age > PENDING_GRACE_TICKS || ownerGone(pending.ticket.world, pending.key)) {
                ForgeChunkManager.releaseTicket(pending.ticket);
                pendingIterator.remove();
            }
        }

        for (ChunkLoaderPeripheral peripheral : new ArrayList<>(ACTIVE)) {
            if (!peripheral.isOwnerValid()) {
                peripheral.release();
            }
        }
    }

    /**
     * True only when the tile is loaded but the chunk-loader upgrade is no longer installed. An absent tile means the
     * centre chunk is still loading, so the pending ticket gets its grace period instead of being released instantly.
     */
    private static boolean ownerGone(World world, OwnerKey key) {
        if (world == null || world.provider.dimensionId != key.dimension) {
            return true;
        }
        TileEntity tile = world.getTileEntity(key.x, key.y, key.z);
        if (!(tile instanceof TileTurtle)) {
            return false;
        }
        TurtleSide side = TurtleSide.values()[key.side];
        return !(((TileTurtle) tile).getAccess()
            .getUpgrade(side) instanceof TurtleUpgradeChunkLoader);
    }

    private static void worldUnloaded(World world) {
        // Do not release tickets here: Forge persists them and offers them back through ticketsLoaded().
        ACTIVE.removeIf(peripheral -> peripheral.world == world);
        PENDING.values()
            .removeIf(pending -> pending.ticket.world == world);
    }

    static final class OwnerKey {

        final int dimension;
        final int x;
        final int y;
        final int z;
        final int side;

        OwnerKey(int dimension, int x, int y, int z, int side) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.side = side;
        }

        ChunkCoordIntPair center() {
            return new ChunkCoordIntPair(x >> 4, z >> 4);
        }

        @Override
        public int hashCode() {
            int result = dimension;
            result = 31 * result + x;
            result = 31 * result + y;
            result = 31 * result + z;
            result = 31 * result + side;
            return result;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof OwnerKey)) {
                return false;
            }
            OwnerKey key = (OwnerKey) other;
            return dimension == key.dimension && x == key.x && y == key.y && z == key.z && side == key.side;
        }
    }

    private static final class Pending {

        final ForgeChunkManager.Ticket ticket;
        final OwnerKey key;
        int age;

        Pending(ForgeChunkManager.Ticket ticket, OwnerKey key) {
            this.ticket = ticket;
            this.key = key;
        }
    }

    public static final class LoadingHandler implements ForgeChunkManager.LoadingCallback {

        @Override
        public void ticketsLoaded(List<ForgeChunkManager.Ticket> tickets, World world) {
            for (ForgeChunkManager.Ticket ticket : tickets) {
                OwnerKey key = readOwner(ticket);
                if (key == null || key.dimension != world.provider.dimensionId || PENDING.containsKey(key)) {
                    ForgeChunkManager.releaseTicket(ticket);
                    continue;
                }
                // Load only the centre until the turtle tile proves it still owns the upgrade.
                ForgeChunkManager.forceChunk(ticket, key.center());
                PENDING.put(key, new Pending(ticket, key));
            }
        }
    }

    public static final class EventHandler {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                tick();
            }
        }

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload event) {
            worldUnloaded(event.world);
        }
    }
}
