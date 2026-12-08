package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IMultiTypePeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/** The chunk-loader turtle peripheral; it has no Lua methods. */
public final class ChunkLoaderPeripheral implements IMultiTypePeripheral {

    private static final int RETRY_TICKS = 40;

    private final ITurtleAccess turtle;
    private final TurtleSide side;
    private final List<ChunkCoordIntPair> forcedChunks = new ArrayList<>();

    World world;
    private ChunkLoaderManager.OwnerKey key;
    private ForgeChunkManager.Ticket ticket;
    private int retryTicks;
    private boolean warned;

    public ChunkLoaderPeripheral(ITurtleAccess turtle, TurtleSide side) {
        this.turtle = turtle;
        this.world = turtle.getWorld();
        this.side = side;
    }

    @Override
    public String getType() {
        return "chunk_loader";
    }

    @Override
    public String[] getTypes() {
        return new String[] { "chunk_loader", "chunkLoader" };
    }

    @Override
    public String[] getMethodNames() {
        return new String[0];
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        return new Object[0];
    }

    /** Called from the turtle upgrade update, whether or not the computer is running. */
    public void tick() {
        if (world == null || world.isRemote) {
            return;
        }

        World currentWorld = turtle.getWorld();
        if (key == null) {
            key = ChunkLoaderManager.key(turtle, side);
        }
        if (currentWorld != world || currentWorld.provider.dimensionId != key.dimension) {
            release();
            world = currentWorld;
            key = ChunkLoaderManager.key(turtle, side);
            retryTicks = 0;
        }

        if (ticket == null) {
            ForgeChunkManager.Ticket pending = ChunkLoaderManager.claimPending(key);
            if (pending != null) {
                adopt(pending);
                return;
            }
            if (retryTicks > 0) {
                retryTicks--;
                return;
            }
            ticket = ForgeChunkManager.requestTicket(FuzziPeripherals.instance, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) {
                retryTicks = RETRY_TICKS;
                if (!warned) {
                    warned = true;
                    FuzziPeripherals.LOG.warn("Unable to reserve a chunk loading ticket for a turtle");
                }
                return;
            }
            ChunkLoaderManager.writeOwner(ticket, key);
            forceRadius();
            ChunkLoaderManager.register(this);
            return;
        }

        ChunkLoaderManager.OwnerKey currentKey = ChunkLoaderManager.key(turtle, side);
        if (!currentKey.equals(key)) {
            retarget(currentKey);
        }
    }

    private void adopt(ForgeChunkManager.Ticket pending) {
        ticket = pending;
        ChunkLoaderManager.writeOwner(ticket, key);
        forceRadius();
        ChunkLoaderManager.register(this);
    }

    private void retarget(ChunkLoaderManager.OwnerKey currentKey) {
        for (ChunkCoordIntPair chunk : forcedChunks) {
            ForgeChunkManager.unforceChunk(ticket, chunk);
        }
        forcedChunks.clear();
        key = currentKey;
        ChunkLoaderManager.writeOwner(ticket, key);
        forceRadius();
    }

    private void forceRadius() {
        if (ticket == null) {
            return;
        }
        int radius = Math.max(0, Math.min(Config.turtleChunkLoaderRadius, 8));
        int maxDepth = ticket.getMaxChunkListDepth();
        while (radius > 0 && maxDepth > 0 && chunksInRadius(key.center(), radius).size() > maxDepth) {
            radius--;
        }
        forcedChunks.clear();
        forcedChunks.addAll(chunksInRadius(key.center(), radius));
        for (ChunkCoordIntPair chunk : forcedChunks) {
            ForgeChunkManager.forceChunk(ticket, chunk);
        }
    }

    static List<ChunkCoordIntPair> chunksInRadius(ChunkCoordIntPair center, int radius) {
        List<ChunkCoordIntPair> chunks = new ArrayList<>();
        for (int x = center.chunkXPos - radius; x <= center.chunkXPos + radius; x++) {
            for (int z = center.chunkZPos - radius; z <= center.chunkZPos + radius; z++) {
                chunks.add(new ChunkCoordIntPair(x, z));
            }
        }
        return chunks;
    }

    boolean isOwnerValid() {
        if (world == null || world.isRemote) {
            return false;
        }
        TileEntity tile = world
            .getTileEntity(turtle.getPosition().posX, turtle.getPosition().posY, turtle.getPosition().posZ);
        return tile instanceof TileTurtle && ((TileTurtle) tile).getAccess()
            .getPeripheral(side) == this;
    }

    public void release() {
        if (ticket != null) {
            ForgeChunkManager.releaseTicket(ticket);
            ticket = null;
        }
        forcedChunks.clear();
        ChunkLoaderManager.unregister(this);
    }

    public ForgeChunkManager.Ticket getTicket() {
        return ticket;
    }

    public List<ChunkCoordIntPair> getForcedChunks() {
        return Collections.unmodifiableList(forcedChunks);
    }

    @Override
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}
}
