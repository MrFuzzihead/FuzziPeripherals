package com.mrfuzzihead.fuzziperipherals.api.rack;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/**
 * Carries detached tile state on a block item stack under the {@code tile} compound. Block placement and explicit
 * rack/bay module providers apply it to a freshly created tile, and breaking a configured block writes it back to the
 * dropped item. Coordinates stored by tile serialization are ignored so the tile always belongs to its new location.
 */
public final class TileItemNbt {

    public static final String TILE_TAG = "tile";

    private TileItemNbt() {}

    /** Returns a defensive copy of the item's stored tile compound, or null when absent or not a compound. */
    public static NBTTagCompound read(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return null;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(TILE_TAG, 10)) {
            return null;
        }
        return (NBTTagCompound) root.getCompoundTag(TILE_TAG)
            .copy();
    }

    /** Applies the item tile compound to a tile while preserving the tile's current coordinates. */
    public static boolean apply(ItemStack stack, TileEntity tile) {
        NBTTagCompound tag = read(stack);
        if (tag == null || tile == null) {
            return false;
        }
        int x = tile.xCoord;
        int y = tile.yCoord;
        int z = tile.zCoord;
        tile.readFromNBT(tag);
        tile.xCoord = x;
        tile.yCoord = y;
        tile.zCoord = z;
        return true;
    }

    /** Serializes the tile state into the item's {@code tile} compound without touching unrelated item NBT. */
    public static boolean write(ItemStack stack, TileEntity tile) {
        if (stack == null || tile == null) {
            return false;
        }
        NBTTagCompound tileTag = new NBTTagCompound();
        tile.writeToNBT(tileTag);
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        root.setTag(TILE_TAG, tileTag);
        return true;
    }
}
