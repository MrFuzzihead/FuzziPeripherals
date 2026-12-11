package com.mrfuzzihead.fuzziperipherals.content.rack;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import com.mrfuzzihead.fuzziperipherals.Config;

/** Rack tile: module inventory, NBT persistence and contained peripheral lifecycle. */
public class TilePeripheralRack extends TileEntity {

    private final ItemStack[] stacks = new ItemStack[slotCount()];
    private final RackModule[] modules = new RackModule[slotCount()];
    private NBTTagList pendingModules;

    public static int slotCount() {
        return Math.max(1, Math.min(6, Config.peripheralRackSlots));
    }

    public RackModule getModule(int index) {
        ensureModulesLoaded();
        return index >= 0 && index < modules.length ? modules[index] : null;
    }

    public String getModuleType(int index) {
        RackModule module = getModule(index);
        return module == null ? null : module.getType();
    }

    public RackModule getModule(String type) {
        ensureModulesLoaded();
        for (RackModule module : modules) {
            if (module != null && module.getType()
                .equalsIgnoreCase(type)) {
                return module;
            }
        }
        return null;
    }

    public int getSizeInventory() {
        return stacks.length;
    }

    public ItemStack getStackInSlot(int slot) {
        RackModule module = getModule(slot);
        return module == null ? null : module.getDisplay();
    }

    public ItemStack decrStackSize(int slot, int amount) {
        if (amount <= 0 || getModule(slot) == null) {
            return null;
        }
        ItemStack result = getStackInSlot(slot);
        removeModule(slot);
        return result;
    }

    public ItemStack getStackInSlotOnClosing(int slot) {
        return getStackInSlot(slot);
    }

    public void setInventorySlotContents(int slot, ItemStack stack) {
        ensureModulesLoaded();
        if (slot < 0 || slot >= stacks.length) {
            return;
        }
        if (stack == null) {
            removeModule(slot);
            return;
        }
        RackModule module = RackModule.create(stack, worldObj, xCoord, yCoord, zCoord);
        if (module == null) {
            return;
        }
        removeModule(slot);
        stacks[slot] = stack.copy();
        stacks[slot].stackSize = 1;
        modules[slot] = module;
        markDirty();
        markBlockForUpdate();
    }

    private void removeModule(int slot) {
        RackModule module = modules[slot];
        if (module != null) {
            module.invalidate();
        }
        modules[slot] = null;
        stacks[slot] = null;
        markDirty();
        markBlockForUpdate();
    }

    private void markBlockForUpdate() {
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public String getInventoryName() {
        return "container.fuzziperipherals.peripheral_rack";
    }

    public boolean hasCustomInventoryName() {
        return false;
    }

    public int getInventoryStackLimit() {
        return 1;
    }

    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    public void openInventory() {}

    public void closeInventory() {}

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        RackModule module = RackModule.create(stack, worldObj, xCoord, yCoord, zCoord);
        if (module != null) {
            module.invalidate();
            return true;
        }
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        ensureModulesLoaded();
        NBTTagList list;
        if (pendingModules != null) {
            // The tile was saved before its world object was assigned. Preserve the raw module
            // records rather than dropping them.
            list = (NBTTagList) pendingModules.copy();
        } else {
            list = new NBTTagList();
            for (RackModule module : modules) {
                if (module != null) {
                    list.appendTag(module.writeToNBT());
                }
            }
        }
        tag.setTag("modules", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < modules.length; i++) {
            if (modules[i] != null) {
                modules[i].invalidate();
            }
            modules[i] = null;
            stacks[i] = null;
        }
        pendingModules = (NBTTagList) tag.getTagList("modules", 10)
            .copy();
        ensureModulesLoaded();
    }

    /**
     * Module construction is deferred until the world object exists. Vanilla's tile entity loader
     * calls readFromNBT before assigning a world, and some CC modem peripherals need that world to
     * resolve their facing metadata.
     */
    private void ensureModulesLoaded() {
        if (pendingModules == null || worldObj == null) {
            return;
        }
        NBTTagList list = pendingModules;
        pendingModules = null;
        for (int i = 0; i < list.tagCount() && i < modules.length; i++) {
            RackModule module = RackModule.load(list.getCompoundTagAt(i), worldObj, xCoord, yCoord, zCoord);
            if (module != null) {
                modules[i] = module;
                stacks[i] = module.getDisplay();
            }
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        ensureModulesLoaded();
        if (!Config.peripheralRackTickModules || worldObj == null || worldObj.isRemote) {
            return;
        }
        for (RackModule module : modules) {
            if (module != null) {
                module.update();
            }
        }
    }

    @Override
    public void invalidate() {
        for (int i = 0; i < modules.length; i++) {
            if (modules[i] != null) {
                modules[i].invalidate();
                modules[i] = null;
            }
        }
        super.invalidate();
    }

    public List<ItemStack> dropContents() {
        ensureModulesLoaded();
        List<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < modules.length; i++) {
            if (modules[i] != null) {
                drops.add(modules[i].getDisplay());
                modules[i].invalidate();
                modules[i] = null;
                stacks[i] = null;
            }
        }
        markDirty();
        return drops;
    }
}
