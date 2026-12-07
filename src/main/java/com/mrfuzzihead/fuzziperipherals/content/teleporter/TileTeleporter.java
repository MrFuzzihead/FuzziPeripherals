package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.Facing;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.shared.turtle.blocks.ITurtleTile;

/**
 * A physical teleporter anchor. A turtle standing in front of it can jump to the arrival block in front
 * of a linked anchor. Links are stored on the source anchor; the linker item only records the source
 * while a link is being made.
 */
public class TileTeleporter extends TileEntity {

    public static final int DEFAULT_MAX_LINKS = 1;
    public static final int UPGRADED_MAX_LINKS = 8;

    private final List<TeleporterLink> links = new ArrayList<>();
    private int maxLinks = DEFAULT_MAX_LINKS;
    private long nextTeleportTick;

    public int getMaxLinks() {
        return maxLinks;
    }

    public List<TeleporterLink> getLinks() {
        return Collections.unmodifiableList(links);
    }

    public boolean isFull() {
        return links.size() >= maxLinks;
    }

    public boolean upgrade() {
        if (maxLinks >= UPGRADED_MAX_LINKS) {
            return false;
        }
        maxLinks = UPGRADED_MAX_LINKS;
        markDirty();
        return true;
    }

    public TeleporterLink findLink(int dimension, int x, int y, int z) {
        for (TeleporterLink link : links) {
            if (link.matches(dimension, x, y, z)) {
                return link;
            }
        }
        return null;
    }

    public boolean addLink(int dimension, int x, int y, int z, String name) {
        if (findLink(dimension, x, y, z) != null || isFull()) {
            return false;
        }
        links.add(new TeleporterLink(dimension, x, y, z, name));
        markDirty();
        return true;
    }

    public boolean removeLink(int index) {
        if (index < 0 || index >= links.size()) {
            return false;
        }
        links.remove(index);
        markDirty();
        return true;
    }

    public boolean renameLink(int index, String name) {
        if (index < 0 || index >= links.size()) {
            return false;
        }
        links.get(index)
            .setName(name);
        markDirty();
        return true;
    }

    public int getTeleportCost(int index) {
        TeleporterLink link = linkAt(index);
        if (link == null) {
            return -1;
        }
        int distance = Math.abs(xCoord - link.getX()) + Math.abs(yCoord - link.getY()) + Math.abs(zCoord - link.getZ());
        int dimensionFactor = Math.abs((worldObj == null ? 0 : worldObj.provider.dimensionId) - link.getDimension())
            + 1;
        double cost = distance * dimensionFactor * Config.teleporterPenalty;
        return Math.max(1, (int) Math.ceil(cost));
    }

    public TeleportResult teleport(int index) {
        if (worldObj == null || worldObj.isRemote) {
            return TeleportResult.failure("Teleporters only work on the server");
        }
        TeleporterLink link = linkAt(index);
        if (link == null) {
            return TeleportResult.failure("No such link");
        }
        if (worldObj.getTotalWorldTime() < nextTeleportTick) {
            return TeleportResult.failure("Teleporter is cooling down");
        }

        ITurtleAccess turtle = turtleInFront();
        if (turtle == null) {
            return TeleportResult.failure("No turtle in front");
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return TeleportResult.failure("No server is running");
        }
        World destinationWorld = server.worldServerForDimension(link.getDimension());
        if (destinationWorld == null) {
            return TeleportResult.failure("Destination world is not loaded");
        }
        TileEntity destinationTile = destinationWorld.getTileEntity(link.getX(), link.getY(), link.getZ());
        if (!(destinationTile instanceof TileTeleporter)) {
            return TeleportResult.failure("Destination teleporter no longer exists");
        }
        int destinationMeta = destinationWorld.getBlockMetadata(link.getX(), link.getY(), link.getZ());
        int arrivalX = link.getX() + Facing.offsetsXForSide[destinationMeta];
        int arrivalY = link.getY() + Facing.offsetsYForSide[destinationMeta];
        int arrivalZ = link.getZ() + Facing.offsetsZForSide[destinationMeta];
        if (!isSafeArrival(destinationWorld, arrivalX, arrivalY, arrivalZ)) {
            return TeleportResult.failure("Destination is obstructed");
        }

        int cost = getTeleportCost(index);
        if (cost < 0) {
            return TeleportResult.failure("Could not calculate teleport cost");
        }
        if (turtle.getFuelLevel() < cost) {
            return TeleportResult.failure("Not enough fuel; need " + cost);
        }
        if (!turtle.consumeFuel(cost)) {
            return TeleportResult.failure("Not enough fuel; need " + cost);
        }
        if (!turtle.teleportTo(destinationWorld, arrivalX, arrivalY, arrivalZ)) {
            turtle.addFuel(cost);
            return TeleportResult.failure("Turtle teleport failed; fuel refunded");
        }
        nextTeleportTick = worldObj.getTotalWorldTime() + Math.max(0, Config.teleporterCooldownTicks);
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        destinationWorld.markBlockForUpdate(arrivalX, arrivalY, arrivalZ);
        return TeleportResult.success(cost);
    }

