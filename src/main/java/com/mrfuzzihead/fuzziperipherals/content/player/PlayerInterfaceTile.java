package com.mrfuzzihead.fuzziperipherals.content.player;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * A combined remote player interface and local PIM plate.
 *
 * <p>
 * Remote access is per player and permission-card gated. Local access delegates the tile's
 * {@link IInventory} to the player standing on the block and emits player_on/player_off. The card slots are
 * deliberately separate from the delegated inventory.
 * </p>
 */
public class PlayerInterfaceTile extends TileEntity implements IInventory {

    public static final int CARD_SLOTS = 8;

    private final ItemStack[] cards = new ItemStack[CARD_SLOTS];
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(Collections.synchronizedMap(new IdentityHashMap<IComputerAccess, Boolean>()));

    private EntityPlayer standingPlayer;
    private ForgeDirection inputSide;
    private ForgeDirection outputSide;

    public EntityPlayer getStandingPlayer() {
        return standingPlayer;
    }

    public ItemStack getCard(int slot) {
        return slot >= 0 && slot < CARD_SLOTS ? cards[slot] : null;
    }

    public void setCard(int slot, ItemStack stack) {
        if (slot < 0 || slot >= CARD_SLOTS) {
            return;
        }
        cards[slot] = stack;
        markDirty();
    }

    /** Whether the tile carries card or side configuration worth preserving on a dropped item. */
    public boolean hasStoredState() {
        if (inputSide != null || outputSide != null) {
            return true;
        }
        for (ItemStack card : cards) {
            if (card != null) {
                return true;
            }
        }
        return false;
    }

    public ItemStack getCardFor(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        for (ItemStack card : cards) {
            if (card != null && card.getItem() instanceof ItemPermissionCard
                && ItemPermissionCard.isOwner(card, player)) {
                return card;
            }
        }
        return null;
    }

    public ForgeDirection getInputSide() {
        return inputSide;
    }

    public void setInputSide(ForgeDirection side) {
        inputSide = side;
        markDirty();
    }

    public ForgeDirection getOutputSide() {
        return outputSide;
    }

    public void setOutputSide(ForgeDirection side) {
        outputSide = side;
        markDirty();
    }

    public IInventory getInventoryAt(ForgeDirection side) {
        if (worldObj == null || side == null) {
            return null;
        }
        int x = xCoord + side.offsetX;
        int y = yCoord + side.offsetY;
        int z = zCoord + side.offsetZ;
        if (!worldObj.blockExists(x, y, z)) {
            return null;
        }
        TileEntity tile = worldObj.getTileEntity(x, y, z);
        return tile instanceof IInventory ? (IInventory) tile : null;
    }

    public void attach(IComputerAccess computer) {
        if (computer != null) {
            computers.add(computer);
        }
    }

    public void detach(IComputerAccess computer) {
        computers.remove(computer);
    }

    void setStandingPlayer(EntityPlayer player) {
        if (standingPlayer == player) {
            return;
        }
        EntityPlayer previous = standingPlayer;
        standingPlayer = player;
        markDirty();
        if (previous != null) {
            fireEvent("player_off", previous.getCommandSenderName(), uuid(previous));
        }
        if (player != null) {
            fireEvent("player_on", player.getCommandSenderName(), uuid(player));
        }
    }

    private void fireEvent(String name, Object... arguments) {
        for (IComputerAccess computer : computers) {
            try {
                computer.queueEvent(name, arguments);
            } catch (RuntimeException ignored) {
                // The computer detached during dispatch.
            }
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote || !Config.playerInterfaceLocalAccess) {
            return;
        }
        EntityPlayer player = findStandingPlayer();
        if (player != null) {
            if (standingPlayer == null || !isStanding(standingPlayer)) {
                setStandingPlayer(player);
            }
        } else if (standingPlayer != null) {
            setStandingPlayer(null);
        }
    }

    private EntityPlayer findStandingPlayer() {
        for (Object object : worldObj.playerEntities) {
            if (object instanceof EntityPlayer && isStanding((EntityPlayer) object)) {
                return (EntityPlayer) object;
            }
        }
        return null;
    }

    private boolean isStanding(EntityPlayer player) {
        return player.isEntityAlive() && player.posX >= xCoord
            && player.posX < xCoord + 1.0D
            && player.posZ >= zCoord
            && player.posZ < zCoord + 1.0D
            && player.posY >= yCoord + 0.9D
            && player.posY < yCoord + 2.0D;
    }

    private static String uuid(EntityPlayer player) {
        return player.getGameProfile()
            .getId() == null ? "?"
                : player.getGameProfile()
                    .getId()
                    .toString();
    }

    // IInventory: local PIM view of the player currently standing on the block.

    @Override
    public int getSizeInventory() {
        return standingPlayer == null ? 0 : 36;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return standingPlayer == null || slot < 0 || slot >= 36 ? null : standingPlayer.inventory.mainInventory[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (standingPlayer == null || slot < 0 || slot >= 36 || amount <= 0) {
            return null;
        }
        ItemStack stack = standingPlayer.inventory.mainInventory[slot];
        if (stack == null) {
            return null;
        }
        int moved = Math.min(amount, stack.stackSize);
        ItemStack result = stack.copy();
        result.stackSize = moved;
        stack.stackSize -= moved;
        standingPlayer.inventory.mainInventory[slot] = stack.stackSize > 0 ? stack : null;
        markDirty();
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (standingPlayer != null && slot >= 0 && slot < 36) {
            standingPlayer.inventory.mainInventory[slot] = stack;
            markDirty();
        }
    }

    @Override
    public String getInventoryName() {
        return standingPlayer == null ? "player_interface" : standingPlayer.getCommandSenderName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return standingPlayer == null ? 0 : 64;
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (standingPlayer != null) {
            PlayerInventorySync.markDirty(standingPlayer);
        }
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
        return standingPlayer != null && slot >= 0 && slot < 36;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < CARD_SLOTS; i++) {
            cards[i] = compound.hasKey("card" + i) ? ItemStack.loadItemStackFromNBT(compound.getCompoundTag("card" + i))
                : null;
        }
        inputSide = readSide(compound, "inputSide");
        outputSide = readSide(compound, "outputSide");
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        for (int i = 0; i < CARD_SLOTS; i++) {
            if (cards[i] != null) {
                NBTTagCompound card = new NBTTagCompound();
                cards[i].writeToNBT(card);
                compound.setTag("card" + i, card);
            }
        }
        if (inputSide != null) {
            compound.setString("inputSide", inputSide.name());
        }
        if (outputSide != null) {
            compound.setString("outputSide", outputSide.name());
        }
    }

    private static ForgeDirection readSide(NBTTagCompound compound, String key) {
        if (!compound.hasKey(key)) {
            return null;
        }
        try {
            return ForgeDirection.valueOf(compound.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
