package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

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

/** One detached-safe peripheral hardware handle owned by an active Neural Peripheral Bay. */
final class PeripheralBayHardware {

    private final ItemStack display;
    private final Set<IComputerAccess> computers = Collections
        .newSetFromMap(new IdentityHashMap<IComputerAccess, Boolean>());
    private TileEntity tile;
    private IPeripheral peripheral;
    private final boolean tickable;
    private volatile boolean valid = true;

    private PeripheralBayHardware(ItemStack display, TileEntity tile, IPeripheral peripheral, boolean tickable) {
        this.display = display;
        this.tile = tile;
        this.peripheral = peripheral;
        this.tickable = tickable;
    }

    static PeripheralBayHardware create(ItemStack hardwareStack, NBTTagCompound tileNbt, World world) {
        if (hardwareStack == null || hardwareStack.getItem() == null) {
            return null;
        }
        RackModuleProvider provider = RackModules.get(hardwareStack);
        if (provider == null) {
            return null;
        }
        try {
            ItemStack stack = hardwareStack.copy();
            stack.stackSize = 1;
            RackModuleHandle handle = provider.create(stack, world, 0, 0, 0);
            if (handle == null || handle.getPeripheral() == null) {
                return null;
            }
            TileEntity tile = handle.getTileEntity();
            if (tile != null) {
                tile.setWorldObj(world);
                tile.xCoord = 0;
                tile.yCoord = 0;
                tile.zCoord = 0;
                if (tileNbt != null) {
                    tile.readFromNBT((NBTTagCompound) tileNbt.copy());
                    tile.xCoord = 0;
                    tile.yCoord = 0;
                    tile.zCoord = 0;
                }
            }
            ItemStack display = stack.copy();
            display.stackSize = 1;
            return new PeripheralBayHardware(display, tile, handle.getPeripheral(), handle.isTickable());
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    static PeripheralBayHardware forTest(IPeripheral peripheral, boolean tickable) {
        return peripheral == null ? null
            : new PeripheralBayHardware(new ItemStack(new net.minecraft.item.Item()), null, peripheral, tickable);
    }

    boolean isValid() {
        return valid;
    }

    IPeripheral getPeripheral() {
        return peripheral;
    }

    ItemStack getDisplay() {
        ItemStack result = display.copy();
        result.stackSize = 1;
        return result;
    }

    boolean matchesDisplay(ItemStack other) {
        if (other == null || other.getItem() == null) {
            return false;
        }
        return display.getItem() == other.getItem() && display.getItemDamage() == other.getItemDamage()
            && ItemStack.areItemStackTagsEqual(display, other);
    }

    String getType() {
        IPeripheral current = peripheral;
        return current == null ? "" : current.getType();
    }

    void attach(IComputerAccess computer) {
        if (!valid || computer == null || !computers.add(computer)) {
            return;
        }
        IPeripheral current = peripheral;
        if (current == null) {
            computers.remove(computer);
            return;
        }
        try {
            current.attach(computer);
        } catch (RuntimeException e) {
            computers.remove(computer);
        }
    }

    void detach(IComputerAccess computer) {
        if (computer == null || !computers.remove(computer)) {
            return;
        }
        IPeripheral current = peripheral;
        if (current == null) {
            return;
        }
        try {
            current.detach(computer);
        } catch (RuntimeException ignored) {
            // The computer or tile may already be shutting down.
        }
    }

    void update() {
        if (!valid || !tickable) {
            return;
        }
        TileEntity current = tile;
        if (current != null) {
            current.updateEntity();
        }
    }

    NBTTagCompound writeTileNbt() {
        TileEntity current = tile;
        if (current == null) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        current.writeToNBT(tag);
        return tag;
    }

    void invalidate() {
        if (!valid) {
            return;
        }
        valid = false;
        for (IComputerAccess computer : new ArrayList<>(computers)) {
            detach(computer);
        }
        computers.clear();
        TileEntity currentTile = tile;
        tile = null;
        peripheral = null;
        if (currentTile != null) {
            try {
                if (currentTile instanceof TileGeneric) {
                    ((TileGeneric) currentTile).destroy();
                }
                currentTile.invalidate();
            } catch (RuntimeException ignored) {
                // Teardown must continue even when a tile is partially initialized.
            }
        }
    }
}
