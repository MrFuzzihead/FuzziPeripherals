package com.mrfuzzihead.fuzziperipherals.content.selector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Display-only item selector. The nine slots hold defensive copies for rendering, Lua inspection and the ghost-slot
 * GUI. They are never a real inventory: nothing consumes items from them, hoppers cannot access them and breaking the
 * block drops no stored stacks.
 */
public class TileItemSelector extends TileEntity {

    public static final int SLOTS = 9;

    private final ItemStack[] display = new ItemStack[SLOTS];
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new IdentityHashMap<IComputerAccess, Boolean>());
    private int gridSize;

    public ItemStack getDisplay(int slot) {
        if (slot < 0 || slot >= SLOTS || display[slot] == null) {
            return null;
        }
        return display[slot].copy();
    }

    public void setDisplay(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOTS) {
            return;
        }
        display[slot] = normalizeDisplay(stack);
        syncChanged();
    }

    /** Replace all display slots in one update and sync. Missing entries clear their slots. */
    public void setDisplays(ItemStack[] next) {
        for (int i = 0; i < SLOTS; i++) {
            display[i] = next != null && i < next.length ? normalizeDisplay(next[i]) : null;
        }
        syncChanged();
    }

    public void clearDisplay() {
        for (int i = 0; i < SLOTS; i++) {
            display[i] = null;
        }
        syncChanged();
    }

    public int calculateGridSize() {
        boolean[] occupied = new boolean[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            occupied[i] = display[i] != null;
        }
        return SelectorLayout.gridSize(occupied);
    }

    public int getGridSize() {
        return gridSize;
    }

    /**
     * Returns the zero-based visible slot under a hit vector relative to this block's origin, or -1 when the hit is
     * outside the current grid. Empty visible slots still return their index so callers can suppress the GUI.
     */
    public int getClickedSlot(SelectorOrientation orientation, double hitX, double hitY, double hitZ) {
        if (orientation == null || gridSize == 0) {
            return -1;
        }
        double localX = orientation.toLocalX(hitX, hitY, hitZ);
        double localY = orientation.toLocalY(hitX, hitY, hitZ);
        double localZ = orientation.toLocalZ(hitX, hitY, hitZ);
        SelectorLayout.SlotInfo hit = SelectorLayout.findSlotAt(gridSize, localX, localY, localZ);
        return hit == null ? -1 : hit.slot;
    }

    /**
     * World-space selection box of the visible slot under an absolute world-space hit vector, or {@code null} when the
     * hit does not fall inside a displayed slot.
     */
    public AxisAlignedBB getSelection(SelectorOrientation orientation, Vec3 hitVec) {
        if (hitVec == null) {
            return null;
        }
        return getSelection(orientation, hitVec.xCoord - xCoord, hitVec.yCoord - yCoord, hitVec.zCoord - zCoord);
    }

    /**
     * World-space selection box of the visible slot under a hit vector relative to this block's origin.
     */
    public AxisAlignedBB getSelection(SelectorOrientation orientation, double relativeHitX, double relativeHitY,
        double relativeHitZ) {
        if (orientation == null || gridSize == 0) {
            return null;
        }
        double localX = orientation.toLocalX(relativeHitX, relativeHitY, relativeHitZ);
        double localY = orientation.toLocalY(relativeHitX, relativeHitY, relativeHitZ);
        double localZ = orientation.toLocalZ(relativeHitX, relativeHitY, relativeHitZ);
        SelectorLayout.SlotInfo hit = SelectorLayout.findSlotAt(gridSize, localX, localY, localZ);
        if (hit == null) {
            return null;
        }
        AxisAlignedBB box = hit.box;
        double minWorldX = Double.POSITIVE_INFINITY;
        double minWorldY = Double.POSITIVE_INFINITY;
        double minWorldZ = Double.POSITIVE_INFINITY;
        double maxWorldX = Double.NEGATIVE_INFINITY;
        double maxWorldY = Double.NEGATIVE_INFINITY;
        double maxWorldZ = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 8; corner++) {
            double localCornerX = (corner & 1) == 0 ? box.minX : box.maxX;
            double localCornerY = (corner & 2) == 0 ? box.minY : box.maxY;
            double localCornerZ = (corner & 4) == 0 ? box.minZ : box.maxZ;
            double worldX = orientation.toWorldX(localCornerX, localCornerY, localCornerZ) + xCoord;
            double worldY = orientation.toWorldY(localCornerX, localCornerY, localCornerZ) + yCoord;
            double worldZ = orientation.toWorldZ(localCornerX, localCornerY, localCornerZ) + zCoord;
            minWorldX = Math.min(minWorldX, worldX);
            minWorldY = Math.min(minWorldY, worldY);
            minWorldZ = Math.min(minWorldZ, worldZ);
            maxWorldX = Math.max(maxWorldX, worldX);
            maxWorldY = Math.max(maxWorldY, worldY);
            maxWorldZ = Math.max(maxWorldZ, worldZ);
        }
        return AxisAlignedBB.getBoundingBox(minWorldX, minWorldY, minWorldZ, maxWorldX, maxWorldY, maxWorldZ);
    }

    /** Queue a one-based {@code slot_click} event with the slot and attachment name for every attached computer. */
    public void fireSlotClick(int slot) {
        if (slot < 0 || slot >= SLOTS || display[slot] == null) {
            return;
        }
        List<IComputerAccess> snapshot;
        synchronized (computers) {
            snapshot = new ArrayList<IComputerAccess>(computers);
        }
        for (IComputerAccess computer : snapshot) {
            String name;
            try {
                name = computer.getAttachmentName();
            } catch (RuntimeException ignored) {
                name = "";
            }
            if (name == null) {
                name = "";
            }
            try {
                computer.queueEvent("slot_click", new Object[] { slot + 1, name });
            } catch (RuntimeException ignored) {
                // The computer detached during dispatch.
            }
        }
    }

    public void attach(IComputerAccess computer) {
        if (computer == null) {
            return;
        }
        synchronized (computers) {
            computers.add(computer);
        }
    }

    public void detach(IComputerAccess computer) {
        if (computer == null) {
            return;
        }
        synchronized (computers) {
            computers.remove(computer);
        }
    }

    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && player != null
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    private void syncChanged() {
        gridSize = calculateGridSize();
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    private static ItemStack normalizeDisplay(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        return copy;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = loadDisplayStack(compound, "Stack" + i);
            if (stack == null) {
                stack = loadDisplayStack(compound, "slot" + i);
            }
            display[i] = normalizeDisplay(stack);
        }
        gridSize = calculateGridSize();
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        // Canonical key name is the original OpenPeripheral StackN format. Remove both aliases first so a reused tag
        // cannot retain stale stacks for slots that are now empty.
        for (int i = 0; i < SLOTS; i++) {
            compound.removeTag("Stack" + i);
            compound.removeTag("slot" + i);
        }
        for (int i = 0; i < SLOTS; i++) {
            if (display[i] == null) {
                continue;
            }
            NBTTagCompound item = new NBTTagCompound();
            display[i].writeToNBT(item);
            compound.setTag("Stack" + i, item);
        }
    }

    private static ItemStack loadDisplayStack(NBTTagCompound compound, String key) {
        if (!compound.hasKey(key, 10)) {
            return null;
        }
        return ItemStack.loadItemStackFromNBT(compound.getCompoundTag(key));
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }
}
