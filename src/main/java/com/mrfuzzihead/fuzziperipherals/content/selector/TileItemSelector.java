package com.mrfuzzihead.fuzziperipherals.content.selector;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Display-only item selector. The nine slots hold copies for rendering and Lua inspection; they are not a real
 * inventory and never participate in item transfer.
 */
public class TileItemSelector extends TileEntity {

    public static final int SLOTS = 9;

    private final ItemStack[] display = new ItemStack[SLOTS];
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(Collections.synchronizedMap(new IdentityHashMap<IComputerAccess, Boolean>()));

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
        if (stack == null) {
            display[slot] = null;
        } else {
            display[slot] = stack.copy();
            display[slot].stackSize = 1;
        }
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public void clearDisplay() {
        for (int i = 0; i < SLOTS; i++) {
            display[i] = null;
        }
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public int getGridSize() {
        if (occupied(2) || occupied(5) || occupied(6) || occupied(7) || occupied(8)) {
            return 3;
        }
        if (occupied(1) || occupied(3) || occupied(4)) {
            return 2;
        }
        return occupied(0) ? 1 : 0;
    }

    /** Returns a zero-based slot index for a click on the top face, or -1. */
    public int getClickedSlot(int side, float hitX, float hitY, float hitZ) {
        if (side != 1) {
            return -1;
        }
        int grid = getGridSize();
        if (grid == 0) {
            return -1;
        }
        double[] x = grid == 1 ? new double[] { 0.5 }
            : grid == 2 ? new double[] { 0.3, 0.7 } : new double[] { 0.22, 0.5, 0.78 };
        double[] z = x;
        int[] slots = grid == 1 ? new int[] { 0 }
            : grid == 2 ? new int[] { 3, 4, 0, 1 } : new int[] { 6, 7, 8, 3, 4, 5, 0, 1, 2 };
        int index = 0;
        for (int row = 0; row < grid; row++) {
            for (int col = 0; col < grid; col++) {
                int slot = slots[index++];
                if (display[slot] == null) {
                    continue;
                }
                if (Math.abs(hitX - x[col]) <= 0.14 && Math.abs(hitZ - z[row]) <= 0.14) {
                    return slot;
                }
            }
        }
        return -1;
    }

    public void fireSlotClick(int slot) {
        if (slot < 0 || slot >= SLOTS || display[slot] == null) {
            return;
        }
        for (IComputerAccess computer : computers) {
            try {
                computer.queueEvent("slot_click", new Object[] { slot + 1 });
            } catch (RuntimeException ignored) {
                // The computer detached during dispatch.
            }
        }
    }

    public void attach(IComputerAccess computer) {
        if (computer != null) {
            computers.add(computer);
        }
    }

    public void detach(IComputerAccess computer) {
        computers.remove(computer);
    }

    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    private boolean occupied(int slot) {
        return display[slot] != null;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < SLOTS; i++) {
            display[i] = compound.hasKey("slot" + i)
                ? ItemStack.loadItemStackFromNBT(compound.getCompoundTag("slot" + i))
                : null;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        for (int i = 0; i < SLOTS; i++) {
            if (display[i] != null) {
                NBTTagCompound item = new NBTTagCompound();
                display[i].writeToNBT(item);
                compound.setTag("slot" + i, item);
            }
        }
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
