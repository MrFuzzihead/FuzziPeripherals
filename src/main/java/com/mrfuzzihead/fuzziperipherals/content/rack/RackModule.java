package com.mrfuzzihead.fuzziperipherals.content.rack;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleHandle;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModuleProvider;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;

import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.common.TileGeneric;

/** One explicitly registered, detached-safe peripheral module stored by a rack. */
final class RackModule {

    private final ItemStack display;
    private final TileEntity tile;
    private final IPeripheral peripheral;
    private final boolean tickable;
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new IdentityHashMap<IComputerAccess, Boolean>());
    private boolean valid = true;

    static RackModule forTest(IPeripheral peripheral) {
        return peripheral == null ? null : new RackModule(new ItemStack(new Item()), null, peripheral, false);
    }

    private RackModule(ItemStack display, TileEntity tile, IPeripheral peripheral, boolean tickable) {
        this.display = display;
        this.tile = tile;
        this.peripheral = peripheral;
        this.tickable = tickable;
    }

    static RackModule create(ItemStack stack, World world, int x, int y, int z) {
        RackModuleProvider provider = RackModules.get(stack);
        if (provider == null) {
            return null;
        }
        try {
            RackModuleHandle handle = provider.create(stack, world, x, y, z);
            if (handle == null || handle.getPeripheral() == null) {
                return null;
            }
            TileEntity tile = handle.getTileEntity();
            if (tile != null) {
                tile.setWorldObj(world);
                tile.xCoord = x;
                tile.yCoord = y;
                tile.zCoord = z;
            }
            ItemStack display = stack.copy();
            display.stackSize = 1;
            return new RackModule(display, tile, handle.getPeripheral(), handle.isTickable());
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    static RackModule load(NBTTagCompound tag, World world, int x, int y, int z) {
        if (!tag.hasKey("item")) {
            return null;
        }
        ItemStack stack = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("item"));
        RackModule module = create(stack, world, x, y, z);
        if (module == null) {
            return null;
        }
        if (module.tile != null && tag.hasKey("tile")) {
            module.tile.readFromNBT(tag.getCompoundTag("tile"));
        }
        return module;
    }

    NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("item", display.writeToNBT(new NBTTagCompound()));
        if (tile != null) {
            NBTTagCompound tileTag = new NBTTagCompound();
            tile.writeToNBT(tileTag);
            tag.setTag("tile", tileTag);
        }
        return tag;
    }

    ItemStack getDisplay() {
        ItemStack result = display.copy();
        result.stackSize = 1;
        return result;
    }

    IPeripheral getPeripheral() {
        return peripheral;
    }

    String getType() {
        return peripheral.getType();
    }

    boolean isValid() {
        return valid;
    }

    void attach(IComputerAccess computer) {
        if (!valid || computer == null || !computers.add(computer)) {
            return;
        }
        try {
            peripheral.attach(computer);
        } catch (RuntimeException ignored) {
            computers.remove(computer);
        }
    }

    void detach(IComputerAccess computer) {
        if (computer == null || !computers.remove(computer)) {
            return;
        }
        try {
            peripheral.detach(computer);
        } catch (RuntimeException ignored) {
            // The computer or tile may already be shutting down.
        }
    }

    void update() {
        if (tickable && tile != null) {
            tile.updateEntity();
        }
    }

    void invalidate() {
        valid = false;
        for (IComputerAccess computer : new java.util.ArrayList<>(computers)) {
            detach(computer);
        }
        computers.clear();
        if (tile != null) {
            if (tile instanceof TileGeneric) {
                ((TileGeneric) tile).destroy();
            }
            tile.invalidate();
        }
    }
}
