package com.mrfuzzihead.fuzziperipherals.content.ticket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;

import mods.railcraft.common.items.ItemTicket;

/**
 * Three-slot Railcraft ticket machine. Paper and black ink are consumed, and a
 * routing ticket with the machine owner's profile is placed in the output slot.
 */
public class TileTicketMachine extends TileEntity implements IInventory, ISidedInventory {

    public static final int SLOT_PAPER = 0;
    public static final int SLOT_INK = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_COUNT = 3;

    private static final int MAX_DESTINATION = 32;
    private static final int MAX_AMOUNT = 64;

    private final ItemStack[] stacks = new ItemStack[SLOT_COUNT];
    private String ownerName = "[Unknown]";
    private UUID ownerId;
    private boolean hasTicket;

    public String getOwnerName() {
        return ownerName;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwner(EntityPlayer player) {
        if (player == null) {
            return;
        }
        setOwner(player.getGameProfile());
    }

    public void setOwner(GameProfile profile) {
        if (profile == null) {
            return;
        }
        ownerName = profile.getName() == null ? "[Unknown]" : profile.getName();
        ownerId = profile.getId();
        markDirty();
    }

    public boolean hasTicket() {
        return hasTicket;
    }

    /**
     * Creates tickets from the current paper/ink/output inventory.
     *
     * @throws IllegalArgumentException when the request or inventory is invalid.
     */
    public boolean createTicket(String destination, int amount) {
        if (destination == null) {
            throw new IllegalArgumentException("Destination is required");
        }
        String normalized = destination.trim();
        if (normalized.isEmpty() || normalized.length() > MAX_DESTINATION) {
            throw new IllegalArgumentException("Destination must be between 1 and " + MAX_DESTINATION + " characters");
        }
        if (amount < 1 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException("Amount must be between 1 and " + MAX_AMOUNT);
        }

        ItemStack paper = stacks[SLOT_PAPER];
        if (!isPaper(paper) || paper.stackSize < amount) {
            throw new IllegalArgumentException("Not enough paper");
        }
        ItemStack ink = stacks[SLOT_INK];
        if (!isInk(ink) || ink.stackSize < amount) {
            throw new IllegalArgumentException("Not enough black ink");
        }

        ItemStack ticket = ItemTicket.getTicket();
        if (ticket == null) {
            throw new IllegalArgumentException("Railcraft routing tickets are unavailable");
        }
        if (amount > ticket.getMaxStackSize()) {
            throw new IllegalArgumentException("Amount exceeds the ticket stack size");
        }

        GameProfile owner = new GameProfile(ownerId, ownerName == null ? "[Unknown]" : ownerName);
        if (!ItemTicket.setTicketData(ticket, normalized, "Ticket", owner)) {
            throw new IllegalArgumentException("Could not create a valid Railcraft ticket");
        }
        ticket.stackSize = amount;

        ItemStack output = stacks[SLOT_OUTPUT];
        if (output == null) {
            stacks[SLOT_OUTPUT] = ticket;
        } else if (ItemStack.areItemStackTagsEqual(output, ticket) && output.isItemEqual(ticket)
            && output.stackSize + amount <= output.getMaxStackSize()) {
                output.stackSize += amount;
            } else {
                throw new IllegalArgumentException("No room in the ticket output slot");
            }

        decrStackSize(SLOT_PAPER, amount);
        decrStackSize(SLOT_INK, amount);
        markDirty();
        markBlockForUpdate();
        return true;
    }

    private static boolean isPaper(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        if (stack.getItem() == Items.paper) {
            return true;
        }
        for (ItemStack paper : OreDictionary.getOres("paper")) {
            if (OreDictionary.itemMatches(paper, stack, false)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInk(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        if (stack.getItem() == Items.dye && stack.getItemDamage() == 0) {
            return true;
        }
        for (ItemStack black : OreDictionary.getOres("dyeBlack")) {
            if (OreDictionary.itemMatches(black, stack, false)) {
                return true;
            }
        }
        return false;
    }

    private void markBlockForUpdate() {
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public int getSizeInventory() {
        return SLOT_COUNT;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT ? stacks[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot < 0 || slot >= SLOT_COUNT || amount <= 0 || stacks[slot] == null) {
            return null;
        }
        ItemStack stack = stacks[slot];
        if (stack.stackSize <= amount) {
            stacks[slot] = null;
            markDirty();
            markBlockForUpdate();
            return stack;
        }
        ItemStack result = stack.splitStack(amount);
        if (stack.stackSize <= 0) {
            stacks[slot] = null;
        }
        markDirty();
        markBlockForUpdate();
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = getStackInSlot(slot);
        if (stack != null) {
            stacks[slot] = null;
        }
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return;
        }
        stacks[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        markDirty();
        markBlockForUpdate();
    }

    @Override
    public String getInventoryName() {
        return "container.fuzziperipherals.ticket_machine";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == SLOT_PAPER) {
            return isPaper(stack);
        }
        if (slot == SLOT_INK) {
            return isInk(stack);
        }
        return false;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { SLOT_PAPER, SLOT_INK, SLOT_OUTPUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot == SLOT_OUTPUT;
    }

    public List<ItemStack> dropContents() {
        List<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (stacks[i] != null) {
                drops.add(stacks[i]);
                stacks[i] = null;
            }
        }
        markDirty();
        return drops;
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        boolean next = stacks[SLOT_OUTPUT] != null;
        if (next != hasTicket) {
            hasTicket = next;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next ? 1 : 0, 2);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("owner", ownerName == null ? "[Unknown]" : ownerName);
        if (ownerId != null) {
            tag.setString("ownerId", ownerId.toString());
        }
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (stacks[i] != null) {
                NBTTagCompound item = new NBTTagCompound();
                item.setByte("Slot", (byte) i);
                stacks[i].writeToNBT(item);
                list.appendTag(item);
            }
        }
        tag.setTag("Items", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ownerName = tag.hasKey("owner") ? tag.getString("owner") : "[Unknown]";
        ownerId = null;
        if (tag.hasKey("ownerId")) {
            try {
                ownerId = UUID.fromString(tag.getString("ownerId"));
            } catch (IllegalArgumentException ignored) {
                // Keep a missing UUID from preventing the tile from loading.
            }
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            stacks[i] = null;
        }
        NBTTagList list = tag.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound item = list.getCompoundTagAt(i);
            int slot = item.getByte("Slot") & 0xff;
            if (slot < SLOT_COUNT) {
                stacks[slot] = ItemStack.loadItemStackFromNBT(item);
            }
        }
        hasTicket = stacks[SLOT_OUTPUT] != null;
    }

    @Override
    public void invalidate() {
        super.invalidate();
    }
}
