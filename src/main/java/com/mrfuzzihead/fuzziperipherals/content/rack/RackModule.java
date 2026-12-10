package com.mrfuzzihead.fuzziperipherals.content.rack;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.generic.GenericCombinedPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.peripheral.PeripheralType;
import dan200.computercraft.shared.peripheral.common.BlockPeripheral;
import dan200.computercraft.shared.peripheral.common.IPeripheralItem;
import dan200.computercraft.shared.peripheral.common.IPeripheralTile;
import dan200.computercraft.shared.peripheral.modem.TileAdvancedWirelessModem;
import dan200.computercraft.shared.peripheral.modem.TileWirelessModem;

/** One in-memory peripheral module stored by a rack. */
final class RackModule {

    private final ItemStack display;
    private final TileEntity tile;
    private final IPeripheral peripheral;
    private final boolean tickable;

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
        if (stack == null || stack.getItem() == null || !(stack.getItem() instanceof ItemBlock)) {
            return null;
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block == null || block instanceof BlockPeripheralRack) {
            return null;
        }
        try {
            int metadata = stack.getItemDamage();
            if (stack.getItem() instanceof IPeripheralItem) {
                PeripheralType type = ((IPeripheralItem) stack.getItem()).getPeripheralType(stack);
                // A wireless modem can operate from the rack's world position. The other
                // CC peripheral items need a placed block, network, disk, display or GUI.
                if (type != PeripheralType.WirelessModem && type != PeripheralType.AdvancedWirelessModem) {
                    return null;
                }
                if (block instanceof BlockPeripheral) {
                    metadata = ((BlockPeripheral) block).getDefaultMetadata(type, 2);
                }
            }
            TileEntity tile = block.createTileEntity(world, metadata);
            if (tile == null) {
                return null;
            }
            // A computer/turtle is not a peripheral module. Detached computer tiles
            // cannot create a server computer without their block in the world.
            if (tile instanceof TileComputerBase) {
                tile.invalidate();
                return null;
            }
            // CC peripherals that depend on a placed block/network/display are not
            // useful when detached. A wireless modem is the one safe exception: its
            // modem peripheral can operate from the rack's world position.
            if (tile.getClass()
                .getName()
                .startsWith("dan200.computercraft.") && !(tile instanceof TileWirelessModem)
                && !(tile instanceof TileAdvancedWirelessModem)) {
                tile.invalidate();
                return null;
            }
            tile.setWorldObj(world);
            tile.xCoord = x;
            tile.yCoord = y;
            tile.zCoord = z;
            IPeripheral peripheral = resolve(tile);
            if (peripheral == null) {
                tile.invalidate();
                return null;
            }
            ItemStack display = stack.copy();
            display.stackSize = 1;
            return new RackModule(
                display,
                tile,
                peripheral,
                !(tile instanceof TileWirelessModem) && !(tile instanceof TileAdvancedWirelessModem));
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
        if (tag.hasKey("tile")) {
            module.tile.readFromNBT(tag.getCompoundTag("tile"));
        }
        return module;
    }

    private static IPeripheral resolve(TileEntity tile) {
        if (tile instanceof IPeripheralTile) {
            IPeripheral peripheral = ((IPeripheralTile) tile).getPeripheral(((IPeripheralTile) tile).getDirection());
            if (peripheral != null) {
                return peripheral;
            }
        }
        if (tile instanceof IPeripheral) {
            return (IPeripheral) tile;
        }
        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, 0);
        if (modules.isEmpty()) {
            return null;
        }
        if (modules.size() == 1) {
            return modules.get(0);
        }
        return GenericCombinedPeripheral.create(modules, tile);
    }

    NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("item", display.writeToNBT(new NBTTagCompound()));
        NBTTagCompound tileTag = new NBTTagCompound();
        tile.writeToNBT(tileTag);
        tag.setTag("tile", tileTag);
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

    void update() {
        if (tickable) {
            tile.updateEntity();
        }
    }

    void invalidate() {
        tile.invalidate();
    }
}
