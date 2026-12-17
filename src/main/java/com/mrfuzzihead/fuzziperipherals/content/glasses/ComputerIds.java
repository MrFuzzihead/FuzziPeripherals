package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.nbt.NBTTagCompound;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * Resolves the ComputerCraft computer id of a computer tile.
 *
 * <p>
 * The tile exposes no public id getter. A running computer answers through {@link ServerComputer}; a computer that
 * is merely loaded (or off but persisted) is resolved from its own NBT, which is the same id ComputerCraft reloads.
 * A computer that has never been assigned an id is rejected instead of guessing one.
 * </p>
 */
final class ComputerIds {

    static final String COMPUTER_ID_TAG = "computerID";

    private ComputerIds() {}

    /** @return the positive computer id, or -1 when the tile cannot be resolved */
    static int resolve(TileComputerBase tile) {
        if (tile == null || tile.getWorldObj() == null || tile.getWorldObj().isRemote) {
            return -1;
        }
        ServerComputer computer = tile.getServerComputer();
        if (computer != null) {
            try {
                int id = computer.getID();
                if (id > 0) {
                    return id;
                }
            } catch (RuntimeException ignored) {
                // Fall through to the persisted tag.
            }
        }
        try {
            NBTTagCompound tag = new NBTTagCompound();
            tile.writeToNBT(tag);
            int id = tag.getInteger(COMPUTER_ID_TAG);
            return id > 0 ? id : -1;
        } catch (RuntimeException ignored) {
            return -1;
        }
    }
}