    public boolean canTeleport(int index) {
        if (worldObj == null || worldObj.isRemote || linkAt(index) == null) {
            return false;
        }
        if (worldObj.getTotalWorldTime() < nextTeleportTick) {
            return false;
        }
        ITurtleAccess turtle = turtleInFront();
        if (turtle == null) {
            return false;
        }
        TeleporterLink link = linkAt(index);
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return false;
        }
        World destinationWorld = server.worldServerForDimension(link.getDimension());
        if (destinationWorld == null) {
            return false;
        }
        TileEntity destinationTile = destinationWorld.getTileEntity(link.getX(), link.getY(), link.getZ());
        if (!(destinationTile instanceof TileTeleporter)) {
            return false;
        }
        int meta = destinationWorld.getBlockMetadata(link.getX(), link.getY(), link.getZ());
        int arrivalX = link.getX() + Facing.offsetsXForSide[meta];
        int arrivalY = link.getY() + Facing.offsetsYForSide[meta];
        int arrivalZ = link.getZ() + Facing.offsetsZForSide[meta];
        return isSafeArrival(destinationWorld, arrivalX, arrivalY, arrivalZ)
            && turtle.getFuelLevel() >= getTeleportCost(index);
    }

    private TeleporterLink linkAt(int index) {
        return index >= 0 && index < links.size() ? links.get(index) : null;
    }

    private ITurtleAccess turtleInFront() {
        if (worldObj == null) {
            return null;
        }
        int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        TileEntity front = worldObj.getTileEntity(
            xCoord + Facing.offsetsXForSide[meta],
            yCoord + Facing.offsetsYForSide[meta],
            zCoord + Facing.offsetsZForSide[meta]);
        if (front instanceof ITurtleAccess) {
            return (ITurtleAccess) front;
        }
        if (front instanceof ITurtleTile) {
            return ((ITurtleTile) front).getAccess();
        }
        return null;
    }

    private static boolean isSafeArrival(World world, int x, int y, int z) {
        if (y < 0 || y > world.getHeight() - 1 || !world.blockExists(x, y, z)) {
            return false;
        }
        if (!world.isAirBlock(x, y, z)) {
            return false;
        }
        return world
            .getEntitiesWithinAABB(
                net.minecraft.entity.Entity.class,
                AxisAlignedBB.getBoundingBox(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D))
            .isEmpty();
    }

    public void sendStatus(EntityPlayer player) {
        player.addChatComponentMessage(
            new ChatComponentText(
                TeleporterText.aqua("Teleporter: " + links.size() + "/" + maxLinks + " links used.")));
        if (links.isEmpty()) {
            player.addChatComponentMessage(
                new ChatComponentText(TeleporterText.gray("Use the Warp Linker to add a destination.")));
            return;
        }
        for (int i = 0; i < links.size(); i++) {
            TeleporterLink link = links.get(i);
            player.addChatComponentMessage(
                new ChatComponentText(
                    TeleporterText.gray(
                        " " + (i + 1)
                            + ". "
                            + link.getName()
                            + " - "
                            + TeleporterText
                                .location(link.getDimension(), null, link.getX(), link.getY(), link.getZ()))));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        maxLinks = Math.max(DEFAULT_MAX_LINKS, Math.min(UPGRADED_MAX_LINKS, compound.getInteger("maxLinks")));
        if (maxLinks == 0) {
            maxLinks = DEFAULT_MAX_LINKS;
        }
        links.clear();
        NBTTagList list = compound.getTagList("links", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount() && links.size() < maxLinks; i++) {
            TeleporterLink link = TeleporterLink.readFromNBT(list.getCompoundTagAt(i));
            if (link != null) {
                links.add(link);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("maxLinks", maxLinks);
        NBTTagList list = new NBTTagList();
        for (TeleporterLink link : links) {
            list.appendTag(link.writeToNBT());
        }
        compound.setTag("links", list);
    }

    public static final class TeleportResult {

        private final boolean success;
        private final String error;
        private final int cost;

        private TeleportResult(boolean success, String error, int cost) {
            this.success = success;
            this.error = error;
            this.cost = cost;
        }

        static TeleportResult success(int cost) {
            return new TeleportResult(true, null, cost);
        }

        static TeleportResult failure(String error) {
            return new TeleportResult(false, error, 0);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getError() {
            return error;
        }

        public int getCost() {
            return cost;
        }
    }
}
